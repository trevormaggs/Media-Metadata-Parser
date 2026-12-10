package tif;

import java.math.BigDecimal;
import java.math.MathContext;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.Objects;

/**
 * Represents a rational number, typically used in the TIFF/EXIF image format. TIFF rational values
 * are defined as pairs of 32-bit integers denoting a numerator and denominator.
 *
 * This class stores both components as 64-bit values to accommodate the full range of unsigned
 * 32-bit TIFF/EXIF values. Instances are automatically normalised to their lowest terms upon
 * creation, with the divisor kept positive where possible. This provides a consistent
 * representation for equality and hash code comparisons.
 *
 * @author Trevor Maggs
 * @version 1.2
 * @since 27 November 2025
 */
public class RationalNumber extends Number
{
    private static final long serialVersionUID = 1569444551701111629L;
    private static final DecimalFormatSymbols SIMPLE_DECIMAL_FORMAT = new DecimalFormatSymbols(Locale.ROOT);
    public final long numerator;
    public final long divisor;
    public final boolean unsignedType;

    public enum DataType
    {
        SIGNED,
        UNSIGNED;
    }

    /**
     * Internal constructor used to create rational numbers.
     *
     * The divisor is kept positive where possible by moving its sign to the numerator. When
     * {@code normalise} is {@code true}, the fraction is reduced to its lowest terms using the
     * greatest common divisor (GCD).
     *
     * @param num
     *        the numerator
     * @param div
     *        the divisor
     * @param type
     *        the signed/unsigned interpretation of the resulting instance
     * @param normalise
     *        whether the fraction should be reduced using GCD
     */
    private RationalNumber(long num, long div, DataType type, boolean normalise)
    {
        if (div < 0)
        {
            num = -num;
            div = -div;
        }

        if (normalise && num != 0 && div != 0)
        {
            long common = gcd(Math.abs(num), div);

            if (common != 0)
            {
                num /= common;
                div /= common;
            }
        }

        this.unsignedType = (type == DataType.UNSIGNED);
        this.numerator = num;
        this.divisor = div;
    }

    /**
     * Constructs a rational number from signed or unsigned 32-bit integer components.
     *
     * When {@code DataType.UNSIGNED} is specified, both input values are interpreted as unsigned
     * 32-bit integers and converted to their corresponding 64-bit representations. The resulting
     * fraction is automatically normalised.
     *
     * @param num
     *        the numerator in signed or unsigned 32-bit format
     * @param div
     *        the divisor in signed or unsigned 32-bit format
     * @param type
     *        specifies whether the components are interpreted as {@code DataType.SIGNED} or
     *        {@code DataType.UNSIGNED}
     */
    public RationalNumber(int num, int div, DataType type)
    {
        this(type == DataType.UNSIGNED ? (num & 0xFFFFFFFFL) : num, type == DataType.UNSIGNED ? (div & 0xFFFFFFFFL) : div, type, true);
    }

    /**
     * Constructs a signed instance, interpreting inputs as standard 32-bit signed integers. The
     * resulting rational number is automatically normalised.
     *
     * @param num
     *        a numerator in 32-bit signed format
     * @param div
     *        a non-zero divisor in 32-bit signed format
     */
    public RationalNumber(int num, int div)
    {
        this(num, div, DataType.SIGNED);
    }

    /**
     * Creates a new rational number by moving the sign to the numerator and reducing the fraction
     * to its lowest terms using the greatest common divisor (GCD).
     *
     * @param numerator
     *        the numerator of the fraction
     * @param divisor
     *        the divisor of the fraction
     * @param type
     *        the signed/unsigned interpretation of the resulting instance
     * @return a new {@code RationalNumber} representing the normalised fraction
     */
    public RationalNumber normalise(long numerator, long divisor, DataType type)
    {
        return new RationalNumber(numerator, divisor, type, true);
    }

    /**
     * Returns a new instance with the value negated (multiplied by -1). The resulting instance
     * always uses {@code DataType.SIGNED}, regardless of the original instance's signed/unsigned
     * interpretation. The fraction is automatically normalised.
     *
     * @return a new instance representing the negated value
     */
    public RationalNumber negate()
    {
        return normalise(-numerator, divisor, DataType.SIGNED);
    }

    /**
     * Returns the integer representation of the rational number. It performs the conversion by
     * dividing the numerator by the denominator and truncating the result toward zero.
     * 
     * <p>
     * <strong>Note:</strong> This operation may result in a loss of precision.
     * </p>
     * 
     * @return the integer value after computation (truncated)
     */
    @Override
    public int intValue()
    {
        return (int) doubleValue();
    }

    /**
     * Returns the long representation of the rational number. It performs the conversion by
     * dividing the numerator by the denominator and truncating the result toward zero.
     * 
     * <p>
     * <strong>Note:</strong> This operation may result in a loss of precision.
     * </p>
     * 
     * @return the long value after computation (truncated)
     */
    @Override
    public long longValue()
    {
        return (long) doubleValue();
    }

    /**
     * Returns the single-precision floating-point representation of this rational number. The value
     * is calculated using double-precision arithmetic before being cast to {@code float}. Precision
     * may be lost due to the limited precision of floating-point representation.
     *
     * @return the floating-point representation of this rational number
     */
    @Override
    public float floatValue()
    {
        return (float) doubleValue();
    }

