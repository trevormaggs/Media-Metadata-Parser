package tif.tagspecs;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import common.ByteValueConverter;
import tif.DirectoryIdentifier;
import tif.RationalNumber;
import tif.TagHint;
import tif.TagValueTranslator;
import tif.DirectoryIFD.EntryIFD;
import tif.makernote.AppleRunTime;
import tif.makernote.NikonSubBlockParser;

/**
 * <pre>
 * +-------------------------------------------------------------------------+
 * | Nikon Header ("Nikon\0" + 4 padding/version bytes)  [Total: 10 bytes]   |
 * +-------------------------------------------------------------------------+
 * | Nested TIFF Header (Byte Order Mark 'II' or 'MM' + Tag Mark + IFD Offset)|
 * +-------------------------------------------------------------------------+
 * | First Image File Directory (IFD) - Count + 12-byte Tag Entries          |
 * +-------------------------------------------------------------------------+
 * | Sub-IFDs / Data Blocks (ShotInfo, LensData, VRInfo, AFInfo, etc.)       |
 * +-------------------------------------------------------------------------+
 * </pre>
 */
public enum TagIFD_Nikon implements Taggable
{
    MAKER_NOTE_VERSION(0x0001, "Maker Note Version", TagHint.HINT_VERSION),
    ISO(0x0002, "ISO"),
    COLOR_MODE(0x0003, "Color Mode", TagHint.HINT_STRING),
    QUALITY(0x0004, "Quality", TagHint.HINT_STRING),
    WHITE_BALANCE(0x0005, "White Balance", TagHint.HINT_STRING),
    SHARPNESS(0x0006, "Sharpness", TagHint.HINT_STRING),
    FOCUS_MODE(0x0007, "Focus Mode", TagHint.HINT_STRING),
    FLASH_SETTING(0x0008, "Flash Setting", TagHint.HINT_STRING),
    FLASH_TYPE(0x0009, "Flash Type", TagHint.HINT_STRING),
    WHITE_BALANCE_FINE_TUNE(0x000B, "White Balance Fine Tune"),
    WB_RB_LEVELS(0x000C, "WB RB Levels"),
    PROGRAM_SHIFT(0x000D, "Program Shift"),
    EXPOSURE_DIFFERENCE(0x000E, "Exposure Difference"),
    ISO_SELECTION(0x000F, "ISO Selection"),
    FLASH_EXPOSURE_COMP(0x0012, "Flash Exposure Compensation"),
    ISO_SETTING(0x0013, "ISO Setting"),
    IMAGE_BOUNDARY(0x0016, "Image Boundary"),
    EXTERNAL_FLASH_EXPOSURE_COMP(0x0017, "External Flash Exposure Comp"),
    CROP_HI_SPEED(0x001B, "Crop Hi Speed"),
    SERIAL_NUMBER(0x001D, "Serial Number", TagHint.HINT_STRING),
    COLOR_SPACE(0x001E, "Color Space"),
    VR_INFO(0x001F, "VR Info", TagHint.HINT_BYTE_STREAM),
    ACTIVE_D_LIGHTING(0x0022, "ActiveD-Lighting"),
    VIGNETTE_CONTROL(0x002A, "Vignette Control"),
    MECHANICAL_SHUTTER_COUNT(0x0037, "Mechanical Shutter Count", TagHint.HINT_INTEGER),
    IMAGE_ADJUSTMENT(0x0080, "Image Adjustment"),
    TONE_COMP(0x0081, "Tone Comp", TagHint.HINT_STRING),
    LENS_TYPE(0x0083, "Lens Type"),
    LENS(0x0084, "Lens"),
    FOCUS_DISTANCE(0x0085, "Focus Distance"),
    FLASH_MODE(0x0087, "Flash Mode"),
    AF_INFO(0x0088, "AF Info", TagHint.HINT_BYTE_STREAM),
    SHOOTING_MODE(0x0089, "Shooting Mode"),
    AUTO_BRACKET_RELEASE(0x008A, "Auto Bracket Release"),
    LENS_F_STOPS(0x008B, "Lens F Stops", TagHint.HINT_RATIONAL),
    CONTRAST_CURVE(0x008C, "Contrast Curve"),
    COLOR_HUE(0x008D, "Color Hue", TagHint.HINT_STRING),
    LIGHT_SOURCE(0x0090, "Light Source", TagHint.HINT_STRING),
    SHOT_INFO(0x0091, "Shot Info", TagHint.HINT_BYTE_STREAM),
    HUE_ADJUSTMENT(0x0092, "Hue Adjustment"),
    NEF_COMPRESSION(0x0093, "NEF Compression"),
    NOISE_REDUCTION(0x0095, "Noise Reduction", TagHint.HINT_STRING),
    COLOR_BALANCE(0x0097, "Color Balance", TagHint.HINT_BYTE_STREAM),
    LENS_DATA(0x0098, "Lens Data", TagHint.HINT_BYTE_STREAM),
    RAW_IMAGE_CENTER(0x0099, "Raw Image Center"),
    SENSOR_PIXEL_SIZE(0x009A, "Sensor Pixel Size"),
    RETOUCH_HISTORY(0x009E, "Retouch History"),
    IMAGE_DATA_SIZE(0x00A2, "Image Data Size", TagHint.HINT_INTEGER),
    UNKNOWN_00A3(0x00A3, "Nikon_0x00a3"),
    SHUTTER_COUNT(0x00A7, "Shutter Count", TagHint.HINT_INTEGER),
    FLASH_INFO(0x00A8, "Flash Info", TagHint.HINT_BYTE_STREAM),
    IMAGE_OPTIMIZATION(0x00A9, "Image Optimization", TagHint.HINT_STRING),
    SATURATION(0x00AA, "Saturation", TagHint.HINT_STRING),
    VARI_PROGRAM(0x00AB, "Vari Program", TagHint.HINT_STRING),
    MULTI_EXPOSURE(0x00B0, "Multi Exposure", TagHint.HINT_BYTE_STREAM),
    HIGH_ISO_NOISE_REDUCTION(0x00B1, "High ISO Noise Reduction");

