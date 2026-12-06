package tif.tagspecs;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import tif.DirectoryIFD.EntryIFD;
import tif.DirectoryIdentifier;
import tif.RationalNumber;
import tif.TagHint;
import tif.TagValueTranslator;

/**
 * Tag definitions for the Nikon MakerNote in its modern layout, commonly called Type 3 or Format 3,
 * which is used by the D70 and later bodies and by the mirrorless range.
 *
 * <p>
 * The note starts with a 10-byte header, followed by a complete TIFF header of its own. Its IFD and
 * every value offset are measured from that embedded header (byte 10 of the note), and not from the
 * start of the note or from the enclosing file. The embedded header also carries its own byte
 * order, which can differ from the byte order of the enclosing file.
 * </p>
 *
 * <pre>
 * +----------+-----------------------------------------------------------+
 * | Offset   | Content                                                   |
 * +----------+-----------------------------------------------------------+
 * | 0 - 5    | Identifier: "Nikon\0"                                     |
 * | 6 - 7    | Version, the first byte being 0x02 (for example 0x0210)   |
 * | 8 - 9    | Padding                                                   |
 * +----------+-----------------------------------------------------------+
 * | 10 - 11  | Embedded TIFF header: byte order, 'II' or 'MM'            |
 * | 12 - 13  | Magic number 42, in that byte order                       |
 * | 14 - 17  | Offset of the first IFD from byte 10 (normally 8)         |
 * +----------+-----------------------------------------------------------+
 * | 18 -     | IFD: 2-byte entry count, then 12-byte entries             |
 * |          | Data blocks: strings, rationals, and binary blocks such   |
 * |          | as VRInfo, AFInfo, ShotInfo and LensData                  |
 * +----------+-----------------------------------------------------------+
 * </pre>
 *
 * <p>
 * Older Coolpix bodies use a different layout and a different set of tag definitions, which are in
 * {@link TagIFD_NikonType1}. The same tag ID can mean different things in the two tables, for
 * example 0x0003 is Color Mode here and Quality in the older layout, so the tables must not be
 * mixed.
 * </p>
 *
 * <p>
 * The display names follow the descriptive labels ExifTool prints without the short-name option.
 * Several tags hold a block of binary data that packs many values together. The block for
 * {@code VRInfo} is unpacked into separate display lines by {@link #expand}, and the other blocks
 * are currently shown as binary data. Tag IDs that are not defined here resolve as
 * {@link TagIFD_Unknown}.
 * </p>
 *
 * @author Trevor Maggs
 * @version 1.0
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

            case CROP_HI_SPEED:
                return translateCropHiSpeed(val);

            case LENS_TYPE:
                return translateLensTypeNew(val);

            default:
                // return Utils.capitalize(Taggable.super.translate(val).toLowerCase());
                return Taggable.super.translate(val);
        }
    }

    @Override
    public Map<String, String> expand(EntryIFD entry)
    {
        if (this == VR_INFO)
        {
            Map<String, String> map = translateVRInfo(entry.getByteArray());

            if (!map.isEmpty())
            {
                return map;
            }
        }

        return Taggable.super.expand(entry);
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

    public static String translateLensType(Object val)
    {
        if (!(val instanceof Number))
        {
            return val != null ? val.toString() : "";
        }

        int bits = ((Number) val).intValue();

        // If val is 0 or unassigned, ExifTool defaults to 'AF'
        if (bits == 0)
        {
            return "AF";
        }

        String binary = String.format("%8s", Integer.toBinaryString(bits)).replace(' ', '0');
        System.out.println(binary);

        // Step 1: Decode bit flags (similar to Image::ExifTool::DecodeBits)
        StringBuilder sb = new StringBuilder();

        if ((bits & 0x01) != 0) sb.append("MF ");
        if ((bits & 0x02) != 0) sb.append("D ");
        if ((bits & 0x04) != 0) sb.append("G ");
        if ((bits & 0x08) != 0) sb.append("VR ");
        if ((bits & 0x10) != 0) sb.append("1 ");
        if ((bits & 0x20) != 0) sb.append("FT-1 ");
        if ((bits & 0x40) != 0) sb.append("E ");
        if ((bits & 0x80) != 0) sb.append("AF-P ");

        // 00001110
        // 0x00 0x00 0x00 0x00 0x08 0x04 0x02 0x00 = 14d

        String result = sb.toString().trim();

        // Step 2: Apply Perl post-processing regex replacements from Nikon.pm
        // s/,//g (handled implicitly since we space-separate, but good to ensure no stray commas)
        result = result.replace(",", "");

        // s/\bD G\b/G/
        result = result.replaceAll("\\bD\\s+G\\b", "G");

        // s/ E\b// and s/^(G )?/E / (put "E" at the start instead of "G")
        if (result.matches(".*\\bE\\b.*"))
        {
            result = result.replaceAll("\\bE\\b", "").trim();
            result = "E " + result;
            result = result.replaceAll("^G\\s+", ""); // remove leading G if replaced
        }

        // s/ 1// and $_ = "1 $_" (put "1" at start)
        if (result.contains("1"))
        {
            result = result.replace("1", "").trim();
            result = "1 " + result;
        }

        // s/FT-1 // and $_ .= ' FT-1' (put "FT-1" at end)
        if (result.contains("FT-1"))
        {
            result = result.replace("FT-1", "").trim();
            result = result + " FT-1";
        }

        // Final cleanup of extra whitespace
        return result.replaceAll("\\s+", " ").trim();
    }

    private String translateLensTypeNew(Object val)
    {
        // If val is 0 or unassigned, ExifTool defaults to 'AF'
        final String[] lenType = {"MF", "D", "G", "VR", "1", "FT-1", "E", "AF-P"};
        StringBuilder sb = new StringBuilder();

        if (val instanceof Number)
        {
            int bits = ((Number) val).intValue();
            
            if (bits == 0)
            {
                return "AF";
            }

            for (int i = 0; i < 32; i++)
            {
                if ((bits & (1L << i)) != 0)
                {
                    if (sb.length() > 0)
                    {
                        sb.append(" ");
                    }

                    sb.append(i < lenType.length ? lenType[i] : "[" + i + "]");
                }
            }

            return (sb.length() == 0 ? "(none)" : sb.toString());
        }

        return (val != null ? val.toString() : "");
    }
    
    private static final String[] LENS_TYPE_FLAGS = {"MF", "D", "G", "VR", "1", "FT-1", "E", "AF-P"};
    private static final String[] LENS_TYPE_TABLE = buildLensTypeTable();

    /**
     * Builds the label for every possible LensType byte. Value 0 is {@code AF}. For any other value the
     * set bits are listed in bit order, then arranged the way ExifTool does.
     */
    private static String[] buildLensTypeTable()
    {
        String[] table = new String[256];
        table[0] = "AF";

        for (int bits = 1; bits < table.length; bits++)
        {
            List<String> flags = new ArrayList<>();

            for (int i = 0; i < LENS_TYPE_FLAGS.length; i++)
            {
                if ((bits & (1 << i)) != 0)
                {
                    flags.add(LENS_TYPE_FLAGS[i]);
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

            table[bits] = String.join(" ", flags);
        }

        return table;
    }

    /**
     * Translates the LensType bit flags into a label such as {@code G VR}. A value that is not a single
     * byte is shown as is.
     *
     * @param val
     *        the raw lens type byte, which may be {@code null}
     * @return the lens type label, or an empty string if there is no value
     */
    private static String translateLensTypeTest(Object val)
    {
        int bits = Taggable.convertToInt(val);

        if (bits < 0 || bits >= LENS_TYPE_TABLE.length)
        {
            return (val == null ? "" : String.valueOf(val));
        }

        return LENS_TYPE_TABLE[bits];
    }
}