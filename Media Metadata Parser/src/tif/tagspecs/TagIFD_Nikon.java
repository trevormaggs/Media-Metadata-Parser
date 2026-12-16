package tif.tagspecs;

import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import common.ByteValueConverter;
import tif.DirectoryIFD.EntryIFD;
import tif.DirectoryIdentifier;
import tif.RationalNumber;
import tif.TagHint;
import tif.TagValueTranslator;

/**
 * Tag definitions for the Nikon MakerNote, used by the Type 3 layout and by the headerless Type 2
 * layout. The layouts, and how each one is decoded, are described in
 * {@link tif.makernote.NikonMakerNote}.
 *
 * <p>
 * The older Type 1 layout has its own table, {@link TagIFD_NikonType1}, because the same tag ID can
 * mean something different there. For example, 0x0003 is Color Mode in this table and Quality in
 * that one, so the two tables must not be mixed.
 * </p>
 *
 * <p>
 * The display names follow the descriptive labels that ExifTool prints without its short-name
 * option. Tag IDs that are not defined here resolve as {@link TagIFD_Unknown}.
 * </p>
 *
 * <p>
 * Some tags hold a block of binary data that packs several values together. Such a block can be
 * unpacked into separate display lines by {@link #expand}. At present only {@code VRInfo} is
 * unpacked, and the other blocks are shown as binary data.
 * </p>
 *
 * @author Trevor Maggs
 * @version 1.0
 */
public enum TagIFD_Nikon implements Taggable
{
    NIKON_TYPE(-1, "Maker Note Type", TagHint.HINT_STRING),
    MAKER_NOTE_VERSION(0x0001, "Maker Note Version", TagHint.HINT_VERSION),
    ISO(0x0002, "ISO"),
    COLOR_MODE(0x0003, "Color Mode", TagHint.HINT_STRING),
    QUALITY(0x0004, "Quality", TagHint.HINT_STRING),
    WHITE_BALANCE(0x0005, "White Balance", TagHint.HINT_STRING),
    SHARPNESS(0x0006, "Sharpness", TagHint.HINT_STRING),
    FOCUS_MODE(0x0007, "Focus Mode", TagHint.HINT_STRING),
    FLASH_SETTING(0x0008, "Flash Setting", TagHint.HINT_STRING),
    FLASH_TYPE(0x0009, "Flash Type", TagHint.HINT_STRING),
    DIGITAL_ZOOM_OLD(0x000A, "Nikon 0x000A"), // Used for Type 2
    WHITE_BALANCE_FINE_TUNE(0x000B, "White Balance Fine Tune"),
    WB_RB_LEVELS(0x000C, "WB RB Levels"),
    PROGRAM_SHIFT(0x000D, "Program Shift"),
    EXPOSURE_DIFFERENCE(0x000E, "Exposure Difference"),
    ISO_SELECTION(0x000F, "ISO Selection"),
    DATA_DUMP(0x0010, "Data Dump", TagHint.HINT_BYTE_STREAM),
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
    AUXILIARY_LENS(0x0082, "Auxiliary Lens", TagHint.HINT_STRING),
    LENS_TYPE(0x0083, "Lens Type"),
    LENS(0x0084, "Lens"),
    FOCUS_DISTANCE(0x0085, "Manual Focus Distance", TagHint.HINT_RATIONAL),
    DIGITAL_ZOOM(0x0086, "Digital Zoom"),
    FLASH_MODE(0x0087, "Flash Mode"),
    AF_INFO(0x0088, "AF Info", TagHint.HINT_BYTE_STREAM),
    SHOOTING_MODE(0x0089, "Shooting Mode"),
    AUTO_BRACKET_RELEASE(0x008A, "Auto Bracket Release"),
    LENS_F_STOPS(0x008B, "Lens F Stops", TagHint.HINT_RATIONAL),
    CONTRAST_CURVE(0x008C, "Contrast Curve"),
    COLOR_HUE(0x008D, "Color Hue", TagHint.HINT_STRING),
    SCENE_MODE(0x008F, "Scene Mode", TagHint.HINT_STRING),
    LIGHT_SOURCE(0x0090, "Light Source", TagHint.HINT_STRING),
    SHOT_INFO(0x0091, "Shot Info", TagHint.HINT_BYTE_STREAM),
    HUE_ADJUSTMENT(0x0092, "Hue Adjustment"),
    NEF_COMPRESSION(0x0093, "NEF Compression"),
    SATURATION_ADJ(0x0094, "Saturation Adj"),
    NOISE_REDUCTION(0x0095, "Noise Reduction", TagHint.HINT_STRING),
    COLOR_BALANCE(0x0097, "Color Balance", TagHint.HINT_BYTE_STREAM),
    LENS_DATA(0x0098, "Lens Data", TagHint.HINT_BYTE_STREAM),
    RAW_IMAGE_CENTER(0x0099, "Raw Image Center"),
    SENSOR_PIXEL_SIZE(0x009A, "Sensor Pixel Size"),
    RETOUCH_HISTORY(0x009E, "Retouch History"),
    IMAGE_DATA_SIZE(0x00A2, "Image Data Size", TagHint.HINT_INTEGER),
    SHUTTER_COUNT(0x00A7, "Shutter Count", TagHint.HINT_INTEGER),
    FLASH_INFO(0x00A8, "Flash Info", TagHint.HINT_BYTE_STREAM),
    IMAGE_OPTIMIZATION(0x00A9, "Image Optimization", TagHint.HINT_STRING),
    SATURATION(0x00AA, "Saturation", TagHint.HINT_STRING),
    VARI_PROGRAM(0x00AB, "Vari Program", TagHint.HINT_STRING),
    MULTI_EXPOSURE(0x00B0, "Multi Exposure", TagHint.HINT_BYTE_STREAM),
    HIGH_ISO_NOISE_REDUCTION(0x00B1, "High ISO Noise Reduction");

