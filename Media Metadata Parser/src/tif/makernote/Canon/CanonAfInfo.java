package tif.makernote.Canon;

import java.nio.ByteOrder;
import java.util.LinkedHashMap;
import java.util.Map;
import common.ByteValueConverter;

/**
 * Decodes the legacy Canon {@code AFInfo} MakerNote value (tag {@code 0x0012}) used by older
 * Canon camera bodies.
 *
 * <p>
 * Array offsets and field names follow Phil Harvey's ExifTool Perl implementation
 * ({@code Canon.pm}, {@code Canon AFInfo Tags}). Newer bodies emit tag {@code 0x0026}
 * ({@code AFInfo2}), handled separately by {@link CanonAfInfo2}.
 * </p>
 *
 * @author Trevor Maggs
 * @version 1.0
 */
public final class CanonAfInfo
{
    private static final int MAX_AF_POINTS = 256;
    private final Map<String, String> fields;

    /**
     * Creates a {@link CanonAfInfo} instance wrapping a decoded field map.
     *
     * @param fields
     *        ordered map of decoded {@code AFInfo} tag labels to formatted values
     */
    private CanonAfInfo(Map<String, String> fields)
    {
        this.fields = fields;
    }

    /**
     * Returns the decoded {@code AFInfo} fields in insertion order.
     *
     * @return an ordered map of tag label to formatted value
     */
    public Map<String, String> toMap()
    {
        return new LinkedHashMap<>(fields);
    }

    /**
     * Parses a raw legacy Canon {@code AFInfo} ({@code 0x0012}) byte array using the specified
     * byte order.
     *
     * @param data
     *        raw {@code AFInfo} byte buffer
     * @param order
     *        byte order of the enclosing MakerNote; defaults to {@link ByteOrder#LITTLE_ENDIAN}
     * @return a decoded {@link CanonAfInfo} instance, or {@code null} if {@code data} is invalid
     */
    public static CanonAfInfo parse(byte[] data, ByteOrder order)
    {
        if (data != null && data.length >= 4 && data.length % 2 == 0)
        {
            Map<String, String> map = new LinkedHashMap<>();
            ByteOrder actualOrder = (order != null ? order : ByteOrder.LITTLE_ENDIAN);
            short[] s16 = ByteValueConverter.toShortArray(data, actualOrder);
            int[] u16 = ByteValueConverter.toUnsignedShortArray(data, actualOrder);
            int n = u16.length;

            if (n > 0)
            {
                map.put("Num AF Points", String.valueOf(u16[0]));
            }

            if (n > 1)
            {
                map.put("Valid AF Points", String.valueOf(u16[1]));
            }

            if (n > 2)
            {
                map.put("Canon Image Width", String.valueOf(s16[2]));
            }

            if (n > 3)
            {
                map.put("Canon Image Height", String.valueOf(s16[3]));
            }

            if (n > 4)
            {
                map.put("AF Image Width", String.valueOf(s16[4]));
            }

            if (n > 5)
            {
                map.put("AF Image Height", String.valueOf(s16[5]));
            }

            if (n > 6)
            {
                map.put("AF Area Width", String.valueOf(s16[6]));
            }

            if (n > 7)
            {
                map.put("AF Area Height", String.valueOf(s16[7]));
            }

            int rawPoints = (n > 0 ? u16[0] : 0);
            int pointCount = Math.min(Math.max(rawPoints, 0), Math.min(MAX_AF_POINTS, Math.max(0, (n - 8) / 2)));

            if (pointCount > 0)
            {
                int xStart = 8;
                int yStart = xStart + pointCount;

                map.put("AF Area X Positions", joinShorts(s16, xStart, pointCount));
                map.put("AF Area Y Positions", joinShorts(s16, yStart, pointCount));

                int tailStart = yStart + pointCount;
                int wordsPerMask = (pointCount + 15) / 16;

                if (tailStart + wordsPerMask <= n)
                {
                    map.put("AF Points In Focus", decodeBitmaskIndices(u16, tailStart, wordsPerMask, pointCount));
                }

                int primaryIndex = tailStart + wordsPerMask;

                if (primaryIndex < n && u16[primaryIndex] != 0xFFFF)
                {
                    map.put("Primary AF Point", String.valueOf(u16[primaryIndex]));
                }
            }

            return new CanonAfInfo(map);
        }

        return null;
    }

    /**
     * Formats a contiguous slice of signed 16-bit values as a space-delimited string.
     *
     * @param arr
     *        source signed 16-bit array
     * @param offset
     *        starting index in {@code arr}
     * @param count
     *        number of elements to join
     * @return space-separated string representation of the slice
     */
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

    /**
     * Decodes set bit positions across one or more 16-bit mask words into a comma-separated list
     * of zero-based AF point indices.
     *
     * @param u16
     *        source unsigned 16-bit array
     * @param offset
     *        starting word index of the bitmask
     * @param words
     *        number of 16-bit words in the bitmask
     * @param maxPoints
     *        maximum number of valid AF points
     * @return comma-separated zero-based point indices, or {@code "(none)"} if no bits are set
     */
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