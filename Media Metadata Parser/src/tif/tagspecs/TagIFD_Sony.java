package tif.tagspecs;

import java.util.HashMap;
import java.util.Map;
import tif.DirectoryIFD.EntryIFD;
import tif.DirectoryIdentifier;
import tif.TagHint;

/**
 * Tag definitions for the Canon MakerNote ({@code EXIF_MAKER_NOTE} via tag {@code 0x927C}).
 *
 * <p>
 * Display names follow descriptive labels aligned with ExifTool ({@code Canon.pm}). Tag IDs not
 * listed here resolve as {@link TagIFD_Unknown}. Multi-value {@code SHORT} arrays such as
 * Camera Settings and Shot Info can be expanded into separate entries via {@link #expand}.
 * </p>
 *
 * <p>
 * Several decoding algorithms, APEX/EV conversions, sentinel rules, and value lookup tables in
 * this class follow Phil Harvey's ExifTool Perl implementation ({@code Canon.pm}).
 * </p>
 *
 * @author Trevor Maggs
 * @version 1.0
 */
public enum TagIFD_Sony implements Taggable
{
    CAMERA_SETTINGS(0x0001, "Camera Settings", TagHint.HINT_DEFAULT);

    private static final Map<Integer, TagIFD_Sony> TAG_MAP = new HashMap<>();

    static
    {
        for (TagIFD_Sony tag : values())
        {
            TAG_MAP.put(tag.numID, tag);
        }
    }

    private final int numID;
    private final String desc;
    private final TagHint hint;

    private TagIFD_Sony(int id, String desc)
    {
        this(id, desc, TagHint.HINT_DEFAULT);
    }

    private TagIFD_Sony(int id, String desc, TagHint hint)
    {
        this.numID = id;
        this.desc = desc;
        this.hint = hint;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getNumberID()
    {
        return numID;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public TagHint getHint()
    {
        return hint;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public DirectoryIdentifier getDirectoryType()
    {
        return DirectoryIdentifier.EXIF_DIRECTORY_MAKER_NOTES;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getDescription()
    {
        return desc;
    }

    /**
     * Resolves a numeric tag ID to a {@link TagIFD_Sony} constant, or wraps unknown IDs in a
     * {@link TagIFD_Unknown} instance.
     *
     * @param tagID
     *        the 16-bit tag identifier to look up
     * @return a matching {@link TagIFD_Sony} or a {@link TagIFD_Unknown} fallback
     */
    public static Taggable getTag(int tagID)
    {
        TagIFD_Sony tag = TAG_MAP.get(tagID);
        return (tag != null ? tag : new TagIFD_Unknown(tagID, DirectoryIdentifier.EXIF_DIRECTORY_MAKER_NOTES));
    }

    /**
     * Translates a raw tag value into a display string for tags that define custom formatting.
     *
     * @param val
     *        the raw value object associated with the entry
     * @return a formatted string representation, or an empty string if {@code val} is {@code null}
     */
    @Override
    public String translate(Object val)
    {
        if (val != null)
        {
            switch (this)
            {
                default:
                    return Taggable.super.translate(val);
            }
        }

        return "";
    }

    /**
     * Since some tags yield multiple items, it is not possible for sub-translate method to handle a
     * single line, therefore, this method overrides it by expanding the specified tag into the
     * lines to display, using a map.
     *
     * @param entry
     *        the entry holding this tag's data
     * @return an insertion-ordered map of display name to formatted value
     */
    @Override
    public Map<String, String> expand(EntryIFD entry)
    {
        Map<String, String> map = null;

        return (map == null || map.isEmpty() ? Taggable.super.expand(entry) : map);
    }
}