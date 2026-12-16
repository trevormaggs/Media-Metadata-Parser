package tif.makernote.Apple;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Decodes the Apple {@code RunTime} MakerNote value (tag 0x0003). It is a small binary property
 * list ({@code bplist00}) holding the elements of a Core Media {@code CMTime} structure, which
 * together give the amount of time the device has been running since its last boot, not including
 * standby time.
 *
 * <p>
 * The decoded fields are exported through {@link #toMap()} using the names ExifTool uses:
 * {@code RunTimeFlags}, {@code RunTimeValue}, {@code RunTimeScale} and {@code RunTimeEpoch}.
 * </p>
 * 
 * <p>
 * <strong>Binary Property List ({@code bplist00}) Reference</strong>
 * </p>
 *
 * <p>
 * Apple stores some MakerNote tags, such as {@code RunTime} (0x0003), as binary property lists.
 * ExifTool also defines {@code AEMatrix} (0x0002) and {@code ColorCorrectionMatrix} (0x003E) as
 * property lists, but files may hold raw binary data in those tags instead. All multi-byte
 * integers in the format are big-endian.
 * </p>
 *
 * <pre>
 *  +-----------------------+
 *  | Header (8 bytes)      | -&gt; "bplist00" magic signature
 *  +-----------------------+
 *  | Object Table          | -&gt; Markers, dictionaries, and numeric values
 *  +-----------------------+
 *  | Offset Table          | -&gt; Fixed-size offsets pointing to each object
 *  +-----------------------+
 *  | Trailer (32 bytes)    | -&gt; Fixed block at the very end of the array
 *  +-----------------------+
 * </pre>
 *
 * <p>
 * <table border="1" cellpadding="4" cellspacing="0">
 * <caption>bplist00 Trailer Layout (32 bytes)</caption>
 * <thead>
 * <tr>
 * <th>Offset</th>
 * <th>Size</th>
 * <th>Field</th>
 * <th>Description</th>
 * </tr>
 * </thead>
 * <tbody>
 * <tr>
 * <td>0 to 4</td>
 * <td>5 bytes</td>
 * <td>unused</td>
 * <td>Reserved</td>
 * </tr>
 * <tr>
 * <td>5</td>
 * <td>1 byte</td>
 * <td>{@code sortVersion}</td>
 * <td>Always 0</td>
 * </tr>
 * <tr>
 * <td>6</td>
 * <td>1 byte</td>
 * <td>{@code offsetIntSize}</td>
 * <td>Size of each offset table entry (1 to 8. This parser accepts 1, 2, 4 or 8)</td>
 * </tr>
 * <tr>
 * <td>7</td>
 * <td>1 byte</td>
 * <td>{@code objectRefSize}</td>
 * <td>Size of each object reference inside arrays and dictionaries</td>
 * </tr>
 * <tr>
 * <td>8 to 15</td>
 * <td>8 bytes</td>
 * <td>{@code numObjects}</td>
 * <td>Number of objects in the object table</td>
 * </tr>
 * <tr>
 * <td>16 to 23</td>
 * <td>8 bytes</td>
 * <td>{@code topObject}</td>
 * <td>Index of the root object</td>
 * </tr>
 * <tr>
 * <td>24 to 31</td>
 * <td>8 bytes</td>
 * <td>{@code offsetTableOffset}</td>
 * <td>Byte offset of the offset table</td>
 * </tr>
 * </tbody>
 * </table>
 * </p>
 *
 * <p>
 * <table border="1" cellpadding="4" cellspacing="0">
 * <caption>bplist00 Object Markers</caption>
 * <thead>
 * <tr>
 * <th>Marker</th>
 * <th>Type</th>
 * <th>Description</th>
 * </tr>
 * </thead>
 * <tbody>
 * <tr>
 * <td>0x00, 0x08, 0x09</td>
 * <td>Null, Boolean</td>
 * <td>Null, false, true</td>
 * </tr>
 * <tr>
 * <td>0x10 to 0x13</td>
 * <td>Integer</td>
 * <td>1, 2, 4 or 8 bytes (the only type this parser reads)</td>
 * </tr>
 * <tr>
 * <td>0x22, 0x23</td>
 * <td>Real</td>
 * <td>4-byte or 8-byte floating point</td>
 * </tr>
 * <tr>
 * <td>0x33</td>
 * <td>Date</td>
 * <td>8-byte double, seconds since 2001-01-01</td>
 * </tr>
 * <tr>
 * <td>0x40 to 0x4F</td>
 * <td>Data</td>
 * <td>Raw bytes</td>
 * </tr>
 * <tr>
 * <td>0x50 to 0x5F</td>
 * <td>ASCII string</td>
 * <td>Single-byte text</td>
 * </tr>
 * <tr>
 * <td>0x60 to 0x6F</td>
 * <td>Unicode string</td>
 * <td>UTF-16 text</td>
 * </tr>
 * <tr>
 * <td>0x80 to 0x8F</td>
 * <td>UID</td>
 * <td>Unique identifier</td>
 * </tr>
 * <tr>
 * <td>0xA0 to 0xAF</td>
 * <td>Array</td>
 * <td>List of object references</td>
 * </tr>
 * <tr>
 * <td>0xD0 to 0xDF</td>
 * <td>Dictionary</td>
 * <td>n key references followed by n value references</td>
 * </tr>
 * </tbody>
 * </table>
 * </p>
 *
 * <p>
 * For data, strings, arrays and dictionaries, the low nibble of the marker is the element count. A
 * nibble of 0xF means the real count follows as an integer object.
 * </p>
 *
 * @author Trevor Maggs
 * @version 1.0
 */
public final class AppleRunTime
{
    private static final String[] FLAG_NAMES = {"Valid", "Has been rounded", "Positive infinity", "Negative infinity", "Indefinite"};
    private static final byte[] MAGIC = "bplist00".getBytes(StandardCharsets.US_ASCII);
    private static final int TRAILER_LENGTH = 32;
    private final long value;
    private final long timescale;
    private final long flags;
    private final long epoch;

    private AppleRunTime(long value, long timescale, long flags, long epoch)
    {
        this.value = value;
        this.timescale = timescale;
        this.flags = flags;
        this.epoch = epoch;
    }

    /**
     * Returns the decoded values as display lines, in the order ExifTool prints them.
     *
     * <p>
     * The first four entries correspond to ExifTool's RunTime tags. The last entry,
     * {@code RunTime}, is an addition: the value divided by the timescale, shown as {@code h:mm:ss}
     * with the hours not capped at 24. ExifTool reports that duration separately, as the composite
     * tag {@code RunTimeSincePowerUp}.
     * </p>
     *
     * @return an insertion-ordered map of tag name to formatted value
     */
    public Map<String, String> toMap()
    {
        long t = Math.round((double) value / timescale);
        Map<String, String> map = new LinkedHashMap<>();

        map.put("Run Time Flags", describeFlags());
        map.put("Run Time Value", String.valueOf(value));
        map.put("Run Time Scale", String.valueOf(timescale));
        map.put("Run Time Epoch", String.valueOf(epoch));
        map.put("Run Time", String.format(Locale.ROOT, "%d:%02d:%02d", t / 3600, (t % 3600) / 60, t % 60));

        return map;
    }

    /**
     * Parses an Apple binary property list ({@code bplist00}) block holding the RunTime value.
     *
     * <p>
     * This is a simplified scan, not a full property list reader. It reads the offset table from
     * the 32-byte trailer, visits each integer object, and assigns it to a field by its value:
     * </p>
     *
     * <ul>
     * <li>1000000000 is taken as the timescale</li>
     * <li>the first 0 is taken as the epoch</li>
     * <li>a 0 or 1 found after the timescale is taken as the flags</li>
     * <li>any value above 10000 is taken as the value</li>
     * </ul>
     *
     * <p>
     * A field that is not found takes a default: value 0, timescale 1000000000, flags 1
     * ({@code Valid}) and epoch 0. As a result, the flags are reported as {@code Valid} even when
     * the block does not contain them, and flags other than 0 or 1 are not detected. ExifTool
     * avoids this by reading each value from the dictionary by its key name ({@code flags},
     * {@code value}, {@code timescale}, {@code epoch}), which this method does not do.
     * </p>
     *
     * <p>
     * The field names and flag meanings come from ExifTool's {@code Apple.pm}. For the property
     * list layout, see
     * <a href="https://newosxbook.com/bonus/bplist.pdf">newosxbook.com/bonus/bplist.pdf</a>
     * </p>
     *
     * @param block
     *        the raw binary property list byte array
     * @return the decoded value, or {@code null} if the block lacks the {@code bplist00} signature
     *         or its trailer is inconsistent with the block length
     */
    public static AppleRunTime parse(byte[] block)
    {
        if (block != null && block.length >= MAGIC.length + TRAILER_LENGTH && Arrays.equals(MAGIC, Arrays.copyOf(block, MAGIC.length)))
        {
            int trailer = block.length - TRAILER_LENGTH;
            int offsetIntSize = block[trailer + 6] & 0xFF;
            long numObjects = toLong(block, trailer + 8, 8);
            long offsetTable = toLong(block, trailer + 24, 8);
            long epoch = -1, flags = -1, timescale = -1, value = -1;

            if ((offsetIntSize != 1 && offsetIntSize != 2 && offsetIntSize != 4 && offsetIntSize != 8)
                    || offsetTable < 0
                    || offsetTable > trailer
                    || numObjects <= 0
                    || numObjects > (trailer - offsetTable) / offsetIntSize)
            {
                return null;
            }

            for (int i = 0; i < numObjects; i++)
            {
                long offset = toLong(block, (int) offsetTable + (i * offsetIntSize), offsetIntSize);

                if (offset < MAGIC.length || offset >= offsetTable)
                {
                    continue;
                }

                int pos = (int) offset;
                int marker = block[pos] & 0xFF;

                // Integer objects only: 0x10 to 0x13 (1, 2, 4 or 8 bytes)
                if ((marker & 0xF0) == 0x10 && (marker & 0x0F) <= 3)
                {
                    int byteCount = 1 << (marker & 0x03);

                    if (pos + 1 <= block.length - byteCount)
                    {
                        long val = toLong(block, pos + 1, byteCount);

                        if (val == 1000000000L)
                        {
                            timescale = val;
                        }

                        else if (val == 0 && epoch == -1)
                        {
                            epoch = val;
                        }

                        else if ((val == 0 || val == 1) && flags == -1 && timescale != -1)
                        {
                            flags = val;
                        }

                        else if (val > 10000)
                        {
                            value = val;
                        }
                    }
                }
            }

            long valNum = (value != -1 ? value : 0L);
            long ts = (timescale > 0 ? timescale : 1000000000L);
            long flagNum = (flags != -1 ? flags : 1L);
            long epochNum = (epoch != -1 ? epoch : 0L);

            return new AppleRunTime(valNum, ts, flagNum, epochNum);
        }

        return null;
    }

    /**
     * Reads a big-endian integer of the given width from the source array.
     *
     * <p>
     * The read stops at the end of the array and returns whatever was read up to that point,
     * instead of throwing. An 8-byte value with its top bit set is returned as a negative number.
     * </p>
     *
     * @param src
     *        the source byte array
     * @param offset
     *        the starting byte offset within the source array
     * @param length
     *        the number of bytes to read (1, 2, 4, or 8)
     * @return the converted value
     */
    private static long toLong(byte[] src, int offset, int length)
    {
        long result = 0;

        for (int i = 0; i < length && (offset + i) < src.length; i++)
        {
            result = (result << 8) | (src[offset + i] & 0xFF);
        }

        return result;
    }

    /**
     * Translates the RunTime flag bitmask into a comma-separated list of the active flag names.
     * Bits without a defined name are shown as {@code [n]}, and an empty mask as {@code (none)}.
     *
     * @return a human-readable description of the active flags
     */
    private String describeFlags()
    {
        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < 32; i++)
        {
            if ((flags & (1L << i)) != 0)
            {
                if (sb.length() > 0)
                {
                    sb.append(", ");
                }

                sb.append(i < FLAG_NAMES.length ? FLAG_NAMES[i] : "[" + i + "]");
            }
        }

        return (sb.length() == 0 ? "(none)" : sb.toString());
    }
}