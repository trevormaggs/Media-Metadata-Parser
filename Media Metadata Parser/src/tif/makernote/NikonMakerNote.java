package tif.makernote;

import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Objects;
import common.ByteValueConverter;
import common.binary.ByteArrayReader;
import tif.DirectoryIFD;
import tif.DirectoryIFD.EntryIFD;
import tif.DirectoryIdentifier;
import tif.IFDHandler;
import tif.TifFieldType;
import tif.tagspecs.TagIFD_Nikon;
import tif.tagspecs.TagIFD_NikonType1;
import tif.tagspecs.Taggable;

/**
 * Decodes the Nikon MakerNote, a proprietary block inside the EXIF data via the
 * {@code EXIF_MAKER_NOTE} tag ({@code 0x927C}), into a directory of tags.
 *
 * <p>
 * Because Nikon does not publish the MakerNote specification publicly, this implementation is based
 * on reverse-engineering its binary structures and cross-referencing Phil Harvey's ExifTool
 * ({@code Nikon.pm}). Nikon uses three main layout families that differ in their headers, where the
 * IFD starts, which byte order applies, and how out-of-line value offsets are measured.
 * </p>
 *
 * <p>
 * <strong>Type 1 byte layout</strong>
 * </p>
 *
 * <pre>
 * +----------+-----------------------------------------------------------+
 * | Offset   | Content                                                   |
 * +----------+-----------------------------------------------------------+
 * | 0 - 5    | Identifier: "Nikon\0"                                     |
 * | 6 - 7    | Version: 0x01 0x00                                        |
 * +----------+-----------------------------------------------------------+
 * | 8 - 9    | IFD entry count (2 bytes)                                 |
 * | 10 on    | IFD entries: 12 bytes each                                |
 * |          | Data blocks: out-of-line values (offsets from TIFF base)  |
 * +----------+-----------------------------------------------------------+
 * </pre>
 *
 * <p>
 * <strong>Headerless (Type 2) byte layout</strong>
 * </p>
 *
 * <pre>
 * +----------+-----------------------------------------------------------+
 * | Offset   | Content                                                   |
 * +----------+-----------------------------------------------------------+
 * | 0 - 1    | IFD entry count (2 bytes)                                 |
 * | 2 on     | IFD entries: 12 bytes each                                |
 * |          | Data blocks: out-of-line values (offsets from TIFF base)  |
 * +----------+-----------------------------------------------------------+
 * </pre>
 *
 * <p>
 * <strong>Type 3 byte layout</strong>
 * </p>
 *
 * <pre>
 * +----------+-----------------------------------------------------------+
 * | Offset   | Content                                                   |
 * +----------+-----------------------------------------------------------+
 * | 0 - 5    | Identifier: "Nikon\0"                                     |
 * | 6 - 7    | Version, starting with 0x02 (for example 0x0210)          |
 * | 8 - 9    | Padding                                                   |
 * +----------+-----------------------------------------------------------+
 * | 10 - 11  | Embedded TIFF header: byte order, 'II' or 'MM'            |
 * | 12 - 13  | Magic number 42, in that byte order                       |
 * | 14 - 17  | Offset of the first IFD from byte 10 (normally 8)         |
 * +----------+-----------------------------------------------------------+
 * | 18 on    | IFD: 2-byte entry count, then 12-byte entries             |
 * |          | Data blocks: strings, rationals, and binary blocks such   |
 * |          | as VRInfo, AFInfo, ShotInfo and LensData                  |
 * +----------+-----------------------------------------------------------+
 * </pre>
 *
 * <p>
 * Type 1 and headerless layouts do not carry an embedded TIFF header. Both use the enclosing TIFF
 * header's byte order and resolve out-of-line tag offsets relative to the start of that enclosing
 * TIFF header (mapped into the MakerNote byte array using {@code -entry.getOffset()}). Type 1
 * starts its IFD at byte 8 and resolves tags via {@link tif.tagspecs.TagIFD_NikonType1}, whereas
 * headerless notes start their IFD at byte 0 and resolve tags via
 * {@link tif.tagspecs.TagIFD_Nikon}.
 * </p>
 *
 * <p>
 * Type 3 is self-contained. Its embedded TIFF header starts at byte 10, supplying both the byte
 * order and the base offset (byte 10) for out-of-line value offsets, with tags resolved via
 * {@link tif.tagspecs.TagIFD_Nikon}.
 * </p>
 *
 * <p>
 * Layout detection inspects the leading bytes first: {@code "Nikon\0"} followed by {@code 0x01}
 * selects Type 1, and {@code "Nikon\0"} followed by {@code 0x02} selects Type 3. Notes without the
 * {@code "Nikon\0"} identifier are treated as headerless when their first two bytes form a valid
 * entry count whose table fits inside the MakerNote buffer.
 * </p>
 *
 * <p>
 * MakerNote data is treated as untrusted input. Truncated or malformed headers and entry tables
 * cause the directory to be rejected ({@code null}), while individual entries with unknown tags,
 * invalid field types, or out-of-range value offsets are skipped so valid entries remain usable.
 * </p>
 *
 * <p>
 * Reference: Phil Harvey's ExifTool {@code Nikon.pm}.
 * </p>
 *
 * @author Trevor Maggs
 * @version 1.0
 * @since 7 December 2026
 */
