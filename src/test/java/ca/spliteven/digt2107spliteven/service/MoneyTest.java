package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.ExpenseModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoneyTest {

    @Test
    @DisplayName("TC-029 Money is stored in whole cents")
    void tc029_moneyIsStoredInWholeCents() {
        assertEquals(1999L, Money.parseToCents("19.99"));
        assertEquals(10L, Money.parseToCents("0.1"));
        assertEquals(100000L, Money.parseToCents("1000"));

        List<MemberModel> members = new ArrayList<>();
        for (int memberIndex = 0; memberIndex < 6; memberIndex++) {
            members.add(new MemberModel("Member " + memberIndex));
        }

        Random random = new Random(2107);
        for (int splitIndex = 0; splitIndex < 10000; splitIndex++) {
            long amountCents = random.nextInt(50000) + 1;
            int sharerCount = random.nextInt(members.size()) + 1;
            List<MemberModel> sharers = members.subList(0, sharerCount);
            ExpenseModel expense = new ExpenseModel(amountCents, PaymentMethod.DEBIT,
                    LocalDate.of(2026, 10, 20), "Groceries", "", members.get(0), sharers);
            Map<MemberModel, Long> shares = expense.getShares();

            assertEquals(amountCents,
                    shares.values().stream().mapToLong(Long::longValue).sum(),
                    "split " + splitIndex);
        }
    }

    @Test
    @DisplayName("Amounts with commas between groups of three digits are read correctly")
    void commasBetweenGroupsOfThreeAreAccepted() {
        assertEquals(100000L, Money.parseToCents("1,000"));
        assertEquals(100000L, Money.parseToCents("1,000.00"));
        assertEquals(123456789L, Money.parseToCents("$1,234,567.89"));
        assertEquals(1250050L, Money.parseToCents(" 12,500.5 "));
        assertEquals(Money.parseToCents("1000.00"), Money.parseToCents("1,000.00"));
    }

    @Test
    @DisplayName("Misplaced commas are refused")
    void misplacedCommasAreRefused() {
        for (String text : new String[] {"1,00", "10,00.00", ",100", "1000,", "1,0000",
                "1000,000", "1,,000", "1.000,00", "1,000.0,0"}) {
            assertFalse(Money.isValidAmount(text), text);
            assertTrue(Money.hasMisplacedComma(text), text);
            assertThrows(IllegalArgumentException.class, () -> Money.parseToCents(text), text);
        }
        assertFalse(Money.hasMisplacedComma("1,000.00"));
        assertFalse(Money.hasMisplacedComma("abc"));
    }

    @Test
    @DisplayName("Negative and over-precise amounts with commas are still recognised")
    void negativeAndOverPreciseAmountsWithCommas() {
        assertTrue(Money.isNegative("-1,000.00"));
        assertTrue(Money.isNegative("$-5"));
        assertTrue(Money.hasTooManyDecimals("1,000.555"));
        assertFalse(Money.isNegative("1,000.00"));
    }

    @Test
    @DisplayName("Amounts are shown with commas and two decimal places")
    void amountsAreShownWithCommas() {
        assertEquals("0.00", Money.format(0L));
        assertEquals("0.05", Money.format(5L));
        assertEquals("999.99", Money.format(99999L));
        assertEquals("1,000.00", Money.format(100000L));
        assertEquals("1,234,567.89", Money.format(123456789L));
        assertEquals("-1,000.50", Money.format(-100050L));
        assertEquals("92,233,720,368,547,758.07", Money.format(Long.MAX_VALUE));
        assertEquals("1,000,000,000,000,000,000.00",
                Money.format(new BigInteger("100000000000000000000")));
    }

    @Test
    @DisplayName("A shown amount reads back as the same number of cents")
    void shownAmountsReadBackUnchanged() {
        Random random = new Random(2107);
        for (int run = 0; run < 10000; run++) {
            long cents = (long) (random.nextDouble() * 1_000_000_000_000L);
            assertEquals(cents, Money.parseToCents(Money.format(cents)), "cents " + cents);
        }
    }
}
