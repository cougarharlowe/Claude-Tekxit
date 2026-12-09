package tekxit.projectbench.block;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import tekxit.projectbench.survey.SurveyStore;

import javax.annotation.Nullable;

/**
 * The Projection Bench's settings: which survey it projects and how. The hologram itself is drawn
 * on each client by HologramRenderer; the server only keeps and syncs these values.
 */
public class TileProjectionBench extends TileEntity {

    public static final int MAX_SIZE = 8;
    public static final int MAX_HEIGHT = 8;

    public enum Setting {
        SURVEY, ON, SIZE, YAW, SPIN, HEIGHT, LAYER, COLOURS;

        public static Setting byId(int id) {
            Setting[] all = values();
            return id >= 0 && id < all.length ? all[id] : null;
        }
    }

    private String survey = "";
    private boolean on = true;
    /** Width of the hologram's longest side, in blocks. */
    private int size = 3;
    /** Turn, in degrees (steps of 15). */
    private int yaw;
    /** 0 still, 1 slow, 2 fast. */
    private int spin = 1;
    /** Extra blocks between the bench and the hologram. */
    private int height;
    /** -1 shows every layer; otherwise layers 0 to this one (a cut-away view). */
    private int layer = -1;
    /** True: each block in its own map colour. False: all hologram blue. */
    private boolean blockColours = true;

    public String getSurvey() {
        return survey;
    }

    public boolean isOn() {
        return on;
    }

    public int getSize() {
        return size;
    }

    public int getYaw() {
        return yaw;
    }

    public int getSpin() {
        return spin;
    }

    public int getHeight() {
        return height;
    }

    public int getLayer() {
        return layer;
    }

    public boolean isBlockColours() {
        return blockColours;
    }

    /** Server side: apply one change from a player's screen, clamped, then sync to everyone nearby. */
    public void apply(Setting setting, int value, String text) {
        switch (setting) {
            case SURVEY:
                String name = SurveyStore.cleanName(text);
                if (name == null || !SurveyStore.exists(name)) {
                    return;
                }
                if (!name.equals(survey)) {
                    layer = -1;
                }
                survey = name;
                break;
            case ON:
                on = value != 0;
                break;
            case SIZE:
                size = MathHelper.clamp(value, 1, MAX_SIZE);
                break;
            case YAW:
                yaw = Math.floorMod(value, 360);
                break;
            case SPIN:
                spin = MathHelper.clamp(value, 0, 2);
                break;
            case HEIGHT:
                height = MathHelper.clamp(value, 0, MAX_HEIGHT);
                break;
            case LAYER:
                layer = Math.max(-1, Math.min(value, 255));
                break;
            case COLOURS:
                blockColours = value != 0;
                break;
            default:
                return;
        }
        markDirty();
        if (world != null && !world.isRemote) {
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 3);
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        writeSettings(tag);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        readSettings(tag);
    }

    private void writeSettings(NBTTagCompound tag) {
        tag.setString("Survey", survey);
        tag.setBoolean("On", on);
        tag.setInteger("Size", size);
        tag.setInteger("Yaw", yaw);
        tag.setInteger("Spin", spin);
        tag.setInteger("Height", height);
        tag.setInteger("Layer", layer);
        tag.setBoolean("BlockColours", blockColours);
    }

    private void readSettings(NBTTagCompound tag) {
        survey = tag.getString("Survey");
        on = !tag.hasKey("On") || tag.getBoolean("On");
        size = tag.hasKey("Size") ? MathHelper.clamp(tag.getInteger("Size"), 1, MAX_SIZE) : 3;
        yaw = Math.floorMod(tag.getInteger("Yaw"), 360);
        spin = tag.hasKey("Spin") ? MathHelper.clamp(tag.getInteger("Spin"), 0, 2) : 1;
        height = MathHelper.clamp(tag.getInteger("Height"), 0, MAX_HEIGHT);
        layer = tag.hasKey("Layer") ? Math.max(-1, tag.getInteger("Layer")) : -1;
        blockColours = !tag.hasKey("BlockColours") || tag.getBoolean("BlockColours");
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        NBTTagCompound tag = super.getUpdateTag();
        writeSettings(tag);
        return tag;
    }

    @Nullable
    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeSettings(tag);
        return new SPacketUpdateTileEntity(pos, 0, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity pkt) {
        readSettings(pkt.getNbtCompound());
    }

    @Override
    public void handleUpdateTag(NBTTagCompound tag) {
        super.readFromNBT(tag);
        readSettings(tag);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        int r = size + 1;
        return new AxisAlignedBB(pos.getX() - r, pos.getY(), pos.getZ() - r,
                pos.getX() + 1 + r, pos.getY() + 2 + height + size + 1, pos.getZ() + 1 + r);
    }

    @SideOnly(Side.CLIENT)
    @Override
    public double getMaxRenderDistanceSquared() {
        return 96.0D * 96.0D;
    }
}
