package tif.makernote.Canon;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.ByteOrder;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import common.ByteValueConverter;

/**
 * Decodes the Canon {@code ShotInfo} MakerNote value (tag {@code 0x0004}).
 *
 * <p>
 * Several decoding algorithms, APEX/EV conversions, sentinel rules, and value lookup tables in
 * this class are based on Phil Harvey's ExifTool Perl implementation ({@code Canon.pm}).
 * </p>
 *
 * @author Trevor Maggs
 * @version 1.0
 */
public final class CanonShotInfo
{
    private static final String[] WHITE_BALANCE = {
            "Auto", "Daylight", "Cloudy", "Tungsten", "Fluorescent", "Flash", "Custom", "Black & White",
            "Shade", "Manual Temperature (Kelvin)", "PC Set1", "PC Set2", "PC Set3", null,
            "Daylight Fluorescent", "Custom 1", "Custom 2", "Underwater", "Custom 3", "Custom 4",
            "PC Set4", "PC Set5", null, "Auto (ambience priority)"};

    private static final String[] AF_POINTS = {
            "None (MF)", "Right", "Center", "Center+Right",
            "Left", "Left+Right", "Left+Center", "All"};

    private final Map<String, String> fields;

    private CanonShotInfo(Map<String, String> fields)
    {
        this.fields = fields;
    }

    /**
     * Returns the decoded {@code ShotInfo} fields in insertion order.
     *
     * @return an ordered map of tag label to formatted value
     */
    public Map<String, String> toMap()
    {
        return new LinkedHashMap<>(fields);
    }

    private static boolean usesLegacyMake(String model)
    {
        String regex = "^.*\\b(?:20D|350D|REBEL XT|Kiss Digital N)\\b";
        return (model != null && !model.isEmpty() && model.matches(regex));
    }

    /**
     * Parses a raw Canon {@code ShotInfo} ({@code 0x0004}) byte array using the specified byte
     * order.
     *
     * @param data
     *        raw {@code ShotInfo} byte buffer
     * @param order
     *        byte order of the enclosing MakerNote; defaults to {@link ByteOrder#LITTLE_ENDIAN}
     * @return a decoded {@link CanonShotInfo} instance, or {@code null} if {@code data} is invalid
     */

    public static CanonShotInfo parse(byte[] data, ByteOrder order)
    {
        return parse(data, order, false);
    }

    public static CanonShotInfo parse(byte[] data, ByteOrder order, String cameraModel)
    {
        return parse(data, order, usesLegacyMake(cameraModel));
    }

