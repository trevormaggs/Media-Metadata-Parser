package tif.makernote;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public class NikonSubBlockParser 
{
    /**
     * Parses the VRInfo (0x001F) sub-block byte stream into nested tags 
     * matching ExifTool's extraction hierarchy.
     */
    public static Map<String, Object> parseVRInfo(byte[] data, boolean isBigEndian)
    {
        Map<String, Object> subTags = new LinkedHashMap<>();
        
        if (data == null || data.length < 8)
        {
            return subTags;
        }

        ByteBuffer buffer = ByteBuffer.wrap(data);
        buffer.order(isBigEndian ? ByteOrder.BIG_ENDIAN : ByteOrder.LITTLE_ENDIAN);

        // 0x0000 VR Info Version (4-byte ASCII string, e.g., "0100")
        String version = new String(data, 0, 4, StandardCharsets.US_ASCII).trim();
        subTags.put("0x0000 VR Info Version", version);

        // 0x0004 Vibration Reduction (UInt1: 1 = On, 0 = Off)
        int vrStatus = buffer.getShort(4) & 0xFFFF;
        subTags.put("0x0004 Vibration Reduction", vrStatus == 1 ? "On" : "Off");

        // 0x0006 VR Mode (UInt16: 0 = Normal, 1 = Active, etc.)
        if (data.length >= 8)
        {
            int vrMode = buffer.getShort(6) & 0xFFFF;
            String modeStr;
            switch (vrMode)
            {
                case 0:  modeStr = "Normal"; break;
                case 1:  modeStr = "Active"; break;
                default: modeStr = "Unknown (" + vrMode + ")"; break;
            }
            subTags.put("0x0006 VR Mode", modeStr);
        }

        return subTags;
    }
}