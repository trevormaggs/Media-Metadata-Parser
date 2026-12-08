package tif.makernote;

import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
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
 * Decodes the Nikon MakerNote, a proprietary block inside the EXIF data via the EXIF_MAKER_NOTE tag
 * (0x927C), into a directory of tags.
 *
 * <p>
 * As Nikon does not publish document the MakerNote specification in a public domain, this
 * implementation is based on reverse-engineering its structures and studying the metadata decoding
 * algorithms used by Phil Harvey's ExifTool project. The following diagram illustrates the general
 * structure of a Nikon MakerNote.
 * </p>
 *
 * <p>
 * Nikon has used three layouts, known as Type 1, Type 2 and Type 3. They differ in their
 * headers, in where the IFD begins, and in what value offsets are measured from.
 * </p>
 *
 * <p>
 * Types 1 and 3 contain an embedded TIFF header, which provides their byte order and the base
 * address for value offsets. Type 2 has no embedded TIFF header and relies on the enclosing TIFF
 * header for both.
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
 * | 8 - 9    | Embedded TIFF header: byte order, 'II' or 'MM'            |
 * | 10 - 11  | Magic number 42, in that byte order                       |
 * | 12 - 15  | Offset of the first IFD from byte 8 (normally 8)          |
 * +----------+-----------------------------------------------------------+
 * | 16 on    | IFD: 2-byte entry count, then 12-byte entries             |
 * |          | Data blocks: values stored outside the IFD entries        |
 * +----------+-----------------------------------------------------------+
 * </pre>
 *
 * <p>
 * <strong>Type 2 byte layout</strong>
 * </p>
 *
 * <pre>
 * +----------+-----------------------------------------------------------+
 * | Offset   | Content                                                   |
 * +----------+-----------------------------------------------------------+
 * | 0 - 1    | IFD entry count                                           |
 * | 2 on     | IFD entries: 12 bytes each                                |
 * |          | Data blocks: values stored outside the IFD entries        |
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
 * | 6 - 7    | Version, the first byte being 0x02 (for example 0x0210)   |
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
 * Types 1 and 3 are self-contained. Their embedded TIFF headers provide the byte order and offset
 * base. Type 1's embedded TIFF header begins at byte 8, while Type 3's begins at byte 10.
 * </p>
 *
 * <p>
 * Type 2 is not self-contained. Its byte order is that of the enclosing file, so it is passed in by
 * the caller. Its value offsets are measured from the start of the enclosing TIFF header, which
 * lies before the note. The note's own offset within that structure is known, so the position of a
 * value inside the note is its offset minus the note's offset.
 * </p>
 *
 * <p>
 * The layout is detected from the start of the note. The identifier {@code Nikon\0} followed by
 * 0x01 or 0x02 selects Type 1 or Type 3. A note with no identifier is taken to be Type 2, which has
 * no signature, if its first two bytes give a plausible entry count that fits within the note.
 * Anything else is not decoded.
 * </p>
 *
 * <p>
 * The note comes from the file and is treated as untrusted. A header or entry table that does not
 * fit, or an unreadable header, makes the whole note undecodable and the result is {@code null}. An
 * entry with an unknown tag or field type, or with a value that lies outside the note, is skipped
 * and the other entries are kept.
 * </p>
 * 
 * <p>
 * See the corresponding Perl code in ExifTool's <a href=
 * "https://github.com/exiftool/exiftool/blob/master/lib/Image/ExifTool/Nikon.pm/Nikon.pm">Nikon.pm
 * from GitHub, where some implementation ideas come from.</a>
 * </p>
 *
 * @author Trevor Maggs
 * @version 1.0
 * @since 7 December 2026
 */
public class NikonMakerNote3 extends CameraMakerNote
{
    private static final int ENTRY_SIZE = 12;
    private static final int TIFF_BASE = 10;
    private static final int MIN_LENGTH = 20;
    private static final int TYPE1_IFD_START = 8;
    private static final byte[] NIKON_IDENTIFIER = "Nikon\0".getBytes(StandardCharsets.UTF_8);

