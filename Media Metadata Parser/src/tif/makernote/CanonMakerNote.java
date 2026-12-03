package tif.makernote;

import tif.DirectoryIFD;
import tif.DirectoryIFD.EntryIFD;

public class CanonMakerNote extends CameraMakerNote
{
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