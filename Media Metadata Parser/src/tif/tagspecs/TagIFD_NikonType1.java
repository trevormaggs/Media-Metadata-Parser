package tif.tagspecs;

import java.util.HashMap;
import java.util.Map;
import tif.DirectoryIdentifier;
import tif.RationalNumber;
import tif.TagHint;

/**
 * Tag definitions for the Nikon "Type 1" MakerNote, the layout with an 8-byte {@code Nikon\0\1\0}
 * header found in older Coolpix models (E700 to E950).
 *
 * <p>
 * This table is separate from {@link TagIFD_Nikon} because the same tag ID can carry a different
 * meaning across layouts. For example, {@code 0x0003} is Quality here and Color Mode in the modern
 * layout. Entries were verified against ExifTool output for a Coolpix 950 image.
 * </p>
 *
 * @author Trevor Maggs
 * @version 1.1
 */
public enum TagIFD_NikonType1 implements Taggable
{
    NIKON_TYPE(-1, "Maker Note Type", TagHint.HINT_STRING),
    NIKON_TYPE2_0X0002(0x0002, "Nikon Type 2 0x0002"),
    QUALITY(0x0003, "Quality"),
    COLOR_MODE(0x0004, "Color Mode"),
    IMAGE_ADJUSTMENT(0x0005, "Image Adjustment"),
    CCD_SENSITIVITY(0x0006, "CCD Sensitivity"),
    WHITE_BALANCE(0x0007, "White Balance"),
    FOCUS(0x0008, "Focus"),
    NIKON_TYPE2_0X0009(0x0009, "Nikon Type 2 0x0009", TagHint.HINT_STRING),
    DIGITAL_ZOOM(0x000A, "Digital Zoom"),
    CONVERTER(0x000B, "Converter"),
    NIKON_TYPE2_0X0F00(0x0F00, "Nikon Type 2 0x0f00");

    private static final Map<Integer, TagIFD_NikonType1> TAG_MAP = new HashMap<>();

    static
    {
        for (TagIFD_NikonType1 tag : values())
        {
            TAG_MAP.put(tag.numID, tag);
        }
    }

    private final int numID;
    private final TagHint hint;
    private final String desc;

    private TagIFD_NikonType1(int id, String desc)
    {
        this(id, desc, TagHint.HINT_DEFAULT);
    }

    private TagIFD_NikonType1(int id, String desc, TagHint clue)
    {
        this.numID = id;
        this.desc = desc;
        this.hint = clue;
    }

    @Override
    public int getNumberID()
    {
        return numID;
    }

    @Override
    public TagHint getHint()
    {
        return hint;
    }

    @Override
    public DirectoryIdentifier getDirectoryType()
    {
        return DirectoryIdentifier.EXIF_DIRECTORY_MAKER_NOTES;
    }

    @Override
    public String getDescription()
    {
        return desc;
    }

    /**
     * Returns the Type 1 tag associated with the specified ID.
     *
     * @param tagID
     *        the numeric tag identifier
     * @return the matching tag, or a {@link TagIFD_Unknown} if the ID is not defined. Never
     *         {@code null}
     */
    public static Taggable getTag(int tagID)
    {
        TagIFD_NikonType1 tag = TAG_MAP.get(tagID);

        return (tag != null ? tag : new TagIFD_Unknown(tagID, DirectoryIdentifier.EXIF_DIRECTORY_MAKER_NOTES));
    }

    /**
     * Translates the raw value into display text. Only {@code DigitalZoom} has its own formatting.
     * The default rational formatting shows {@code 1.0} for a zoom of 100/100, where ExifTool shows
     * {@code 1}.
     *
     * @param val
     *        the raw extracted value, which may be {@code null}
     * @return the formatted value, or an empty string if there is no value
     */
    @Override
    public String translate(Object val)
    {
        if (this == DIGITAL_ZOOM && val instanceof RationalNumber)
        {
            return ((RationalNumber) val).toSignificantString(10);
        }

        return Taggable.super.translate(val);
    }
}