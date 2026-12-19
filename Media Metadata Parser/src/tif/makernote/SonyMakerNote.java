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
import tif.tagspecs.TagIFD_Sony;
import tif.tagspecs.Taggable;

public class SonyMakerNote extends CameraMakerNote
{
    private static final int ENTRY_SIZE = 12;
    private static final int MIN_IFD_LENGTH = 2 + ENTRY_SIZE;
    private static final int HEADER_LENGTH = 12;

    private static final byte[] HEADER_SONY_DSC = "SONY DSC \0\0\0".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] HEADER_SONY_CAM = "SONY CAM \0\0\0".getBytes(StandardCharsets.US_ASCII);

    public SonyMakerNote(String make, String model)
    {
        super(make, model);
    }

    @Override
    public String getGroupName()
    {
        return "Sony";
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

        int ifdStart = hasSonyHeader(raw) ? HEADER_LENGTH : 0;

        if (isValidIFD(raw, parentOrder, ifdStart))
        {
            return readIfd(raw, parentOrder, ifdStart, -entry.getOffset());
        }

        return null;
    }

    private static boolean hasSonyHeader(byte[] raw)
    {
        if (raw.length < HEADER_LENGTH)
        {
            return false;
        }

        byte[] prefix = Arrays.copyOfRange(raw, 0, HEADER_LENGTH);
        return Arrays.equals(prefix, HEADER_SONY_DSC) || Arrays.equals(prefix, HEADER_SONY_CAM);
    }

    private static boolean isValidIFD(byte[] raw, ByteOrder order, int ifdStart)
    {
        if (raw == null || raw.length < ifdStart + MIN_IFD_LENGTH)
        {
            return false;
        }

        long entryCount = ByteValueConverter.toUnsignedShort(raw, ifdStart, order);

        return (entryCount > 0 && (ifdStart + 2L + entryCount * ENTRY_SIZE) <= raw.length);
    }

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
                Taggable tagEnum = TagIFD_Sony.getTag(tagId);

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
            // Malformed Sony MakerNote
        }

        return null;
    }
}
