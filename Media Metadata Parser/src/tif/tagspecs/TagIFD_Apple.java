package tif.tagspecs;

import java.util.Locale;
import java.util.Map;
import tif.DirectoryIFD.EntryIFD;
import tif.DirectoryIdentifier;
import tif.RationalNumber;
import tif.TagHint;
import tif.TagValueTranslator;
import tif.makernote.AppleRunTime;

/**
 * Tag definitions for the Apple MakerNote found in iPhone and iPad images.
 *
 * <p>
 * Apple does not publish this structure. The tag IDs, names and value items follow the
 * reverse-engineered definitions maintained in Phil Harvey's ExifTool, as listed on
 * <a href="https://exiftool.org/TagNames/Apple.html">exiftool.org/TagNames/Apple.html</a>. Tag IDs
 * not listed here are resolved as {@link TagIFD_Unknown}.
 * </p>
 * 
 * <p>
 * Some implementations are based on the corresponding Perl code in ExifTool's <a href="https://github.com/exiftool/exiftool/blob/master/lib/Image/ExifTool/Apple.pm">Apple.pm from
 * GitHub.</a>
 * </p>
 * 
 * <p>
 * <strong>Apple MakerNote Binary Specification</strong>
 * </p>
 *
 * <table border="1" cellpadding="4" cellspacing="0">
 * <caption>Apple MakerNote Binary Layout</caption>
 * <thead>
 * <tr>
 * <th>Offset / Range</th>
 * <th>Size</th>
 * <th>Description</th>
 * </tr>
 * </thead>
 * <tbody>
 * <tr>
 * <td>Bytes 0–9</td>
 * <td>10 bytes</td>
 * <td>Preamble signature string {@code "Apple iOS\0"} (header) identifying the MakerNote
 * payload.</td>
 * </tr>
 * <tr>
 * <td>Bytes 10–11</td>
 * <td>2 bytes</td>
 * <td>Version padding and alignment bytes.</td>
 * </tr>
 * <tr>
 * <td>Bytes 12–13</td>
 * <td>2 bytes</td>
 * <td>Endianness marker {@code 'MM'}. Always big-Endian order (Motorola byte ordering).</td>
 * </tr>
 * <tr>
 * <td>Offset 0x0E (14)</td>
 * <td>2 bytes</td>
 * <td>Entry Count read as unsigned short specifying the total number of MakerNote entries
 * contained.</td>
 * </tr>
 * <tr>
 * <td>Offset 0x10 onward</td>
 * <td>Variable</td>
 * <td>Flat 12-byte IFD entry blocks structured as:
 * <ul>
 * <li><strong>Tag ID:</strong> 2-byte unsigned short identifier.</li>
 * <li><strong>Field Type:</strong> 2-byte TIFF field type descriptor ({@link TifFieldType}).</li>
 * <li><strong>Count:</strong> 4-byte unsigned integer element count.</li>
 * <li><strong>Value/Offset:</strong> 4-byte field containing either inline data (if &le; 4 bytes)
 * or an absolute byte offset relative to the start of the MakerNote buffer ({@code 0x00}).</li>
 * </ul>
 * </td>
 * </tr>
 * </tbody>
 * </table>
 *
 * @author Trevor Maggs
 * @version 1.0
 */
public enum TagIFD_Apple implements Taggable
{
    MAKER_NOTE_VERSION(0x0001, "Maker Note Version"),
    AE_MATRIX(0x0002, "AE Matrix", TagHint.HINT_BYTE_STREAM),
    RUN_TIME(0x0003, "Run Time", TagHint.HINT_BYTE_STREAM),
    AE_STABLE(0x0004, "AE Stable"),
    AE_TARGET(0x0005, "AE Target"),
    AE_AVERAGE(0x0006, "AE Average"),
    AF_STABLE(0x0007, "AF Stable"),
    ACCELERATION_VECTOR(0x0008, "Acceleration Vector"),
    HDR_IMAGE_TYPE(0x000A, "HDR Image Type"),
    BURST_UUID(0x000B, "Burst UUID"),
    FOCUS_DISTANCE_RANGE(0x000C, "Focus Distance Range"),
    OIS_MODE(0x000F, "OIS Mode"),
    CONTENT_IDENTIFIER(0x0011, "Content Identifier"),
    IMAGE_CAPTURE_TYPE(0x0014, "Image Capture Type"),
    IMAGE_UNIQUE_ID(0x0015, "Image Unique ID"),
    LIVE_PHOTO_VIDEO_INDEX(0x0017, "Live PhotoVideo Index"),
    IMAGE_PROCESSING_FLAGS(0x0019, "Image Processing Flags"),
    QUALITY_HINT(0x001A, "Quality Hint"),
    LUMINANCE_NOISE_AMPLITUDE(0x001D, "Luminance Noise Amplitude"),
    PHOTOS_APP_FEATURE_FLAGS(0x001F, "Photos AppFeature Flags"),
    IMAGE_CAPTURE_REQUEST_ID(0x0020, "Image Capture Request ID"),
    HDR_HEADROOM(0x0021, "HDR Headroom"),
    AF_PERFORMANCE(0x0023, "AF Performance"),
    SCENE_FLAGS(0x0025, "Scene Flags"),
    SIGNAL_TO_NOISE_RATIO_TYPE(0x0026, "Signal To Noise Ratio Type"),
    SIGNAL_TO_NOISE_RATIO(0x0027, "Signal To Noise Ratio"),
    PHOTO_IDENTIFIER(0x002B, "Photo Identifier"),
    COLOR_TEMPERATURE(0x002D, "Color Temperature"),
    CAMERA_TYPE(0x002E, "Camera Type"),
    FOCUS_POSITION(0x002F, "Focus Position"),
    HDR_GAIN(0x0030, "HDR Gain"),
    AF_MEASURED_DEPTH(0x0038, "AF Measured Depth"),
    AF_CONFIDENCE(0x003D, "AF Confidence"),
    COLOR_CORRECTION_MATRIX(0x003E, "Color Correction Matrix", TagHint.HINT_BYTE_STREAM),
    GREEN_GHOST_MITIGATION_STATUS(0x003F, "Green Ghost Mitigation Status"),
    SEMANTIC_STYLE(0x0040, "Semantic Style", TagHint.HINT_BYTE_STREAM),
    SEMANTIC_STYLE_RENDERING_VERSION(0x0041, "Semantic Style RenderingVer"),
    SEMANTIC_STYLE_PRESET(0x0042, "Semantic Style Preset");

