package tif.tagspecs;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import batch.MediaRecord;
import batch.MetadataInspectionEvent;
import tif.DirectoryIFD.EntryIFD;
import tif.DirectoryIdentifier;
import tif.RationalNumber;
import tif.TagHint;
import tif.TagValueTranslator;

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
    SEMANTIC_STYLE(0x0040, "SemanticStyle"),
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
            case AE_MATRIX:
            case RUN_TIME:
                rawData = translateBinary(rawData);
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

    private static Object translateBinary(Object rawData)
    {
        if (rawData instanceof byte[])
        {
            return String.format(Locale.ROOT, "Binary data (%d bytes)", ((byte[]) rawData).length);
        }

        return rawData;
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

    /**
     * Parses an Apple binary property list ({@code bplist00}) byte block, useful for decoding the
     * RunTime MakerNote tag (0x0003), extracting the object offset table and scanning integer
     * objects to identify RunTime components.
     *
     * <p>
     * The decoding approach is based on the binary property list processing implemented in Phil
     * Harvey's ExifTool. Also see the bplist layout in
     * <a href="https://newosxbook.com/bonus/bplist.pdf">newosxbook.com/bonus/bplist.pdf</a>
     * </p>
     *
     * @param block
     *        the raw binary property list byte array
     * @param record
     *        the target media record associated with the inspection batch
     * @param events
     *        the completed list of metadata inspection events to append to
     */
    private void processBinaryPropertyList(byte[] block, MediaRecord record, List<MetadataInspectionEvent> events)
    {
        final byte[] bplist = "bplist00".getBytes(StandardCharsets.UTF_8);
        long epoch = -1, flags = -1, timescale = -1, value = -1;
        boolean bpmagic = Arrays.equals(bplist, Arrays.copyOf(block, bplist.length));

        if (bpmagic && block.length >= bplist.length + 32)
        {
            int trailerOffset = block.length - 32;
            int offsetIntSize = block[trailerOffset + 6] & 0xFF;
            long numObjects = convertToLong(block, trailerOffset + 8, 8);
            long offsetTableOffset = convertToLong(block, trailerOffset + 24, 8);

            if ((offsetIntSize != 1 && offsetIntSize != 2 && offsetIntSize != 4 && offsetIntSize != 8)
                    || offsetTableOffset < 0
                    || offsetTableOffset > trailerOffset
                    || numObjects <= 0
                    || numObjects > Integer.MAX_VALUE
                    || numObjects > (trailerOffset - offsetTableOffset) / offsetIntSize)
            {
                events.add(new MetadataInspectionEvent(record, "Apple", "RunTime", String.format("Binary Data (%d bytes)", block.length)));
                return;
            }

            for (int i = 0; i < numObjects; i++)
            {
                long offset = convertToLong(block, (int) offsetTableOffset + (i * offsetIntSize), offsetIntSize);

                if (offset >= bplist.length && offset < offsetTableOffset && offset <= Integer.MAX_VALUE)
                {
                    int pos = (int) offset;
                    // Integer types: 0x10 (1 byte), 0x11 (2 bytes), 0x12 (4 bytes), 0x13 (8 bytes)
                    int marker = block[pos] & 0xFF;
                    int markerType = marker & 0xF0;

                    // 0x10 indicates Integer values only
                    if (markerType == 0x10)
                    {
                        int byteCount = 1 << (marker & 0x03);

                        if (pos + 1 <= block.length - byteCount)
                        {
                            long val = convertToLong(block, pos + 1, byteCount);

                            if (val == 1000000000L)
                            {
                                timescale = val;
                            }

                            else if (val == 0 && epoch == -1)
                            {
                                epoch = val;
                            }

                            else if ((val == 0 || val == 1) && flags == -1 && timescale != -1)
                            {
                                flags = val;
                            }

                            else if (val > 10000)
                            {
                                value = val;
                            }
                        }
                    }
                }
            }

            long valNum = (value != -1 ? value : 0L);
            long ts = (timescale != -1 ? timescale : 1000000000L);
            long flagNum = (flags != -1 ? flags : 1L);
            String flagDesc = translateRunTimeFlags((int) flagNum);
            long epochNum = (epoch != -1 ? epoch : 0L);
            double seconds = (double) valNum / ts;

            events.add(new MetadataInspectionEvent(record, "Apple", "RunTimeValue", valNum));
            events.add(new MetadataInspectionEvent(record, "Apple", "RunTimeScale", ts));
            events.add(new MetadataInspectionEvent(record, "Apple", "RunTimeFlags", flagDesc));
            events.add(new MetadataInspectionEvent(record, "Apple", "RunTimeEpoch", epochNum));
            events.add(new MetadataInspectionEvent(record, "Apple", "RunTime", String.format(Locale.ROOT, "%.3fs", seconds)));

            return;
        }

        events.add(new MetadataInspectionEvent(record, "Apple", "RunTime", String.format("Binary Data (%d bytes)", block.length)));
    }

    /**
     * Translates a numeric RunTime flag bitmask into a comma-separated description of active states
     * (e.g., Valid, Rounded, Infinity).
     *
     * @param flags
     *        the raw integer flag bitmask
     * @return a human-readable description of the active flag states
     */
    private String translateRunTimeFlags(int flags)
    {
        if (flags != 0)
        {
            List<String> flagName = new ArrayList<>();

            if ((flags & 0x01) != 0)
            {
                flagName.add("Valid");
            }

            if ((flags & 0x02) != 0)
            {
                flagName.add("Rounded");
            }

            if ((flags & 0x04) != 0)
            {
                flagName.add("+Infinity");
            }

            if ((flags & 0x08) != 0)
            {
                flagName.add("-Infinity");
            }

            if ((flags & 0x10) != 0)
            {
                flagName.add("Indefinite");
            }

            return (flagName.isEmpty() ? "Unknown (" + flags + ")" : String.join(", ", flagName));
        }

        return "Not Valid";
    }

    /**
     * Utility method to convert a specified byte slice from a source byte array into an unsigned
     * integer represented as a Java {@code long}.
     *
     * @param src
     *        the source byte array
     * @param offset
     *        the starting byte offset within the source array
     * @param length
     *        the number of bytes to read (1, 2, 4, or 8)
     * @return the converted integer value as a {@code long}
     */
    private static long convertToLong(byte[] src, int offset, int length)
    {
        long result = 0;

        for (int i = 0; i < length; i++)
        {
            if ((offset + i) < src.length)
            {
                result = (result << 8) | (src[offset + i] & 0xFF);
            }
        }

        return result;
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
}
