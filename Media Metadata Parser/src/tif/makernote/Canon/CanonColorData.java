package tif.makernote.Canon;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Decodes Canon {@code ColorData} MakerNote entries (tag {@code 0x4001}).
 */
public final class CanonColorData
{
    private static final int COLOR_DATA_1_BYTES = 1164;
    private static final int COLOR_DATA_7_BYTES = 2624;

    private final Map<String, String> fields;

    private CanonColorData(Map<String, String> fields)
    {
        this.fields = fields;
    }

    /**
     * Returns the decoded {@code ColorData} fields in insertion order.
     *
     * @return an ordered map of tag label to formatted value
     */
    public Map<String, String> toMap()
    {
        return new LinkedHashMap<>(fields);
    }

    /**
     * Parses a raw Canon {@code ColorData} ({@code 0x4001}) byte array using the specified byte
     * order.
     *
     * @param data
     *        raw {@code ColorData} byte buffer
     * @param order
     *        byte order of the enclosing MakerNote; defaults to {@link ByteOrder#LITTLE_ENDIAN}
     * @return a decoded {@link CanonColorData} instance, or {@code null} if {@code data} is invalid
     */
    public static CanonColorData parse(byte[] data, ByteOrder order)
    {
        if (data == null || data.length < 2 || data.length % 2 != 0)
        {
            return null;
        }

        ByteOrder effectiveOrder = (order != null ? order : ByteOrder.LITTLE_ENDIAN);
        short[] s16 = toSignedShorts(data, effectiveOrder);
        Map<String, String> map = new LinkedHashMap<>();

        if (data.length == COLOR_DATA_1_BYTES)
        {
            decodeColorData1(s16, map);
            return new CanonColorData(map);
        }

        if (data.length == COLOR_DATA_7_BYTES && s16[0] == 10)
        {
            decodeColorDataV10(s16, map);
            return new CanonColorData(map);
        }

        map.put("Color Data", "Binary Data: " + data.length + " bytes");

        return new CanonColorData(map);
    }

    private static void decodeColorData1(short[] s16, Map<String, String> map)
    {
        putRggb(map, "WB RGGB Levels As Shot", s16, 25);
        putIfInRange(map, "Color Temp As Shot", s16, 29);
        putRggb(map, "WB RGGB Levels Auto", s16, 30);
        putIfInRange(map, "Color Temp Auto", s16, 34);
        putRggb(map, "WB RGGB Levels Daylight", s16, 35);
        putIfInRange(map, "Color Temp Daylight", s16, 39);
        putRggb(map, "WB RGGB Levels Shade", s16, 40);
        putIfInRange(map, "Color Temp Shade", s16, 44);
        putRggb(map, "WB RGGB Levels Cloudy", s16, 45);
        putIfInRange(map, "Color Temp Cloudy", s16, 49);
        putRggb(map, "WB RGGB Levels Tungsten", s16, 50);
        putIfInRange(map, "Color Temp Tungsten", s16, 54);
        putRggb(map, "WB RGGB Levels Fluorescent", s16, 55);
        putIfInRange(map, "Color Temp Fluorescent", s16, 59);
        putRggb(map, "WB RGGB Levels Flash", s16, 60);
        putIfInRange(map, "Color Temp Flash", s16, 64);
        putRggb(map, "WB RGGB Levels Custom 1", s16, 65);
        putIfInRange(map, "Color Temp Custom 1", s16, 69);
        putRggb(map, "WB RGGB Levels Custom 2", s16, 70);
        putIfInRange(map, "Color Temp Custom 2", s16, 74);
    }

    private static void decodeColorDataV10(short[] s16, Map<String, String> map)
    {
        putIfInRange(map, "Color Data Version", s16, 0);

        putRggb(map, "WB RGGB Levels As Shot", s16, 63);
        putIfInRange(map, "Color Temp As Shot", s16, 67);
        putRggb(map, "WB RGGB Levels Auto", s16, 68);
        putIfInRange(map, "Color Temp Auto", s16, 72);
        putRggb(map, "WB RGGB Levels Measured", s16, 73);
        putIfInRange(map, "Color Temp Measured", s16, 77);

        putRggb(map, "WB RGGB Levels Daylight", s16, 128);
        putIfInRange(map, "Color Temp Daylight", s16, 132);
        putRggb(map, "WB RGGB Levels Shade", s16, 133);
        putIfInRange(map, "Color Temp Shade", s16, 137);
        putRggb(map, "WB RGGB Levels Cloudy", s16, 138);
        putIfInRange(map, "Color Temp Cloudy", s16, 142);

        putRggb(map, "WB RGGB Levels Tungsten", s16, 143);
        putIfInRange(map, "Color Temp Tungsten", s16, 147);
        putRggb(map, "WB RGGB Levels Fluorescent", s16, 148);
        putIfInRange(map, "Color Temp Fluorescent", s16, 152);
        putRggb(map, "WB RGGB Levels Kelvin", s16, 153);
        putIfInRange(map, "Color Temp Kelvin", s16, 157);
        putRggb(map, "WB RGGB Levels Flash", s16, 158);
        putIfInRange(map, "Color Temp Flash", s16, 162);
    }

    private static void putRggb(Map<String, String> map, String key, short[] s16, int startIndex)
    {
        if (startIndex >= 0 && startIndex + 3 < s16.length)
        {
            map.put(key, s16[startIndex] + " " + s16[startIndex + 1] + " " + s16[startIndex + 2] + " " + s16[startIndex + 3]);
        }
    }

    private static void putIfInRange(Map<String, String> map, String key, short[] s16, int index)
    {
        if (index >= 0 && index < s16.length)
        {
            map.put(key, String.valueOf(s16[index]));
        }
    }

    private static short[] toSignedShorts(byte[] data, ByteOrder order)
    {
        ByteBuffer buf = ByteBuffer.wrap(data).order(order);
        short[] out = new short[data.length / 2];

        for (int i = 0; i < out.length; i++)
        {
            out[i] = buf.getShort();
        }

        return out;
    }
}