package ca.spliteven.digt2107spliteven.service;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Converts between the text a user types and the whole cents the model stores
 *
 * 
 */
public final class Money {

    private static final String WHOLE = "(\\d+|\\d{1,3}(,\\d{3})+)";

    /** Digits, then at most two decimal places. */
    private static final Pattern AMOUNT = Pattern.compile("^" + WHOLE + "(\\.\\d{1,2})?$");
    private static final Pattern NEGATIVE = Pattern.compile("^-" + WHOLE + "(\\.\\d{1,2})?$");
    private static final Pattern TOO_MANY_DECIMALS = Pattern.compile("^" + WHOLE + "\\.\\d{3,}$");

    /**
     * The largest amount one expense or payment can be: $1,000,000.00. Keeps every
     * balance far from the limit of a long, so sums of balances cannot wrap around.
     */
    public static final long MAX_AMOUNT_CENTS = 100_000_000L;

    private Money() {
    }

    /**
     * Tidies up what the user typed: drops a dollar sign and surrounding spaces.
     *
     * 
     */
    private static String clean(String text) {
        if (text == null) {
            return "";
        }
        String cleaned = text.trim();
        if (cleaned.startsWith("$")) {
            cleaned = cleaned.substring(1).trim();
        }
        return cleaned;
    }

    /** True when the text is an amount this app can store exactly. */
    public static boolean isValidAmount(String text) {
        return AMOUNT.matcher(clean(text)).matches();
    }

    public static boolean isNegative(String text) {
        return NEGATIVE.matcher(clean(text)).matches();
    }

    public static boolean hasTooManyDecimals(String text) {
        return TOO_MANY_DECIMALS.matcher(clean(text)).matches();
    }

    public static boolean hasMisplacedComma(String text) {
        String cleaned = clean(text);
        return cleaned.contains(",") && !AMOUNT.matcher(cleaned).matches();
    }

    /**
     * Converts an amount such as {@code "12.34"} into {@code 1234} cents.
     *
     * @throws IllegalArgumentException if the text is not a valid amount
     * @throws ArithmeticException      if the amount is too large to hold in cents
     */
    public static long parseToCents(String text) {
        String cleaned = clean(text);
        if (!AMOUNT.matcher(cleaned).matches()) {
            throw new IllegalArgumentException("Not a valid amount: " + text);
        }
        return new BigDecimal(cleaned.replace(",", "")).movePointRight(2).longValueExact();
    }

    /**
     * Formats whole cents for display, for example {@code 1234} to {@code "12.34"}.
     */
    public static String format(long cents) {
        return format(BigDecimal.valueOf(cents, 2));
    }

    public static String format(BigInteger cents) {
        return format(new BigDecimal(cents, 2));
    }

    private static String format(BigDecimal amount) {
        return new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US)).format(amount);
    }
}
