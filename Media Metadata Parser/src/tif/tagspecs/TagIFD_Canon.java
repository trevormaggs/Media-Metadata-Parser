package tif.tagspecs;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import common.ByteValueConverter;
import tif.DirectoryIFD.EntryIFD;
import tif.DirectoryIdentifier;
import tif.TagHint;
import tif.TagValueTranslator;
import tif.makernote.Canon.CanonAfInfo;
import tif.makernote.Canon.CanonAfInfo2;
import tif.makernote.Canon.CanonCameraSettings;
import tif.makernote.Canon.CanonColorData;
import tif.makernote.Canon.CanonFileInfo;
import tif.makernote.Canon.CanonMeasuredColor;
import tif.makernote.Canon.CanonProcessingInfo;
import tif.makernote.Canon.CanonSensorInfo;
import tif.makernote.Canon.CanonShotInfo;

/**
 * Tag definitions for the Canon MakerNote ({@code EXIF_MAKER_NOTE} via tag {@code 0x927C}).
 *
 * <p>
 * Display names follow descriptive labels aligned with ExifTool ({@code Canon.pm}). Tag IDs not
 * listed here resolve as {@link TagIFD_Unknown}. Multi-value {@code SHORT} arrays such as
 * Camera Settings and Shot Info can be expanded into separate entries via {@link #expand}.
 * </p>
 *
 * <p>
 * Several decoding algorithms, APEX/EV conversions, sentinel rules, and value lookup tables in
 * this class follow Phil Harvey's ExifTool Perl implementation ({@code Canon.pm}).
 * </p>
 *
 * @author Trevor Maggs
 * @version 1.0
 */
public enum TagIFD_Canon implements Taggable
{
    CAMERA_SETTINGS(0x0001, "Camera Settings"),
    FOCAL_LENGTH(0x0002, "Focal Length"),
    SHOT_INFO(0x0004, "Shot Info"),
    IMAGE_TYPE(0x0006, "Image Type", TagHint.HINT_STRING),
    FIRMWARE_VERSION(0x0007, "Canon Firmware Version", TagHint.HINT_STRING),
    IMAGE_NUMBER(0x0008, "Image Number", TagHint.HINT_INTEGER),
    OWNER_NAME(0x0009, "Owner Name", TagHint.HINT_STRING),
    SERIAL_NUMBER(0x000C, "Serial Number", TagHint.HINT_INTEGER),
    CAMERA_INFO(0x000D, "Camera Info", TagHint.HINT_BYTE_STREAM),
    CUSTOM_FUNCTIONS(0x000F, "Custom Functions", TagHint.HINT_BYTE_STREAM),
    MODEL_ID(0x0010, "Canon Model ID", TagHint.HINT_INTEGER),
    AF_INFO(0x0012, "AF Info"), // -> CanonAfInfo
    AF_INFO2(0x0026, "AF Info 2"), // -> CanonAfInfo2
    FILE_INFO(0x0093, "File Info"),
    LENS_MODEL(0x0095, "Lens Model", TagHint.HINT_STRING),
    PROCESSING_INFO(0x00A0, "Processing Info"),
    MEASURED_COLOR(0x00AA, "Measured Color"),
    SENSOR_INFO(0x00E0, "Sensor Info"),
    COLOR_DATA(0x4001, "Color Data", TagHint.HINT_BYTE_STREAM);

    private static final Properties MODEL_ID_PROPS;
    private static final Map<Integer, TagIFD_Canon> TAG_MAP = new HashMap<>();

    static
    {
        for (TagIFD_Canon tag : values())
        {
            TAG_MAP.put(tag.numID, tag);
        }

        MODEL_ID_PROPS = loadPropertiesModelID("/tif/makernote/Canon/canon_model_ids.properties");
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
     * Resolves a numeric tag ID to a {@link TagIFD_Canon} constant, or wraps unknown IDs in a
     * {@link TagIFD_Unknown} instance.
     *
     * @param tagID
     *        the 16-bit tag identifier to look up
     * @return a matching {@link TagIFD_Canon} or a {@link TagIFD_Unknown} fallback
     */
    public static Taggable getTag(int tagID)
    {
        TagIFD_Canon tag = TAG_MAP.get(tagID);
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
                case SERIAL_NUMBER:
                    return translateSerialNumber(val);

                case MODEL_ID:
                    return translateModelID(val);

                case IMAGE_NUMBER:
                    long[] values = TagValueTranslator.toLongArray(val);

                    if (values != null && values.length > 0)
                    {
                        return Long.toUnsignedString(values[0] & 0xFFFFFFFFL);
                    }

                    return String.valueOf(val);

                default:
                    return Taggable.super.translate(val);
            }
        }