    private static final Map<Integer, TagIFD_Nikon> TAG_MAP = new HashMap<>();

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

    /**
     * {@inheritDoc}
     */
    @Override
    public int getNumberID()
    {
        return numID;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public TagHint getHint()
    {
        return hint;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DirectoryIdentifier getDirectoryType()
    {
        return DirectoryIdentifier.EXIF_DIRECTORY_MAKER_NOTES;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDescription()
    {
        return desc;
    }

    /**
     * Resolves a numeric tag ID to a {@link TagIFD_Nikon} constant, or wraps unknown IDs in a
     * {@link TagIFD_Unknown} instance.
     *
     * @param tagID
     *        the 16-bit tag identifier to look up
     * @return a matching {@link TagIFD_Nikon} or a {@link TagIFD_Unknown} fallback
     */
    public static Taggable getTag(int tagID)
    {
        TagIFD_Nikon tag = TAG_MAP.get(tagID);
        return (tag != null ? tag : new TagIFD_Unknown(tagID, DirectoryIdentifier.EXIF_DIRECTORY_MAKER_NOTES));
    }

    /**
     * Translates a raw tag value into a display string for tags that define custom formatting.
     *
     * @param val
     *        the raw value object associated with the entry
     * @return a formatted string representation, or an empty string if {@code val} is {@code null}
     */
    @Override
    public String translate(Object val)
    {
        if (val != null)
        {
            switch (this)
            {
                case MAKER_NOTE_VERSION:
                    return translateMakerNoteVersion(val);

                case ISO:
                case ISO_SETTING:
                    return translateISO(val);

                case WB_RB_LEVELS:
                    return Taggable.translateRational(val);

                case CROP_HI_SPEED:
                    return translateCropHiSpeed(val);

                case COLOR_SPACE:
                    return translateColourSpace(val);

                case LENS_TYPE:
                    return translateLensType(val);

                case LENS:
                    return translateLens(val);

                case FOCUS_DISTANCE:
                    return translateFocusDistance(val);

                case FLASH_MODE:
                    return translateFlashMode(val);

                case SHOOTING_MODE:
                    return translateShootingMode(val);

                case PROGRAM_SHIFT:
                case EXPOSURE_DIFFERENCE:
                    return translateExposureDelta(val);

                case AUTO_BRACKET_RELEASE:
                    return translateAutoBracketRelease(val);

                case LENS_F_STOPS:
                    return translateLensFStops(val);

                default:
                    return Taggable.super.translate(val);
            }
        }

        return "";
    }

    /**
     * Since some tags yield multiple items, it is not possible for sub-translate method to handle a
     * single line, therefore, this method overrides it by expanding the specified tag into the
     * lines to display, using a map.
     *
     * @param entry
     *        the entry holding this tag's data
     * @return an insertion-ordered map of display name to formatted value
     */
    @Override
    public Map<String, String> expand(EntryIFD entry)
    {
        Map<String, String> map = null;

        if (this == VR_INFO)
        {
            map = translateVRInfo(entry.getByteArray());
        }

        else if (this == AF_INFO)
        {
            map = translateAFInfo(entry.getByteArray());
        }

        return (map == null || map.isEmpty() ? Taggable.super.expand(entry) : map);
    }

    /**
     * Formats the MakerNote version, for example {@code 0210} as {@code 2.10}. Cameras store the
     * four digits in one of two ways, as ASCII characters ({@code 48 50 49 48}) or as the numbers
     * themselves ({@code 0 2 1 0}), and both give the same result. A value that is not made of
     * digits is shown as is.
     *
     * @param val
     *        the raw version bytes
     * @return the formatted version, or an empty string if there is no value
     */
    private static String translateMakerNoteVersion(Object val)
    {
        if (val instanceof byte[])
        {
            byte[] data = (byte[]) val;
            StringBuilder digits = new StringBuilder();

            for (byte b : data)
            {
                if (b >= 0 && b <= 9)
                {
                    // Numbers 0 to 9
                    digits.append((char) ('0' + b));
                }

                else if (b >= '0' && b <= '9')
                {
                    // ASCII digits
                    digits.append((char) b);
                }

                else
                {
                    return new String(data, StandardCharsets.US_ASCII).trim();
                }
            }

            String text = digits.toString();
            String regex = "0?(\\d)(\\d{2})";

            return (text.matches(regex) ? text.replaceAll(regex, "$1.$2") : text);
        }

        return (val == null ? "" : val.toString().trim());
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
                return "Unknown (" + (arr.length > 0 ? String.valueOf(arr[0]) : "") + ")";
            }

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
            }

            return String.format(Locale.ROOT, "%s (%dx%d cropped to %dx%d at pixel %d,%d)", mode, arr[1], arr[2], arr[3], arr[4], arr[5], arr[6]);
        }

        return String.valueOf(val);
    }

