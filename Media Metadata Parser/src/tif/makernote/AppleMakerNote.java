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
import tif.tagspecs.TagIFD_Apple;
import tif.tagspecs.Taggable;

/**
 * Decodes proprietary Apple iOS and macOS MakerNote metadata structures embedded within EXIF
 * containers, with the aim of closely matching the metadata extraction performed by Phil Harvey's
 * ExifTool.
 * 
 * <p>
 * Since Apple does not publicly document the MakerNote specification, this implementation is based
 * on reverse-engineering its proprietary structures and studying the metadata decoding algorithms
 * used by Phil Harvey's ExifTool project. The following diagram illustrates the general structure
 * of an Apple MakerNote.
 * </p>
 * 
 * <p>
 * <strong>MakerNote Structure</strong>
 * </p>
 * 
 * <pre>
 * Image File (HEIC / JPEG / ProRAW)
 └── EXIF Metadata Container
      ├── IFD0 (Primary Image Data: Make, Model, Orientation)
      └── ExifIFD (Standard Capture Settings: ISO, Shutter, Aperture)
           └── Tag 0x927C: Apple MakerNote (Proprietary Sub-IFD)
                ├── Header ("Apple iOS\0" + Version/Endianness bytes)
                ├── IFD Entry Count (Number of proprietary tags)
                └── Tag Directory (Tag ID | Data Type | Count | Value/Offset)
                     ├── 0x0001 : MakerNoteVersion (int32s)
                     ├── 0x0003 : RunTime ──► Embedded Binary Plist (bplist00)
                     │                         └── CMTime (epoch, flags, timescale, value)
                     ├── 0x0008 : AccelerationVector (XYZ g-force orientation)
                     ├── 0x000A : HDRImageType (3 = HDR, 4 = Original)
                     ├── 0x000B : BurstUUID (Links frames in a burst sequence)
                     ├── 0x0011 : ContentIdentifier (Pairs Live Photo still + .MOV)
                     ├── 0x0014 : ImageCaptureType (ProRAW, Portrait, Photo, etc.)
                     ├── 0x002E : CameraType (Wide, Telephoto, Ultra-Wide, Front)
                     └── 0x0063 : Reference Image / Provenance Flag
 * </pre>
 *
 * For details of the supported Apple MakerNote tags, see {@link tif.makernote.Apple.AppleRunTime}.
 * 
 * @author Trevor Maggs
 * @version 1.0
 * @since 27 November 2026
 */
public class AppleMakerNote extends CameraMakerNote
{
    private static final int ENTRY_SIZE = 12;
    private static final int PREAMBLE_LENGTH = 14;
    private static final int APPLE_LONG8_TYPE = 16;
    private static final byte[] APPLE_IOS_IDENTIFIER = "Apple iOS\0".getBytes(StandardCharsets.UTF_8);

    public AppleMakerNote(String make, String model)
    {
        super(make, model);
    }

    @Override
    public String getGroupName()
    {
        return "Apple";
    }

