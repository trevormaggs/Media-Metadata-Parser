package tif.makernote;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import batch.MediaRecord;
import batch.MetadataInspectionEvent;
import tif.DirectoryIFD;
import tif.DirectoryIdentifier;
import tif.TagValueTranslator;
import tif.TifMetadataProvider;
import tif.DirectoryIFD.EntryIFD;
import tif.tagspecs.TagIFD_Baseline;

public abstract class CameraMakerNote
{
    /**
     * Extracts the camera manufacturer from the Make tag in the primary image directory (IFD0).
     *
     * @param tif
     *        the parsed TIFF metadata to search
     * @return the trimmed Make tag value, or an empty string if IFD0 or the Make tag is absent, or
     *         if the tag data is not a {@code String}. Never {@code null}
     */
    public static String getCameraMake(TifMetadataProvider tif)
    {
        Objects.requireNonNull(tif, "tif cannot be null");

        for (DirectoryIFD ifd : tif)
        {
            if (ifd.getDirectoryType() == DirectoryIdentifier.IFD_DIRECTORY_IFD0)
            {
                EntryIFD makeEntry = ifd.getTagEntry(TagIFD_Baseline.IFD_MAKE);

                if (makeEntry != null)
                {
                    String make = TagValueTranslator.toStringValue(makeEntry);

                    if (!make.isEmpty())
                    {
                        return make;
                    }
                }

                break;
            }
        }

        return "";
    }

    /**
     * @return the vendor group label (for example, {@code Apple}), or {@code null} if the make is
     *         unsupported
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

        return (vendor == null ? null : vendor.handleMakerNotes(entry));
    }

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

    public abstract String getGroupName();

    /**
     * Decodes the MakerNote binary block into a structured IFD directory.
     *
     * @param entry
     *        the TIFF IFD entry containing the raw MakerNote data
     * @return the decoded MakerNote directory, or {@code null} if it cannot be decoded
     */
    public abstract DirectoryIFD handleMakerNotes(EntryIFD entry);

    @Deprecated
    public abstract List<MetadataInspectionEvent> processMakerNote(EntryIFD entry, MediaRecord record);
}