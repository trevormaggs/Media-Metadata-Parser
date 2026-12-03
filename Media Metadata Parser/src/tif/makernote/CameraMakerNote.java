package tif.makernote;

import java.util.Locale;
import java.util.Objects;
import tif.DirectoryIFD;
import tif.DirectoryIFD.EntryIFD;
import tif.DirectoryIdentifier;
import tif.TagValueTranslator;
import tif.TifMetadataProvider;
import tif.tagspecs.TagIFD_Baseline;

/**
 * Base class for decoding camera manufacturer MakerNotes embedded in EXIF metadata.
 *
 * <p>
 * A MakerNote is a proprietary binary block whose layout differs for each manufacturer. Each
 * supported manufacturer has a subclass that decodes its own layout into a {@link DirectoryIFD}.
 * The static methods of this class select the right subclass from the {@code Make} tag, so callers
 * never need to know which vendors exist.
 * </p>
 *
 * <p>
 * To support a new manufacturer, extend this class and add a matching branch to
 * {@link #createVendor(String)}. Subclasses should be stateless, because a new instance is created
 * for each lookup.
 * </p>
 *
 * @author Trevor Maggs
 * @version 1.0
 */
public abstract class CameraMakerNote
{
    /**
     * Extracts the camera manufacturer from the {@code Make} tag in the primary image directory
     * (IFD0).
     *
     * @param tif
     *        the parsed TIFF metadata to search
     * @return the Make tag value as text, or an empty string if IFD0 or the Make tag is absent or
     *         empty. Never {@code null}
     *
     * @throws NullPointerException
     *         if {@code tif} is {@code null}
     */
    public static String getCameraMake(TifMetadataProvider tif)
    {
        Objects.requireNonNull(tif, "tif cannot be null");

        for (DirectoryIFD ifd : tif)
        {
            String make = getCameraMake(ifd);

            if (!make.isEmpty())
            {
                return make;
            }
        }

        return "";
    }

    /**
     * Extracts the camera manufacturer from the {@code Make} tag of the given directory, which must
     * be the primary image directory (IFD0).
     *
     * @param dir
     *        the directory to read. Any other directory type yields an empty string
     * @return the Make tag value as text, or an empty string if the directory is not IFD0 or the
     *         Make tag is absent or empty. Never {@code null}
     *
     * @throws NullPointerException
     *         if {@code dir} is {@code null}
     */
    public static String getCameraMake(DirectoryIFD dir)
    {
        Objects.requireNonNull(dir, "dir cannot be null");

        if (dir.getDirectoryType() == DirectoryIdentifier.IFD_DIRECTORY_IFD0 && dir.hasTag(TagIFD_Baseline.IFD_MAKE))
        {
            String make = TagValueTranslator.toStringValue(dir.getTagEntry(TagIFD_Baseline.IFD_MAKE));

            if (!make.isEmpty())
            {
                return make;
            }
        }

        return "";
    }

    /**
     * Returns the group label used to display tags decoded from the MakerNote of the given
     * manufacturer, for example {@code Apple}.
     *
     * @param cameraMake
     *        the Make tag value. It may be empty but not {@code null}
     * @return the vendor group label, or {@code null} if the make is unsupported
     *
     * @throws NullPointerException
     *         if {@code cameraMake} is {@code null}
     */
    public static String getVendorGroup(String cameraMake)
    {
        CameraMakerNote vendor = createVendor(cameraMake);

        return (vendor == null ? null : vendor.getGroupName());
    }

    /**
     * Decodes the MakerNote for the given camera make.
     *
     * @param cameraMake
     *        the Make tag value. It may be empty but not {@code null}
     * @param entry
     *        the TIFF entry holding the raw MakerNote data
     * @return the decoded directory, or {@code null} if the make is unsupported or the MakerNote
     *         cannot be decoded
     *
     * @throws NullPointerException
     *         if {@code cameraMake} or {@code entry} is {@code null}
     */
    public static DirectoryIFD handle(String cameraMake, EntryIFD entry)
    {
        Objects.requireNonNull(cameraMake, "cameraMake cannot be null");
        Objects.requireNonNull(entry, "entry cannot be null");
        CameraMakerNote vendor = createVendor(cameraMake);

        return (vendor == null ? null : vendor.handleMakerNote(entry));
    }

    /**
     * Selects the decoder for the given camera make. The match ignores case and leading or
     * trailing whitespace, and only compares the start of the string, so that values such as
     * {@code NIKON CORPORATION} are recognised.
     *
     * @param cameraMake
     *        the Make tag value
     * @return a new decoder for the manufacturer, or {@code null} if the make is unsupported
     *
     * @throws NullPointerException
     *         if {@code cameraMake} is {@code null}
     */
    private static CameraMakerNote createVendor(String cameraMake)
    {
        String make = cameraMake.trim().toUpperCase(Locale.ROOT);

        if (make.startsWith("APPLE"))
        {
            return new AppleMakerNote();
        }

        if (make.startsWith("CANON"))
        {
            return new CanonMakerNote();
        }

        if (make.startsWith("NIKON"))
        {
            return new NikonMakerNote();
        }

        return null;
    }

    /**
     * Returns the group label for tags decoded by this manufacturer's decoder. It is used as the
     * display group, in place of the generic directory name.
     *
     * @return the group label, for example {@code Apple}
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
     * @return the decoded MakerNote directory, or {@code null} if it cannot be decoded
     */
    public abstract DirectoryIFD handleMakerNote(EntryIFD entry);
}