    private final int numID;
    private final TagHint hint;
    private final String desc;

    private TagIFD_Apple(int id, String desc)
    {
        this(id, desc, TagHint.HINT_DEFAULT);
    }

    private TagIFD_Apple(int id, String desc, TagHint clue)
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

    /**
     * Translates the supplied raw unpacked value into a formatted string, closely matching
     * ExifTool's output for the tags that have a defined conversion. A tag without one is formatted
     * by the default translator, using this tag's {@link TagHint}.
     *
     * @param rawData
     *        the raw extracted object data for the tag, which may be {@code null}
     * @return the formatted string representation of the value, or an empty string if there is no
     *         value
     */
    @Override
    public String translate(Object rawData)
    {
        switch (this)
        {
            case AE_STABLE:
            case AF_STABLE:
                rawData = translateYesNo(rawData);
            break;

            case ACCELERATION_VECTOR:
            case HDR_HEADROOM:
            case SIGNAL_TO_NOISE_RATIO:
            case HDR_GAIN:
            case LUMINANCE_NOISE_AMPLITUDE:
                rawData = translateRational(rawData);
            break;

            case FOCUS_DISTANCE_RANGE:
                if (rawData instanceof RationalNumber[])
                {
                    RationalNumber[] arr = (RationalNumber[]) rawData;

                    if (arr.length >= 2 && arr[0] != null && arr[1] != null)
                    {
                        rawData = String.format(Locale.ROOT, "%.02f - %.02f m", arr[0].doubleValue(), arr[1].doubleValue());
                    }
                }
            break;

            case IMAGE_CAPTURE_TYPE:
                rawData = translateImageCaptureType(rawData);
            break;

            case IMAGE_PROCESSING_FLAGS:
            case SCENE_FLAGS:
                rawData = translateBitmask(rawData);
            break;

            case AF_PERFORMANCE:
                rawData = translateAFPerformance(rawData);
            break;

            case CAMERA_TYPE:
                rawData = translateCameraType(rawData);
            break;

            default:
                return Taggable.super.translate(rawData);
        }

        return TagValueTranslator.toStringValue(rawData, getHint());
    }

    /**
     * Expands this tag into the lines to display. Most tags yield a single line. {@code RunTime}
     * packs several values into one binary property list, so it yields one line for each of
     * RunTimeFlags, RunTimeValue, RunTimeScale and RunTimeEpoch, followed by a derived duration. If
     * the property list cannot be decoded, the tag falls back to a single line.
     *
     * @param entry
     *        the entry holding this tag's data
     * @return an insertion-ordered map of display name to formatted value
     */
    @Override
    public Map<String, String> expand(EntryIFD entry)
    {
        if (this == RUN_TIME)
        {
            AppleRunTime runTime = AppleRunTime.parse(entry.getByteArray());

            if (runTime != null)
            {
                return runTime.toMap();
            }
        }

        return Taggable.super.expand(entry);
    }

    /**
     * Returns the Apple MakerNote tag associated with the specified ID.
     *
     * @param tagID
     *        the numeric tag identifier
     * @return the matching tag, or a {@link TagIFD_Unknown} if the ID is not defined
     */
    public static Taggable getTag(int tagID)
    {
        for (TagIFD_Apple tag : values())
        {
            if (tag.numID == tagID)
            {
                return tag;
            }
        }

        return new TagIFD_Unknown(tagID, DirectoryIdentifier.EXIF_DIRECTORY_MAKER_NOTES);
    }

