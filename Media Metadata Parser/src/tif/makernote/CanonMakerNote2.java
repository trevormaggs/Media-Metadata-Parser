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
 * Decodes the Canon MakerNote ({@code EXIF_MAKER_NOTE}, tag {@code 0x927C}) into a
 * {@link DirectoryIFD}.
 *
 * <p>
 * Canon MakerNotes use a headerless TIFF IFD layout starting directly at byte {@code 0} with a
 * 2-byte entry count followed by 12-byte entries, using the enclosing TIFF header's byte order and
 * resolving out-of-line offsets relative to the start of that enclosing TIFF header.
 * </p>
 * 
 * See https://raw.pixls.us
 *
 * @author Trevor Maggs
 * @version 1.0
 */
public class CanonMakerNote2 extends CameraMakerNote
{
    private static final int ENTRY_SIZE = 12;
    private static final int MIN_IFD_LENGTH = 2 + ENTRY_SIZE;

    public CanonMakerNote2(String make, String model)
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

        if (raw == null || raw.length < MIN_IFD_LENGTH)
        {
            return null;
        }

        if (!isValidCanonIfd(raw, parentOrder))
        {
            return null;
        }

        return readIfd(raw, parentOrder, 0L, -entry.getOffset());
    }

    /**
     * Checks whether {@code raw} begins with a plausible IFD entry count whose entry table fits
     * inside the buffer.
     *
     * @param raw
     *        the MakerNote byte array
     * @param order
     *        the byte order of the enclosing TIFF header
     * @return {@code true} if the entry count and table bounds are valid, otherwise {@code false}
     */
    private static boolean isValidCanonIfd(byte[] raw, ByteOrder order)
    {
        if (raw == null || raw.length < MIN_IFD_LENGTH)
        {
            return false;
        }

        int entryCount = ByteValueConverter.toUnsignedShort(raw, 0, order);

        return entryCount > 0 && 2L + (long) entryCount * ENTRY_SIZE <= raw.length;
    }

    /**
     * Reads Canon IFD entries from {@code raw} into a {@link DirectoryIFD}.
     *
     * @param raw
     *        the MakerNote byte array
     * @param order
     *        the byte order used to read IFD fields and offsets
     * @param ifdStart
     *        the byte offset in {@code raw} where the IFD entry count starts
     * @param base
     *        the base offset added to out-of-line value offsets (typically
     *        {@code -entry.getOffset()})
     * @return a populated {@link DirectoryIFD}, or {@code null} if the IFD is malformed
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
        }

        return null;
    }
}