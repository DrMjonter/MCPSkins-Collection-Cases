package com.notmjonter.collectioncases.shop;

import java.util.Arrays;
import java.util.Comparator;

final class CurrencyPaymentPlanner {
    private static final int MAX_SEARCH = 2_000_000;

    record Plan(int[] payment, int[] change) {}

    static Plan plan(int[] values, int[] available, int price, boolean allowConversion) {
        if (values.length != available.length) {
            throw new IllegalArgumentException("Currency counts do not match denominations");
        }
        long total = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i] <= 0 || available[i] < 0) {
                throw new IllegalArgumentException("Invalid currency denomination or count");
            }
            total += (long) values[i] * available[i];
        }
        if (price <= 0) {
            return new Plan(new int[values.length], new int[values.length]);
        }
        if (total < price || values.length == 0) {
            return null;
        }
        Integer[] order = order(values);
        if (isDivisibleChain(values, order)) {
            // Coin systems like Numismatics can be handled without a table of every value.
            int[] payment = new int[values.length];
            long remaining = price;
            for (int i : order) {
                payment[i] = (int) Math.min(available[i], remaining / values[i]);
                remaining -= (long) payment[i] * values[i];
            }
            if (remaining == 0) {
                return new Plan(payment, new int[values.length]);
            }
            if (!allowConversion) {
                return null;
            }
            for (int n = order.length - 1; n >= 0; n--) {
                int i = order[n];
                if (payment[i] < available[i] && values[i] > remaining) {
                    int[] change = change(values, (int) (values[i] - remaining));
                    if (change != null) {
                        payment[i]++;
                        return cancelSharedCoins(payment, change);
                    }
                }
            }
            return null;
        }

        int gcd = values[0];
        for (int value : values) {
            gcd = gcd(gcd, value);
        }
        if (price % gcd != 0) {
            return null;
        }
        int target = price / gcd;
        // Limit memory use for custom coins; failed payments leave the inventory alone.
        int limit = (int) Math.min(MAX_SEARCH, allowConversion ? total / gcd : target);
        if (target > limit) {
            return null;
        }
        int[] previous = new int[limit + 1];
        int[] chosen = new int[limit + 1];
        int[] quantity = new int[limit + 1];
        Arrays.fill(chosen, -1);
        chosen[0] = -2;
        for (int i : order) {
            int value = values[i] / gcd;
            int left = Math.min(available[i], limit / value);
            for (int chunk = 1; left > 0; chunk *= 2) {
                int count = Math.min(chunk, left);
                int cost = count * value;
                for (int amount = limit; amount >= cost; amount--) {
                    if (chosen[amount] == -1 && chosen[amount - cost] != -1) {
                        chosen[amount] = i;
                        quantity[amount] = count;
                        previous[amount] = amount - cost;
                    }
                }
                left -= count;
            }
        }
        // Look for the smallest payment whose change can actually be returned.
        int[] changeChoice = allowConversion ? changeChoices(values, gcd, limit - target) : null;
        for (int paid = target; paid <= limit; paid++) {
            if (chosen[paid] == -1) {
                continue;
            }
            int difference = paid - target;
            if (difference > 0 && (changeChoice == null || changeChoice[difference] < 0)) {
                continue;
            }
            int[] payment = new int[values.length];
            for (int amount = paid; amount > 0; amount = previous[amount]) {
                payment[chosen[amount]] += quantity[amount];
            }
            int[] change = new int[values.length];
            for (int amount = difference; amount > 0;) {
                int i = changeChoice[amount];
                change[i]++;
                amount -= values[i] / gcd;
            }
            return cancelSharedCoins(payment, change);
        }
        return null;
    }

    static int[] change(int[] values, int amount) {
        if (amount < 0 || values.length == 0) {
            return null;
        }
        int[] result = new int[values.length];
        Integer[] order = order(values);
        if (isDivisibleChain(values, order)) {
            for (int i : order) {
                result[i] = amount / values[i];
                amount %= values[i];
            }
            return amount == 0 ? result : null;
        }
        int divisor = values[0];
        for (int value : values) {
            divisor = gcd(divisor, value);
        }
        if (amount % divisor != 0 || amount / divisor > MAX_SEARCH) {
            return null;
        }
        amount /= divisor;
        int[] choices = changeChoices(values, divisor, amount);
        if (amount > 0 && choices[amount] < 0) {
            return null;
        }
        while (amount > 0) {
            int i = choices[amount];
            result[i]++;
            amount -= values[i] / divisor;
        }
        return result;
    }

    private static int[] changeChoices(int[] values, int divisor, int limit) {
        int[] chosen = new int[limit + 1];
        int[] counts = new int[limit + 1];
        Arrays.fill(chosen, -1);
        Arrays.fill(counts, Integer.MAX_VALUE);
        counts[0] = 0;
        Integer[] order = order(values);
        for (int amount = 1; amount <= limit; amount++) {
            for (int i : order) {
                int value = values[i] / divisor;
                if (value <= amount && counts[amount - value] != Integer.MAX_VALUE
                        && counts[amount - value] + 1 < counts[amount]) {
                    counts[amount] = counts[amount - value] + 1;
                    chosen[amount] = i;
                }
            }
        }
        return chosen;
    }

    private static Plan cancelSharedCoins(int[] payment, int[] change) {
        for (int i = 0; i < payment.length; i++) {
            int shared = Math.min(payment[i], change[i]);
            payment[i] -= shared;
            change[i] -= shared;
        }
        return new Plan(payment, change);
    }

    private static Integer[] order(int[] values) {
        Integer[] result = new Integer[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = i;
        }
        Arrays.sort(result, Comparator.comparingInt((Integer i) -> values[i]).reversed());
        return result;
    }

    private static boolean isDivisibleChain(int[] values, Integer[] order) {
        for (int i = 1; i < order.length; i++) {
            if (values[order[i - 1]] % values[order[i]] != 0) {
                return false;
            }
        }
        return true;
    }

    private static int gcd(int a, int b) {
        while (b != 0) {
            int next = a % b;
            a = b;
            b = next;
        }
        return a;
    }

    private CurrencyPaymentPlanner() {}
}
