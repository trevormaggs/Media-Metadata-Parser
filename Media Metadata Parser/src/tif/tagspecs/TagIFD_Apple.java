package tif.tagspecs;

import java.util.Locale;
import java.util.Map;
import tif.DirectoryIFD.EntryIFD;
import tif.DirectoryIdentifier;
import tif.RationalNumber;
import tif.TagHint;
import tif.TagValueTranslator;
import tif.makernote.AppleRunTime;

public enum TagIFD_Apple implements Taggable
{
    MAKER_NOTE_VERSION(0x0001, "MakerNoteVersion"),
    AE_MATRIX(0x0002, "AEMatrix", TagHint.HINT_BYTE_STREAM),
    RUN_TIME(0x0003, "RunTime", TagHint.HINT_BYTE_STREAM),
    AE_STABLE(0x0004, "AEStable"),
    AE_TARGET(0x0005, "AETarget"),
    AE_AVERAGE(0x0006, "AEAverage"),
    AF_STABLE(0x0007, "AFStable"),
    ACCELERATION_VECTOR(0x0008, "AccelerationVector"),
    HDR_IMAGE_TYPE(0x000A, "HDRImageType"),
    BURST_UUID(0x000B, "BurstUUID"),
    FOCUS_DISTANCE_RANGE(0x000C, "FocusDistanceRange"),
    OIS_MODE(0x000F, "OISMode"),
    CONTENT_IDENTIFIER(0x0011, "ContentIdentifier"),
    IMAGE_CAPTURE_TYPE(0x0014, "ImageCaptureType"),
    IMAGE_UNIQUE_ID(0x0015, "ImageUniqueID"),
    LIVE_PHOTO_VIDEO_INDEX(0x0017, "LivePhotoVideoIndex"),
    IMAGE_PROCESSING_FLAGS(0x0019, "ImageProcessingFlags"),
    QUALITY_HINT(0x001A, "QualityHint"),
    LUMINANCE_NOISE_AMPLITUDE(0x001D, "LuminanceNoiseAmplitude"),
    PHOTOS_APP_FEATURE_FLAGS(0x001F, "PhotosAppFeatureFlags"),
    IMAGE_CAPTURE_REQUEST_ID(0x0020, "ImageCaptureRequestID"),
    HDR_HEADROOM(0x0021, "HDRHeadroom"),
    AF_PERFORMANCE(0x0023, "AFPerformance"),
    SCENE_FLAGS(0x0025, "SceneFlags"),
    SIGNAL_TO_NOISE_RATIO_TYPE(0x0026, "SignalToNoiseRatioType"),
    SIGNAL_TO_NOISE_RATIO(0x0027, "SignalToNoiseRatio"),
    PHOTO_IDENTIFIER(0x002B, "PhotoIdentifier"),
    COLOR_TEMPERATURE(0x002D, "ColorTemperature"),
    CAMERA_TYPE(0x002E, "CameraType"),
    FOCUS_POSITION(0x002F, "FocusPosition"),
    HDR_GAIN(0x0030, "HDRGain"),
    AF_MEASURED_DEPTH(0x0038, "AFMeasuredDepth"),
    AF_CONFIDENCE(0x003D, "AFConfidence"),
    COLOR_CORRECTION_MATRIX(0x003E, "ColorCorrectionMatrix", TagHint.HINT_BYTE_STREAM),
    GREEN_GHOST_MITIGATION_STATUS(0x003F, "GreenGhostMitigationStatus"),
    SEMANTIC_STYLE(0x0040, "SemanticStyle", TagHint.HINT_BYTE_STREAM),
    SEMANTIC_STYLE_RENDERING_VERSION(0x0041, "SemanticStyleRenderingVer"),
    SEMANTIC_STYLE_PRESET(0x0042, "SemanticStylePreset");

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
     * Translates the supplied raw unpacked value into a formatted string.
     *
     * @param rawData
     *        the raw extracted object data for the tag
     * @return the formatted string representation of the value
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
     * @return the matching tag, or {@code null} if the tag is not recognised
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
     * Translates auto-exposure or auto-focus stability numeric codes into "Yes" or "No" strings.
     *
     * @param rawData
     *        the raw stability indicator object
     * @return "Yes" if the value equals 1, "No" otherwise (or string representation if non-numeric)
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
     * Translates numeric image capture type codes into descriptive capture mode labels, such as
     * ProRAW, Portrait, Photo.
     *
     * @param rawData
     *        the raw image capture type numeric value
     * @return the descriptive capture type string, or the numeric value string if unrecognized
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
     * Decodes the Apple AFPerformance value into its constituent subfields, following the algorithm
     * implemented in Phil Harvey's ExifTool.
     *
     * <p>
     * The implementation is based on the corresponding Perl code in ExifTool'<a href=
     * "https://github.com/exiftool/exiftool/blob/master/lib/Image/ExifTool/Apple.pm">github.com/exiftool/exiftool/blob/master/lib/Image/ExifTool/Apple.pm</a>
     * </p>
     *
     * @param rawData
     *        the original data extracted from the MakerNote segment
     * @return a formatted string containing the unpacked subfield values,
     *         or the original value if it cannot be decoded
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
     * Translates camera type integer codes into descriptive lens or position labels
     * (e.g., Back Wide, Front, Back Ultra Wide).
     *
     * @param rawData
     *        the raw camera type numeric value
     * @return the descriptive camera position string, or the numeric value string if unrecognized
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