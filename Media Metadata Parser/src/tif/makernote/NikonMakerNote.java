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

public class NikonMakerNote extends CameraMakerNote
{
    private static final int ENTRY_SIZE = 12;
    private static final int TIFF_BASE = 10;
    private static final int MIN_LENGTH = 20;
    private static final int TYPE1_IFD_START = 8;
    private static final byte[] NIKON_IDENTIFIER = "Nikon\0".getBytes(StandardCharsets.UTF_8);

    public NikonMakerNote(String cameraMake, ByteOrder parentOrder)
    {
        super(cameraMake, parentOrder);
    }
    
    @Override
    public String getGroupName()
    {
        return "Nikon";
    }

    @Override
    public DirectoryIFD handleMakerNote(EntryIFD entry)
    {
        if (entry != null)
        {
            byte[] raw = entry.getByteArray();

            if (isType3(raw))
            {
                return decodeType3(raw);
            }

            if (isType1(raw))
            {
                System.out.printf("LOOK: %s\n", "Yes Type 1!");
                return readIfd(raw, parentOrder, TYPE1_IFD_START, -entry.getOffset(), true);
            }

            // if (isHeaderless(raw, outer))
            {
                // return readIfd(raw, outer, 0, -entry.getOffset(), false);
            }
        }

        return null;
    }

    private static boolean isType1(byte[] header)
    {
        if (header != null && header.length >= TYPE1_IFD_START + 2)
        {
            return Arrays.equals(NIKON_IDENTIFIER, Arrays.copyOf(header, NIKON_IDENTIFIER.length)) && header[6] == 0x01;
        }

        return false;
    }

    private boolean isType3(byte[] header)
    {
        if (header != null && header.length >= MIN_LENGTH)
        {
            return Arrays.equals(NIKON_IDENTIFIER, Arrays.copyOf(header, NIKON_IDENTIFIER.length)) && header[6] == 0x02;
        }

        return false;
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

    private static DirectoryIFD decodeType3(byte[] raw)
    {
        DirectoryIFD ifd = new DirectoryIFD(DirectoryIdentifier.EXIF_DIRECTORY_MAKER_NOTES);

        // Initial wrapper order doesn't matter much since we immediately parse the nested BOM
        try (ByteArrayReader reader = new ByteArrayReader(raw, ByteOrder.BIG_ENDIAN))
        {
            reader.seek(TIFF_BASE);
            byte firstByte = reader.readByte();
            byte secondByte = reader.readByte();

            if (firstByte == 0x49 && secondByte == 0x49)
            {
                reader.setByteOrder(ByteOrder.LITTLE_ENDIAN);
            }

            else if (firstByte == 0x4D && secondByte == 0x4D)
            {
                reader.setByteOrder(ByteOrder.BIG_ENDIAN);
            }

            else
            {
                return null;
            }

            if (reader.readUnsignedShort() != 42)
            {
                return null;
            }

            long ifdOffset = reader.readUnsignedInteger();
            long ifdStart = TIFF_BASE + ifdOffset;

            if (ifdOffset < 8 || ifdStart + 2 > raw.length)
            {
                return null;
            }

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
                long valueOrOffset = ByteValueConverter.toUnsignedInteger(valueBytes, reader.getByteOrder());
                Taggable tagEnum = TagIFD_Nikon.getTag(tagId);

                if (tagEnum.isUnknown() || fieldType == TifFieldType.TYPE_ERROR || !TifFieldType.dataTypeinRange(fieldType.getDataType()))
                {
                    continue;
                }

                long totalBytes = count * fieldType.getFieldSize();

                if (totalBytes == 0L)
                {
                    continue;
                }

                else if (totalBytes > IFDHandler.ENTRY_MAX_VALUE_LENGTH)
                {
                    long start = TIFF_BASE + valueOrOffset;

                    if (start > reader.length() - totalBytes)
                    {
                        continue;
                    }

                    valueBytes = reader.peek(start, (int) totalBytes);
                }

                ifd.add(new EntryIFD(tagEnum, fieldType, count, valueOrOffset, valueBytes, reader.getByteOrder()));
            }

            return ifd;
        }

        catch (Exception exc)
        {
            // Malformed MakerNote: treat as undecodable
        }

        return null;
    }

    @Override
    protected DirectoryIFD decode(EntryIFD entry)
    {
        // TODO Auto-generated method stub
        return null;
    }
}