    public NikonMakerNote3(String make)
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
        if (entry != null)
        {
            byte[] raw = entry.getByteArray();

            if (isType1(raw))
            {
                System.out.printf("LOOK: %s\n", "Yes Type 1!");
                return decodeType1(raw);
            }

            if (!hasIdentifier(raw) && isHeaderless(raw, parentOrder))
            {
                System.out.printf("LOOK: %s\n", "Yes Type 2!");
                return readIfd(raw, parentOrder, 0, -entry.getOffset(), false);
            }

            if (isType3(raw))
            {
                System.out.printf("LOOK: %s\n", "Yes Type 3!");
                return decodeType3(raw);
            }
        }

        return null;
    }

    private static boolean hasIdentifier(byte[] raw)
    {
        return raw != null && raw.length >= NIKON_IDENTIFIER.length && Arrays.equals(NIKON_IDENTIFIER, Arrays.copyOf(raw, NIKON_IDENTIFIER.length));
    }

    /**
     * The headerless layout has no signature, so it is recognised by a plausible entry count: at
     * least
     * one entry, and an entry table that fits within the note.
     */
    private static boolean isHeaderless(byte[] raw, ByteOrder order)
    {
        if (raw == null || raw.length < 2 + ENTRY_SIZE)
        {
            return false;
        }

        int count = ByteValueConverter.toUnsignedShort(raw, 0, order);

        return count > 0 && 2L + (long) count * ENTRY_SIZE <= raw.length;
    }

    private static boolean isType1(byte[] raw)
    {
        return hasIdentifier(raw) && raw.length >= TYPE1_IFD_START + 2 && raw[6] == 0x01;
    }

    private static boolean isType3(byte[] raw)
    {
        return hasIdentifier(raw) && raw.length >= MIN_LENGTH && raw[6] == 0x02;
    }

    /**
     * Reads a Nikon MakerNote IFD.
     *
     * @param raw
     *        the MakerNote bytes
     * @param order
     *        the byte order of the IFD
     * @param ifdStart
     *        the position of the IFD within {@code raw}
     * @param base
     *        the position within {@code raw} that value offsets are measured from. It is negative
     *        when the
     *        base lies before the note, as in Type 1
     * @param legacyTags
     *        {@code true} to use the Type 1 tag table, otherwise the modern table
     * @return the decoded directory, or {@code null} if the IFD cannot be read
     */
    private static DirectoryIFD readIfd(byte[] raw, ByteOrder order, long ifdStart, long base, boolean legacyTags)
    {
        DirectoryIFD ifd = new DirectoryIFD(DirectoryIdentifier.EXIF_DIRECTORY_MAKER_NOTES);

        try (ByteArrayReader reader = new ByteArrayReader(raw, order))
        {
            reader.seek(ifdStart);

            int entryCount = reader.readUnsignedShort();

            if (entryCount > reader.remaining() / ENTRY_SIZE)
            {
                return null;
            }

            for (int i = 0; i < entryCount; i++)
            {
                int tagId = reader.readUnsignedShort();
                TifFieldType fieldType = TifFieldType.getTiffType(reader.readUnsignedShort());
                long count = reader.readUnsignedInteger();
                byte[] valueBytes = reader.readBytes(4);
                long valueOrOffset = ByteValueConverter.toUnsignedInteger(valueBytes, order);
                Taggable tagEnum = (legacyTags ? TagIFD_NikonType1.getTag(tagId) : TagIFD_Nikon.getTag(tagId));

                if (tagEnum.isUnknown() || fieldType == TifFieldType.TYPE_ERROR || !TifFieldType.dataTypeinRange(fieldType.getDataType()))
                {
                    continue;
                }

                long totalBytes = count * fieldType.getFieldSize();

                if (totalBytes > 0L)
                {
                    // Handle out-of-line values (values stored outside the 4-byte IFD entry field)
                    if (totalBytes > IFDHandler.ENTRY_MAX_VALUE_LENGTH)
                    {
                        long targetPosition;

                        if (base < 0)
                        {
                            // When base is negative (e.g., -entry.getOffset()), valueOrOffset is an absolute file offset.
                            // To map it to our local 'raw' array, add entry.getOffset() (i.e., -base).
                            targetPosition = valueOrOffset + base;
                        }

                        else
                        {
                            // Standard internal relative offset
                            targetPosition = base + valueOrOffset;
                        }

                        if (targetPosition < 0 || targetPosition > reader.length() - totalBytes)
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
            // Malformed MakerNote: treat as undecodable
        }

        return null;
    }

    private static DirectoryIFD readIfd2(byte[] raw, ByteOrder order, long ifdStart, long base, boolean legacyTags)
    {
        DirectoryIFD ifd = new DirectoryIFD(DirectoryIdentifier.EXIF_DIRECTORY_MAKER_NOTES);

        try (ByteArrayReader reader = new ByteArrayReader(raw, order))
        {
            reader.seek(ifdStart);

            int entryCount = reader.readUnsignedShort();

            if (entryCount > reader.remaining() / ENTRY_SIZE)
            {
                return null;
            }

            for (int i = 0; i < entryCount; i++)
            {
                int tagId = reader.readUnsignedShort();
                TifFieldType fieldType = TifFieldType.getTiffType(reader.readUnsignedShort());
                long count = reader.readUnsignedInteger();
                byte[] valueBytes = reader.readBytes(4);
                long valueOrOffset = ByteValueConverter.toUnsignedInteger(valueBytes, order);
                Taggable tagEnum = (legacyTags ? TagIFD_NikonType1.getTag(tagId) : TagIFD_Nikon.getTag(tagId));

                if (tagEnum.isUnknown() || fieldType == TifFieldType.TYPE_ERROR || !TifFieldType.dataTypeinRange(fieldType.getDataType()))
                {
                    continue;
                }

                long totalBytes = count * fieldType.getFieldSize();

                if (totalBytes == 0L)
                {
                    continue;
                }

                if (totalBytes > IFDHandler.ENTRY_MAX_VALUE_LENGTH)
                {
                    long start = base + valueOrOffset;

                    if (start < 0 || start > reader.length() - totalBytes)
                    {
                        continue;
                    }

                    valueBytes = reader.peek(start, (int) totalBytes);
                }

                ifd.add(new EntryIFD(tagEnum, fieldType, count, valueOrOffset, valueBytes, order));
            }

            return ifd;
        }

        catch (Exception exc)
        {
            // Malformed MakerNote: treat as undecodable
        }

        return null;
    }

    private static DirectoryIFD decodeType1(byte[] raw)
    {
        ByteOrder order;
        final int tiffBase = 8;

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

        if (ifdOffset < 8 || tiffBase + ifdOffset + 2 > raw.length)
        {
            return null;
        }

        // For Type 1, value offsets are measured from tiffBase (byte 8)
        return readIfd(raw, order, tiffBase + ifdOffset, tiffBase, true);
    }

    private static DirectoryIFD decodeType3(byte[] raw)
    {
        ByteOrder order;

        if (raw[TIFF_BASE] == 'I' && raw[TIFF_BASE + 1] == 'I')
        {
            order = ByteOrder.LITTLE_ENDIAN;
        }

        else if (raw[TIFF_BASE] == 'M' && raw[TIFF_BASE + 1] == 'M')
        {
            order = ByteOrder.BIG_ENDIAN;
        }

        else
        {
            return null;
        }

        if (ByteValueConverter.toUnsignedShort(raw, TIFF_BASE + 2, order) != 42)
        {
            return null;
        }

        long ifdOffset = ByteValueConverter.toUnsignedInteger(raw, TIFF_BASE + 4, order);

        if (ifdOffset < 8 || TIFF_BASE + ifdOffset + 2 > raw.length)
        {
            return null;
        }

        return readIfd(raw, order, TIFF_BASE + ifdOffset, TIFF_BASE, false);
    }
}