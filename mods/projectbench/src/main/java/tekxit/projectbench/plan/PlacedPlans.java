package tekxit.projectbench.plan;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The plans shown in the world, saved with it (data/projectbench_plans.dat), one entry per survey. */
public class PlacedPlans extends WorldSavedData {

    public static final String ID = "projectbench_plans";
    public static final int MAX_SHOWN = 32;

    private final Map<String, PlacedPlan> plans = new LinkedHashMap<>();

    public PlacedPlans() {
        super(ID);
    }

    public PlacedPlans(String id) {
        super(id);
    }

    /** The server's one list (kept with the overworld's data, whichever world asks). */
    public static PlacedPlans get(World world) {
        MapStorage storage = world.getMapStorage();
        PlacedPlans data = (PlacedPlans) storage.getOrLoadData(PlacedPlans.class, ID);
        if (data == null) {
            data = new PlacedPlans();
            storage.setData(ID, data);
        }
        return data;
    }

    public Collection<PlacedPlan> all() {
        return plans.values();
    }

    public List<PlacedPlan> snapshot() {
        return new ArrayList<>(plans.values());
    }

    public PlacedPlan get(String survey) {
        return plans.get(survey);
    }

    public void put(PlacedPlan plan) {
        plans.put(plan.survey, plan);
        markDirty();
    }

    /** Only the time stamp changed: no need to save. */
    public void restamp(PlacedPlan plan) {
        plans.put(plan.survey, plan);
    }

    public boolean remove(String survey) {
        boolean had = plans.remove(survey) != null;
        if (had) {
            markDirty();
        }
        return had;
    }

    public int clear() {
        int n = plans.size();
        plans.clear();
        markDirty();
        return n;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        plans.clear();
        NBTTagList list = tag.getTagList("Plans", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            PlacedPlan p = PlacedPlan.read(list.getCompoundTagAt(i));
            if (!p.survey.isEmpty()) {
                plans.put(p.survey, p);
            }
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (PlacedPlan p : plans.values()) {
            list.appendTag(p.write());
        }
        tag.setTag("Plans", list);
        return tag;
    }
}
