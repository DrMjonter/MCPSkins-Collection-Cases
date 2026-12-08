package com.notmjonter.collectioncases.shop;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.notmjonter.collectioncases.CollectionCases;
import com.notmjonter.collectioncases.config.ServerConfig;
import com.notmjonter.collectioncases.compat.NumismaticsCompat;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class CurrencyManager {
    private record CurrencyUnit(Item item, int value) {}
    public record CurrencyAmount(Item item, int count, int unitValue) {}

    public static int getTotalValue(Player player) {
        List<CurrencyUnit> currencies = getCurrencies();
        int[] available = countCurrencies(player, currencies);
        long total = 0;
        for (int i = 0; i < currencies.size(); i++) {
            total += (long) available[i] * currencies.get(i).value();
        }
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    public static boolean canAfford(Player player, int price) {
        List<CurrencyUnit> currencies = getCurrencies();
        int[] available = countCurrencies(player, currencies);
        if (price > 0 && Arrays.stream(available).allMatch(count -> count == 0)) {
            return supportsBankCurrency(currencies) && NumismaticsCompat.canAfford(player, price);
        }
        return CurrencyPaymentPlanner.plan(values(currencies), available,
                price, ServerConfig.ALLOW_CONVERSION.get()) != null;
    }

    public static boolean tryPay(Player player, int price) {
        if (player.level().isClientSide) {
            return false;
        }
        if (price <= 0) {
            return true;
        }
        List<CurrencyUnit> currencies = getCurrencies();
        int[] available = countCurrencies(player, currencies);
        if (Arrays.stream(available).allMatch(count -> count == 0)) {
            return supportsBankCurrency(currencies) && NumismaticsCompat.tryPay(player, price);
        }
        var plan = CurrencyPaymentPlanner.plan(values(currencies), available,
                price, ServerConfig.ALLOW_CONVERSION.get());
        if (plan == null) {
            return false;
        }

        // Prepare valid change stacks before removing payment from the inventory.
        long stackCount = 0;
        for (int i = 0; i < currencies.size(); i++) {
            int stackSize = currencies.get(i).item().getDefaultMaxStackSize();
            stackCount += ((long) plan.change()[i] + stackSize - 1) / stackSize;
        }
        if (stackCount > 4096) {
            CollectionCases.LOGGER.warn("Refusing a currency conversion that would produce {} stacks of change.", stackCount);
            return false;
        }
        List<ItemStack> changeStacks = new ArrayList<>();
        for (int i = 0; i < currencies.size(); i++) {
            int remaining = plan.change()[i];
            Item item = currencies.get(i).item();
            while (remaining > 0) {
                int count = Math.min(remaining, item.getDefaultMaxStackSize());
                changeStacks.add(new ItemStack(item, count));
                remaining -= count;
            }
        }
        for (int i = 0; i < currencies.size(); i++) {
            int remaining = plan.payment()[i];
            for (int slot = 0; slot < player.getInventory().getContainerSize() && remaining > 0; slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (stack.is(currencies.get(i).item())) {
                    int remove = Math.min(remaining, stack.getCount());
                    stack.shrink(remove);
                    remaining -= remove;
                }
            }
        }
        for (ItemStack change : changeStacks) {
            if (!player.getInventory().add(change)) {
                player.drop(change, false);
            }
        }
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
        return true;
    }

    private static boolean supportsBankCurrency(List<CurrencyUnit> currencies) {
        var configured = new java.util.HashMap<String, Integer>();
        for (CurrencyUnit currency : currencies) {
            configured.put(BuiltInRegistries.ITEM.getKey(currency.item()).toString(), currency.value());
        }
        // Bank balances use Spurs, so configured coins must use the same values.
        return NumismaticsCompat.supportsBankCurrency(configured);
    }

    private static int[] countCurrencies(Player player, List<CurrencyUnit> currencies) {
        int[] counts = new int[currencies.size()];
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            for (int i = 0; i < currencies.size(); i++) {
                if (stack.is(currencies.get(i).item())) {
                    counts[i] += stack.getCount();
                    break;
                }
            }
        }
        return counts;
    }

    private static int[] values(List<CurrencyUnit> currencies) {
        return currencies.stream().mapToInt(CurrencyUnit::value).toArray();
    }

    private static List<CurrencyUnit> getCurrencies() {
        List<CurrencyUnit> currencies = new ArrayList<>();
        Set<Item> seen = new HashSet<>();
        for (String entry : ServerConfig.CURRENCY_ITEMS.get()) {
            int equals = entry.lastIndexOf('=');
            if (equals <= 0 || equals >= entry.length() - 1) {
                continue;
            }
            ResourceLocation id = ResourceLocation.tryParse(entry.substring(0, equals).trim());
            if (id == null) {
                continue;
            }
            int value;
            try {
                value = Integer.parseInt(entry.substring(equals + 1).trim());
            } catch (NumberFormatException exception) {
                continue;
            }
            if (value <= 0) {
                continue;
            }
            Item item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
            if (item == null || item == Items.AIR) {
                CollectionCases.LOGGER.warn("Currency item {} does not exist; check the server config.", id);
                continue;
            }
            // An item can only have one exchange value; keep the first configured value.
            if (!seen.add(item)) {
                continue;
            }
            currencies.add(new CurrencyUnit(item, value));
        }
        return currencies;
    }

    public static List<CurrencyAmount> getPriceBreakdown(int price) {
        if (price <= 0) {
            return List.of();
        }
        List<CurrencyUnit> currencies = getCurrencies();
        currencies.sort(Comparator.comparingInt(CurrencyUnit::value).reversed());
        int[] counts = CurrencyPaymentPlanner.change(values(currencies), price);
        if (counts == null) {
            return List.of();
        }
        List<CurrencyAmount> result = new ArrayList<>();
        for (int i = 0; i < currencies.size(); i++) {
            if (counts[i] > 0) {
                result.add(new CurrencyAmount(currencies.get(i).item(), counts[i], currencies.get(i).value()));
            }
        }
        return List.copyOf(result);
    }

    private CurrencyManager() {}
}
