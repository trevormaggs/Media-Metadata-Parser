package tif.makernote.Canon;

import common.ByteValueConverter;
import java.nio.ByteOrder;
import java.util.LinkedHashMap;
import java.util.Map;

public final class CanonMeasuredColor
{
    private final Map<String, String> fields;

    private CanonMeasuredColor(Map<String, String> fields)
    {
        this.fields = fields;
    }

    public Map<String, String> toMap()
    {
        return new LinkedHashMap<>(fields);
    }

    public static CanonMeasuredColor parse(byte[] data, ByteOrder order)
    {
        if (data == null || data.length < 10 || data.length % 2 != 0)
        {
            return null;
        }

        ByteOrder actualOrder = (order != null ? order : ByteOrder.LITTLE_ENDIAN);
        int[] u16 = ByteValueConverter.toUnsignedShortArray(data, actualOrder);
        int n = u16.length;

        // Skip the leading byte-length header word (e.g., 10 on CanonEOS_350D.cr2)
        // when present and consistent with the buffer length.
        int start = 1;
        if (u16[0] != data.length && n >= 4 && u16[0] != (n - 1) * 2)
        {
            start = 0;
        }

        if (n - start < 4)
        {
            return null;
        }

        StringBuilder rggb = new StringBuilder();
        for (int i = 0; i < 4; i++)
        {
            if (i > 0)
            {
                rggb.append(' ');
            }
            rggb.append(u16[start + i]);
        }

        Map<String, String> map = new LinkedHashMap<>();
        map.put("Measured RGGB", rggb.toString());
        return new CanonMeasuredColor(map);
    }
}
