package tif.makernote;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Decodes the Apple RunTime MakerNote value, a small binary property list (bplist00).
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

    public Map<String, String> toMap()
    {
        long t = Math.round((double) value / timescale);
        Map<String, String> map = new LinkedHashMap<>();

        map.put("RunTimeFlags", describeFlags());
        map.put("RunTimeValue", String.valueOf(value));
        map.put("RunTimeScale", String.valueOf(timescale));
        map.put("RunTimeEpoch", String.valueOf(epoch));
        map.put("RunTime", String.format(Locale.ROOT, "%d:%02d:%02d", t / 3600, (t % 3600) / 60, t % 60));

        return map;
    }

    @Override
    public String toString()
    {
        return String.format(Locale.ROOT, "%.3f s (%s)", (double) value / timescale, describeFlags());
    }

    /**
     * Parses an Apple binary property list ({@code bplist00}) byte block, useful for decoding the
     * RunTime MakerNote tag (0x0003), extracting the object offset table and scanning integer
     * objects to identify RunTime components.
     *
     * <p>
     * The decoding approach is based on the binary property list processing implemented in Phil
     * Harvey's ExifTool. Also see the bplist layout in
     * <a href="https://newosxbook.com/bonus/bplist.pdf">newosxbook.com/bonus/bplist.pdf</a>
     * </p>
     *
     * @param block
     *        the raw binary property list byte array
     * @return the decoded value, or {@code null} if the block is not a usable bplist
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
     * Converts a specified byte slice from a source byte array into an unsigned integer represented
     * as a Java {@code long}.
     *
     * @param src
     *        the source byte array
     * @param offset
     *        the starting byte offset within the source array
     * @param length
     *        the number of bytes to read (1, 2, 4, or 8)
     * @return the converted integer value as a {@code long}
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