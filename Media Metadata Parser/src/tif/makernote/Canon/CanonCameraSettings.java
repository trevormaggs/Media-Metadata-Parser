package tif.makernote.Canon;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.ByteOrder;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import common.ByteValueConverter;

/**
 * Decodes Canon {@code CameraSettings} MakerNote data (tag {@code 0x0001}).
 *
 * <p>
 * Several decoding algorithms, APEX conversions, sentinel rules, and value lookup tables in this
 * class are based on Phil Harvey's ExifTool Perl implementation ({@code Canon.pm}).
 * </p>
 *
 * @author Trevor Maggs
 * @version 1.0
 */
public final class CanonCameraSettings
{
    private static final String[] EASY_MODES = {
            "Full auto", "Manual", "Landscape", "Fast shutter", "Slow shutter", "Night",
            "Gray Scale", "Sepia", "Portrait", "Sports", "Macro", "Black & White",
            "Pan focus", "Vivid", "Neutral", "Flash Off", "Long Shutter", "Super Macro",
            "Foliage", "Indoor", "Fireworks", "Beach", "Underwater", "Snow",
            "Kids & Pets", "Night Snapshot", "Digital Macro", "My Colors", "Movie Snap",
            "Super Macro 2", "Smart Shutter", "High-speed Burst", "Best Image Selection",
            "Fisheye Effect", "Miniature Effect", "Low Light", "High Dynamic Range",
            "Handheld Night Scene", "Movie Digest", "Breathing-focus", "Hybrid Auto",
            "Self Portrait", "Star", "Star Nightscape", "Star Trails", "Star Time-lapse Movie",
            "Background Defocus", "Soft Skin", "Candlelight", "Scene Intelligent Auto",
            "Grainy B/W", "Food", "Art Bold Effect", "Water Painting Effect", "Toy Camera Effect",
            "Creative Filters", "Smooth Skin", "Panning", "Group Photo"};

    private static final String[] FLASH_BITS = {
            "Manual", "TTL", "A-TTL", "E-TTL", "FP sync enabled", null, null, "2nd-curtain sync used",
            null, null, null, "FP sync used", null, "Built-in", "External"};

    private final Map<String, String> fields;

    private CanonCameraSettings(Map<String, String> fields)
    {
        this.fields = fields;
    }

    /**
     * Returns the decoded {@code CameraSettings} fields in insertion order.
     *
     * @return an ordered map of tag label to formatted value
     */
    public Map<String, String> toMap()
    {
        return new LinkedHashMap<>(fields);
    }

