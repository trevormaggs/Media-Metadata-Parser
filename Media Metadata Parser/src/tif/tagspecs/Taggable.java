package tif.tagspecs;

import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import tif.DirectoryIFD.EntryIFD;
import tif.DirectoryIdentifier;
import tif.RationalNumber;
import tif.TagHint;
import tif.TagValueTranslator;
import util.SmartDateParser;

public interface Taggable
{
    String COLUMN_FORMAT = "%-16s%-32s: %s%n";

    /**
     * @return the 16-bit numerical Tag ID (e.g., 0x0100 for ImageWidth)
     */
    int getNumberID();

    /**
     * @return the expected data type or format hint for this tag
     */
    TagHint getHint();

    /**
     * @return the IFD where this tag is valid
     */
    DirectoryIdentifier getDirectoryType();

    /**
     * @return a human-readable name or description of the tag
     */
    String getDescription();

    /**
     * @return true if this represents a tag not explicitly defined in the specification
     */
    default boolean isUnknown()
    {
        return false;
    }

    /**
     * Converts a raw tag value into a display string. When the tag hint is {@code HINT_DATE} and
     * the value is not blank, it is converted to a localised date/time string, or returned as the
     * trimmed raw string if parsing fails or yields {@code null}.
     *
     * @param val
     *        the value to convert
     * @return a formatted string representation of the value, the trimmed raw date string on parse
     *         failure, or an empty string if the value is {@code null}
     */
    default String translate(Object val)
    {
        if (val != null)
        {
            String raw = String.valueOf(val).trim();

            if (val instanceof String && !raw.isEmpty() && getHint() == TagHint.HINT_DATE)
            {
                try
                {
                    String dt = SmartDateParser.convertToLocalisedDateTime((String) val, Locale.getDefault());
                    return (dt == null ? raw : dt);
                }

                catch (DateTimeParseException exc)
                {
                    return raw;
                }
            }

            return TagValueTranslator.toStringValue(val, getHint());
        }

        return "";
    }

    /**
     * Expands this tag into one or more name/value pairs for display. Most tags yield a single
     * pair. A tag that packs several values into one entry (for example Apple RunTime) overrides
     * it.
     *
     * @param entry
     *        the entry holding the tag's data
     * @return an insertion-ordered map of display name to formatted value
     */
    default Map<String, String> expand(EntryIFD entry)
    {
        Map<String, String> map = new LinkedHashMap<>();
        map.put(getDescription(), translate(entry.getData()));

        return map;
    }

    /**
     * Extracts the first numeric value from a metadata payload.
     *
     * <p>
     * Supports numeric wrapper types and primitive numeric arrays. Unsigned byte and short values
     * are widened to preserve their full range. If the value cannot be converted, {@code -1} is
     * returned.
     * </p>
     *
     * @param val
     *        the value to evaluate
     * @return the converted integer value, or {@code -1} if unavailable
     */
    static int convertToInt(Object val)
    {
        if (val == null)
        {
            return -1;
        }

        if (val instanceof Number)
        {
            if (val instanceof Byte)
            {
                // Preserve unsigned byte range
                return ((Byte) val).intValue() & 0xFF;
            }

            return ((Number) val).intValue();
        }

        if (val instanceof byte[] && ((byte[]) val).length > 0)
        {
            return ((byte[]) val)[0] & 0xFF;
        }

        if (val instanceof short[] && ((short[]) val).length > 0)
        {
            return ((short[]) val)[0] & 0xFFFF;
        }

        if (val instanceof int[] && ((int[]) val).length > 0)
        {
            return ((int[]) val)[0];
        }

        if (val instanceof long[] && ((long[]) val).length > 0)
        {
            return (int) ((long[]) val)[0];
        }

        return -1;
    }

    /**
     * Formats rational values with at most 10 significant digits and no trailing zeros, which is
     * how ExifTool displays them (for example {@code 1.568873048}, or {@code 0} for zero).
     *
     * @param val
     *        a single {@link RationalNumber} or an array of them
     * @return the formatted value, with array elements separated by spaces, or the original value
     *         if it is not rational
     */
    static String translateRational(Object val)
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

    static String translateVersion(Object val)
    {
        if (val instanceof int[])
        {
            int[] ver = (int[]) val;

            if (ver.length >= 4)
            {
                return String.format("%d.%d.%d.%d", ver[0], ver[1], ver[2], ver[3]);
            }
        }

        return String.valueOf(val);
    }

    /**
     * Translates standard resolution units shared between baseline TIFF and EXIF focal plane
     * configurations.
     *
     * <p>
     * This utility is shared by {@code IFD_RESOLUTION_UNIT} (0x0128) in baseline directories, as
     * well as {@code EXIF_FOCAL_PLANE_RESOLUTION_UNIT} (0xA210) within EXIF metadata
     * sub-directories.
     * </p>
     *
     * @param val
     *        the raw unit tag value container
     * @return the human-readable unit string, or a default fallback if unmapped
     */
    static String translateResolutionUnit(Object val)
    {
        switch (Taggable.convertToInt(val))
        {
            case 1:
                return "None";

            case 2:
                return "inch";

            case 3:
                return "cm";

            case 4:
                return "mm";

            case 5:
                return "um";

            default:
                return String.valueOf(val).trim();
        }
    }

    /**
     * Translates a standard light source or calibration illuminant code into a human-readable
     * string.
     *
     * <p>
     * This utility is also shared by {@code EXIF_LIGHT_SOURCE}, which indicates the specific
     * capture white balance setting, as well as the DNG {@code IFD_CALIBRATION_ILLUMINANT1} through
     * to {@code IFD_CALIBRATION_ILLUMINANT4} tags, which define the reference lighting environments
     * used for factory sensor color profiling.
     * </p>
     *
     * @param val
     *        the raw metadata value
     * @return the translated description, or the raw value if the code is unknown
     */
    static String translateLightSource(Object val)
    {
        switch (Taggable.convertToInt(val))
        {
            case 0:
                return "Unknown";

            case 1:
                return "Daylight";

            case 2:
                return "Fluorescent";

            case 3:
                return "Tungsten (Incandescent)";

            case 4:
                return "Flash";

            case 9:
                return "Fine Weather";

            case 10:
                return "Cloudy";

            case 11:
                return "Shade";

            case 12:
                return "Daylight Fluorescent (D 5700 - 7100K)";

            case 13:
                return "Day White Fluorescent (N 4600 - 5400K)";

            case 14:
                return "Cool White Fluorescent (W 3900 - 4500K)";

            case 15:
                return "White Fluorescent (WW 3200 - 3700K)";

            case 17:
                return "Standard Light A";

            case 18:
                return "Standard Light B";

            case 19:
                return "Standard Light C";

            case 20:
                return "D55";

            case 21:
                return "D65";

            case 22:
                return "D75";

            case 23:
                return "D50";

            case 24:
                return "ISO Studio Tungsten";

            case 25:
                return "Camera view finder flash";

            case 255:
                return "Other";

            default:
                return String.valueOf(val).trim();
        }
    }
}