    private static final Map<Integer, TagIFD_Nikon> TAG_MAP = new HashMap<>();
    private static final Pattern VERSION_PATTERN = Pattern.compile("(\\d{2})(\\d{2})");

    static
    {
        for (TagIFD_Nikon tag : values())
        {
            TAG_MAP.put(tag.numID, tag);
        }
    }

    private final int numID;
    private final TagHint hint;
    private final String desc;

    private TagIFD_Nikon(int id, String desc)
    {
        this(id, desc, TagHint.HINT_DEFAULT);
    }

    private TagIFD_Nikon(int id, String desc, TagHint clue)
    {
        this.numID = id;
        this.desc = desc;
        this.hint = clue;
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
        TagIFD_Nikon tag = TAG_MAP.get(tagID);
        return (tag != null ? tag : new TagIFD_Unknown(tagID, DirectoryIdentifier.EXIF_DIRECTORY_MAKER_NOTES));
    }

    @Override
    public String translate(Object val)
    {
        switch (this)
        {
            case MAKER_NOTE_VERSION:
                return translateMakerNoteVersion(val);

            case ISO:
            case ISO_SETTING:
                return translateISO(val);

            case WB_RB_LEVELS:
                return translateRational(val);

            case COLOR_SPACE:
                return translateColourSpace(val);

            case VR_INFO:
                return translateVRInfo(val);

            case CROP_HI_SPEED:
                return translateCropHiSpeed(val);

            default:
                // return Utils.capitalize(Taggable.super.translate(val).toLowerCase());
                return Taggable.super.translate(val);
        }
    }