    /**
     * Translates the colour space code: 1 is sRGB, 2 is Adobe RGB and 4 is BT.2100. Any other value
     * is shown as is.
     *
     * @param val
     *        the raw colour space value, which may be {@code null}
     * @return the colour space label, or an empty string if there is no value
     */
    private static String translateColourSpace(Object val)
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
                return (val == null ? "" : String.valueOf(val));
        }
    }

    /**
     * Unpacks the VRInfo block into separate display lines: the version, vibration reduction, VR
     * mode and, when the block is long enough, the VR type. The labels follow the conversions for
     * this block in ExifTool's Nikon.pm.
     *
     * <p>
     * ExifTool chooses between two VR mode tables by camera model (Z-series bodies use one, the
     * rest the other). This method does not know the model, so it approximates that choice from the
     * block version: version 01xx uses the DSLR labels and any other version uses the Z-series
     * labels.
     * </p>
     *
     * @param val
     *        the raw VRInfo bytes
     * @return an insertion-ordered map of display name to value, or an empty map if the value is
     *         not a byte array or is too short to read (fewer than 7 bytes)
     */
    private static Map<String, String> translateVRInfo(Object val)
    {
        final String[] vibRedArr = {"n/a", "On", "Off"};
        final String[] vrModeArr01 = {"Normal", "On (1)", "Active", "Sport"};
        Map<String, String> map = new LinkedHashMap<>();

        if (val instanceof byte[])
        {
            byte[] data = (byte[]) val;

            if (data.length >= 7)
            {
                String version = new String(data, 0, 4, StandardCharsets.US_ASCII);
                int vibReduction = data[4] & 0xFF;
                int vrMode = data[6] & 0xFF;
                String modeText;
                String vrText = (vibReduction >= vibRedArr.length ? "Unknown (" + vibReduction + ")" : vibRedArr[vibReduction]);

                if (version.startsWith("01"))
                {
                    modeText = (vrMode >= vrModeArr01.length ? "Unknown (" + vrMode + ")" : vrModeArr01[vrMode]);
                }

                else
                {
                    switch (vrMode)
                    {
                        case 0:
                            modeText = "Off";
                        break;

                        case 1:
                            modeText = "Normal";
                        break;

                        case 3:
                            modeText = "Sport";
                        break;

                        default:
                            modeText = "Unknown (" + vrMode + ")";
                    }
                }

                map.put("VR Info Version", version);
                map.put("Vibration Reduction", vrText);
                map.put("VR Mode", modeText);

                if (data.length >= 9)
                {
                    int vrType = data[8] & 0xFF;

                    switch (vrType)
                    {
                        case 2:
                            map.put("VR Type", "In-body");
                        break;

                        case 3:
                            map.put("VR Type", "In-body + Lens");
                        break;

                        default:
                            map.put("VR Type", "Unknown (" + vrType + ")");
                    }
                }
            }
        }

        return map;
    }

    /**
     * Translates the LensType bit flags into a label such as {@code G VR}, following the conversion
     * in ExifTool's Nikon.pm.
     *
     * <p>
     * <strong>LensType bit layout</strong>
     * </p>
     *
     * <pre>
     * +----------+----------------+--------------------------------------+
     * | Bit      | Flag           | Description                          |
     * +----------+----------------+--------------------------------------+
     * | 0        | MF             | Manual focus                         |
     * | 1        | D              | Distance information                 |
     * | 2        | G              | G lens (also implies D)              |
     * | 3        | VR             | Vibration Reduction                  |
     * | 4        | 1              | Nikon 1 lens                         |
     * | 5        | FT-1           | FT-1 mount adapter                   |
     * | 6        | E              | Electronic aperture                  |
     * | 7        | AF-P           | AF-P lens                            |
     * +----------+----------------+--------------------------------------+
     * </pre>
     *
     * <p>
     * <strong>Conversion rules</strong>
     * </p>
     *
     * <pre>
     * +----------------------+-------------------------------------------+
     * | Condition            | Result                                    |
     * +----------------------+-------------------------------------------+
     * | Value is 0           | AF                                        |
     * | D and G are present  | D is removed. G remains|
     * | E is present         | E replaces a leading G when other flags   |
     * |                      | follow it, otherwise E is placed first    |
     * | 1 is present         | 1 is moved to the beginning               |
     * | FT-1 is present      | FT-1 is moved to the end                  |
     * +----------------------+-------------------------------------------+
     * </pre>
     *
     * <p>
     * Bits are initially listed in ascending bit order. The conversion rules are then applied to
     * produce the final label. Values outside the range 0 to 255 are returned unchanged.
     * </p>
     *
     * @param val
     *        the raw lens type byte, which may be {@code null}
     * @return the lens type label, or an empty string if there is no value
     */

    private static String translateLensType(Object val)
    {
        String result = "";
        int bits = Taggable.convertToInt(val);
        final String[] lenType = {"MF", "D", "G", "VR", "1", "FT-1", "E", "AF-P"};

        if (bits < 0 || bits > 0xFF)
        {
            result = (val == null ? "" : String.valueOf(val));
        }

        else if (bits == 0)
        {
            // If val is 0 or unassigned, ExifTool defaults to 'AF'
            result = "AF";
        }

        else
        {
            List<String> flags = new ArrayList<>();

            for (int i = 0; i < lenType.length; i++)
            {
                if ((bits & (1 << i)) != 0)
                {
                    flags.add(lenType[i]);
                }
            }

            // A G lens is also a D lens, so D is not shown separately
            if (flags.contains("G"))
            {
                flags.remove("D");
            }

            // E replaces a leading G when other flags follow it, otherwise it goes in front
            if (flags.remove("E"))
            {
                if (flags.size() > 1 && flags.get(0).equals("G"))
                {
                    flags.set(0, "E");
                }

                else
                {
                    flags.add(0, "E");
                }
            }

            // 1 goes first, FT-1 goes last
            if (flags.remove("1"))
            {
                flags.add(0, "1");
            }

            if (flags.remove("FT-1"))
            {
                flags.add("FT-1");
            }

            result = String.join(" ", flags);
        }

        return result;
    }

    private static String translateLens(Object val)
    {
        if (val instanceof RationalNumber[])
        {
            RationalNumber[] values = (RationalNumber[]) val;

            if (values.length == 4)
            {
                double minFocal = values[0].doubleValue();
                double maxFocal = values[1].doubleValue();
                double minAperture = values[2].doubleValue();
                double maxAperture = values[3].doubleValue();

                return String.format(Locale.ROOT, "%.0f-%.0fmm f/%.1f-%.1f", minFocal, maxFocal, minAperture, maxAperture);
            }
        }

        return Taggable.translateRational(val);
    }

    private static String translateFocusDistance(Object val)
    {
        String result = "";

        if (val instanceof RationalNumber)
        {
            RationalNumber r = (RationalNumber) val;

            if (r.divisor == 0L)
            {
                result = (r.numerator == 0L ? "undef" : (r.numerator < 0L ? "-inf" : "inf"));
            }

            else
            {
                result = String.format(Locale.ROOT, "%.2f m", r.doubleValue());
            }
        }

        else if (val instanceof String)
        {
            result = ((String) val).trim();
        }

        return (result.isEmpty() ? " " : result);
    }

    /**
     * Translates the Nikon flash mode code into a descriptive label. Recognised values include Did
     * Not Fire, Fired (Manual, External, Commander or TTL Mode), Not Ready and LED Light. Any other
     * value is shown as is.
     *
     * @param val
     *        the raw flash mode value, which may be {@code null}
     * @return the flash mode label, or an empty string if there is no value
     */
    private static String translateFlashMode(Object val)
    {
        switch (Taggable.convertToInt(val))
        {
            case 0:
                return "Did Not Fire";

            case 1:
                return "Fired, Manual";

            case 3:
                return "Not Ready";

            case 7:
                return "Fired, External";

            case 8:
                return "Fired, Commander Mode";

            case 9:
                return "Fired, TTL Mode";

            case 18:
                return "LED Light";

            default:
                return (val == null ? "" : String.valueOf(val));
        }
    }

    private static Map<String, String> translateAFInfo(Object val)
    {
        final String[] afAreaMode = {
                "Single Area", "Dynamic Area", "Dynamic Area (closest subject)",
                "Group Dynamic", "Single Area (wide)", "Dynamic Area (wide)"
        };

        final String[] afPoint = {
                "Center", "Top", "Bottom", "Mid-left", "Mid-right",
                "Upper-left", "Upper-right", "Lower-left", "Lower-right", "Far Left", "Far Right"
        };

        final String[] afPointsInFocusNames = {
                "Center", "Top", "Bottom", "Mid-left", "Mid-right",
                "Upper-left", "Upper-right", "Lower-left", "Lower-right", "Far Left", "Far Right"
        };

        Map<String, String> map = new LinkedHashMap<>();

        if (val instanceof byte[])
        {
            byte[] data = (byte[]) val;

            if (data.length >= 4)
            {
                int areaModeIdx = data[0] & 0xFF;
                int afPointIdx = data[1] & 0xFF;
                int bitmask = ByteValueConverter.toUnsignedShort(data, 2, ByteOrder.BIG_ENDIAN);

                if (areaModeIdx < afAreaMode.length)
                {
                    map.put("AF Area Mode", afAreaMode[areaModeIdx]);
                }

                if (afPointIdx < afPoint.length)
                {
                    map.put("AF Point", afPoint[afPointIdx]);
                }

                if (bitmask == 0)
                {
                    map.put("AF Points In Focus", "None");
                }

                else
                {
                    boolean first = true;
                    StringBuilder sb = new StringBuilder(32);

                    for (int i = 0; i < afPointsInFocusNames.length; i++)
                    {
                        if ((bitmask & (1 << i)) != 0)
                        {
                            if (!first)
                            {
                                sb.append(", ");
                            }

                            first = false;
                            sb.append(afPointsInFocusNames[i]);
                        }
                    }

                    map.put("AF Points In Focus", sb.length() == 0 ? "Unknown (" + bitmask + ")" : sb.toString());
                }
            }
        }

        return map;
    }

    private static String translateShootingMode(Object val)
    {
        int value = Taggable.convertToInt(val);
        final String[] shootingMode = {"Continuous", "Delay", "PC Control", "Self-timer", "Exposure Bracketing", "Auto ISO", "White-Balance Bracketing", "IR Control", "D-Lighting Bracketing", null, null, "Pre-capture"};

        if (value == 0)
        {
            return "Single-Frame";
        }

        if (value > 0)
        {
            StringBuilder result = new StringBuilder();

            for (int i = 0; i < shootingMode.length; i++)
            {
                if ((value & (1 << i)) != 0 && shootingMode[i] != null)
                {
                    if (result.length() > 0)
                    {
                        result.append(", ");
                    }

                    result.append(shootingMode[i]);
                }
            }

            return result.length() > 0 ? result.toString() : "Single-Frame";
        }

        return "";
    }

    /**
     * Translates ProgramShift (0x000D) and ExposureDifference (0x000E) from a 4-byte undef block.
     * ExifTool formula: signedByte[0] * signedByte[1] / signedByte[2] (displayed in EV).
     */
    private String translateExposureDelta(Object val)
    {
        if (val instanceof byte[])
        {
            byte[] data = (byte[]) val;

            if (data.length >= 3 && data[2] != 0)
            {
                double ev = ((double) data[0] * (double) data[1]) / (data[2] & 0xFF);
                return String.format(Locale.ROOT, "%.1f", ev);
            }
        }

        return Taggable.super.translate(val);
    }

    /**
     * Translates LensFStops (0x008B) from a 4-byte undef block.
     * ExifTool formula: unsignedByte[0] * unsignedByte[1] / unsignedByte[2] (e.g., 0x40 * 1 / 12 =
     * 5.33).
     */
    private String translateLensFStops(Object val)
    {
        if (val instanceof byte[])
        {
            byte[] data = (byte[]) val;

            if (data.length >= 3 && data[2] != 0)
            {
                double stops = ((double) (data[0] & 0xFF) * (double) (data[1] & 0xFF)) / (data[2] & 0xFF);
                return String.format(Locale.ROOT, "%.2f", stops);
            }
        }

        return Taggable.super.translate(val);
    }

    /**
     * Translates AutoBracketRelease (0x008A): 0 = None, 1 = Auto Release, 2 = Manual Release.
     */
    private static String translateAutoBracketRelease(Object val)
    {
        switch (Taggable.convertToInt(val))
        {
            case 0:
                return "None";

            case 1:
                return "Auto Release";

            case 2:
                return "Manual Release";

            default:
                return (val == null ? "" : String.valueOf(val));
        }
    }
}