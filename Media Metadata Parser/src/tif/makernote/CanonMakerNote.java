package tif.makernote;

import java.nio.ByteOrder;
import java.util.Objects;
import common.ByteValueConverter;
import common.binary.ByteArrayReader;
import tif.DirectoryIFD;
import tif.DirectoryIFD.EntryIFD;
import tif.DirectoryIdentifier;
import tif.IFDHandler;
import tif.TifFieldType;
import tif.tagspecs.TagIFD_Canon;
import tif.tagspecs.Taggable;

/**
 * Decodes the Canon MakerNote, a proprietary block inside the EXIF data via the
 * {@code EXIF_MAKER_NOTE} tag ({@code 0x927C}), into a directory of tags.
 *
 * <p>
 * Canon MakerNotes in TIFF/EXIF containers use a headerless IFD layout starting directly at byte
 * {@code 0} without a signature prefix, using the enclosing TIFF header's byte order and resolving
 * out-of-line value offsets relative to the start of that enclosing TIFF header (mapped into the
 * MakerNote byte array using {@code -entry.getOffset()}).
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
 * MakerNote data is treated as untrusted input. Truncated or malformed headers and entry tables
 * cause the directory to be rejected ({@code null}), while individual entries with unknown tags,
 * invalid field types, or out-of-range value offsets are skipped so valid entries remain usable.
 * </p>
 *
 * <p>
 * Reference: Phil Harvey's ExifTool ({@code Canon.pm}).
 * </p>
 *
 * @author Trevor Maggs
 * @version 1.0
 */
public class CanonMakerNote extends CameraMakerNote
{
    private static final int ENTRY_SIZE = 12;
    private static final int MIN_IFD_LENGTH = 2 + ENTRY_SIZE;

    public CanonMakerNote(String make, String model)
    {
        super(make, model);
    }

    @Override
    public String getGroupName()
    {
        return "Canon";
    }

    @Override
    public DirectoryIFD handleMakerNote(EntryIFD entry, ByteOrder parentOrder)
    {
        Objects.requireNonNull(entry, "entry cannot be null");
        Objects.requireNonNull(parentOrder, "parentOrder cannot be null");

        byte[] raw = entry.getByteArray();

        if (raw != null && raw.length >= MIN_IFD_LENGTH && isValidIFD(raw, parentOrder))
        {
            return readIfd(raw, parentOrder, 0L, -entry.getOffset());
        }

        return null;
    }

    /**
     * Indicates whether the MakerNote payload begins with a non-zero IFD entry count whose entry
     * table fits within the MakerNote buffer.
     *
     * @param raw
     *        the MakerNote byte array
     * @param order
     *        the byte order of the enclosing TIFF header
     * @return {@code true} if the entry count and entry table bounds are valid, otherwise
     *         {@code false}
     */
    private static boolean isValidIFD(byte[] raw, ByteOrder order)
    {
        if (raw == null || raw.length < MIN_IFD_LENGTH)
        {
            return false;
        }

        /* Minimum length is 2 bytes for entry count + 12 bytes for at least one IFD entry */
        long entryCount = ByteValueConverter.toUnsignedShort(raw, 0, order);

        return (entryCount > 0 && (2L + entryCount * ENTRY_SIZE) <= raw.length);
    }

    /**
     * Reads an IFD structure and its valid Canon entries into a {@link DirectoryIFD}.
     *
     * <p>
     * Out-of-line values larger than {@link IFDHandler#ENTRY_MAX_VALUE_LENGTH} are resolved using
     * {@code base} (typically {@code -entry.getOffset()} relative to the enclosing TIFF header).
     * Entries with unknown tags, invalid field types, or out-of-range offsets are skipped.
     * </p>
     *
     * @param raw
     *        the MakerNote byte array
     * @param order
     *        the byte order used to read IFD fields and offsets
     * @param ifdStart
     *        the byte offset in {@code raw} where the IFD entry count begins
     * @param base
     *        the base offset added when resolving out-of-line value offsets
     * @return a populated {@link DirectoryIFD}, or {@code null} if the IFD header or entry count is
     *         malformed or truncated
     */
    private static DirectoryIFD readIfd(byte[] raw, ByteOrder order, long ifdStart, long base)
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
                Taggable tagEnum = TagIFD_Canon.getTag(tagId);

                if (tagEnum.isUnknown() || fieldType == TifFieldType.TYPE_ERROR || !TifFieldType.dataTypeinRange(fieldType.getDataType()))
                {
                    continue;
                }

                long totalBytes = count * fieldType.getFieldSize();

                if (totalBytes > 0L && totalBytes <= Integer.MAX_VALUE && totalBytes <= readerLength)
                {
                    if (totalBytes > IFDHandler.ENTRY_MAX_VALUE_LENGTH)
                    {
                        long targetPosition = base + valueOrOffset;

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
            // Likely malformed Canon MakerNote detected
            // exc.printStackTrace();
        }

        return null;
    }
}