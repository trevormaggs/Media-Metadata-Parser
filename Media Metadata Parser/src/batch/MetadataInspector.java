package batch;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import common.AbstractImageParser;
import common.ImageParserFactory;
import common.ImageParserFactory.DetectedFormatResult;
import common.Metadata;
import common.PropertyBiConsumer;
import common.Utils;
import filesystem.AbstractFileNode;
import filesystem.FileInspector;
import logger.LogFactory;
import png.ChunkType;
import png.ChunkType.Category;
import png.PngChunk;
import png.PngDirectory;
import png.PngMetadataProvider;
import png.PngParser;
import progressbar.ProgressListener;
import tif.DirectoryIFD;
import tif.DirectoryIFD.EntryIFD;
import tif.DirectoryIdentifier;
import tif.TifMetadata;
import tif.TifMetadataProvider;
import tif.TifParser;
import tif.makernote.CameraMakerNote;
import tif.tagspecs.TagIFD_Canon;
import tif.tagspecs.TagIFD_Exif;
import tif.tagspecs.Taggable;
import util.SystemInfo;
import xmp.XmpDirectory;
import xmp.XmpDirectory.XmpRecord;

/**
 * Coordinates media metadata inspection and emits key-value property entries via
 * {@link MetadataInspectionEvent} notifications.
 *
 * <p>
 * This class coordinates file discovery through a {@link MetadataScanner}, extracts standard file
 * system attributes under the {@code [System]} group, and parses metadata from supported image
 * formats (EXIF/TIFF, PNG, and XMP) for display or reporting targets.
 * </p>
 *
 * @author Trevor Maggs
 * @version 1.4
 * @since 23 September 2026
 */
public final class MetadataInspector
{
    private static final LogFactory LOGGER = LogFactory.getLogger(MetadataInspector.class);
    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ssXXX");
    private static final EnumSet<ChunkType> DISPLAY_CHUNK_FILTER = EnumSet.of(
            ChunkType.IHDR, ChunkType.gAMA, ChunkType.sRGB, ChunkType.pHYs,
            ChunkType.tEXt, ChunkType.zTXt, ChunkType.iTXt, ChunkType.eXIf,
            ChunkType.tIME, ChunkType.iCCP, ChunkType.cHRM, ChunkType.sBIT);
    private final BatchConfiguration config;
    private final MetadataScanner scanner;
    private final List<ProgressListener> progressListeners;
    private Consumer<MetadataInspectionEvent> metadataInspectedListener;

    /**
     * Creates an instance for inspecting and generating metadata records using the specified
     * configuration.
     *
     * @param config
     *        the configuration containing validated source parameters and execution flags
     */
    public MetadataInspector(BatchConfiguration config)
    {
        this.config = config;
        this.progressListeners = new ArrayList<>();
        this.scanner = new MetadataScanner(config);
    }

    /**
     * Registers a progress listener to receive updates during both scanning and processing
     * execution phases. You may add multiple listeners.
     *
     * @param listener
     *        the progress listener to register
     */
    public void addProgressListener(ProgressListener listener)
    {
        if (listener != null)
        {
            progressListeners.add(listener);
            scanner.addProgressListener(listener);
        }
    }

    /**
     * Registers an event callback listener that receives metadata inspection events while each tag
     * or attribute is extracted.
     *
     * <p>
     * This method implements the Observer/Callback pattern, decoupling metadata extraction from
     * downstream targets, such as CLI loggers, GUI table models, or export writers.
     * </p>
     *
     * @param listener
     *        the callback visitor triggered when a {@link MetadataInspectionEvent} is emitted
     */
    public void setOnMetadataInspected(Consumer<MetadataInspectionEvent> listener)
    {
        metadataInspectedListener = listener;
    }

