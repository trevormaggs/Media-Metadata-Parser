package tif.makernote.Canon;

import common.ByteValueConverter;
import java.nio.ByteOrder;
import java.util.LinkedHashMap;
import java.util.Map;

public final class CanonSensorInfo
{
    private final Map<String, String> fields;

    private CanonSensorInfo(Map<String, String> fields)
    {
        this.fields = fields;
    }

    public Map<String, String> toMap()
    {
        return new LinkedHashMap<>(fields);
    }

    public static CanonSensorInfo parse(byte[] data, ByteOrder order)
    {
        if (data == null || data.length < 18 || data.length % 2 != 0)
        {
            return null;
        }

        ByteOrder actualOrder = (order != null ? order : ByteOrder.LITTLE_ENDIAN);
        int[] u16 = ByteValueConverter.toUnsignedShortArray(data, actualOrder);
        int n = u16.length;

        // Skip the leading byte-length header word (e.g., 34 on CanonEOS_350D.cr2)
        // when consistent with the payload size.
        int offset = 0;

        if (u16[0] == data.length || (n > 1 && u16[0] == (n - 1) * 2))
        {
            offset = 1;
        }

        Map<String, String> map = new LinkedHashMap<>();

        if (n > offset + 1)
        {
            map.put("Sensor Width", String.valueOf(u16[offset]));
            map.put("Sensor Height", String.valueOf(u16[offset + 1]));
        }

        if (n > offset + 7)
        {
            map.put("Sensor Left Border", String.valueOf(u16[offset + 4]));
            map.put("Sensor Top Border", String.valueOf(u16[offset + 5]));
            map.put("Sensor Right Border", String.valueOf(u16[offset + 6]));
            map.put("Sensor Bottom Border", String.valueOf(u16[offset + 7]));
        }

        if (n > offset + 11)
        {
            map.put("Black Mask Left Border", String.valueOf(u16[offset + 8]));
            map.put("Black Mask Top Border", String.valueOf(u16[offset + 9]));
            map.put("Black Mask Right Border", String.valueOf(u16[offset + 10]));
            map.put("Black Mask Bottom Border", String.valueOf(u16[offset + 11]));
        }

        return (map.isEmpty() ? null : new CanonSensorInfo(map));
    }
}