public class NikonMakerNote extends CameraMakerNote
{
    private static final int ENTRY_SIZE = 12;
    private static final int TYPE1_BASE_START = 8;
    private static final int TYPE1_MIN_LENGTH = TYPE1_BASE_START + 2;
    private static final int TIFF_HEADER_SIZE = 8;
    private static final int TYPE3_BASE_START = 10;
    private static final int TYPE3_MIN_LENGTH = TYPE3_BASE_START + TIFF_HEADER_SIZE + 2;
    private static final byte[] NIKON_IDENTIFIER = "Nikon\0".getBytes(StandardCharsets.UTF_8);

    public NikonMakerNote(String make)
    {
        super(make);
    }

    @Override
    public String getGroupName()
    {
        return "Nikon";
    }

    @Override
    public DirectoryIFD handleMakerNote(EntryIFD entry, ByteOrder parentOrder)
    {
        Objects.requireNonNull(entry, "entry cannot be null");
        Objects.requireNonNull(parentOrder, "parentOrder cannot be null");

        DirectoryIFD ifd = null;
        byte[] raw = entry.getByteArray();

        if (raw != null && raw.length > 0)
        {
            if (isType1(raw) && raw.length >= TYPE1_MIN_LENGTH)
            {
                System.out.printf("LOOK: %s\n", "Type 1");
                ifd = readIfd(raw, parentOrder, TYPE1_BASE_START, -entry.getOffset(), TagIFD_NikonType1.class);
            }

            else if (isType2(raw, parentOrder))
            {
                System.out.printf("LOOK: %s\n", "Type 2");
                ifd = readIfd(raw, parentOrder, 0L, -entry.getOffset(), TagIFD_Nikon.class);
            }

            else if (isType3(raw))
            {
                System.out.printf("LOOK: %s\n", "Type 3");
                ifd = decodeType3(raw, TYPE3_BASE_START, TagIFD_Nikon.class);
            }
        }

        return ifd;
    }

    /**
     * Indicates whether the MakerNote buffer starts with the {@code "Nikon\0"} signature header,
     * which is used by Type 1 and Type 3 layouts.
     *
     * @param raw
     *        the MakerNote byte array
     * @return {@code true} if {@code raw} begins with {@code "Nikon\0"}, otherwise {@code false}
     */
    private static boolean hasIdentifier(byte[] raw)
    {
        if (raw != null)
        {
            return (raw.length >= NIKON_IDENTIFIER.length && Arrays.equals(NIKON_IDENTIFIER, Arrays.copyOf(raw, NIKON_IDENTIFIER.length)));
        }

        return false;
    }

    /**
     * Indicates whether the MakerNote follows the legacy Type 1 structure, starting with a
     * {@code "Nikon\0"} identifier and version {@code 0x01 0x00} header before the start of IFD at
     * offset 8.
     *
     * @param raw
     *        the MakerNote byte array
     * @return {@code true} if {@code raw} has the Type 1 header, otherwise {@code false}
     */
    private static boolean isType1(byte[] raw)
    {
        return (hasIdentifier(raw) && raw.length >= TYPE1_MIN_LENGTH && raw[6] == 0x01);
    }

