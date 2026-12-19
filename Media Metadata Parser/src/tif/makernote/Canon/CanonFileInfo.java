package tif.makernote.Canon;

import java.math.BigDecimal;
import java.nio.ByteOrder;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import common.ByteValueConverter;

/**
 * Decodes the Canon {@code FileInfo} MakerNote value (tag {@code 0x0093}).
 *
 * <p>
 * Several decoding algorithms, EV conversions, sentinel rules, and value lookup tables in this
 * class are based on Phil Harvey's ExifTool Perl implementation ({@code Canon.pm}).
 * </p>
 *
 * @author Trevor Maggs
 * @version 1.0
 */
public final class CanonFileInfo
{
    private final Map<String, String> fields;

    /**
     * Creates a {@link CanonFileInfo} instance wrapping a decoded field map.
     *
     * @param fields
     *        ordered map of decoded {@code FileInfo} tag labels to formatted values
     */
    private CanonFileInfo(Map<String, String> fields)
    {
        this.fields = fields;
    }

    /**
     * Returns the decoded {@code FileInfo} fields in insertion order.
     *
     * @return an ordered map of tag label to formatted value
     */
    public Map<String, String> toMap()
    {
        return new LinkedHashMap<>(fields);
    }

    /**
     * Parses a raw Canon {@code FileInfo} ({@code 0x0093}) byte array using the specified byte
     * order.
     *
     * @param data
     *        raw {@code FileInfo} byte buffer
     * @param order
     *        byte order of the enclosing MakerNote; defaults to {@link ByteOrder#LITTLE_ENDIAN}
     * @return a decoded {@link CanonFileInfo} instance, or {@code null} if {@code data} is invalid
     */
    public static CanonFileInfo parse(byte[] data, ByteOrder order)
    {
        if (data != null && data.length >= 4 && data.length % 2 == 0)
        {
            Map<String, String> map = new LinkedHashMap<>();
            ByteOrder actualOrder = (order != null ? order : ByteOrder.LITTLE_ENDIAN);
            short[] s16 = ByteValueConverter.toShortArray(data, actualOrder);
            int[] u16 = ByteValueConverter.toUnsignedShortArray(data, actualOrder);
            int n = u16.length;

            if (n > 2 && (u16[1] != 0 || u16[2] != 0))
            {
                long fileNumber = ((u16[2] & 0xFFFFL) << 16) | (u16[1] & 0xFFFFL);
                map.put("File Number", Long.toUnsignedString(fileNumber));
            }

            if (n > 3 && u16[3] != 0xFFFF)
            {
                final String[] bracketMode = {"Off", "AEB", "FEB", "ISO", "WB"};
                map.put("Bracket Mode", label(s16[3], 0, bracketMode));
            }

            if (n > 4 && u16[3] != 0 && u16[3] != 0xFFFF)
            {
                map.put("Bracket Value", formatCanonEv(s16[4]));
            }

            else if (n > 4)
            {
                map.put("Bracket Value", "0");
            }

            if (n > 5)
            {
                map.put("Bracket Shot Number", String.valueOf(s16[5]));
            }

            if (n > 6 && u16[6] != 0 && u16[6] != 0xFFFF)
            {
                map.put("Raw Jpg Quality", decodeRawJpgQuality(u16[6]));
            }

            if (n > 7 && u16[7] != 0xFFFF)
            {
                map.put("Raw Jpg Size", decodeRawJpgSize(u16[7]));
            }

            if (n > 8 && s16[8] >= 0)
            {
                final String[] longExposureNoiseReduction2 = {"Off", "On (1D)", "On", "Auto"};
                map.put("Long Exposure Noise Reduction 2", label(s16[8], 0, longExposureNoiseReduction2));
            }

            if (n > 16 && s16[9] >= 0)
            {
                final String[] wbBracketMode = {"Off", "On (shift AB)", "On (shift GM)"};
                map.put("WB Bracket Mode", label(s16[9], 0, wbBracketMode));
            }

            else if (n > 9)
            {
                // Fallback for legacy FileInfo tables where WB Bracket Mode is in s16[9].
                map.put("WB Bracket Mode", "Off");
            }

            if (n > 9)
            {
                map.put("WB Bracket Value AB", String.valueOf(s16[9]));
            }

            if (n > 10)
            {
                map.put("WB Bracket Value GM", String.valueOf(s16[10]));
            }

            if (n > 12 && u16[12] != 0xFFFF)
            {
                final String[] filterEffect = {"None", "Yellow", "Orange", "Red", "Green"};
                map.put("Filter Effect", label(s16[12], 0, filterEffect));
            }

            if (n > 13 && u16[13] != 0xFFFF)
            {
                final String[] toningEffect = {"None", "Sepia", "Blue", "Purple", "Green"};
                map.put("Toning Effect", label(s16[13], 0, toningEffect));
            }

            if (n > 14 && s16[14] > 0)
            {
                map.put("Macro Magnif", String.valueOf(s16[14]));
            }

            if (n > 19 && s16[19] >= 0)
            {
                final String[] liveViewShooting = {"Off", "On"};
                map.put("Live View Shooting", label(s16[19], 0, liveViewShooting));
            }

            if (n > 20 && u16[20] != 0 && u16[20] != 0xFFFF)
            {
                map.put("Focus Distance Upper", focusDistance(u16[20]));

                if (n > 21 && u16[21] != 0xFFFF)
                {
                    map.put("Focus Distance Lower", focusDistance(u16[21]));
                }
            }

            if (n > 25 && s16[25] >= 0)
            {
                final String[] flashExposureLock = {"Off", "On"};
                map.put("Flash Exposure Lock", label(s16[25], 0, flashExposureLock));
            }

            return new CanonFileInfo(map);
        }

        return null;
    }