    /**
     * Parses a raw Canon {@code CameraSettings} ({@code 0x0001}) byte array using the specified
     * byte order.
     *
     * @param data
     *        raw {@code CameraSettings} byte buffer
     * @param order
     *        byte order used to decode the 16-bit values, or defaults to
     *        {@link ByteOrder#LITTLE_ENDIAN} when {@code null}
     * @return a decoded {@link CanonCameraSettings} instance, or {@code null} if {@code data} is
     *         {@code null}, shorter than two bytes, or has an odd length
     */
    public static CanonCameraSettings parse(byte[] data, ByteOrder order)
    {
        if (data != null && data.length >= 2 && data.length % 2 == 0)
        {
            Map<String, String> map = new LinkedHashMap<>();
            ByteOrder effectiveOrder = (order != null ? order : ByteOrder.LITTLE_ENDIAN);
            short[] s16 = ByteValueConverter.toShortArray(data, effectiveOrder);
            int[] u16 = ByteValueConverter.toUnsignedShortArray(data, effectiveOrder);
            int n = u16.length;
            int focalUnits = (n > 25 && s16[25] > 0 ? s16[25] : 1);

            if (n > 1)
            {
                map.put("Macro Mode", label(s16[1], 1, "Macro", "Normal"));
            }

            if (n > 2)
            {
                map.put("Self Timer", formatSelfTimer(s16[2]));
            }

            if (n > 3)
            {
                map.put("Quality", decodeQuality(s16[3]));
            }

            if (n > 4)
            {
                final String[] canonFlashMode = {"n/a", "Off", "Auto", "On", "Red-eye reduction", "Slow sync", "Auto + red-eye reduction", "On + red-eye reduction"};
                String mode = (s16[4] == 16 ? "External flash" : label(s16[4], -1, canonFlashMode));

                map.put("Canon Flash Mode", mode);
            }

            if (n > 5)
            {
                final String[] continuousDrive = {"Single", "Continuous", "Movie", "Continuous, Speed Priority", "Continuous, Low", "Continuous, High", "Silent Single", null, null, "Single, Silent", "Continuous, Silent"};
                map.put("Continuous Drive", label(s16[5], 0, continuousDrive));
            }

            if (n > 7)
            {
                map.put("Focus Mode", decodeFocusMode(s16[7]));
            }

            if (n > 9)
            {
                final String[] recordMode = {"JPEG", "CRW+THM", "AVI+THM", "TIF", "TIF+JPEG", "CR2", "CR2+JPEG", null, "MOV", "MP4", "CRM", null, "CR3", "CR3+JPEG", "CRM+JPEG", "CRM+CR3"};
                map.put("Record Mode", label(s16[9], 1, recordMode));
            }

            if (n > 10)
            {
                map.put("Canon Image Size", decodeCanonImageSize(s16[10]));
            }

            if (n > 11)
            {
                map.put("Easy Mode", label(s16[11], 0, EASY_MODES));
            }

            if (n > 12)
            {
                final String[] digitalZoom = {"None", "2x", "4x", "Other"};
                map.put("Digital Zoom", label(s16[12], 0, digitalZoom));
            }

            if (n > 13)
            {
                map.put("Contrast", decodeToneParameter(s16[13]));
            }

            if (n > 14)
            {
                map.put("Saturation", decodeToneParameter(s16[14]));
            }

            if (n > 15 && s16[15] != 32767)
            {
                map.put("Sharpness", String.format(Locale.ROOT, "%+d", s16[15]));

                if (s16[15] == 0)
                {
                    map.put("Sharpness", "0");
                }

                else
                {
                    map.put("Sharpness", String.format(Locale.ROOT, "%+d", s16[15]));
                }
            }

            if (n > 16 && s16[16] != 0 && s16[16] != 0x7FFF)
            {
                map.put("Camera ISO", decodeCameraIso(s16[16]));
            }

            if (n > 17)
            {
                final String[] meteringMode = {"Default", "Spot", "Average", "Evaluative", "Partial", "Center-weighted average"};
                map.put("Metering Mode", label(s16[17], 0, meteringMode));
            }

            if (n > 18)
            {
                final String[] focusRange = {"Manual", "Auto", "Not Known", "Macro", "Very Close", "Close", "Middle Range", "Far Range", "Pan Focus", "Super Macro", "Infinity"};
                map.put("Focus Range", label(s16[18], 0, focusRange));
            }

            if (n > 19 && s16[19] != 0)
            {
                map.put("AF Point", decodeAfPoint(u16[19]));
            }

            if (n > 20)
            {
                final String[] exposureMode = {"Easy", "Program AE", "Shutter speed priority AE", "Aperture-priority AE", "Manual", "Depth-of-field AE", "M-Dep", "Bulb", "Flexible-priority AE"};
                map.put("Canon Exposure Mode", label(s16[20], 0, exposureMode));
            }

            if (n > 22)
            {
                map.put("Lens Type", decodeLensType(s16[22] == -1 ? -1 : u16[22]));
            }

            if (n > 24 && u16[24] > 0 && u16[24] != 0xFFFF)
            {
                map.put("Min Focal Length", formatFocalLength(u16[24], focalUnits));
            }

            if (n > 23 && u16[23] > 0 && u16[23] != 0xFFFF)
            {
                map.put("Max Focal Length", formatFocalLength(u16[23], focalUnits));
            }

            if (n > 25 && s16[25] > 0)
            {
                map.put("Focal Units", focalUnits + "/mm");
            }

            if (n > 26 && s16[26] > 0)
            {
                map.put("Max Aperture", formatAperture(s16[26]));
            }

            if (n > 27 && s16[27] > 0)
            {
                map.put("Min Aperture", formatAperture(s16[27]));
            }

            if (n > 28)
            {
                map.put("Flash Activity", (s16[28] == -1 ? "n/a" : String.valueOf(s16[28])));
            }

            if (n > 29)
            {
                map.put("Flash Bits", decodeFlashBits(u16[29]));
            }

            if (n > 32 && s16[32] != -1)
            {
                final String[] focusContinuous = {"Single", "Continuous", null, null, null, null, null, null, "Manual"};
                map.put("Focus Continuous", label(s16[32], 0, focusContinuous));
            }

            if (n > 33 && s16[33] != -1)
            {
                final String[] aeSetting = {"Normal AE", "Exposure Compensation", "AE Lock", "AE Lock + Exposure Comp.", "No AE"};
                map.put("AE Setting", label(s16[33], 0, aeSetting));
            }

            if (n > 34 && s16[34] != -1)
            {
                final String[] imageStabilization = {"Off", "On", "Shoot Only", "Panning", "Dynamic", "Off (2)", "On (2)", "Shoot Only (2)", "Panning (2)", "Dynamic (2)"};
                map.put("Image Stabilization", label(s16[34], 0, imageStabilization));
            }

            if (n > 35 && s16[35] > 0)
            {
                map.put("Display Aperture", plain(BigDecimal.valueOf(s16[35]).divide(BigDecimal.TEN)));
            }

            if (n > 36)
            {
                map.put("Zoom Source Width", String.valueOf(s16[36]));
            }

            if (n > 37)
            {
                map.put("Zoom Target Width", String.valueOf(s16[37]));
            }

            if (n > 39 && s16[39] != -1)
            {
                final String[] spotMeteringMode = {"Center", "AF Point"};
                map.put("Spot Metering Mode", label(s16[39], 0, spotMeteringMode));
            }

            if (n > 40 && s16[40] != -1)
            {
                final String[] photoEffect = {"Off", "Vivid", "Neutral", "Low Sharpening", "Sepia", "B&W", "Custom", null, null, null, "My Color Data"};
                map.put("Photo Effect", label(s16[40], 0, photoEffect));
            }

            if (n > 41)
            {
                map.put("Manual Flash Output", decodeManualFlashOutput(s16[41]));
            }

            if (n > 42 && s16[42] != 32767)
            {
                map.put("Color Tone", decodeToneParameter(s16[42]));
            }

            if (n > 46 && s16[46] != -1)
            {
                final String[] srawQuality = {"n/a", "sRAW1 (mRAW)", "sRAW2 (sRAW)"};
                map.put("SRAW Quality", label(s16[46], 0, srawQuality));
            }

            return new CanonCameraSettings(map);
        }

        return null;
    }

