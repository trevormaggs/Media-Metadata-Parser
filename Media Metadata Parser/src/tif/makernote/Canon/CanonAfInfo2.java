package tif.makernote.Canon;

import java.nio.ByteOrder;
import java.util.LinkedHashMap;
import java.util.Map;
import common.ByteValueConverter;

/**
 * Decodes the Canon {@code AFInfo2} MakerNote value (tag {@code 0x0026}) across Canon bodies with
 * variable AF point counts.
 *
 * <p>
 * Array layout and AF area mode labels follow Phil Harvey's ExifTool Perl implementation
 * ({@code Canon.pm}).
 * </p>
 *
 * @author Trevor Maggs
 * @version 1.0
 */
public final class CanonAfInfo2
{
    private static final int MAX_AF_POINTS = 512;
    private final Map<String, String> fields;

    private CanonAfInfo2(Map<String, String> fields)
    {
        this.fields = fields;
    }

    /**
     * Returns the decoded {@code AFInfo2} fields in insertion order.
     *
     * @return an ordered map of tag label to formatted value
     */
    public Map<String, String> toMap()
    {
        return new LinkedHashMap<>(fields);
    }

    /**
     * Parses a raw Canon {@code AFInfo2} ({@code 0x0026}) byte array using the specified byte
     * order.
     *
     * @param data
     *        raw {@code AFInfo2} byte buffer
     * @param order
     *        byte order of the enclosing MakerNote; defaults to {@link ByteOrder#LITTLE_ENDIAN}
     * @return a decoded {@link CanonAfInfo2} instance, or {@code null} if {@code data} is invalid
     */
    public static CanonAfInfo2 parse(byte[] data, ByteOrder order)
    {
        if (data != null && data.length >= 4 && data.length % 2 == 0)
        {
            Map<String, String> map = new LinkedHashMap<>();
            ByteOrder effectiveOrder = (order != null ? order : ByteOrder.LITTLE_ENDIAN);
            short[] s16 = ByteValueConverter.toShortArray(data, effectiveOrder);
            int[] u16 = ByteValueConverter.toUnsignedShortArray(data, effectiveOrder);
            int n = u16.length;

            if (n > 0)
            {
                map.put("AF Info Size", String.valueOf(u16[0]));
            }

            if (n > 1)
            {
                map.put("AF Area Mode", decodeAfAreaMode(u16[1]));
            }

            if (n > 2)
            {
                map.put("Num AF Points", String.valueOf(u16[2]));
            }

            if (n > 3)
            {
                map.put("Valid AF Points", String.valueOf(u16[3]));
            }

            if (n > 4)
            {
                map.put("Canon Image Width", String.valueOf(s16[4]));
            }

            if (n > 5)
            {
                map.put("Canon Image Height", String.valueOf(s16[5]));
            }

            if (n > 6)
            {
                map.put("AF Image Width", String.valueOf(s16[6]));
            }

            if (n > 7)
            {
                map.put("AF Image Height", String.valueOf(s16[7]));
            }

            int rawPoints = (n > 2 ? u16[2] : 0);
            int pointCount = Math.min(Math.max(rawPoints, 0), Math.min(MAX_AF_POINTS, Math.max(0, (n - 8) / 4)));

            if (pointCount > 0)
            {
                int wStart = 8;
                int hStart = wStart + pointCount;
                int xStart = hStart + pointCount;
                int yStart = xStart + pointCount;

                map.put("AF Area Widths", joinShorts(s16, wStart, pointCount));
                map.put("AF Area Heights", joinShorts(s16, hStart, pointCount));
                map.put("AF Area X Positions", joinShorts(s16, xStart, pointCount));
                map.put("AF Area Y Positions", joinShorts(s16, yStart, pointCount));

                int metaStart = yStart + pointCount;
                int wordsPerList = (pointCount + 15) / 16;

                if (wordsPerList <= (n - metaStart) / 2)
                {
                    map.put("AF Points In Focus", decodeBitmaskIndices(u16, metaStart, wordsPerList, pointCount));
                    map.put("AF Points Selected", decodeBitmaskIndices(u16, metaStart + wordsPerList, wordsPerList, pointCount));
                }
            }

            return new CanonAfInfo2(map);
        }

        return null;
    }

    private static String decodeAfAreaMode(int code)
    {
        switch (code)
        {
            case 0:
                return "Off (Manual Focus)";

            case 1:
                return "AF Point Expansion (1-point surrounding)";

            case 2:
                return "Single-point AF";

            case 4:
                return "Auto";

            case 5:
                return "Face Detect AF";

            case 6:
                return "AF Point Expansion (8-point surrounding)";

            case 7:
                return "Zone AF";

            case 8:
                return "AF Point Expansion (4-point surrounding)";

            case 9:
                return "Large Zone AF";

            case 10:
                return "Large Zone AF (horizontal)";

            case 11:
                return "Large Zone AF (vertical)";

            case 13:
                return "Spot AF";

            default:
                return "Unknown (" + code + ")";
        }
    }

    private static String joinShorts(short[] arr, int offset, int count)
    {
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < count; i++)
        {
            if (i > 0)
            {
                sb.append(' ');
            }

            sb.append(arr[offset + i]);
        }

        return sb.toString();
    }

    private static String decodeBitmaskIndices(int[] u16, int offset, int words, int maxPoints)
    {
        StringBuilder sb = new StringBuilder();
        int index = 0;

        for (int w = 0; w < words && index < maxPoints; w++)
        {
            int word = u16[offset + w];

            for (int b = 0; b < 16 && index < maxPoints; b++, index++)
            {
                if (((word >>> b) & 1) != 0)
                {
                    if (sb.length() > 0)
                    {
                        sb.append(',');
                    }

                    sb.append(index);
                }
            }
        }

        return (sb.length() > 0 ? sb.toString() : "(none)");
    }
}