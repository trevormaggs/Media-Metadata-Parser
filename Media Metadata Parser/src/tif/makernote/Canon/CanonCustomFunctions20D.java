package tif.makernote.Canon;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Decodes the Canon EOS 20D Custom Functions MakerNote block (tag {@code 0x000f}).
 *
 * <p>
 * The expected payload is a 38-byte block beginning with a 2-byte declared length (typically
 * {@code 0x0026}), followed by up to 18 packed 2-byte entries. Each entry contains the setting
 * value in its low byte and the custom-function index in its high byte.
 * </p>
 */
public final class CanonCustomFunctions20D
{
    /**
     * ExifTool-aligned labels for EOS 20D custom function indices {@code 0x00} through
     * {@code 0x11}.
     */
    private static final String[] NAMES_20D = {
            "Set Function When Shooting",
            "Long Exposure Noise Reduction",
            "Flash Sync Speed Av",
            "Shutter-AE Lock",
            "AF Assist Beam",
            "Exposure Level Increments",
            "Flash Firing",
            "ISO Expansion",
            "AEB Sequence Auto Cancel",
            "Superimposed Display",
            "Menu Button Display Position",
            "Mirror Lockup",
            "AF Point Selection Method",
            "E-TTL II",
            "Shutter Curtain Sync",
            "Safety Shift in Av or Tv",
            "Lens AF Stop Button",
            "Add Original Decision Data"
    };

    /**
     * Prevents instantiation of this utility class.
     */
    private CanonCustomFunctions20D()
    {
    }

    /**
     * Parses a raw {@code CustomFunctions20D} byte array into an ordered map of human-readable
     * custom function names and their corresponding values.
     *
     * @param data
     *        the raw MakerNote tag 0x000f byte buffer or an empty map if null or shorter than 4 bytes
     * @param order
     *        the byte order of the enclosing MakerNote/TIFF structure, or defaults to
     *        {@link ByteOrder#LITTLE_ENDIAN} when {@code null}
     * @return a {@link LinkedHashMap} preserving discovery order of decoded custom functions, using
     *         {@code "Custom Function 0xNN"} fallback keys for indices outside {@link #NAMES_20D}
     */
    public static Map<String, String> parse(byte[] data, ByteOrder order)
    {
        Map<String, String> out = new LinkedHashMap<>();

        if (data == null || data.length < 4)
        {
            return out;
        }

        ByteOrder effectiveOrder = (order != null ? order : ByteOrder.LITTLE_ENDIAN);
        ByteBuffer buf = ByteBuffer.wrap(data).order(effectiveOrder);
        int declaredBytes = Short.toUnsignedInt(buf.getShort(0));

        if (declaredBytes < 2 || declaredBytes > data.length || declaredBytes % 2 != 0)
        {
            return out;
        }

        for (int offset = 2; offset + 1 < declaredBytes; offset += 2)
        {
            int raw = Short.toUnsignedInt(buf.getShort(offset));
            int value = raw & 0x00FF;
            int index = raw >>> 8;
            String name = (index < NAMES_20D.length) ? NAMES_20D[index] : String.format("Custom Function 0x%02x", index);

            out.put(name, Integer.toString(value));
        }

        return out;
    }
}