        return "";
    }

    /**
     * Expands a single dataset into multiple Canon MakerNote entries of individual key-value pairs
     * using {@code LITTLE_ENDIAN} by default.
     * 
     * @param entry
     *        the IFD entry to expand
     * @return a map of decoded sub-fields
     */
    @Override
    public Map<String, String> expand(EntryIFD entry)
    {
        return expand(entry, ByteOrder.LITTLE_ENDIAN, null);
    }

    /**
     * Expands a single dataset into multiple entries of individual key-value pairs.
     *
     * @param entry
     *        the IFD entry to expand
     * @param order
     *        the byte order of the enclosing MakerNote/TIFF structure or defaults to
     *        {@code LITTLE_ENDIAN} when the input is {@code null}
     * @param cameraModel
     *        an optional camera model string decoded from the {@code IFD0} directory to support
     *        certain sub-fields such as legacy {@code ShotInfo} exposure scaling, or {@code null}
     *        if unavailable
     * @return a map of decoded sub-fields
     */
    public Map<String, String> expand(EntryIFD entry, ByteOrder order, String cameraModel)
    {
        Map<String, String> map = null;
        ByteOrder actualOrder = (order != null ? order : ByteOrder.LITTLE_ENDIAN);

        if (entry != null)
        {
            if (this == CAMERA_SETTINGS)
            {
                CanonCameraSettings settings = CanonCameraSettings.parse(entry.getByteArray(), actualOrder);

                if (settings != null)
                {
                    map = settings.toMap();
                }
            }

            else if (this == FOCAL_LENGTH)
            {
                map = translateFocalLength(entry.getByteArray(), actualOrder);
            }

            else if (this == SHOT_INFO)
            {
                CanonShotInfo shotInfo = CanonShotInfo.parse(entry.getByteArray(), actualOrder, cameraModel);

                if (shotInfo != null)
                {
                    map = shotInfo.toMap();
                }
            }

            else if (this == CAMERA_INFO)
            {
                byte[] bytes = entry.getByteArray();
                Integer sharpness = extractPictureStyleSharpness(bytes, actualOrder);

                if (sharpness != null)
                {
                    map = new LinkedHashMap<>();
                    map.put("Sharpness", String.valueOf(sharpness));
                }
            }

            else if (this == AF_INFO)
            {
                CanonAfInfo afInfo = CanonAfInfo.parse(entry.getByteArray(), actualOrder);

                if (afInfo != null)
                {
                    map = afInfo.toMap();
                }
            }

            else if (this == AF_INFO2)
            {
                CanonAfInfo2 afInfo2 = CanonAfInfo2.parse(entry.getByteArray(), actualOrder);

                if (afInfo2 != null)
                {
                    map = afInfo2.toMap();
                }
            }

            else if (this == FILE_INFO)
            {
                CanonFileInfo fileInfo = CanonFileInfo.parse(entry.getByteArray(), actualOrder);

                if (fileInfo != null)
                {
                    map = fileInfo.toMap();
                }
            }

            else if (this == PROCESSING_INFO)
            {
                CanonProcessingInfo colourData = CanonProcessingInfo.parse(entry.getByteArray(), actualOrder);

                if (colourData != null)
                {
                    map = colourData.toMap();
                }
            }

            else if (this == MEASURED_COLOR)
            {
                CanonMeasuredColor colourData = CanonMeasuredColor.parse(entry.getByteArray(), actualOrder);

                if (colourData != null)
                {
                    map = colourData.toMap();
                }
            }

            else if (this == SENSOR_INFO)
            {
                CanonSensorInfo colourData = CanonSensorInfo.parse(entry.getByteArray(), actualOrder);

                if (colourData != null)
                {
                    map = colourData.toMap();
                }
            }

            else if (this == COLOR_DATA)
            {
                CanonColorData colourData = CanonColorData.parse(entry.getByteArray(), actualOrder);

                if (colourData != null)
                {
                    map = colourData.toMap();
                }
            }
        }

        return (map == null || map.isEmpty() ? Taggable.super.expand(entry) : map);
    }

    /**
     * Formats a non-zero numeric camera serial number as an unsigned 32-bit decimal string, falling
     * back when the value is unset ({@code 0} or {@code 0xFFFFFFFF}).
     *
     * @param val
     *        the raw serial number value
     * @return unsigned decimal serial number string, or fallback string representation
     */
    private static String translateSerialNumber(Object val)
    {
        long[] values = TagValueTranslator.toLongArray(val);

        if (values != null && values.length > 0)
        {
            long unsigned = values[0] & 0xFFFFFFFFL;

            if (unsigned > 0L && unsigned != 0xFFFFFFFFL)
            {
                return Long.toUnsignedString(unsigned);
            }
        }

        return (val == null ? "" : String.valueOf(val));
    }

    /**
     * Translates a numeric Canon model identifier into its camera model name, stripping any
     * trailing {@code #} comment from the configured property value.
     *
     * @param val
     *        raw model ID value
     * @return camera model name, or {@code Unknown (0x...)} if unmapped or blank after cleanup
     */
    private static String translateModelID(Object val)
    {
        long[] values = TagValueTranslator.toLongArray(val);

        if (values != null && values.length > 0)
        {
            long id = values[0] & 0xFFFFFFFFL;
            String keyLower = String.format(Locale.ROOT, "0x%x", id);
            String keyUpper = String.format(Locale.ROOT, "0x%08X", id);
            String name = MODEL_ID_PROPS.getProperty(keyLower, MODEL_ID_PROPS.getProperty(keyUpper));

            if (name != null)
            {
                int commentIdx = name.indexOf('#');
                String cleaned = (commentIdx >= 0 ? name.substring(0, commentIdx) : name).trim();

                if (!cleaned.isEmpty())
                {
                    return cleaned;
                }
            }

            return String.format(Locale.ROOT, "Unknown (0x%08X)", id);
        }

        return (val == null ? "" : String.valueOf(val));
    }

    /* Expanded elements */

    /**
     * Expands the Canon {@code FocalLength} ({@code 0x0002}) {@code SHORT} array into focal length
     * and focal-plane fields.
     *
     * @param data
     *        raw {@code FocalLength} byte buffer
     * @param order
     *        byte order of the enclosing MakerNote
     * @return an ordered map of decoded focal-length fields
     */
    private static Map<String, String> translateFocalLength(byte[] data, ByteOrder order)
    {
        Map<String, String> map = new LinkedHashMap<>();

        if (data != null && data.length >= 2 && data.length % 2 == 0)
        {
            int[] u16 = ByteValueConverter.toUnsignedShortArray(data, order);

            if (u16.length > 1)
            {
                map.put("Focal Length", u16[1] + " mm");
            }

            if (u16.length > 2)
            {
                map.put("Focal Plane X Unknown", String.valueOf(u16[2]));
            }

            if (u16.length > 3)
            {
                map.put("Focal Plane Y Unknown", String.valueOf(u16[3]));
            }
        }

        return map;
    }

    private static Integer extractPictureStyleSharpness(byte[] cameraInfo, ByteOrder order)
    {
        final int psiBase = 0x03B6;
        final int pictureStyleOffset = 0x00FA;
        final int minRequired = psiBase + 0x00E0 + 4;

        if (cameraInfo == null || cameraInfo.length < minRequired || cameraInfo.length <= pictureStyleOffset)
        {
            return null;
        }

        int pictureStyleCode = cameraInfo[pictureStyleOffset] & 0xFF;
        int relOffset;

        switch (pictureStyleCode)
        {
            case 0x81:
                relOffset = 0x0004;
            break;

            case 0x82:
                relOffset = 0x001C;
            break;

            case 0x83:
                relOffset = 0x0034;
            break;

            case 0x84:
                relOffset = 0x004C;
            break;

            case 0x85:
                relOffset = 0x0064;
            break;

            case 0x86:
                relOffset = 0x007C;
            break;

            case 0x87:
                relOffset = 0x0094;
            break;

            case 0x21:
            case 0x41:
                relOffset = 0x00AC;
            break;

            case 0x22:
            case 0x42:
                relOffset = 0x00C4;
            break;

            case 0x23:
            case 0x43:
                relOffset = 0x00DC;
            break;

            default:
                return null;
        }

        int pos = psiBase + relOffset;

        if (pos < 0 || pos + 4 > cameraInfo.length)
        {
            return null;
        }

        ByteBuffer buf = ByteBuffer.wrap(cameraInfo).order(order != null ? order : ByteOrder.LITTLE_ENDIAN);
        int value = buf.getInt(pos);

        if (value == 0x7FFF || value == 0xDEADBEEF || value == (int) 0xDEADBEEF)
        {
            return null;
        }

        return Integer.valueOf(value);
    }

    /**
     * Loads the Canon model ID lookup table from a UTF-8 classpath properties resource file.
     *
     * @param resourcePath
     *        absolute classpath resource path passed to {@link Class#getResourceAsStream(String)}
     * @return loaded {@link Properties} instance, or an empty instance if missing or unreadable
     */
    private static Properties loadPropertiesModelID(String resourcePath)
    {
        Properties props = new Properties();

        try (InputStream res = TagIFD_Canon.class.getResourceAsStream(resourcePath))
        {
            if (res != null)
            {
                try (InputStreamReader reader = new InputStreamReader(res, StandardCharsets.UTF_8))
                {
                    props.load(reader);
                }
            }
        }

        catch (IOException exc)
        {
            // Just pass through translateModelID takes care of falling back
        }

        return props;
    }
}