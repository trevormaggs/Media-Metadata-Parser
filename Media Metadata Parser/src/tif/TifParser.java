package tif;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import com.adobe.internal.xmp.XMPException;
import common.AbstractImageParser;
import common.DigitalSignature;
import common.Utils;
import logger.LogFactory;
import tif.DirectoryIFD.EntryIFD;
import tif.makernote.CameraMakerNote;
import tif.tagspecs.TagIFD_DNG;
import tif.tagspecs.TagIFD_Exif;
import tif.tagspecs.TagIFD_Extension;
import xmp.XmpDirectory;
import xmp.XmpHandler;

/**
 * A concrete implementation of {@link AbstractImageParser} for extracting metadata from TIFF files.
 *
 * <p>
 * This parser interprets the 8-byte TIFF header, including byte order (either big-endian {@code MM}
 * or little-endian {@code II}), magic number 0x002A, and initial IFD offset and traverses the
 * linked list of Image File Directories (IFDs).
 * </p>
 *
 * @author Trevor Maggs
 * @version 1.3
 * @since 28 May 2026
 */
public class TifParser extends AbstractImageParser<TifMetadata>
{
    private static final LogFactory LOGGER = LogFactory.getLogger(TifParser.class);
    private final TifMetadata metadata;
    private boolean dataLoaded;

    /**
     * Creates a parser for TIFF-based image metadata. Supports TIFF, TIF, Adobe DNG and Canon CR2
     * image files.
     *
     * @param fpath
     *        the path to the image file
     */
    public TifParser(Path fpath)
    {
        super(fpath);

        String ext = Utils.getFileExtension(getImageFile());
        String[] supportedExt = {"tif", "tiff", "dng", "cr2"};

        if (!Arrays.asList(supportedExt).contains(ext.toLowerCase(Locale.ROOT)))
        {
            LOGGER.warn(formatExtensionErrorMessage());
        }

        this.dataLoaded = false;
        this.metadata = new TifMetadata();
    }

    /**
     * Creates an instance for parsing the specified TIFF image file.
     *
     * @param file
     *        the path to the TIFF file
     */
    public TifParser(String file)
    {
        this(Paths.get(file));
    }

    /**
     * Parses TIFF metadata from a byte array, assuming it is a valid TIFF or EXIF payload,
     * including the 8-byte header length.
     *
     * <p>
     * Optimised for cases where TIFF data, particularly an embedded EXIF segment, is already
     * present in memory. This avoids redundant disk I/O.
     * </p>
     *
     * @param payload
     *        the byte array containing TIFF-formatted data
     * @return a {@link TifMetadata} object, populated if successful, or empty if corrupt
     */
    public static TifMetadata parseTiffMetadataFromBytes(byte[] payload)
    {
        TifMetadata tif = new TifMetadata();

        try (IFDHandler handler = new IFDHandler(payload))
        {
            if (handler.parseMetadata())
            {
                populateMetadata(tif, handler, null);
                return tif;
            }

            else
            {
                LOGGER.warn("Unable to parse standalone TIFF/EXIF payload byte array successfully");
            }
        }

        catch (IOException exc)
        {
            LOGGER.error("Unable to handle inline byte stream array due to an I/O error", exc);
        }

        tif.setImageFormat(DigitalSignature.UNKNOWN);

        return tif;
    }

    /**
     * Parses TIFF and XMP metadata from the image file on disk.
     */
    @Override
    public void readMetadata()
    {
        if (!dataLoaded)
        {
            try (IFDHandler handler = new IFDHandler(getImageFile()))
            {
                if (handler.parseMetadata())
                {
                    populateMetadata(metadata, handler, getImageFile());

                    if (!metadata.hasXmpData())
                    {
                        LOGGER.debug("No XMP payload found inside [" + getImageFile() + "]");
                    }

                    if (LogFactory.isTraceEnabled())
                    {
                        traceDetailedIFD(handler);
                    }
                }

                else
                {
                    LOGGER.info("No compatible TIFF metadata directories found in [" + getImageFile() + "]");
                    metadata.setImageFormat(DigitalSignature.UNKNOWN);
                }

                dataLoaded = true;
            }

            catch (IOException exc)
            {
                LOGGER.error("File [" + getImageFile() + "] encountered an unrecoverable structural I/O error", exc);
                metadata.setImageFormat(DigitalSignature.UNKNOWN);
            }
        }
    }

    /**
     * Retrieves the extracted metadata container, automatically executing the parsing operation
     * safely if it has not yet run.
     *
     * @return the TIFF metadata container (may be empty if parsing failed)
     */
    @Override
    public TifMetadata getMetadata()
    {
        readMetadata();
        return metadata;
    }

