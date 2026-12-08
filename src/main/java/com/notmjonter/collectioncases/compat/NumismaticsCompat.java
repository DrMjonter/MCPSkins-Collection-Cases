package com.notmjonter.collectioncases.compat;

import java.lang.reflect.Method;
import java.util.UUID;

import com.notmjonter.collectioncases.CollectionCases;
import net.minecraft.world.entity.player.Player;
import net.neoforged.fml.ModList;

public final class NumismaticsCompat {
    private static final java.util.Map<String, Integer> COIN_VALUES = java.util.Map.of(
            "numismatics:spur", 1, "numismatics:bevel", 8, "numismatics:sprocket", 16,
            "numismatics:cog", 64, "numismatics:crown", 512, "numismatics:sun", 4096);

    public static boolean supportsBankCurrency(java.util.Map<String, Integer> currencies) {
        boolean hasCoins = false;
        for (var entry : currencies.entrySet()) {
            if (!entry.getKey().startsWith("numismatics:")) {
                continue;
            }
            if (!entry.getValue().equals(COIN_VALUES.get(entry.getKey()))) {
                return false;
            }
            hasCoins = true;
        }
        return hasCoins;
    }

    private static BankApi api;
    private static boolean unavailable;

    private record BankApi(Object bank, Method account, Method balance, Method deduct) {}

    // Look up bank accounts on the server; never cache them across worlds.
    private static BankApi bankApi(Player player) {
        if (player.level().isClientSide || unavailable || !ModList.get().isLoaded("numismatics")) {
            return null;
        }
        if (api == null) {
            try {
                String root = "dev.ithundxr.createnumismatics.";
                Object bank = Class.forName(root + "Numismatics").getField("BANK").get(null);
                Class<?> manager = Class.forName(root + "content.backend.GlobalBankManager");
                Class<?> account = Class.forName(root + "content.backend.BankAccount");
                api = new BankApi(bank, manager.getMethod("getAccount", UUID.class),
                        account.getMethod("getBalance"), account.getMethod("deduct", int.class));
            } catch (ReflectiveOperationException | LinkageError exception) {
                disable(exception);
            }
        }
        return api;
    }

    public static boolean canAfford(Player player, int price) {
        return accessAccount(player, price, false);
    }

    public static boolean tryPay(Player player, int price) {
        return accessAccount(player, price, true);
    }

    private static boolean accessAccount(Player player, int price, boolean pay) {
        if (price < 0) {
            return false;
        }
        BankApi bank = bankApi(player);
        if (bank == null) {
            return false;
        }
        try {
            Object account = bank.account().invoke(bank.bank(), player.getUUID());
            if (account == null) {
                return false;
            }
            // Numismatics deducts exact Spurs and marks its saved bank data dirty.
            return pay ? (boolean) bank.deduct().invoke(account, price)
                    : (int) bank.balance().invoke(account) >= price;
        } catch (ReflectiveOperationException | LinkageError exception) {
            disable(exception);
            return false;
        }
    }

    private static void disable(Throwable exception) {
        unavailable = true;
        api = null;
        CollectionCases.LOGGER.error("Numismatics bank payments are unavailable; inventory payments remain enabled.", exception);
    }

    private NumismaticsCompat() {}
}