    /**
     * Formats the four-digit MakerNote version stored as text, for example {@code 0210} as
     * {@code 2.10}. A value that is not four digits is shown as is.
     *
     * @param val
     *        the raw version bytes or text
     * @return the formatted version, or an empty string if there is no value
     */
    private static String translateMakerNoteVersion(Object val)
    {
        if (val != null)
        {
            String text = (val instanceof byte[] ? new String((byte[]) val, StandardCharsets.US_ASCII) : val.toString()).trim();
            Matcher m = VERSION_PATTERN.matcher(text);

            return (m.matches() ? Integer.parseInt(m.group(1)) + "." + m.group(2) : text);
        }

        return "";
    }

    /**
     * Formats the ISO value, which is stored as two 16-bit integers. When the first is zero, only
     * the
     * second is shown, so that {@code 0 100} is displayed as {@code 100}. Any other pair is shown
     * in full.
     *
     * @param val
     *        the raw ISO value
     * @return the formatted ISO, or an empty string if there is no value
     */
    private static String translateISO(Object val)
    {
        if (val instanceof int[])
        {
            int[] iso = (int[]) val;

            if (iso.length == 2 && iso[0] == 0)
            {
                return String.valueOf(iso[1]);
            }
        }

        return TagValueTranslator.toStringValue(val, TagHint.HINT_DEFAULT);
    }

    private static String translateRational(Object val)
    {
        String result;

        if (val instanceof RationalNumber)
        {
            result = ((RationalNumber) val).toSignificantString(10);
        }

        else if (val instanceof RationalNumber[])
        {
            StringBuilder sb = new StringBuilder();

            for (RationalNumber r : (RationalNumber[]) val)
            {
                if (sb.length() > 0)
                {
                    sb.append(' ');
                }

                sb.append(r == null ? "0" : r.toSignificantString(10));
            }

            result = sb.toString();
        }

        else
        {
            result = "";
        }

        return result;
    }

    /**
     * Translates camera type codes into labels: 0 is Back Wide Angle, 1 is Back Normal and 6 is
     * Front.
     *
     * @param rawData
     *        the raw camera type value
     * @return the camera label, or the number as text if it is not one of the known codes
     */
    private String translateColourSpace(Object val)
    {
        switch (Taggable.convertToInt(val))
        {
            case 1:
                return "sRGB";

            case 2:
                return "Adobe RGB";

            case 4:
                return "BT.2100";

            default:
                return String.valueOf(val);
        }
    }

    /**
     * Translates CropHiSpeed codes and dimensions into labels matching ExifTool. Note, the
     * algorithm has been reverse-engineered based on Phil Harvey's original Perl snippet in
     * Nikon.pm.
     *
     * @param val
     *        the raw CropHiSpeed integer array
     * @return the formatted crop description string
     */
    private static String translateCropHiSpeed(Object val)
    {
        String mode;

        if (val instanceof int[])
        {
            int[] arr = (int[]) val;

            if (arr.length != 7)
            {
                return "Unknown (" + (arr.length > 0 ? arr[0] : val) + ")";
            }

            // Map code in arr[0] to its text equivalent matching ExifTool
            switch (arr[0])
            {
                case 0:
                    mode = "Off";
                break;

                case 1:
                    mode = "1.3x Crop";
                break;

                case 2:
                    mode = "DX Crop";
                break;

                case 3:
                    mode = "5:4 Crop";
                break;

                case 4:
                    mode = "3:2 Crop";
                break;

                case 6:
                    mode = "16:9 Crop";
                break;

                case 8:
                    mode = "2.7x Crop";
                break;

                case 9:
                    mode = "DX Movie 16:9 Crop";
                break;

                case 10:
                    mode = "1.3x Movie Crop";
                break;

                case 11:
                    mode = "FX Uncropped";
                break;

                case 12:
                    mode = "DX Uncropped";
                break;

                case 13:
                    mode = "2.8x Movie Crop";
                break;

                case 14:
                    mode = "1.4x Movie Crop";
                break;

                case 15:
                    mode = "1.5x Movie Crop";
                break;

                case 17:
                    mode = "FX 1:1 Crop";
                break;

                case 18:
                    mode = "DX 1:1 Crop";
                break;

                default:
                    mode = "Unknown (" + arr[0] + ")";
                break;
            }

            return String.format("%s (%dx%d cropped to %dx%d at pixel %d,%d)", mode, arr[1], arr[2], arr[3], arr[4], arr[5], arr[6]);
        }

        return String.valueOf(val);
    }

    
    @Override
    public Map<String, String> expand(EntryIFD entry)
    {
        if (this == VR_INFO)
        {
            AppleRunTime runTime = AppleRunTime.parse(entry.getByteArray());

            if (runTime != null)
            {
                return runTime.toMap();
            }
        }

        return Taggable.super.expand(entry);
    }
    