    /**
     * Translates auto-exposure and auto-focus stability codes. 0 is shown as {@code No} and 1 as
     * {@code Yes}.
     *
     * @param rawData
     *        the raw stability indicator
     * @return {@code No} or {@code Yes}, or the original value if it is any other number or is
     *         not numeric
     */
    private static Object translateYesNo(Object rawData)
    {
        if (rawData instanceof Number)
        {
            long v = ((Number) rawData).longValue();

            if (v == 0)
            {
                return "No";
            }

            if (v == 1)
            {
                return "Yes";
            }
        }

        return rawData;
    }

    /**
     * Translates image capture type codes into capture mode labels: 1 is ProRAW, 2 is Portrait, 10
     * is Photo, 11 is Manual Focus and 12 is Scene.
     *
     * @param rawData
     *        the raw image capture type value
     * @return the capture mode label, or the number as text if it is not one of the known codes
     */
    private String translateImageCaptureType(Object rawData)
    {
        String value = null;

        if (rawData instanceof Number)
        {
            int val = ((Number) rawData).intValue();

            switch (val)
            {
                case 1:
                    value = "ProRAW";
                break;

                case 2:
                    value = "Portrait";
                break;

                case 10:
                    value = "Photo";
                break;

                case 11:
                    value = "Manual Focus";
                break;

                case 12:
                    value = "Scene";
                break;

                default:
                    value = String.valueOf(val);
            }
        }

        return value;
    }

    /**
     * Unpacks a bitmask into a comma-separated list of the set bit positions in square brackets,
     * for example {@code [1], [16]}. Bits are numbered from 0, and no bit names are defined for
     * these tags.
     *
     * @param rawData
     *        the raw bitmask value
     * @return the list of set bits, {@code (none)} if no bit is set, or the original value if it is
     *         not numeric
     */
    private static Object translateBitmask(Object rawData)
    {
        if (rawData instanceof Number)
        {
            long flags = ((Number) rawData).longValue();
            StringBuilder sb = new StringBuilder();

            for (int i = 0; i < 32; i++)
            {
                if ((flags & (1L << i)) != 0)
                {
                    if (sb.length() > 0)
                    {
                        sb.append(", ");
                    }

                    sb.append('[').append(i).append(']');
                }
            }

            return (sb.length() == 0 ? "(none)" : sb.toString());
        }

        return rawData;
    }

    /**
     * Decodes the Apple AFPerformance value, which consists of two 32-bit integers. The first is
     * shown as is. The second is split into its top 4 bits and its lower 28 bits, giving three
     * numbers separated by spaces. The split follows the conversion defined for this tag in
     * ExifTool.
     *
     * @param rawData
     *        the raw value, an array of two integers
     * @return the three numbers as text, or the original value if it cannot be decoded
     */
    private Object translateAFPerformance(Object rawData)
    {
        if (rawData instanceof int[])
        {
            int[] arr = (int[]) rawData;

            if (arr.length >= 2)
            {
                int val1 = arr[0];
                int sub1 = (arr[1] >> 28) & 0x0F;
                int sub2 = arr[1] & 0x0FFFFFFF; // Aligned with ExifTool's 28-bit mask

                rawData = val1 + " " + sub1 + " " + sub2;
            }
        }

        return rawData;
    }

    /**
     * Translates camera type codes into labels: 0 is Back Wide Angle, 1 is Back Normal and 6 is
     * Front.
     *
     * @param rawData
     *        the raw camera type value
     * @return the camera label, or the number as text if it is not one of the known codes
     */
    private String translateCameraType(Object rawData)
    {
        String value = null;

        if (rawData instanceof Number)
        {
            int val = ((Number) rawData).intValue();

            switch (val)
            {
                case 0:
                    return "Back Wide Angle";

                case 1:
                    return "Back Normal";

                case 6:
                    return "Front";

                default:
                    return String.valueOf(val);
            }
        }

        return value;
    }

    /**
     * Formats rational values with at most 10 significant digits and no trailing zeros, which is
     * how ExifTool displays them (for example {@code 1.568873048}, or {@code 0} for zero).
     *
     * @param rawData
     *        a single {@link RationalNumber} or an array of them
     * @return the formatted value, with array elements separated by spaces, or the original value
     *         if it is not rational
     */
    private static Object translateRational(Object rawData)
    {
        if (rawData instanceof RationalNumber)
        {
            return ((RationalNumber) rawData).toSignificantString(10);
        }

        if (rawData instanceof RationalNumber[])
        {
            StringBuilder sb = new StringBuilder();

            for (RationalNumber r : (RationalNumber[]) rawData)
            {
                if (sb.length() > 0)
                {
                    sb.append(' ');
                }

                sb.append(r == null ? "0" : r.toSignificantString(10));
            }

            return sb.toString();
        }

        return rawData;
    }
}