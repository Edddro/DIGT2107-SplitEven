package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.MemberModel;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SplitCalculator {
    private SplitCalculator() {
    }

    public static Map<MemberModel, Long> calculate(long total, List<MemberModel> members,
            SplitMethod method, Map<MemberModel, String> values) {
        if (total <= 0 || members == null || members.isEmpty() || method == null) {
            throw new IllegalArgumentException("Choose a split method and at least one member");
        }
        Map<MemberModel, Long> shares = new LinkedHashMap<>();
        if (method == SplitMethod.EQUAL) {
            for (int i = 0; i < members.size(); i++) {
                shares.put(members.get(i), total / members.size() + (i < total % members.size() ? 1 : 0));
            }
            return shares;
        }
        if (values == null) {
            throw new IllegalArgumentException("Enter a share for each selected member");
        }
        if (method == SplitMethod.AMOUNT) {
            BigInteger sum = BigInteger.ZERO;
            for (MemberModel member : members) {
                String value = values.get(member);
                if (!Money.isValidAmount(value)) {
                    // Same hint as the amount field, so "1,00" is explained rather than just refused.
                    throw new IllegalArgumentException(Money.hasMisplacedComma(value)
                            ? "Put commas between groups of three digits, like 1,000.00"
                            : "Enter a valid amount for each selected member");
                }
                long cents;
                try {
                    cents = Money.parseToCents(value);
                } catch (ArithmeticException tooLarge) {
                    throw new IllegalArgumentException("A share amount is too large", tooLarge);
                }
                shares.put(member, cents);
                sum = sum.add(BigInteger.valueOf(cents));
            }
            BigInteger difference = BigInteger.valueOf(total).subtract(sum);
            if (difference.signum() != 0) {
                throw new IllegalArgumentException("Shares are $" + Money.format(difference.abs())
                        + (difference.signum() > 0 ? " below" : " above") + " the total");
            }
            return shares;
        }
        // Keep the fractional cents so rounding can preserve the expense total.
        List<BigDecimal> fractions = new ArrayList<>();
        BigDecimal percentageTotal = BigDecimal.ZERO;
        long allocated = 0;
        for (MemberModel member : members) {
            String value = values.get(member);
            if (value == null || !value.trim().matches("\\d+(\\.\\d+)?")) {
                throw new IllegalArgumentException("Enter a valid percentage for each selected member");
            }
            BigDecimal percentage = new BigDecimal(value.trim());
            if (percentage.compareTo(BigDecimal.valueOf(100)) > 0) {
                throw new IllegalArgumentException("Each percentage must be between 0 and 100");
            }
            percentageTotal = percentageTotal.add(percentage);
            BigDecimal exact = BigDecimal.valueOf(total).multiply(percentage).movePointLeft(2);
            long floor = exact.setScale(0, RoundingMode.DOWN).longValueExact();
            fractions.add(exact.subtract(BigDecimal.valueOf(floor)));
            shares.put(member, floor);
        }
        if (percentageTotal.compareTo(BigDecimal.valueOf(100)) != 0) {
            throw new IllegalArgumentException("Percentages must add up to 100%");
        }
        for (long share : shares.values()) {
            allocated += share;
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < members.size(); i++) {
            order.add(i);
        }
        // Give leftover cents to the largest fractions; ties retain member order.
        order.sort(new Comparator<Integer>() {
            @Override
            public int compare(Integer a, Integer b) {
                return fractions.get(b).compareTo(fractions.get(a));
            }
        });
        for (int i = 0; i < total - allocated; i++) {
            MemberModel member = members.get(order.get(i));
            shares.put(member, shares.get(member) + 1);
        }
        return shares;
    }
}
