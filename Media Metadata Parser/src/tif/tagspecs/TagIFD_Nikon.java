package tif.tagspecs;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import tif.DirectoryIdentifier;
import tif.RationalNumber;
import tif.TagHint;
import tif.TagValueTranslator;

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
    WHITE_BALANCE_FINE_TUNE(0x000b, "White Balance Fine Tune"),
    WB_RB_LEVELS(0x000c, "WB RB Levels"),
    PROGRAM_SHIFT(0x000d, "Program Shift"),
    EXPOSURE_DIFFERENCE(0x000e, "Exposure Difference"),
    ISO_SELECTION(0x000f, "ISO Selection"),
    FLASH_EXPOSURE_COMP(0x0012, "Flash Exposure Compensation"),
    ISO_SETTING(0x0013, "ISO Setting"),
    IMAGE_BOUNDARY(0x0016, "Image Boundary"),
    EXTERNAL_FLASH_EXPOSURE_COMP(0x0017, "External FlashExposure Comp"),
    CROP_HI_SPEED(0x001b, "Crop Hi Speed"),
    SERIAL_NUMBER(0x001d, "Serial Number", TagHint.HINT_STRING),
    COLOR_SPACE(0x001e, "Color Space"),
    ACTIVE_D_LIGHTING(0x0022, "ActiveD-Lighting"),
    VIGNETTE_CONTROL(0x002a, "VignetteControl"),
    MECHANICAL_SHUTTER_COUNT(0x0037, "MechanicalShutterCount", TagHint.HINT_INTEGER),
    IMAGE_ADJUSTMENT(0x0080, "ImageAdjustment"),
    TONE_COMP(0x0081, "ToneComp", TagHint.HINT_STRING),
    LENS_TYPE(0x0083, "LensType"),
    LENS(0x0084, "Lens"),
    FOCUS_DISTANCE(0x0085, "FocusDistance"),
    FLASH_MODE(0x0087, "FlashMode"),
    SHOOTING_MODE(0x0089, "ShootingMode"),
    AUTO_BRACKET_RELEASE(0x008a, "AutoBracketRelease"),
    LENS_F_STOPS(0x008b, "LensFStops", TagHint.HINT_RATIONAL),
    CONTRAST_CURVE(0x008c, "ContrastCurve"),
    COLOR_HUE(0x008d, "ColorHue", TagHint.HINT_STRING),
    LIGHT_SOURCE(0x0090, "LightSource", TagHint.HINT_STRING),
    SHOT_INFO(0x0091, "ShotInfo", TagHint.HINT_BYTE_STREAM),
    HUE_ADJUSTMENT(0x0092, "HueAdjustment"),
    NEF_COMPRESSION(0x0093, "NEFCompression"),
    NOISE_REDUCTION(0x0095, "NoiseReduction", TagHint.HINT_STRING),
    COLOR_BALANCE(0x0097, "ColorBalance", TagHint.HINT_BYTE_STREAM),
    LENS_DATA(0x0098, "LensData", TagHint.HINT_BYTE_STREAM),
    RAW_IMAGE_CENTER(0x0099, "RawImageCenter"),
    SENSOR_PIXEL_SIZE(0x009a, "SensorPixelSize"),
    RETOUCH_HISTORY(0x009e, "RetouchHistory"),
    IMAGE_DATA_SIZE(0x00a2, "ImageDataSize", TagHint.HINT_INTEGER),
    UNKNOWN_00A3(0x00a3, "Nikon_0x00a3"),
    SHUTTER_COUNT(0x00a7, "ShutterCount", TagHint.HINT_INTEGER),
    FLASH_INFO(0x00a8, "FlashInfo", TagHint.HINT_BYTE_STREAM),
    IMAGE_OPTIMIZATION(0x00a9, "ImageOptimization", TagHint.HINT_STRING),
    SATURATION(0x00aa, "Saturation", TagHint.HINT_STRING),
    VARI_PROGRAM(0x00ab, "VariProgram", TagHint.HINT_STRING),
    MULTI_EXPOSURE(0x00b0, "MultiExposure", TagHint.HINT_BYTE_STREAM),
    HIGH_ISO_NOISE_REDUCTION(0x00b1, "HighISONoiseReduction");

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
}