    /**
     * Formats the Canon {@code SelfTimer} value in tenths of a second using the lower 12 bits.
     *
     * @param raw
     *        raw signed 16-bit self-timer value
     * @return {@code "Off"} when the value is zero or negative, otherwise formatted seconds
     */
    private static String formatSelfTimer(int raw)
    {
        if (raw <= 0)
        {
            return "Off";
        }

        return plain(BigDecimal.valueOf(raw & 0x0FFF).divide(BigDecimal.TEN)) + " s";
    }

    /**
     * Decodes the Canon {@code Quality} code per {@code Canon.pm}.
     *
     * @param code
     *        raw signed 16-bit quality code
     * @return decoded quality label
     */
    private static String decodeQuality(int code)
    {
        switch (code)
        {
            case -1:
                return "n/a";

            case 1:
                return "Economy";

            case 2:
                return "Normal";

            case 3:
                return "Fine";

            case 4:
                return "RAW";

            case 5:
                return "Superfine";

            case 7:
                return "CRAW";

            case 130:
                return "Light";

            case 131:
                return "Standard (131)";

            default:
                return "Unknown (" + code + ")";
        }
    }

    /**
     * Decodes the Canon {@code FocusMode} code per {@code Canon.pm}.
     *
     * @param code
     *        raw signed 16-bit focus mode code
     * @return decoded focus mode label
     */
    private static String decodeFocusMode(int code)
    {
        switch (code)
        {
            case 0:
                return "One-shot AF";

            case 1:
                return "AI Servo AF";

            case 2:
                return "AI Focus AF";

            case 3:
                return "Manual Focus (3)";

            case 4:
                return "Single";

            case 5:
                return "Continuous";

            case 6:
                return "Manual Focus (6)";

            case 16:
                return "Pan Focus";

            case 256:
                return "AF + MF";

            case 512:
                return "Movie Snap Focus";

            case 519:
                return "Movie Servo AF";

            default:
                return "Unknown (" + code + ")";
        }
    }