    /**
     * Generates a human-readable diagnostic string containing metadata segment details.
     *
     * @return a formatted string suitable for diagnostics, logging, or inspection
     */
    @Override
    public String formatDiagnosticString()
    {
        TifMetadata tif = getMetadata();
        StringBuilder sb = new StringBuilder();

        try
        {
            sb.append("\t\t\tTIF Metadata Summary").append(System.lineSeparator()).append(System.lineSeparator());
            sb.append(super.formatDiagnosticString());
            sb.append(String.format(Utils.FORMATTER, "Byte Order", tif.getByteOrder()));
            sb.append(System.lineSeparator());

            if (tif.hasMetadata())
            {
                for (DirectoryIFD ifd : tif)
                {
                    sb.append(ifd);
                }
            }

            else
            {
                sb.append("No TIFF metadata found").append(System.lineSeparator());
            }

            if (tif.hasXmpData())
            {
                sb.append(tif.getXmpDirectory());
            }

            else
            {
                sb.append("No XMP metadata found").append(System.lineSeparator());
            }

            sb.append(Utils.DIVIDER);
        }

        catch (Exception exc)
        {
            LOGGER.error("Diagnostics failed for file [" + getImageFile() + "]", exc);

            sb.append("Error generating diagnostics [")
                    .append(exc.getClass().getSimpleName())
                    .append("]: ")
                    .append(exc.getMessage())
                    .append(System.lineSeparator());
        }

        return sb.toString();
    }

    /**
     * Logs detailed structural information and individual tag entries for all parsed
     * Image File Directories (IFDs) at the {@code TRACE} logging level.
     *
     * @param handler
     *        the active {@link IFDHandler} instance containing the parsed metadata
     */
    public void traceDetailedIFD(IFDHandler handler)
    {
        List<DirectoryIFD> tif = handler.getDirectories();
        double fsize = handler.getFileSize() / (1024.0 * 1024.0);

        LOGGER.trace(String.format("Linked Image File Directories for file: %s, BOM: %s, Size: %.2f MB",
                getImageFile(),
                handler.getTifByteOrder(),
                fsize));

        for (DirectoryIFD ifd : tif)
        {
            for (EntryIFD entry : ifd)
            {
                String tag = ifd.getDirectoryType().getDescription() + " Tag: " + entry.getTag();
                LOGGER.trace(String.format("%-50s | Field Type: %-15s | Value: %s",
                        tag,
                        entry.getFieldType(),
                        TagValueTranslator.toStringValue(entry)));
            }
        }
    }

    /**
     * Populates a metadata container with directories and tags extracted by the TIFF handler. When
     * the EXIF sub-IFD contains a MakerNote from a supported manufacturer, it is decoded as the
     * directories are added and stored as a separate directory immediately after the EXIF sub-IFD.
     *
     * <p>
     * The camera make is read from IFD0, so IFD0 must precede the EXIF sub-IFD in the handler's
     * directory list. If it does not, the make is not known when the sub-IFD is reached and the
     * MakerNote is skipped.
     * </p>
     *
     * @param tif
     *        the {@link TifMetadata} instance to populate
     * @param handler
     *        the {@link IFDHandler} containing the parsed structures
     */
    private static void populateMetadata(TifMetadata tif, IFDHandler handler, Path sourceFile)
    {
        CameraMakerNote makerNote = null;
        List<DirectoryIFD> directories = handler.getDirectories();

        tif.setByteOrder(handler.getTifByteOrder());

        for (DirectoryIFD dir : directories)
        {
            DirectoryIdentifier type = dir.getDirectoryType();

            tif.addDirectory(dir);

            if (dir.hasTag(TagIFD_DNG.IFD_DNG_VERSION))
            {
                tif.setImageFormat(DigitalSignature.DNG);
            }

            if (type == DirectoryIdentifier.IFD_DIRECTORY_IFD0)
            {
                makerNote = CameraMakerNote.createDecoder(dir);

                if (makerNote != null && "Canon".equals(makerNote.getCameraMake()))
                {
                    String ext = (sourceFile != null ? Utils.getFileExtension(sourceFile) : "");

                    if (ext.equals("cr2"))
                    {
                        tif.setImageFormat(DigitalSignature.CR2);
                    }
                }
            }

            else if (makerNote != null && type == DirectoryIdentifier.IFD_EXIF_SUBIFD_DIRECTORY)
            {
                EntryIFD entry = dir.getTagEntry(TagIFD_Exif.EXIF_MAKER_NOTE);

                if (entry != null)
                {
                    try
                    {
                        DirectoryIFD makerNoteDir = makerNote.handleMakerNote(entry, tif.getByteOrder());

                        if (makerNoteDir != null)
                        {
                            tif.addDirectory(makerNoteDir);
                        }
                    }

                    catch (Exception exc)// TODO: Check for correct exception type
                    {
                        LOGGER.error("Unable to decode MakerNote for make [" + makerNote.getCameraMake() + "]", exc);
                    }
                }
            }
        }

        // Traverse in reverse to honour the "last-one-wins" XMP strategy
        for (int i = directories.size() - 1; i >= 0; i--)
        {
            DirectoryIFD dir = directories.get(i);

            if (dir.hasTag(TagIFD_Extension.IFD_XML_PACKET))
            {
                byte[] rawXmp = dir.getRawByteArray(TagIFD_Extension.IFD_XML_PACKET);

                try
                {
                    XmpDirectory xmpDir = XmpHandler.addXmpDirectory(rawXmp);
                    tif.addXmpDirectory(xmpDir);
                    break;
                }

                catch (XMPException exc)
                {
                    LOGGER.error("Unable to parse XMP directory payload structural XML data strings", exc);
                }
            }
        }
    }
}