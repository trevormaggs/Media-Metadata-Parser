package tif;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import batch.MediaRecord;
import batch.MetadataInspectionEvent;
import tif.DirectoryIFD.EntryIFD;
import tif.tagspecs.AppleMakerNote;
import tif.tagspecs.CanonMakerNote;
import tif.tagspecs.NikonMakerNote;
import tif.tagspecs.TagIFD_Baseline;

public abstract class CameraMarkerNote2
{
    private static final List<CameraMarkerNote2> CAMERA_MAKER;

    static
    {
        List<CameraMarkerNote2> vendors = new ArrayList<>();

        vendors.add(new AppleMakerNote());
        vendors.add(new CanonMakerNote());
        vendors.add(new NikonMakerNote());
        // vendors.add(new SamsungMakerNote());
        // vendors.add(new SonyMakerNote());

        CAMERA_MAKER = Collections.unmodifiableList(vendors);
    }

    public static DirectoryIFD handle(String cameraMake, EntryIFD entry)
    {
        if (cameraMake != null && !cameraMake.isEmpty())
        {
            for (CameraMarkerNote2 vendor : CAMERA_MAKER)
            {
                if (vendor.isVendorSupported(cameraMake))
                {
                    return vendor.handleMakerNotes(entry);
                }
            }
        }

        return null;
    }

    public static String getCameraTypeMakerNote(TifMetadataProvider tif)
    {
        String cameraMake = "";

        for (DirectoryIFD ifd : tif)
        {
            if (ifd.getDirectoryType() == DirectoryIdentifier.IFD_DIRECTORY_IFD0)
            {
                EntryIFD makeEntry = ifd.getTagEntry(TagIFD_Baseline.IFD_MAKE);

                if (makeEntry != null && makeEntry.getData() != null)
                {
                    cameraMake = makeEntry.getData().toString().trim();
                }

                break;
            }
        }

        return cameraMake;
    }

    /**
     * Determines whether this parser supports the given camera make string.
     *
     * @param cameraMake
     *        the camera manufacturer make string extracted from the image container
     * @return {@code true} if the make agrees with the camera type (case-insensitive), otherwise
     *         {@code false}
     */
    public abstract boolean isVendorSupported(String cameraMake);

    /**
     * Parses the MakerNote binary block into structured inspection events.
     *
     * @param entry
     *        the TIFF IFD entry that encapsulates the raw MakerNote byte array to be unpacked
     * @param record
     *        the target media record associated with the inspection batch
     * @return a list of {@link MetadataInspectionEvent} items
     */
    public abstract List<MetadataInspectionEvent> processMakerNote(EntryIFD entry, MediaRecord record);

    /**
     * Decodes the MakerNote binary block into a structured IFD directory.
     *
     * @param entry
     *        the TIFF IFD entry containing the raw MakerNote data
     * @return the decoded MakerNote directory, or {@code null} if it cannot be decoded
     */
    public abstract DirectoryIFD handleMakerNotes(EntryIFD entry);

    @Deprecated
    public static List<MetadataInspectionEvent> process(String cameraMake, EntryIFD entry, MediaRecord record)
    {
        if (cameraMake != null && !cameraMake.isEmpty())
        {
            for (CameraMarkerNote2 vendor : CAMERA_MAKER)
            {
                if (vendor.isVendorSupported(cameraMake))
                {
                    return vendor.processMakerNote(entry, record);
                }
            }
        }

        return Collections.emptyList();
    }
}