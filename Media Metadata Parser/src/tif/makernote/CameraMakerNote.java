package tif.makernote;

import java.nio.ByteOrder;
import java.util.Locale;
import java.util.Objects;
import tif.DirectoryIFD;
import tif.DirectoryIFD.EntryIFD;
import tif.DirectoryIdentifier;
import tif.TagValueTranslator;
import tif.tagspecs.TagIFD_Baseline;

public abstract class CameraMakerNote
{
    private final String cameraMake;

    CameraMakerNote(String cameraMake)
    {
        this.cameraMake = cameraMake;
    }

    /**
     * Creates the decoder for the camera that wrote the given primary image directory. The Make
     * match ignores case and surrounding whitespace and compares only the start, so
     * {@code NIKON CORPORATION} is recognised.
     *
     * @param ifd0
     *        the primary image directory (IFD0), which holds the Make tag
     * @return the decoder, or {@code null} if the directory is not IFD0 or the make is absent or
     *         unsupported
     *
     * @throws NullPointerException
     *         if {@code ifd0} is {@code null}
     */
    public static CameraMakerNote create(DirectoryIFD ifd0)
    {
        Objects.requireNonNull(ifd0, "ifd0 cannot be null");

        if (ifd0.getDirectoryType() == DirectoryIdentifier.IFD_DIRECTORY_IFD0 && ifd0.hasTag(TagIFD_Baseline.IFD_MAKE))
        {
            String make = TagValueTranslator.toStringValue(ifd0.getTagEntry(TagIFD_Baseline.IFD_MAKE)).trim();
            String key = make.toUpperCase(Locale.ROOT);

            if (key.startsWith("APPLE"))
            {
                return new AppleMakerNote(make);
            }

            if (key.startsWith("CANON"))
            {
                return new CanonMakerNote(make);
            }

            if (key.startsWith("NIKON"))
            {
                return new NikonMakerNote(make);
            }
        }

        return null;
    }

    /**
     * @return the Make tag value this decoder was created for
     */
    public String getCameraMake()
    {
        return cameraMake;
    }

    /**
     * @return the group label for tags decoded by this manufacturer's decoder, for example
     *         {@code Apple}
     */
    public abstract String getGroupName();

    /**
     * Decodes the MakerNote binary block into a structured IFD directory.
     *
     * <p>
     * Implementations must treat the data as untrusted. A header that does not match, a truncated
     * payload, or an out-of-range offset must result in {@code null} (or the entry being skipped),
     * and never an exception.
     * </p>
     *
     * @param entry
     *        the TIFF IFD entry containing the raw MakerNote data
     * @param parentOrder
     *        the byte order of the enclosing TIFF structure. Layouts that have no byte order of
     *        their own inherit it
     * @return the decoded MakerNote directory, or {@code null} if it cannot be decoded
     */
    public abstract DirectoryIFD handleMakerNote(EntryIFD entry, ByteOrder parentOrder);
}