    public static String translateVRInfo(Object val)
    {
        if (val instanceof byte[])
        {
            byte[] data = (byte[]) val;
            
            String version = new String(data, 0, 4, StandardCharsets.UTF_8);

            System.out.printf("LOOK: %s\n", version);
            
        }

        return "";
    }
    
    public static Map<String, String> parseVRInfoTest(byte[] data)
    {
        Map<String, String> subTags = new LinkedHashMap<>();
        
        if (data == null || data.length < 7)
        {
            return subTags;
        }

        // 0x0000: 4-byte ASCII version header (e.g., "0100", "0200")
        String version = new String(data, 0, 4, StandardCharsets.US_ASCII);
        subTags.put("0x0000 VR Info Version", version);

        // 0x0004: VibrationReduction (int8u: 0 = n/a, 1 = On, 2 = Off)
        int vrStatus = data[4] & 0xFF;
        String statusText;
        switch (vrStatus)
        {
            case 0:  statusText = "n/a"; break;
            case 1:  statusText = "On"; break;
            case 2:  statusText = "Off"; break;
            default: statusText = "Unknown (" + vrStatus + ")"; break;
        }
        subTags.put("0x0004 Vibration Reduction", statusText);

        // 0x0006: VRMode (int8u, version-dependent)
        int vrMode = data[6] & 0xFF;
        String modeText;
        if (version.startsWith("01"))
        {
            switch (vrMode)
            {
                case 0:  modeText = "Normal"; break;
                case 1:  modeText = "On (1)"; break;
                case 2:  modeText = "Active"; break;
                default: modeText = "Unknown (" + vrMode + ")"; break;
            }
        }
        else
        {
            switch (vrMode)
            {
                case 0:  modeText = "Off"; break;
                case 1:  modeText = "Normal"; break;
                case 3:  modeText = "Sport"; break;
                default: modeText = "Unknown (" + vrMode + ")"; break;
            }
        }
        subTags.put("0x0006 VR Mode", modeText);

        // 0x0008: VRType (present on newer Z-series / IBIS bodies, length >= 9)
        if (data.length >= 9)
        {
            int vrType = data[8] & 0xFF;
            if (vrType == 2 || vrType == 3)
            {
                subTags.put("0x0008 VR Type", vrType == 2 ? "In-body" : "In-body + Lens");
            }
        }

        return subTags;
    }

    public static Map<String, Object> parseVRInfo(byte[] data)
    {
        Map<String, Object> tags = new LinkedHashMap<>();
        if (data == null || data.length < 8)
        {
            return tags;
        }

        // 1. Version string at offset 0x0000 (4 bytes, e.g., "0100")
        String version = new String(data, 0, 4, StandardCharsets.US_ASCII).trim();
        tags.put("0x0000 VR Info Version", version);

        // 2. Vibration Reduction status at offset 0x0004 (UInt16)
        int vrStatus = readUInt16(data, 4);
        tags.put("0x0004 Vibration Reduction", vrStatus == 1 ? "On" : "Off");

        // 3. VR Mode at offset 0x0006 (UInt16)
        if (data.length >= 8)
        {
            int vrMode = readUInt16(data, 6);
            tags.put("0x0006 VR Mode", vrMode == 1 ? "Active" : "Normal");
        }

        return tags;
    }

    private static int readUInt16(byte[] b, int offset)
    {
        // Assuming little-endian / Motorola TIFF byte ordering based on parser context
        return ((b[offset + 1] & 0xFF) << 8) | (b[offset] & 0xFF);
    }
}