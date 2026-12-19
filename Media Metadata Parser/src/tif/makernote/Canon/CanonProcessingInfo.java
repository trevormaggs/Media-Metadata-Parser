package tif.makernote.Canon;

import common.ByteValueConverter;
import java.nio.ByteOrder;
import java.util.LinkedHashMap;
import java.util.Map;

public final class CanonProcessingInfo
{
    private final Map<String, String> fields;

    private CanonProcessingInfo(Map<String, String> fields)
    {
        this.fields = fields;
    }

    public Map<String, String> toMap()
    {
        return new LinkedHashMap<>(fields);
    }

    public static CanonProcessingInfo parse(byte[] data, ByteOrder order)
    {
        if (data == null || data.length < 4 || data.length % 2 != 0)
        {
            return null;
        }

        Map<String, String> map = new LinkedHashMap<>();
        ByteOrder actualOrder = (order != null ? order : ByteOrder.LITTLE_ENDIAN);
        short[] s16 = ByteValueConverter.toShortArray(data, actualOrder);
        int[] u16 = ByteValueConverter.toUnsignedShortArray(data, actualOrder);
        int n = u16.length;

        if (n > 1 && s16[1] >= 0)
        {
            map.put("Tone Curve", decodeToneCurve(s16[1]));
        }

        if (n > 3 && s16[3] >= 0)
        {
            map.put("Sharpness Frequency", decodeSharpnessFrequency(s16[3]));
        }

        if (n > 4)
        {
            map.put("Sensor Red Level", String.valueOf(s16[4]));
        }

        if (n > 5)
        {
            map.put("Sensor Blue Level", String.valueOf(s16[5]));
        }

        if (n > 6)
        {
            map.put("White Balance Red", String.valueOf(s16[6]));
        }

        if (n > 7)
        {
            map.put("White Balance Blue", String.valueOf(s16[7]));
        }

        if (n > 9 && u16[9] > 0 && u16[9] != 0xFFFF)
        {
            map.put("Color Temperature", String.valueOf(u16[9]));
        }

        if (n > 10 && s16[10] >= 0 && s16[10] != 0xFF)
        {
            map.put("Picture Style", decodePictureStyle(s16[10]));
        }

        if (n > 11)
        {
            map.put("Digital Gain", String.valueOf(s16[11]));
        }

        if (n > 12)
        {
            map.put("WB Shift AB", String.valueOf(s16[12]));
        }

        if (n > 13)
        {
            map.put("WB Shift GM", String.valueOf(s16[13]));
        }

        return new CanonProcessingInfo(map);
    }

    private static String decodeToneCurve(int code)
    {
        switch (code)
        {
            case 0:
                return "Standard";

            case 1:
                return "Manual";

            case 2:
                return "Custom";

            default:
                return "Unknown (" + code + ")";
        }
    }

    private static String decodeSharpnessFrequency(int code)
    {
        switch (code)
        {
            case 0:
                return "n/a";

            case 1:
                return "Lowest";

            case 2:
                return "Low";

            case 3:
                return "Standard";

            case 4:
                return "High";

            case 5:
                return "Highest";

            default:
                return "Unknown (" + code + ")";
        }
    }

    public static String decodePictureStyle(int code)
    {
        switch (code)
        {
            case 0x00:
                return "None";

            case 0x01:
                return "Standard";

            case 0x02:
                return "Portrait";

            case 0x03:
                return "High Saturation";

            case 0x04:
                return "Adobe RGB";

            case 0x05:
                return "Low Saturation";

            case 0x06:
                return "CM Set 1";

            case 0x07:
                return "CM Set 2";

            case 0x21:
                return "User Def. 1";

            case 0x22:
                return "User Def. 2";

            case 0x23:
                return "User Def. 3";

            case 0x41:
                return "PC 1";

            case 0x42:
                return "PC 2";

            case 0x43:
                return "PC 3";

            case 0x81:
                return "Standard";

            case 0x82:
                return "Portrait";

            case 0x83:
                return "Landscape";

            case 0x84:
                return "Neutral";

            case 0x85:
                return "Faithful";

            case 0x86:
                return "Monochrome";

            case 0x87:
                return "Auto";

            case 0x88:
                return "Fine Detail";

            case 0xFF:
            case 0xFFFF:
                return "n/a";

            default:
                return "Unknown (" + code + ")";
        }
    }
}