    /**
     * Decodes the Canon {@code CanonImageSize} code per {@code Canon.pm}.
     *
     * @param code
     *        raw signed 16-bit image size code
     * @return decoded image size label
     */
    private static String decodeCanonImageSize(int code)
    {
        switch (code)
        {
            case -1:
                return "n/a";

            case 0:
                return "Large";

            case 1:
                return "Medium";

            case 2:
                return "Small";

            case 5:
                return "Medium 1";

            case 6:
                return "Medium 2";

            case 7:
                return "Medium 3";

            case 8:
                return "Postcard";

            case 9:
                return "Widescreen";

            case 10:
                return "Medium Widescreen";

            case 14:
                return "Small 1";

            case 15:
                return "Small 2";

            case 16:
                return "Small 3";

            default:
                return "Unknown (" + code + ")";
        }
    }

    /**
     * Decodes signed tone/contrast/saturation values where {@code 0} is {@code "Normal"},
     * {@code -1} is {@code "Low"}, and {@code 1} is {@code "High"} per {@code Canon.pm}.
     *
     * @param code
     *        raw signed 16-bit tone value
     * @return decoded tone label
     */
    private static String decodeToneParameter(int code)
    {
        switch (code)
        {
            case -1:
                return "Low";

            case 0:
                return "Normal";

            case 1:
                return "High";

            default:
                return (code > 0 ? "+" + code : String.valueOf(code));
        }
    }

    /**
     * Decodes the Canon {@code CameraISO} slot where values above {@code 0x4000} encode base-10
     * ISO directly (offset by {@code 0x4000}) per {@code Canon.pm}.
     *
     * @param code
     *        raw signed 16-bit ISO code
     * @return formatted ISO string or label
     */
    private static String decodeCameraIso(int code)
    {
        if ((code & 0x4000) != 0)
        {
            return String.valueOf(code & 0x3FFF);
        }

        switch (code)
        {
            case 0:
                return "n/a";

            case 14:
                return "Auto High";

            case 15:
                return "Auto";

            case 16:
                return "50";

            case 17:
                return "100";

            case 18:
                return "200";

            case 19:
                return "400";

            case 20:
                return "800";

            default:
                return "Unknown (" + code + ")";
        }
    }

    /**
     * Decodes the {@code CameraSettings} {@code AFPoint} code per {@code Canon.pm}.
     *
     * @param code
     *        unsigned 16-bit AF point code
     * @return decoded AF point label
     */
    private static String decodeAfPoint(int code)
    {
        switch (code)
        {
            case 0x2005:
                return "Manual AF point selection";

            case 0x3000:
                return "None (MF)";

            case 0x3001:
                return "Auto AF point selection";

            case 0x3002:
                return "Right";

            case 0x3003:
                return "Center";

            case 0x3004:
                return "Left";

            case 0x4001:
                return "Auto AF point selection";

            case 0x4006:
                return "Face Detect";

            default:
                return String.format(Locale.ROOT, "Unknown (0x%x)", code & 0xFFFF);
        }
    }

    /**
     * Decodes the Canon {@code FlashBits} bitmask per {@code Canon.pm}.
     *
     * @param bits
     *        unsigned 16-bit flash bitmask
     * @return comma-separated active flash flags, {@code "(none)"} when zero, or an unknown
     *         hexadecimal value when no recognised flags are set
     */
    private static String decodeFlashBits(int bits)
    {
        if (bits == 0)
        {
            return "(none)";
        }

        StringBuilder sb = new StringBuilder();

        for (int bit = 0; bit < FLASH_BITS.length; bit++)
        {
            if ((bits & (1 << bit)) != 0 && FLASH_BITS[bit] != null)
            {
                if (sb.length() > 0)
                {
                    sb.append(", ");
                }

                sb.append(FLASH_BITS[bit]);
            }
        }

        return (sb.length() > 0 ? sb.toString() : String.format(Locale.ROOT, "Unknown (0x%x)", bits));
    }