    /**
     * Returns the double-precision floating-point representation of the rational number.
     *
     * @return the double value after computation
     */
    @Override
    public double doubleValue()
    {
        if (divisor == 0)
        {
            return (numerator == 0) ? Double.NaN : (numerator > 0 ? Double.POSITIVE_INFINITY : Double.NEGATIVE_INFINITY);
        }

        return (double) numerator / (double) divisor;
    }

    /**
     * Compares this rational number to the specified object.
     *
     * Two {@code RationalNumber} instances are considered equal when their normalised numerator,
     * divisor and signed/unsigned interpretation are identical. Mathematically equivalent fractions
     * with different signed/unsigned interpretations are therefore not considered equal.
     *
     * @param obj
     *        the object to compare against
     * @return {@code true} if the specified object represents the same normalised fraction with the
     *         same signed/unsigned interpretation; {@code false} otherwise
     */
    @Override
    public boolean equals(Object obj)
    {
        if (this == obj)
        {
            return true;
        }

        if (!(obj instanceof RationalNumber))
        {
            return false;
        }

        RationalNumber other = (RationalNumber) obj;

        return (numerator == other.numerator && divisor == other.divisor && unsignedType == other.unsignedType);
    }

    /**
     * Returns the hash code for this rational number.
     * 
     * <p>
     * The hash code is generated from the normalised numerator, normalised divisor, and the
     * {@code unsignedType} flag. This ensures that mathematically equal rational numbers (e.g., 1/2
     * and 2/4) evaluate to identical hash codes.
     * </p>
     * 
     * @return a hash code value for this object
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(numerator, divisor, unsignedType);
    }

    /**
     * Returns a string representation of this rational number. Whole numbers are represented as
     * integers, while fractional values are formatted to four decimal places. Undefined and
     * infinite values are represented as {@code "undef"} and {@code "inf"}, respectively.
     *
     * @return the formatted representation of this rational number
     */
    @Override
    public String toString()
    {
        if (divisor == 0)
        {
            return (numerator == 0 ? "undef" : "inf");
        }

        if (divisor == 1)
        {
            return String.valueOf(numerator);
        }

        return String.format(Locale.ROOT, "%.4f", doubleValue());
    }

    /**
     * Returns a clean, human-readable string representation of this rational number, favouring
     * integers or short decimal representations where appropriate.
     *
     * <p>
     * Formatting rules:
     * </p>
     * 
     * <ul>
     * <li>When decimal output is enabled, whole numbers are formatted with one trailing decimal
     * (e.g., "8.0").</li>
     * <li>Fractional values are formatted to a maximum of 4 decimal places without trailing zeros
     * (e.g., "1.6", "1.2891").</li>
     * <li>When decimal output is disabled, fractional values use the standard representation
     * returned by {@link #toString()}.</li>
     * </ul>
     *
     * @param decimalAllowed
     *        whether a decimal representation is preferred over the standard representation
     * @return the simplified string representation
     */
    public String toSimpleString(boolean decimalAllowed)
    {
        if (divisor == 0)
        {
            return (numerator == 0 ? "undef" : "inf");
        }

        if (hasIntegerValue())
        {
            return decimalAllowed ? String.format(Locale.ROOT, "%.1f", doubleValue()) : Long.toString(longValue());
        }

        if (decimalAllowed)
        {
            return new DecimalFormat("0.####", SIMPLE_DECIMAL_FORMAT).format(doubleValue());
        }

        return toString();
    }

    /**
     * Determines whether this rational number represents a whole number.
     *
     * @return {@code true} if the divisor is non-zero and the fraction has no remainder, otherwise
     *         {@code false}
     */
    public boolean hasIntegerValue()
    {
        return divisor != 0 && (divisor == 1 || numerator % divisor == 0);
    }

    /**
     * Returns a decimal representation of this rational number rounded to the specified maximum
     * number of significant digits, with trailing zeros removed. Unlike
     * {@link #toSimpleString(boolean)}, whole numbers have no decimal point and zero is represented
     * as {@code 0}. For example, with 10 significant digits, {@code 1.5688730480} becomes
     * {@code 1.568873048}.
     *
     * * Very small values are displayed using standard decimal notation rather than scientific
     * notation (for example, {@code 0.00001234} instead of {@code 1.234E-5}).
     *
     * @param digits
     *        the maximum number of significant digits, which must be at least 1
     * @return the formatted value, or the result of {@link #toString()} if the rational is invalid
     *
     * @throws IllegalArgumentException
     *         if {@code digits} is less than 1
     */

    public String toSignificantString(int digits)
    {
        if (digits < 1)
        {
            throw new IllegalArgumentException("digits must be at least 1");
        }

        double value = doubleValue();

        if (Double.isNaN(value) || Double.isInfinite(value))
        {
            return toString();
        }

        if (value == 0.0)
        {
            return "0";
        }

        return BigDecimal.valueOf(value).round(new MathContext(digits)).stripTrailingZeros().toPlainString();
    }

    /**
     * Computes the greatest common divisor (GCD) of two values using the recursive Euclidean
     * algorithm.
     *
     * @param a
     *        the first value
     * @param b
     *        the second value
     * @return the greatest common divisor of the two values
     */
    private static long gcd(long a, long b)
    {
        return (b == 0 ? a : gcd(b, a % b));
    }
}