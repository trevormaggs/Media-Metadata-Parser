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
import tif.tagspecs.Taggable;

public class NikonMakerNote extends CameraMakerNote
{
    private static final int ENTRY_SIZE = 12;
    private static final int TIFF_BASE = 10;
    private static final int MIN_LENGTH = 20;
    private static final byte[] NIKON_IDENTIFIER = "Nikon\0".getBytes(StandardCharsets.UTF_8);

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
        }

        return null;
    }

    private boolean isType3(byte[] header)
    {
        if (header != null && header.length >= MIN_LENGTH)
        {
            return Arrays.equals(NIKON_IDENTIFIER, Arrays.copyOf(header, NIKON_IDENTIFIER.length)) && header[6] == 0x02;
        }

        return false;
    }

    private static DirectoryIFD decodeType3(byte[] raw)
    {
        DirectoryIFD ifd = new DirectoryIFD(DirectoryIdentifier.EXIF_DIRECTORY_MAKER_NOTES);

        // Initial wrapper order doesn't matter much since we immediately parse the nested BOM
        try (ByteArrayReader reader = new ByteArrayReader(raw, ByteOrder.BIG_ENDIAN))
        {
            reader.seek(NIKON_IDENTIFIER.length + 4);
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

            int ifdStart = reader.readInteger();

            if (ifdStart < 8 || ifdStart + 2 > raw.length)
            {
                return null;
            }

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

                if (tagEnum.isUnknown())
                {
                    continue;
                }

                if (fieldType == TifFieldType.TYPE_ERROR || !TifFieldType.dataTypeinRange(fieldType.getDataType()))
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
}