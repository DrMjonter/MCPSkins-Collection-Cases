package com.notmjonter.collectioncases.shop;

import java.util.Arrays;
import java.util.Random;

final class CurrencyPaymentChecks {
    static void run() {
        int[] coins = {1, 8, 16, 64, 512, 4096};
        int[] wallet = {0, 0, 0, 0, 1, 0};
        var plan = CurrencyPaymentPlanner.plan(coins, wallet, 128, true);
        check(plan != null && plan.payment()[4] == 1 && plan.change()[3] == 6,
                "One crown buys a 128 item and returns six cogs");
        check(CurrencyPaymentPlanner.plan(coins, wallet, 128, false) == null, "Conversion disabled");
        check(CurrencyPaymentPlanner.plan(new int[]{4, 7}, new int[]{2, 0}, 1, true) != null,
                "Return seven from a payment of eight");
        check(CurrencyPaymentPlanner.plan(new int[]{4, 6}, new int[]{1, 1}, 3, true) == null,
                "Reject impossible change");
        check(CurrencyPaymentPlanner.plan(new int[]{1, Integer.MAX_VALUE}, new int[]{0, 2},
                Integer.MAX_VALUE, true).payment()[1] == 1, "Large denominations do not overflow");
        check(Arrays.equals(CurrencyPaymentPlanner.change(new int[]{1, 4, 6}, 8), new int[]{0, 2, 0}),
                "Use the fewest change coins for nonstandard denominations");

        Random random = new Random(7129);
        for (int trial = 0; trial < 5000; trial++) {
            int size = 1 + random.nextInt(4);
            int[] values = new int[size];
            int[] available = new int[size];
            int total = 0;
            for (int i = 0; i < size; i++) {
                values[i] = 1 + random.nextInt(12);
                available[i] = random.nextInt(5);
                total += values[i] * available[i];
            }
            int price = 1 + random.nextInt(total + 3);
            boolean[] reachable = new boolean[total + 1];
            reachable[0] = true;
            for (int i = 0; i < size; i++) {
                for (int coin = 0; coin < available[i]; coin++) {
                    for (int amount = total; amount >= values[i]; amount--) {
                        reachable[amount] |= reachable[amount - values[i]];
                    }
                }
            }
            boolean[] change = new boolean[total + 1];
            change[0] = true;
            for (int amount = 1; amount <= total; amount++) {
                for (int value : values) {
                    if (value <= amount) {
                        change[amount] |= change[amount - value];
                    }
                }
            }
            for (boolean convert : new boolean[]{false, true}) {
                boolean expected = false;
                for (int paid = price; paid <= total; paid++) {
                    if (reachable[paid] && (paid == price || convert && change[paid - price])) {
                        expected = true;
                    }
                }
                var actual = CurrencyPaymentPlanner.plan(values, available, price, convert);
                check((actual != null) == expected, "Payment feasibility matches exhaustive search");
                if (actual != null) {
                    long net = 0;
                    int changeCount = 0;
                    for (int i = 0; i < size; i++) {
                        check(actual.payment()[i] >= 0 && actual.payment()[i] <= available[i]
                                && actual.change()[i] >= 0, "Counts stay within inventory bounds");
                        net += (long) values[i] * (actual.payment()[i] - actual.change()[i]);
                        changeCount += actual.change()[i];
                    }
                    check(net == price, "Payment minus change equals price");
                    if (price <= total && reachable[price]) {
                        check(changeCount == 0, "Prefer exact payment");
                    }
                }
            }
        }
        System.out.println("Currency checks passed. Numismatics scan complete.");
    }

    private static void check(boolean condition, String description) {
        if (!condition) {
            throw new AssertionError(description);
        }
    }
}
