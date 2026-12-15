package tif.tagspecs;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import tif.DirectoryIFD.EntryIFD;
import tif.DirectoryIdentifier;
import tif.TagHint;
import tif.TagValueTranslator;

/**
 * Tag definitions for the Canon MakerNote ({@code EXIF_MAKER_NOTE}, tag {@code 0x927C}).
 *
 * <p>
 * Display names follow descriptive labels aligned with ExifTool ({@code Canon.pm}). Tag IDs not
 * listed here resolve as {@link TagIFD_Unknown}. Multi-value {@code SHORT} arrays such as
 * Camera Settings and Shot Info can be expanded into separate entries via {@link #expand}.
 * </p>
 *
 * @author Trevor Maggs
 * @version 1.0
 */
public enum TagIFD_Canon implements Taggable
{
    CAMERA_SETTINGS(0x0001, "Camera Settings", TagHint.HINT_DEFAULT),
    FOCAL_LENGTH(0x0002, "Focal Length", TagHint.HINT_DEFAULT),
    SHOT_INFO(0x0004, "Shot Info", TagHint.HINT_DEFAULT),
    IMAGE_TYPE(0x0006, "Image Type", TagHint.HINT_STRING),
    FIRMWARE_VERSION(0x0007, "Firmware Version", TagHint.HINT_STRING),
    IMAGE_NUMBER(0x0008, "Image Number", TagHint.HINT_INTEGER),
    OWNER_NAME(0x0009, "Owner Name", TagHint.HINT_STRING),
    SERIAL_NUMBER(0x000C, "Serial Number", TagHint.HINT_INTEGER),
    CAMERA_INFO(0x000D, "Camera Info", TagHint.HINT_DEFAULT),
    CUSTOM_FUNCTIONS(0x000F, "Custom Functions", TagHint.HINT_DEFAULT),
    MODEL_ID(0x0010, "Canon Model ID", TagHint.HINT_INTEGER),
    AF_INFO(0x0026, "AF Info", TagHint.HINT_DEFAULT),
    LENS_MODEL(0x0095, "Lens Model", TagHint.HINT_STRING);

    private static final Map<Integer, TagIFD_Canon> TAG_MAP = new HashMap<>();

    static
    {
        for (TagIFD_Canon tag : values())
        {
            TAG_MAP.put(tag.numID, tag);
        }
    }

    private final int numID;
    private final String desc;
    private final TagHint hint;

    private TagIFD_Canon(int id, String desc)
    {
        this(id, desc, TagHint.HINT_DEFAULT);
    }

    private TagIFD_Canon(int id, String desc, TagHint hint)
    {
        this.numID = id;
        this.desc = desc;
        this.hint = hint;
    }

    @Override
    public int getNumberID()
    {
        return numID;
    }

    @Override
    public TagHint getHint()
    {
        return hint;
    }

    @Override
    public DirectoryIdentifier getDirectoryType()
    {
        return DirectoryIdentifier.EXIF_DIRECTORY_MAKER_NOTES;
    }

    @Override
    public String getDescription()
    {
        return desc;
    }

    public static Taggable getTag(int tagID)
    {
        TagIFD_Canon tag = TAG_MAP.get(tagID);
        return (tag != null ? tag : new TagIFD_Unknown(tagID, DirectoryIdentifier.EXIF_DIRECTORY_MAKER_NOTES));
    }

    @Override
    public String translate(Object val)
    {
        if (val != null)
        {
            switch (this)
            {
                case SERIAL_NUMBER:
                    return translateSerialNumber(val);

                default:
                    return Taggable.super.translate(val);
            }
        }

        return "";
    }

    @Override
    public Map<String, String> expand(EntryIFD entry)
    {
        Map<String, String> map = null;

        if (entry != null)
        {
            int[] values = TagValueTranslator.toIntArray(entry.getData());

            if (values != null && values.length > 0)
            {
                if (this == CAMERA_SETTINGS)
                {
                    map = expandCameraSettings(values);
                }
                
                else if (this == SHOT_INFO)
                {
                    map = expandShotInfo(values);
                }
            }
        }

        return (map == null || map.isEmpty() ? Taggable.super.expand(entry) : map);
    }

    private static String translateSerialNumber(Object val)
    {
        long[] values = TagValueTranslator.toLongArray(val);

        if (values != null && values.length > 0 && values[0] > 0L)
        {
            return String.format("%08X", values[0]);
        }

        return (val == null ? "" : String.valueOf(val));
    }

    private static Map<String, String> expandCameraSettings(int[] values)
    {
        Map<String, String> map = new LinkedHashMap<>();

        if (values.length > 1)
        {
            map.put("Macro Mode", decodeMacroMode(values[1]));
        }

        if (values.length > 4)
        {
            map.put("Flash Mode", decodeFlashMode(values[4]));
        }

        return map;
    }

    private static Map<String, String> expandShotInfo(int[] values)
    {
        Map<String, String> map = new LinkedHashMap<>();

        if (values.length > 2)
        {
            map.put("ISO Speed Value", String.valueOf(values[2]));
        }

        return map;
    }

    private static String decodeMacroMode(int code)
    {
        switch (code)
        {
            case 1:
                return "Macro";

            case 2:
                return "Normal";

            default:
                return "Unknown (" + code + ")";
        }
    }

    private static String decodeFlashMode(int code)
    {
        switch (code)
        {
            case 0:
                return "Off";

            case 1:
                return "Auto";

            case 2:
                return "On";

            case 3:
                return "Red-eye reduction";

            case 4:
                return "Slow sync";

            case 5:
                return "Auto + red-eye reduction";

            case 6:
                return "On + red-eye reduction";

            case 16:
                return "External flash";

            default:
                return "Unknown (" + code + ")";
        }
    }
}