    @Override
    public DirectoryIFD handleMakerNote(EntryIFD entry, ByteOrder parentOrder)
    {
        if (entry != null)
        {
            byte[] rawBytes = entry.getByteArray();

            if (rawBytes != null && rawBytes.length >= PREAMBLE_LENGTH + 2 && Arrays.equals(APPLE_IOS_IDENTIFIER, Arrays.copyOf(rawBytes, APPLE_IOS_IDENTIFIER.length)))
            {
                DirectoryIFD ifd = new DirectoryIFD(DirectoryIdentifier.EXIF_DIRECTORY_MAKER_NOTES);

                try (ByteArrayReader reader = new ByteArrayReader(rawBytes, ByteOrder.BIG_ENDIAN))
                {
                    /*
                     * Jump to the beginning of EntryCount, skipping the header (10 bytes signature
                     * + 2 bytes version/padding + 2 bytes byte order).
                     */
                    reader.seek(PREAMBLE_LENGTH);

                    int entryCount = reader.readUnsignedShort();

                    if (entryCount > reader.remaining() / ENTRY_SIZE)
                    {
                        return null;
                    }

                    /* Process all 12-byte entries in this IFD sequentially */
                    for (int i = 0; i < entryCount; i++)
                    {
                        int tagId = reader.readUnsignedShort();
                        int type = reader.readUnsignedShort();
                        long count = reader.readUnsignedInteger();
                        byte[] valueBytes = reader.readBytes(4);
                        long valueOrOffset = ByteValueConverter.toUnsignedInteger(valueBytes, reader.getByteOrder());
                        Taggable tagEnum = TagIFD_Apple.getTag(tagId);

                        if (tagEnum.isUnknown())
                        {
                            continue;
                        }

                        if (count == 1 && type == APPLE_LONG8_TYPE)
                        {
                            EntryIFD long8Entry = readLong8Entry(reader, tagEnum, valueOrOffset);

                            if (long8Entry != null)
                            {
                                ifd.add(long8Entry);
                            }

                            continue;
                        }

                        TifFieldType fieldType = TifFieldType.getTiffType(type);

                        if (fieldType == TifFieldType.TYPE_ERROR || !TifFieldType.dataTypeinRange(fieldType.getDataType()))
                        {
                            continue;
                        }

                        long totalBytes = count * fieldType.getFieldSize();

                        if (totalBytes > IFDHandler.ENTRY_MAX_VALUE_LENGTH)
                        {
                            if (valueOrOffset > reader.length() - totalBytes)
                            {
                                continue;
                            }

                            valueBytes = reader.peek(valueOrOffset, (int) totalBytes);
                        }

                        ifd.add(new EntryIFD(tagEnum, fieldType, count, valueOrOffset, valueBytes, reader.getByteOrder()));
                    }

                    return ifd;
                }

                catch (Exception exc)
                {
                    // Malformed MakerNote detected.
                }
            }
        }

        return null;
    }

    /**
     * Reads a non-standard single 64-bit integer entry (type 16, LONG8) from an Apple MakerNote.
     *
     * <p>
     * LONG8 is not part of TIFF 6.0. It comes from the BigTIFF extension, but Apple uses it for
     * some tags, such as LivePhotoVideoIndex and SceneFlags, so it is handled here instead of in
     * {@link TifFieldType}. The value is kept only if its most significant 32 bits are zero. In
     * that case the least significant 32 bits hold the complete value, and they are stored as an
     * unsigned 32-bit ({@code TYPE_LONG_U}) entry. The MakerNote is always big-endian.
     * </p>
     *
     * <p>
     * Only a single value is supported, so the caller must check that the entry's count is 1.
     * </p>
     *
     * @param reader
     *        the reader over the MakerNote buffer
     * @param tag
     *        the tag associated with the entry
     * @param offset
     *        the offset of the 8-byte value, relative to the start of the MakerNote buffer
     * @return the entry, or {@code null} if the value does not fit in an unsigned 32-bit integer or
     *         lies outside the buffer
     */
    private static EntryIFD readLong8Entry(ByteArrayReader reader, Taggable tag, long offset)
    {
        if (offset <= reader.length() - 8)
        {
            byte[] raw = reader.peek(offset, 8);
            long value = ByteValueConverter.toLong(raw, reader.getByteOrder());

            // 0xFFFFFFFFL = unsigned 32-bit entry
            if (value >= 0 && value <= 0xFFFFFFFFL)
            {
                int start = (reader.getByteOrder() == ByteOrder.BIG_ENDIAN ? 4 : 0);
                byte[] low = Arrays.copyOfRange(raw, start, start + 4);

                return new EntryIFD(tag, TifFieldType.TYPE_LONG_U, 1, value, low, reader.getByteOrder());
            }
        }

        return null;
    }
}