    /**
     * Executes the metadata extraction pipeline for all media records discovered by the scanner.
     *
     * @return metrics containing the total number of source files scanned and their total size
     */
    public BatchMetrics execute()
    {
        int count = 1;
        int totalSourceFiles = 0;
        long totalBytes = 0L;

        try
        {
            startLogging();
            scanner.start();
            resetListeners(); // Reset progress bar state after scanning completes

            totalSourceFiles = scanner.getRecordCount();

            if (totalSourceFiles > 0)
            {
                for (MediaRecord record : scanner)
                {
                    Path fpath = record.getPath();
                    DetectedFormatResult result = ImageParserFactory.inspect(fpath);

                    formatSystemProperties(record);
                    totalBytes += record.getFileSize();

                    if (result.hasParser())
                    {
                        AbstractImageParser<?> parser = result.getParser();

                        if (parser instanceof PngParser)
                        {
                            PngParser png = (PngParser) parser;
                            png.setChunkFilter(DISPLAY_CHUNK_FILTER);
                        }

                        parser.readMetadata();
                        Metadata<?> meta = parser.getMetadata();

                        if (meta.hasMetadata())
                        {
                            extractMetadataEXIF(meta, record);
                        }

                        if (meta.hasXmpData())
                        {
                            extractMetadataXMP(meta, record);
                        }

                        emitMetadataEvent(new MetadataInspectionEvent(record, meta));
                    }

                    emitMetadataEvent(new MetadataInspectionEvent(System.lineSeparator()));

                    /* Notify progress listeners based on overall loop count */
                    for (ProgressListener listener : progressListeners)
                    {
                        listener.onProgressUpdate(count, totalSourceFiles);
                    }

                    count++;
                }

                /* Signal completion to listeners so onCompleted triggers */
                for (ProgressListener listener : progressListeners)
                {
                    listener.onCompleted(totalSourceFiles);
                }
            }

            return new BatchMetrics(totalSourceFiles, 0, totalBytes);
        }

        catch (Exception exc)
        {
            exc.printStackTrace();
            LOGGER.error("Unable to execute metadata inspection due to an error: " + exc.getMessage());
            return new BatchMetrics(0, 0, 0L);
        }

        finally
        {
            LogFactory.close();
        }
    }

    /**
     * Inspects file system level attributes for the specified record and emits them under the
     * {@code [System]} metadata group.
     *
     * @param record
     *        the media record whose file system attributes are to be inspected
     *
     * @throws IOException
     *         if file system metadata cannot be accessed
     */
    private void formatSystemProperties(MediaRecord record) throws IOException
    {
        String group = "System";
        Path fpath = record.getPath();
        AbstractFileNode node = FileInspector.inspect(fpath, true);

        emitMetadataEvent(new MetadataInspectionEvent(String.format("======== %s ========%n", fpath)));
        emitMetadataEvent(new MetadataInspectionEvent(record, group, "File Name", node.getName()));
        emitMetadataEvent(new MetadataInspectionEvent(record, group, "Directory", fpath.getParent() != null ? fpath.getParent().toString() : "."));
        emitMetadataEvent(new MetadataInspectionEvent(record, group, "File Size", (node.size() / 1024) + " KB"));
        emitMetadataEvent(new MetadataInspectionEvent(record, group, "File Modify Date", formatTimestamp(node.lastModifiedTime())));
        emitMetadataEvent(new MetadataInspectionEvent(record, group, "File Access Date", formatTimestamp(node.lastAccessTime())));
        emitMetadataEvent(new MetadataInspectionEvent(record, group, "File Create Date", formatTimestamp(node.creationTime())));
        emitMetadataEvent(new MetadataInspectionEvent(record, group, "File Permissions", node.getPermissionsString()));
    }

    /**
     * Extracts format-specific TIFF, EXIF, and PNG metadata properties from the specified metadata
     * container and dispatches them as inspection events.
     *
     * @param meta
     *        the metadata container extracted from the image file
     * @param record
     *        the media record currently being inspected
     */
    private void extractMetadataEXIF(Metadata<?> meta, MediaRecord record)
    {
        if (meta instanceof TifMetadataProvider)
        {
            TifMetadataProvider tif = (TifMetadataProvider) meta;
            processDirectoriesIFD(tif, record);
        }

        else if (meta instanceof PngMetadataProvider)
        {
            PngMetadataProvider png = (PngMetadataProvider) meta;

            PropertyBiConsumer consumer = new PropertyBiConsumer()
            {
                @Override
                public void accept(String key, Object value)
                {
                    MetadataInspectionEvent event = new MetadataInspectionEvent(record, "PNG", key, String.valueOf(value));
                    emitMetadataEvent(event);
                }
            };

            for (PngDirectory dir : png)
            {
                for (PngChunk chunk : dir)
                {
                    chunk.exportProperties(consumer);
                }
            }

            PngDirectory dir = png.getDirectory(Category.MISC);
            PngChunk chunk = (dir != null ? dir.getFirstChunk(ChunkType.eXIf) : null);

            if (chunk != null)
            {
                TifMetadata exif = TifParser.parseTiffMetadataFromBytes(chunk.getPayloadArray());

                if (exif.hasExifData())
                {
                    processDirectoriesIFD(exif, record);
                }
            }
        }
    }

