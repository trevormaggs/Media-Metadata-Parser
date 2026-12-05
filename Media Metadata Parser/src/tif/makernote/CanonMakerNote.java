package tif.makernote;

import java.nio.ByteOrder;
import tif.DirectoryIFD;
import tif.DirectoryIFD.EntryIFD;

public class CanonMakerNote extends CameraMakerNote
{
    public CanonMakerNote(String make)
    {
        super(make);
    }

    @Override
    public String getGroupName()
    {
        return "Canon";
    }

    @Override
    public DirectoryIFD handleMakerNote(EntryIFD entry, ByteOrder parentOrder)
    {
        // TODO Auto-generated method stub
        return null;
    }
}