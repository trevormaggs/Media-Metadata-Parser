package tif.makernote;

import java.nio.ByteOrder;
import java.util.Locale;
import java.util.Objects;
import tif.DirectoryIFD;
import tif.DirectoryIFD.EntryIFD;

public abstract class CameraMakerNote
{
    private final String cameraMake;
    protected final ByteOrder parentOrder;

    CameraMakerNote(String cameraMake, ByteOrder parentOrder)
    {
        this.cameraMake = cameraMake;
        this.parentOrder = parentOrder;
    }

    /**
     * Creates the decoder for the camera that wrote the given primary image directory.
     *
     * @param ifd0
     *        the primary image directory (IFD0), which holds the Make tag
     * @param order
     *        the byte order of the enclosing TIFF structure
     * @return the decoder, or {@code null} if the make is absent or unsupported
     */
    public static CameraMakerNote create(DirectoryIFD ifd0, ByteOrder order)
    {
        return create(extractMake(ifd0), order);
    }

    /**
     * Creates the decoder for the given camera make. The match ignores case and surrounding
     * whitespace and compares only the start, so {@code NIKON CORPORATION} is recognised.
     *
     * @return the decoder, or {@code null} if the make is unsupported
     */
    public static CameraMakerNote create(String cameraMake, ByteOrder order)
    {
        Objects.requireNonNull(cameraMake, "cameraMake cannot be null");
        Objects.requireNonNull(order, "order cannot be null");

        String make = cameraMake.trim();
        String key = make.toUpperCase(Locale.ROOT);

        if (key.startsWith("APPLE"))
        {
            // return new AppleMakerNote(make, order);
        }

        if (key.startsWith("CANON"))
        {
            // return new CanonMakerNote(make, order);
        }

        if (key.startsWith("NIKON"))
        {
            return new NikonMakerNote(make, order);
        }

        return null;
    }

    /**
     * The old getCameraMake(DirectoryIFD), renamed so it does not clash with the instance method.
     */
    public static String extractMake(DirectoryIFD ifd0)
    {
        /* body unchanged */
    }

    /** @return the Make tag value this decoder was created for */
    public String getCameraMake()
    {
        return cameraMake;
    }

    /**
     * @return the group label for tags decoded by this manufacturer's decoder, for example Apple
     */
    public abstract String getGroupName();

    /**
     * Decodes the MakerNote and labels the result with this manufacturer's group name.
     *
     * @return the decoded directory, or {@code null} if it cannot be decoded
     */
    public final DirectoryIFD handleMakerNote(EntryIFD entry)
    {
        Objects.requireNonNull(entry, "entry cannot be null");

        DirectoryIFD dir = decode(entry);

        if (dir != null)
        {
            dir.setGroupName(getGroupName());
        }

        return dir;
    }

    /**
     * Decodes the MakerNote binary block. Implementations must treat the data as untrusted:
     * a bad header, a truncated payload or an out-of-range offset yields {@code null} or a skipped
     * entry, and never an exception.
     */
    protected abstract DirectoryIFD decode(EntryIFD entry);
}