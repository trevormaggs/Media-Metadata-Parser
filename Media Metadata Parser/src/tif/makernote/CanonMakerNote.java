package tif.makernote;

import java.nio.ByteOrder;
import tif.DirectoryIFD;
import tif.DirectoryIFD.EntryIFD;

public class CanonMakerNote extends CameraMakerNote
{
    public CanonMakerNote(ByteOrder order)
    {
        super(order);
    }

    @Override
    public String getGroupName()
    {
        return "Canon";
    }

    @Override
    public DirectoryIFD handleMakerNote(EntryIFD entry)
    {
        // TODO Auto-generated method stub
        return null;
    }
}