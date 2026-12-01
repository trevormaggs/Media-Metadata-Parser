package tif.tagspecs;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import tif.DirectoryIdentifier;
import tif.RationalNumber;
import tif.TagHint;
import tif.TagValueTranslator;

public enum TagIFD_Apple implements Taggable
{
    MAKER_NOTE_VERSION(0x0001, "MakerNoteVersion"),
    AE_MATRIX(0x0002, "AEMatrix"),
    RUN_TIME(0x0003, "RunTime"),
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
    COLOR_CORRECTION_MATRIX(0x003E, "ColorCorrectionMatrix"),
    GREEN_GHOST_MITIGATION_STATUS(0x003F, "GreenGhostMitigationStatus"),
    SEMANTIC_STYLE(0x0040, "SemanticStyle"),
    SEMANTIC_STYLE_RENDERING_VERSION(0x0041, "SemanticStyleRenderingVer"),
    SEMANTIC_STYLE_PRESET(0x0042, "SemanticStylePreset");

    private final int numID;
    private final String desc;

    private TagIFD_Apple(int id, String desc)
    {
        this.numID = id;
        this.desc = desc;
    }

    @Override
    public int getNumberID()
    {
        return numID;
    }

    @Override
    public TagHint getHint()
    {
        return TagHint.HINT_DEFAULT;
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
            case AE_MATRIX:
                if (rawData instanceof byte[])
                {
                    rawData = String.format("Binary Data (%d bytes)", ((byte[]) rawData).length);
                }
            break;

            case AE_STABLE:
            case AF_STABLE:
                rawData = translateAStable(rawData);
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
                rawData = translateImageProcessingFlags(rawData);
            break;

            case AF_PERFORMANCE:
                rawData = translateAFPerformance(rawData);
            break;

            case SCENE_FLAGS:
                rawData = translateSceneFlags(rawData);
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
    private String translateAStable(Object rawData)
    {
        String value = rawData.toString();

        if (rawData instanceof Number)
        {
            value = (((Number) rawData).longValue() == 1 ? "Yes" : "No");
        }

        return value;
    }

    /**
     * Translates numeric image capture type codes into descriptive capture mode labels
     * (e.g., ProRAW, Portrait, Photo).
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

    /**
     * Unpacks a raw integer bitmask into a comma-separated list of active bit indices
     * enclosed in square brackets (e.g., {@code [1], [16]}), matching ExifTool behavior.
     *
     * @param rawData
     *        the raw numeric bitmask value
     * @return a comma-separated string of bracketed active bit indices, or "0" if none set
     */
    private String translateImageProcessingFlags(Object rawData)
    {
        if (rawData instanceof Number)
        {
            long flags = ((Number) rawData).longValue();
            List<String> activeFlags = new ArrayList<>();

            // Loop through all 32 bit positions just like ExifTool's bitmask evaluator
            for (int i = 0; i < 32; i++)
            {
                if ((flags & (1L << i)) != 0)
                {
                    activeFlags.add("[" + i + "]");
                }
            }

            return activeFlags.isEmpty() ? "0" : String.join(", ", activeFlags);
        }

        return rawData != null ? rawData.toString() : null;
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
     * Translates SceneFlags bitmask values using 1-based indexing to match ExifTool's exact output
     * format.
     *
     * @param rawData
     *        the raw numeric SceneFlags value
     * @return a comma-separated string of 1-based bracketed active bit indices
     */
    private String translateSceneFlags(Object rawData)
    {
        if (rawData instanceof Number)
        {
            long flags = ((Number) rawData).longValue();
            List<String> activeFlags = new ArrayList<>();

            // ExifTool evaluates SceneFlags using 1-based bit indexing (i + 1)
            for (int i = 0; i < 32; i++)
            {
                if ((flags & (1L << i)) != 0)
                {
                    activeFlags.add("[" + (i + 1) + "]");
                }
            }

            return activeFlags.isEmpty() ? "0" : String.join(", ", activeFlags);
        }

        return rawData != null ? rawData.toString() : null;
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
}