    /**
     * Extracts XMP metadata records from the specified metadata container and emits them with
     * prefixed namespace groups, for example: {@code [XMP-dc]}.
     *
     * @param meta
     *        the metadata container holding XMP directory data
     * @param record
     *        the media record currently being processed
     */
    private void extractMetadataXMP(Metadata<?> meta, MediaRecord record)
    {
        XmpDirectory xml = null;

        if (meta instanceof TifMetadataProvider)
        {
            xml = ((TifMetadataProvider) meta).getXmpDirectory();
        }

        else if (meta instanceof PngMetadataProvider)
        {
            xml = ((PngMetadataProvider) meta).getXmpDirectory();
        }

        if (xml != null)
        {
            for (XmpRecord xmp : xml)
            {
                MetadataInspectionEvent event = new MetadataInspectionEvent(
                        record,
                        "XMP-" + xmp.getPrefix(),
                        Utils.capitalize(xmp.getName()),
                        xmp.getValue());

                emitMetadataEvent(event);
            }
        }
    }

    /**
     * Iterates through a collection of IFD directories and emits events for all valid metadata
     * tags.
     *
     * @param directories
     *        an iterable collection of IFD directories containing metadata tag entries
     * @param record
     *        the media record associated with the IFD entries
     */
    private void processDirectoriesIFD(TifMetadataProvider tif, MediaRecord record)
    {
        Map<String, String> expanded;
        CameraMakerNote makerNote = null;

        for (DirectoryIFD dir : tif)
        {
            DirectoryIdentifier type = dir.getDirectoryType();

            if (type == DirectoryIdentifier.IFD_DIRECTORY_IFD0)
            {
                makerNote = CameraMakerNote.createDecoder(dir);
            }

            boolean hasMakerNote = (type == DirectoryIdentifier.EXIF_DIRECTORY_MAKER_NOTES && makerNote != null);

            for (EntryIFD entry : dir)
            {
                Taggable tag = entry.getTag();

                if (tag != null && !(type == DirectoryIdentifier.IFD_EXIF_SUBIFD_DIRECTORY && tag == TagIFD_Exif.EXIF_MAKER_NOTE))
                {
                    if (hasMakerNote && tag instanceof TagIFD_Canon)
                    {
                        expanded = ((TagIFD_Canon) tag).expand(entry, tif.getByteOrder(), makerNote.getCameraModel());
                    }

                    else
                    {
                        expanded = tag.expand(entry);
                    }

                    for (Map.Entry<String, String> item : expanded.entrySet())
                    {
                        String value = item.getValue();

                        if (value != null && !value.isEmpty())
                        {
                            String groupName = (hasMakerNote ? makerNote.getGroupName() : type.getDescription());
                            emitMetadataEvent(new MetadataInspectionEvent(record, groupName, item.getKey(), value.trim()));
                        }
                    }
                }
            }
        }
    }

    /**
     * Dispatches an inspection event to the registered metadata listener.
     *
     * @param event
     *        the {@link MetadataInspectionEvent} containing extracted attribute details
     *        or structural delimiters to emit
     */
    private void emitMetadataEvent(MetadataInspectionEvent event)
    {
        if (metadataInspectedListener != null)
        {
            metadataInspectedListener.accept(event);
        }
    }

    /**
     * Resets the progress state of all registered progress listeners.
     */
    private void resetListeners()
    {
        for (ProgressListener listener : progressListeners)
        {
            listener.reset();
        }
    }

    /**
     * Formats an epoch timestamp as an ExifTool-style date/time string.
     *
     * @param millis
     *        the timestamp in milliseconds since the Unix epoch
     * @return a string in the format {@code yyyy:MM:dd HH:mm:ss±HH:mm}, using the system default
     *         time zone
     */
    private String formatTimestamp(long millis)
    {
        return ZonedDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault()).format(DTF);
    }

    /**
     * Initialises the logging system and records the active configuration.
     *
     * @throws BatchErrorException
     *         if the log file cannot be created, deleted, or configured
     */
    private void startLogging() throws BatchErrorException
    {
        try
        {
            String logName = "metadata_" + SystemInfo.getHostname() + ".log";
            Path logPath = Paths.get(logName);

            if (Files.exists(logPath))
            {
                Files.deleteIfExists(logPath);
            }

            LogFactory.configure(logPath.toString());
            LogFactory.setDebug(config.isDebug());
            LogFactory.setTrace(config.isTrace());

            LOGGER.info(this.getClass().getSimpleName() + " loaded");
            LOGGER.info("Source: " + config.getSource().toAbsolutePath());

            if (config.isDebug())
            {
                LOGGER.info("Debugging is enabled");
            }

            if (config.isTrace())
            {
                LOGGER.info("Trace logging is enabled");
            }
        }

        catch (IOException exc)
        {
            throw new BatchErrorException(exc);
        }
    }
}