    /**
     * Decodes the Canon {@code ManualFlashOutput} value per {@code Canon.pm}.
     *
     * @param code
     *        raw signed 16-bit manual flash output code
     * @return decoded flash output power string
     */
    private static String decodeManualFlashOutput(int code)
    {
        switch (code)
        {
            case 0:
                return "n/a";

            case 0x500:
                return "Full";

            case 0x502:
                return "Medium";

            case 0x504:
                return "Low";

            case 0x7FFF:
                return "n/a";

            default:
                return "Unknown (" + code + ")";
        }
    }

    /**
     * Decodes an integer Canon {@code LensType} code using mappings from Phil Harvey's ExifTool
     * {@code Canon.pm} ({@code %canonLensTypes}).
     *
     * @param code
     *        raw lens type code; {@code -1} or {@code 65535} indicates an unpopulated value
     * @return matching lens description, {@code "n/a"} for an unpopulated value, or
     *         {@code "Unknown (code)"} if unmapped
     */
    private static String decodeLensType(int code)
    {
        switch (code)
        {
            case -1:
            case 65535:
                return "n/a";

            case 1:
                return "Canon EF 50mm f/1.8";

            case 2:
                return "Canon EF 28mm f/2.8 or Sigma Lens";

            case 3:
                return "Canon EF 135mm f/2.8 Soft";

            case 239:
                return "Canon EF 85mm f/1.2L II USM or Rokinon Lens";

            case 240:
                return "Canon EF-S 17-55mm f/2.8 IS USM or Sigma Lens";

            case 241:
                return "Canon EF 50mm f/1.2L USM";

            case 242:
                return "Canon EF 70-200mm f/4L IS USM";

            case 243:
                return "Canon EF 70-200mm f/4L IS USM + 1.4x";

            case 244:
                return "Canon EF 70-200mm f/4L IS USM + 2x";

            case 251:
                return "Canon EF 70-200mm f/2.8L IS II USM";

            case 252:
                return "Canon EF 70-200mm f/2.8L IS II USM + 1.4x";

            case 488:
                return "Canon EF-S 15-85mm f/3.5-5.6 IS USM";

            case 61182:
                return "Canon RF 50mm F1.2L USM or other Canon RF Lens";

            default:
                return "Unknown (" + code + ")";
        }
    }

    /**
     * Formats a focal length scaled by {@code FocalUnits} in millimetres per {@code Canon.pm}.
     *
     * @param raw
     *        unsigned 16-bit focal length value
     * @param units
     *        divisor from {@code FocalUnits} (defaults to {@code 1})
     * @return formatted focal length string with {@code " mm"} suffix
     */
    private static String formatFocalLength(int raw, int units)
    {
        if (units <= 1)
        {
            return raw + " mm";
        }

        BigDecimal mm = BigDecimal.valueOf(raw).divide(BigDecimal.valueOf(units), 2, RoundingMode.HALF_UP);
        return plain(mm) + " mm";
    }

    /**
     * Formats an APEX aperture value (Av) in Canon 1/32 EV units into an f-number string, based on
     * ExifTool's {@code PrintFNumber} logic in {@code Canon.pm}.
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
     * Converts Canon 1/32-stop EV units into an EV value, including the special {@code 0x0C} and
     * {@code 0x14} fractional-stop encodings, based on {@code CanonEv} in Phil Harvey's
     * {@code Canon.pm}.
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

        frac = (frac == 0x0C ? (0x20 / 3) : (frac == 0x14 ? (0x40 / 3) : frac));

        return sign * (whole + frac) / 32.0;
    }

    /**
     * Looks up a code in a sequence of consecutive values, starting at {@code first}. A
     * {@code null} entry represents an undefined label.
     *
     * @param code
     *        the value to look up
     * @param first
     *        the code represented by the first label
     * @param names
     *        labels in ascending code order
     * @return the matching label, or {@code "Unknown (code)"} if the code is unmapped
     */
    private static String label(int code, int first, String...names)
    {
        int i = code - first;
        return (i >= 0 && i < names.length && names[i] != null ? names[i] : "Unknown (" + code + ")");
    }

    /**
     * Formats a {@link BigDecimal} without trailing zeros or scientific notation, matching
     * ExifTool's plain numeric formatting.
     *
     * @param value
     *        the decimal value to format
     * @return plain decimal string representation
     */
    private static String plain(BigDecimal value)
    {
        return (value.signum() == 0 ? "0" : value.stripTrailingZeros().toPlainString());
    }
}