package tekxit.projectbench.block;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

/** Remembers which survey the bench has open. Its screen and hologram come in stages 2 and 3. */
public class TileProjectBench extends TileEntity {

    private String selectedSurvey = "";

    public String getSelectedSurvey() {
        return selectedSurvey;
    }

    public void setSelectedSurvey(String name) {
        selectedSurvey = name == null ? "" : name;
        markDirty();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setString("Survey", selectedSurvey);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        selectedSurvey = tag.getString("Survey");
    }
}
