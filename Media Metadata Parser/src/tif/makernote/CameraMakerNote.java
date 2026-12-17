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
    private final String cameraModel;

    CameraMakerNote(String cameraMake, String cameraModel)
    {
        this.cameraMake = cameraMake;
        this.cameraModel = cameraModel;
    }

    /**
     * Creates a camera-specific MakerNote decoder by identifying the manufacturer from the Make tag
     * in the primary image directory (IFD0).
     *
     * <p>
     * Matching is case-insensitive, ignores leading and trailing whitespace, and uses a
     * manufacturer name prefix. For example, {@code NIKON CORPORATION} is recognised as Nikon.
     * </p>
     *
     * @param ifd0
     *        the primary image directory (IFD0) containing the Make tag
     * @return the appropriate decoder, or {@code null} if the directory is not IFD0, the Make tag
     *         is absent, or the manufacturer is unsupported
     * 
     * @throws NullPointerException
     *         if {@code ifd0} is {@code null}
     */
    public static CameraMakerNote createDecoder(DirectoryIFD ifd0)
    {
        Objects.requireNonNull(ifd0, "ifd0 cannot be null");
        CameraMakerNote makernote = null;

        if (ifd0.getDirectoryType() == DirectoryIdentifier.IFD_DIRECTORY_IFD0 && ifd0.hasTag(TagIFD_Baseline.IFD_MAKE))
        {
            String make = TagValueTranslator.toStringValue(ifd0.getTagEntry(TagIFD_Baseline.IFD_MAKE));
            String model = (ifd0.hasTag(TagIFD_Baseline.IFD_MODEL) ? TagValueTranslator.toStringValue(ifd0.getTagEntry(TagIFD_Baseline.IFD_MODEL)) : "");
            String key = make.toUpperCase(Locale.ROOT);

            if (key.startsWith("APPLE"))
            {
                makernote = new AppleMakerNote(make, model);
            }

            else if (key.startsWith("CANON"))
            {
                makernote = new CanonMakerNote(make, model);
            }

            else if (key.startsWith("NIKON"))
            {
                makernote = new NikonMakerNote(make, model);
            }
        }

        return makernote;
    }

    /**
     * Retrieves the camera make that stems from the {@code Make} tag within the IFD0 directory.
     * 
     * @return the Make tag value this decoder was created for
     */
    public String getCameraMake()
    {
        return cameraMake;
    }

    /**
     * Retrieves the camera model that stems from the {@code Model} tag within the IFD0 directory.
     * 
     * @return the Model tag value
     */
    public String getCameraModel()
    {
        return cameraModel;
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
     * payload, or an out-of-range offset must return {@code null} and never throw an exception.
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