    /**
     * Indicates whether the MakerNote follows the Type 2 structure, which has no signature header.
     * It directly begins with a 2-byte entry count followed by a sequence of 12-byte IFD entries.
     *
     * @param raw
     *        the MakerNote bytes
     * @param order
     *        the byte order of the enclosing parent TIFF header
     * @return {@code true} if a plausible Type 2 entry count and table fit within {@code raw},
     *         otherwise {@code false}
     */
    private static boolean isType2(byte[] raw, ByteOrder order)
    {
        /* Minimum length is 2 bytes for entry count + 12 bytes for at least one IFD entry */
        if (!hasIdentifier(raw) && raw != null && raw.length >= (2 + ENTRY_SIZE))
        {
            int count = ByteValueConverter.toUnsignedShort(raw, 0, order);

            return (count > 0 && 2L + (long) count * ENTRY_SIZE <= raw.length);
        }

        return false;
    }

    private static boolean isType3(byte[] raw)
    {
        return (hasIdentifier(raw) && raw.length >= TYPE3_MIN_LENGTH && raw[6] == 0x02);
    }

    private static DirectoryIFD decodeType3(byte[] raw, int tiffBase, Class<? extends Taggable> tagClass)
    {
        ByteOrder order;

        if (raw.length < tiffBase + TIFF_HEADER_SIZE + 2)
        {
            return null;
        }

        if (raw[tiffBase] == 'I' && raw[tiffBase + 1] == 'I')
        {
            order = ByteOrder.LITTLE_ENDIAN;
        }

        else if (raw[tiffBase] == 'M' && raw[tiffBase + 1] == 'M')
        {
            order = ByteOrder.BIG_ENDIAN;
        }

        else
        {
            return null;
        }

        if (ByteValueConverter.toUnsignedShort(raw, tiffBase + 2, order) != 42)
        {
            return null;
        }

        long ifdOffset = ByteValueConverter.toUnsignedInteger(raw, tiffBase + 4, order);

        if (ifdOffset < TIFF_HEADER_SIZE || tiffBase + ifdOffset + 2 > raw.length)
        {
            return null;
        }

        return readIfd(raw, order, tiffBase + ifdOffset, tiffBase, tagClass);
    }

    private static DirectoryIFD readIfd(byte[] raw, ByteOrder order, long ifdStart, long base, Class<? extends Taggable> tagClass)
    {
        DirectoryIFD ifd = new DirectoryIFD(DirectoryIdentifier.EXIF_DIRECTORY_MAKER_NOTES);

        try (ByteArrayReader reader = new ByteArrayReader(raw, order))
        {
            reader.seek(ifdStart);

            int entryCount = reader.readUnsignedShort();

            if (entryCount <= 0 || entryCount > reader.remaining() / ENTRY_SIZE)
            {
                return null;
            }

            long readerLength = reader.length();

            for (int i = 0; i < entryCount; i++)
            {
                int tagId = reader.readUnsignedShort();
                TifFieldType fieldType = TifFieldType.getTiffType(reader.readUnsignedShort());
                long count = reader.readUnsignedInteger();
                byte[] valueBytes = reader.readBytes(4);
                long valueOrOffset = ByteValueConverter.toUnsignedInteger(valueBytes, order);
                Taggable tagEnum = (tagClass == TagIFD_NikonType1.class ? TagIFD_NikonType1.getTag(tagId) : TagIFD_Nikon.getTag(tagId));

                if (tagEnum.isUnknown() || fieldType == TifFieldType.TYPE_ERROR || !TifFieldType.dataTypeinRange(fieldType.getDataType()))
                {
                    continue;
                }

                long totalBytes = count * fieldType.getFieldSize();

                if (totalBytes > 0L && totalBytes <= Integer.MAX_VALUE && totalBytes <= readerLength)
                {
                    if (totalBytes > IFDHandler.ENTRY_MAX_VALUE_LENGTH)
                    {
                        long targetPosition = (base < 0 ? (valueOrOffset + base) : (base + valueOrOffset));

                        if (targetPosition < 0 || targetPosition > readerLength - totalBytes)
                        {
                            continue;
                        }

                        valueBytes = reader.peek(targetPosition, (int) totalBytes);
                    }

                    ifd.add(new EntryIFD(tagEnum, fieldType, count, valueOrOffset, valueBytes, order));
                }
            }

            return ifd;
        }

        catch (Exception exc)
        {
            // Likely malformed MakerNote detected
            exc.printStackTrace();
        }

        return null;
    }
}