    public static CanonShotInfo parse(byte[] data, ByteOrder order, boolean usesLegacyExposureTimeScale)
    {
        if (data == null || data.length < 2 || data.length % 2 != 0)
        {
            return null;
        }

        Map<String, String> map = new LinkedHashMap<>();
        ByteOrder effectiveOrder = (order != null ? order : ByteOrder.LITTLE_ENDIAN);
        short[] s16 = ByteValueConverter.toShortArray(data, effectiveOrder);
        int[] u16 = ByteValueConverter.toUnsignedShortArray(data, effectiveOrder);
        int n = u16.length;

        if (n > 1 && s16[1] != 0x7FFF)
        {
            long autoIso = Math.round(100.0 * Math.pow(2.0, s16[1] / 32.0));
            map.put("Auto ISO", String.valueOf(autoIso));
        }

        if (n > 2 && s16[2] != 0)
        {
            map.put("Base ISO", String.valueOf(Math.round(100.0 * Math.pow(2.0, s16[2] / 32.0) / 32.0)));
        }

        if (n > 3 && s16[3] != -32768)
        {
            map.put("Measured EV", String.format(Locale.ROOT, "%.2f", s16[3] / 32.0 + 5.0));
        }

        if (n > 4 && s16[4] > 0)
        {
            map.put("Target Aperture", formatAperture(s16[4]));
        }

        if (n > 5 && s16[5] != -32768)
        {
            map.put("Target Exposure Time", formatExposureTime(s16[5]));
        }

        if (n > 6)
        {
            map.put("Exposure Compensation", formatCanonEv(s16[6]));
        }

        if (n > 7)
        {
            map.put("White Balance", label(u16[7], 0, WHITE_BALANCE));
        }

        if (n > 8)
        {
            map.put("Slow Shutter", label(s16[8], -1, "n/a", "Off", "Night Scene", "On", "None"));
        }

        if (n > 9 && s16[9] != -1)
        {
            map.put("Shot Number In Continuous Burst", String.valueOf(s16[9]));
        }

        if (n > 10)
        {
            map.put("Optical Zoom Code", (s16[10] == 8 ? "n/a" : String.valueOf(s16[10])));
        }

        if (n > 12 && s16[12] > 0)
        {
            map.put("Camera Temperature", (s16[12] - 128) + " C");
        }

        if (n > 13 && s16[13] != -1)
        {
            BigDecimal gn = BigDecimal.valueOf(s16[13]).divide(BigDecimal.valueOf(32), 4, RoundingMode.HALF_UP);
            map.put("Flash Guide Number", plain(gn));
        }

        if (n > 14 && u16[14] != 0)
        {
            int idx = u16[14] - 0x3000;
            String val = (idx >= 0 && idx < AF_POINTS.length ? AF_POINTS[idx] : String.format(Locale.ROOT, "Unknown (0x%x)", u16[14] & 0xFFFF));

            map.put("AF Points In Focus", val);
        }

        if (n > 15)
        {
            map.put("Flash Exposure Compensation", formatCanonEv(s16[15]));
        }

        if (n > 16)
        {
            map.put("Auto Exposure Bracketing", label(s16[16], -1, "On", "Off", "On (shot 1)", "On (shot 2)", "On (shot 3)"));
        }

        if (n > 17)
        {
            map.put("AEB Bracket Value", formatCanonEv(s16[17]));
        }

        if (n > 18)
        {
            map.put("Control Mode", label(u16[18], 0, "n/a", "Camera Local Control", null, "Computer Remote Control"));
        }

        // Both distances are unsigned, and are shown only when the upper one is not zero
        if (n > 19 && u16[19] != 0)
        {
            map.put("Focus Distance Upper", focusDistance(u16[19]));

            if (n > 20)
            {
                map.put("Focus Distance Lower", focusDistance(u16[20]));
            }
        }

        if (n > 21 && s16[21] > 0)
        {
            map.put("F Number", formatAperture(s16[21]));
        }

        if (n > 22 && s16[22] != -32768)
        {
            // TODO: Currently suppressed because of inconsistency between Target Exposure Time and
            // Exposure Time. Need more testing later to achieve legacy-body verification,
            // including EOS 350D, EOS 20D

            // map.put("Exposure Time", formatExposureTime(s16[22], usesLegacyExposureTimeScale));
        }

        if (n > 23 && s16[23] != 0)
        {
            BigDecimal ev2 = BigDecimal.valueOf(s16[23]).divide(BigDecimal.valueOf(8), 4, RoundingMode.HALF_UP).subtract(BigDecimal.valueOf(6));
            map.put("Measured EV 2", plain(ev2));
        }

        if (n > 24 && s16[24] != -1)
        {
            BigDecimal bulb = BigDecimal.valueOf(s16[24]).divide(BigDecimal.TEN, 4, RoundingMode.HALF_UP);
            map.put("Bulb Duration", plain(bulb));
        }

        if (n > 26)
        {
            map.put("Camera Type", decodeCameraType(u16[26]));
        }

        if (n > 27 && s16[27] >= 0)
        {
            map.put("Auto Rotate", label(s16[27], 0, "None", "Rotate 90 CW", "Rotate 180", "Rotate 270 CW"));
        }

        if (n > 28)
        {
            map.put("ND Filter", label(s16[28], -1, "n/a", "Off", "On"));
        }

        if (n > 29 && s16[29] >= 0)
        {
            BigDecimal timer2 = BigDecimal.valueOf(s16[29]).divide(BigDecimal.TEN, 4, RoundingMode.HALF_UP);
            map.put("Self Timer 2", plain(timer2));
        }

        return new CanonShotInfo(map);
    }

    /**
     * Formats an APEX aperture value (Av) in 1/32 EV units into an f-number string.
     *
     * @param rawAv
     *        raw signed 16-bit aperture value
     * @return formatted f-number string
     */
    private static String formatAperture(int rawAv)
    {
        double fNumber = Math.pow(2.0, canonEv(rawAv) / 2.0);
        return (fNumber >= 10.0 ? String.format(Locale.ROOT, "%.0f", fNumber) : String.format(Locale.ROOT, "%.1f", fNumber));
    }

