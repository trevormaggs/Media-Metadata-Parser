package tif.makernote;

import java.nio.charset.StandardCharsets;
import tif.DirectoryIFD;
import tif.DirectoryIFD.EntryIFD;

public class NikonMakerNote extends CameraMakerNote
{
    private static final byte[] NIKON_IDENTIFIER = "Nikon\0".getBytes(StandardCharsets.UTF_8);

    @Override
    public String getGroupName()
    {
        return "Nikon";
    }

    @Override
    public DirectoryIFD handleMakerNote(EntryIFD entry)
    {
        // TODO Auto-generated method stub
        return null;
    }
}