    /**
     * Formats a signed 16-bit exposure value delta in 1/32-stop units into a display string with
     * fractional stop notation where applicable.
     *
     * @param raw
     *        raw signed 16-bit EV value
     * @return formatted EV string (for example {@code "0"}, {@code "+1/3"}, or {@code "-1 2/3"})
     */
    private static String formatCanonEv(int raw)
    {
        if (raw == 0)
        {
            return "0";
        }

        String sign = (raw < 0 ? "-" : "+");
        int abs = Math.abs(raw);
        int whole = abs / 32;
        int rem = abs % 32;

        if (rem == 0)
        {
            return sign + whole;
        }

        if (rem == 0x0C)
        {
            return sign + (whole > 0 ? whole + " 1/3" : "1/3");
        }

        if (rem == 0x14)
        {
            return sign + (whole > 0 ? whole + " 2/3" : "2/3");
        }

        return sign + String.format(Locale.ROOT, "%.2f", abs / 32.0);
    }

    /**
     * Converts an unsigned focus distance value in centimetres into metres or {@code "inf"}.
     *
     * @param raw
     *        unsigned 16-bit focus distance in centimetres
     * @return formatted distance string with a {@code " m"} suffix, or {@code "inf"} for the
     *         {@code 0xFFFF} infinity sentinel
     */
    private static String focusDistance(int raw)
    {
        if (raw >= 0xFFFF)
        {
            return "inf";
        }

        BigDecimal metres = BigDecimal.valueOf(raw).movePointLeft(2);
        return (metres.signum() == 0 ? "0" : metres.stripTrailingZeros().toPlainString()) + " m";
    }

    public static String decodeRawJpgSize(int code)
    {
        switch (code)
        {
            case -1:
                return "n/a";

            case 0:
                return "Large";

            case 1:
                return "Medium";

            case 2:
                return "Small";

            case 5:
                return "Medium 1";

            case 6:
                return "Medium 2";

            case 7:
                return "Medium 3";

            case 8:
                return "Postcard";

            case 9:
                return "Widescreen";

            case 10:
                return "Medium Widescreen";

            default:
                return "Unknown (" + code + ")";
        }
    }

    private static String decodeRawJpgQuality(int code)
    {
        switch (code)
        {
            case 1:
                return "Economy";

            case 2:
                return "Normal";

            case 3:
                return "Fine";

            case 4:
                return "RAW";

            case 5:
                return "Superfine";

            case 7:
                return "CRAW";

            default:
                return "Unknown (" + code + ")";
        }
    }

    /**
     * Resolves a numeric code against an ordered array of labels starting at {@code first}.
     *
     * @param code
     *        raw integer code to look up
     * @param first
     *        numeric code corresponding to index {@code 0} of {@code names}
     * @param names
     *        ordered label table where {@code null} indicates an unmapped slot
     * @return matching label string, or {@code "Unknown (" + code + ")"} if out of range or
     *         {@code null}
     */
    private static String label(int code, int first, String...names)
    {
        int i = code - first;
        return (i >= 0 && i < names.length && names[i] != null ? names[i] : "Unknown (" + code + ")");
    }
}