    /**
     * Formats an APEX shutter speed value (Tv) in 1/32 EV units as a fractional or decimal
     * exposure time.
     *
     * @param rawTv
     *        raw signed 16-bit shutter speed value
     * @return formatted exposure time string
     */
    private static String formatExposureTime(int rawTv)
    {
        double seconds = Math.pow(2.0, -canonEv(rawTv));

        if (seconds < 0.25001 && seconds > 0.0)
        {
            return "1/" + Math.round(1.0 / seconds);
        }

        BigDecimal rounded = BigDecimal.valueOf(Math.round(seconds * 10.0)).divide(BigDecimal.TEN, 4, RoundingMode.HALF_UP);

        return plain(rounded);
    }

    /**
     * Formats a 1/32-stop exposure value delta using fractional stop conventions.
     *
     * @param raw
     *        raw signed 16-bit EV value
     * @return formatted EV string
     */
    private static String formatCanonEv(int raw)
    {
        if (raw == 0)
        {
            return "0";
        }

        String sign = (raw < 0 ? "-" : "+");
        int abs = Math.abs(raw);
        int whole = abs / 32;
        int rem = abs % 32;

        if (rem == 0)
        {
            return sign + whole;
        }

        if (rem == 0x0C)
        {
            return sign + (whole > 0 ? whole + " 1/3" : "1/3");
        }

        if (rem == 0x14)
        {
            return sign + (whole > 0 ? whole + " 2/3" : "2/3");
        }

        BigDecimal ev = BigDecimal.valueOf(abs).divide(BigDecimal.valueOf(32), 4, RoundingMode.HALF_UP);
        return sign + plain(ev);
    }

    /**
     * Converts 1/32-stop EV units (including {@code 0x0C} and {@code 0x14} one-third/two-third stop
     * encodings) into an EV value.
     *
     * @param raw
     *        raw signed 16-bit EV value
     * @return EV value in stops
     */
    private static double canonEv(int raw)
    {
        int sign = (raw < 0 ? -1 : 1);
        int abs = Math.abs(raw);
        int frac = abs & 0x1F;
        int whole = abs - frac;
        double fracEv;

        if (frac == 0x0C)
        {
            fracEv = 1.0 / 3.0;
        }

        else if (frac == 0x14)
        {
            fracEv = 2.0 / 3.0;
        }

        else
        {
            fracEv = frac / 32.0;
        }

        return sign * (whole / 32.0 + fracEv);
    }

    /**
     * Converts an unsigned focus distance value in centimetres to metres or {@code "inf"}.
     *
     * @param raw
     *        unsigned 16-bit focus distance in centimetres
     * @return formatted distance string
     */
    private static String focusDistance(int raw)
    {
        return (raw / 100.0 > 655.345 ? "inf" : plain(BigDecimal.valueOf(raw).movePointLeft(2)) + " m");
    }

    /**
     * Decodes Canon camera type codes into descriptive body categories.
     *
     * @param code
     *        unsigned 16-bit camera type code
     * @return decoded camera type label
     */
    private static String decodeCameraType(int code)
    {
        switch (code)
        {
            case 0:
                return "n/a";

            case 248:
                return "EOS High-end";

            case 250:
                return "Compact";

            case 252:
                return "EOS Mid-range";

            case 255:
                return "DV Camera";

            default:
                return "Unknown (" + code + ")";
        }
    }

    /**
     * Looks up a code in a run of consecutive values. A null entry marks a code with no defined
     * label.
     *
     * @param code
     *        the value to look up
     * @param first
     *        the code that the first label stands for
     * @param names
     *        the labels in code order
     * @return the label, or {@code Unknown (code)} if there is none
     */
    private static String label(int code, int first, String...names)
    {
        int i = code - first;
        return (i >= 0 && i < names.length && names[i] != null ? names[i] : "Unknown (" + code + ")");
    }

    /**
     * Formats a {@link BigDecimal} without trailing zeros or scientific notation.
     *
     * @param value
     *        the decimal value to format
     * @return plain decimal string representation
     */
    private static String plain(BigDecimal value)
    {
        return (value.signum() == 0 ? "0" : value.stripTrailingZeros().toPlainString());
    }

    @SuppressWarnings("unused")
    private static String formatExposureTime(int rawTv, boolean usesLegacyExposureTimeScale)
    {
        double seconds = Math.pow(2.0, -canonEv(rawTv));

        if (usesLegacyExposureTimeScale)
        {
            seconds = seconds * 1000.0 / 32.0;
        }

        if (seconds < 0.25001 && seconds > 0.0)
        {
            return "1/" + Math.round(1.0 / seconds);
        }

        BigDecimal rounded = BigDecimal.valueOf(Math.round(seconds * 10.0)).divide(BigDecimal.TEN, 4, RoundingMode.HALF_UP);

        return plain(rounded);
    }
}