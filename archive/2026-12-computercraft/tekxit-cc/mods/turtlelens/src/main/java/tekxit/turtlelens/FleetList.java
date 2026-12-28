package tekxit.turtlelens;

import dan200.computercraft.api.turtle.ITurtleAccess;
import dan200.computercraft.api.turtle.ITurtleUpgrade;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.shared.computer.blocks.TileComputerBase;
import dan200.computercraft.shared.turtle.blocks.TileTurtle;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * world/turtlelens/turtles.json: every loaded turtle and computer, read straight from the world, so
 * Claude knows where each turtle really is (and the base computer's id) without any Lua running.
 * Uses CC:Tweaked 1.89.2's internal tile classes; that version is the last for 1.12.2, so they won't move.
 */
public final class FleetList {

    private FleetList() {
    }

    public static File write() throws IOException {
        List<Map<String, Object>> turtles = new ArrayList<>();
        List<Map<String, Object>> computers = new ArrayList<>();
        for (WorldServer world : DimensionManager.getWorlds()) {
            int dim = world.provider.getDimension();
            for (TileEntity te : new ArrayList<>(world.loadedTileEntityList)) {
                if (!(te instanceof TileComputerBase) || te.isInvalid()) continue;
                TileComputerBase c = (TileComputerBase) te;
                BlockPos p = te.getPos();
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", c.getComputerID());
                m.put("label", c.getLabel());
                m.put("dim", dim);
                m.put("x", p.getX());
                m.put("y", p.getY());
                m.put("z", p.getZ());
                if (te instanceof TileTurtle) {
                    ITurtleAccess t = ((TileTurtle) te).getAccess();
                    m.put("f", LensPeripheral.facingNumber(t.getDirection()));
                    m.put("fuel", t.getFuelLevel());
                    m.put("left", upgradeName(t.getUpgrade(TurtleSide.Left)));
                    m.put("right", upgradeName(t.getUpgrade(TurtleSide.Right)));
                    turtles.add(m);
                } else {
                    ResourceLocation block = te.getBlockType() == null ? null : te.getBlockType().getRegistryName();
                    m.put("block", block == null ? null : block.toString());
                    computers.add(m);
                }
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("time", System.currentTimeMillis());
        out.put("turtles", turtles);
        out.put("computers", computers);
        File file = new File(LensFiles.root(), "turtles.json");
        LensFiles.writeJson(file, out);
        return file;
    }

    private static String upgradeName(ITurtleUpgrade u) {
        return u == null ? null : u.getUpgradeID().toString();
    }
}
