package tekxit.turtlelens.compat.ae2;

import appeng.api.AEApi;
import appeng.api.config.SecurityPermissions;
import appeng.api.definitions.IItemDefinition;
import appeng.api.implementations.ICraftingPatternItem;
import appeng.api.networking.IGridHost;
import appeng.api.networking.IGridNode;
import appeng.api.networking.crafting.ICraftingPatternDetails;
import appeng.api.networking.security.ISecurityGrid;
import appeng.api.parts.IPart;
import appeng.api.parts.IPartHost;
import appeng.api.storage.data.IAEItemStack;
import appeng.api.util.AEPartLocation;
import appeng.container.implementations.ContainerPatternTerm;
import appeng.parts.reporting.PartPatternTerminal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldServer;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;
import tekxit.turtlelens.machine.LensFakePlayer;
import tekxit.turtlelens.machine.Patterns;
import tekxit.turtlelens.machine.ScreenException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Encodes AE2 patterns on an ME Pattern Terminal (the cable part) or an AE2 Stuff Pattern Encoder block.
 *
 * Nothing is ever made out of thin air or lost: everything that can be refused is refused before the blank
 * leaves the buffer, the whole job happens inside one server tick, and the machine is put back exactly as it
 * was found (ghost grid, mode, its own blanks) whether it worked or not. The machine's own blanks are set aside
 * while it works, so the one blank used is always the caller's. If no pattern reaches the buffer, the blank goes back.
 */
public final class PatternMaker implements Patterns.Maker {

    private static final String ENCODER = "net.bdew.ae2stuff.machines.encoder.TileEncoder";
    /** AE2 Stuff encoder slots: 0-8 ghost grid, 9 ghost result, 10 blanks, 11 a preview of the pattern. */
    private static final int RESULT = 9, BLANKS = 10, PREVIEW = 11;

    @Override
    public Map<String, Object> encode(WorldServer world, BlockPos pos, EnumFacing face, Patterns.Spec spec, IItemHandler buffer)
        throws ScreenException {
        TileEntity te = world.getTileEntity(pos);
        LensFakePlayer player = LensFakePlayer.get(world);
        if (te instanceof IPartHost) {
            IPart part = ((IPartHost) te).getPart(AEPartLocation.fromFacing(face));
            if (part == null) throw new ScreenException("No terminal on the " + face.getName() + " side of that cable (the side facing me)");
            if (!(part instanceof PartPatternTerminal)) throw new ScreenException("That is not a Pattern Terminal (only the plain one works)");
            network(part.getGridNode(), player);
            return terminal(world, pos, face, (PartPatternTerminal) part, spec, buffer, player);
        }
        if (te != null && te.getClass().getName().equals(ENCODER) && te instanceof IInventory) {
            if (!spec.crafting) throw new ScreenException("The AE2 Stuff Pattern Encoder only makes crafting patterns; use a Pattern Terminal for processing");
            if (Boolean.FALSE.equals(spec.substitute)) {
                throw new ScreenException("The AE2 Stuff Pattern Encoder always allows substitutes; use a Pattern Terminal for substitute=false");
            }
            network(((IGridHost) te).getGridNode(AEPartLocation.INTERNAL), player);
            return encoder(world, pos, face, te, (IInventory) te, spec, buffer);
        }
        throw new ScreenException("That is not a Pattern Terminal or an AE2 Stuff Pattern Encoder");
    }

    /** The same conditions a player meets: the network is on, and a Security Terminal (if any) lets us craft. */
    private static void network(IGridNode node, EntityPlayer player) throws ScreenException {
        if (node == null || node.getGrid() == null || !node.isActive()) throw new ScreenException("The ME network is off or has no channel there");
        ISecurityGrid sec = node.getGrid().getCache(ISecurityGrid.class);
        if (sec != null && sec.isAvailable() && !sec.hasPermission(player, SecurityPermissions.CRAFT)) throw new ScreenException("ae2 security denied");
    }

    // ---------- ME Pattern Terminal ----------

    private static Map<String, Object> terminal(WorldServer world, BlockPos pos, EnumFacing face, PartPatternTerminal part, Patterns.Spec spec,
                                                IItemHandler buffer, LensFakePlayer player) throws ScreenException {
        IItemHandlerModifiable grid = inv(part, "crafting"), outs = inv(part, "output"), pats = inv(part, "pattern");
        if (!pats.getStackInSlot(1).isEmpty()) throw new ScreenException("The terminal already holds an encoded pattern; take it out first");
        if (!pats.getStackInSlot(0).isEmpty() && !isBlank(pats.getStackInSlot(0))) throw new ScreenException("The terminal's blank pattern slot holds something else");
        ItemStack result = spec.crafting ? craft(world, spec) : ItemStack.EMPTY;
        int blankSlot = blankSlot(spec, buffer);

        player.reset();
        BlockPos stand = pos.offset(face);
        player.setPosition(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5);
        Container screen = null;
        try {
            part.onActivate(player, EnumHand.MAIN_HAND, new Vec3d(0.5, 0.5, 0.5));
            screen = player.captured();
            if (screen == null) throw new ScreenException("The Pattern Terminal would not open (protected area?)");
            // AE2 shows the plain terminal screen to someone who may not craft
            if (!(screen instanceof ContainerPatternTerm)) throw new ScreenException("ae2 security denied");
            ContainerPatternTerm term = (ContainerPatternTerm) screen;

            boolean oldMode = part.isCraftingRecipe(), oldSub = part.isSubstitution();
            ItemStack[] oldGrid = copy(grid), oldOuts = copy(outs);
            ItemStack oldBlanks = pats.getStackInSlot(0).copy();
            Job job = new Job(world, stand, spec, buffer, blankSlot);
            try {
                term.setCraftingMode(spec.crafting);
                term.setSubstitute(Boolean.TRUE.equals(spec.substitute));
                for (int i = 0; i < grid.getSlots(); i++) grid.setStackInSlot(i, i < 9 ? spec.inputs[i].copy() : ItemStack.EMPTY);
                if (!spec.crafting) {
                    for (int i = 0; i < outs.getSlots(); i++) outs.setStackInSlot(i, i < spec.outputs.size() ? spec.outputs.get(i).copy() : ItemStack.EMPTY);
                }
                pats.setStackInSlot(0, job.takeBlank());
                term.encode();
                ItemStack made = pats.getStackInSlot(1).copy();
                if (!pats.getStackInSlot(0).isEmpty()) throw new ScreenException("The terminal did not use the blank pattern");
                return job.deliver(made, result, "terminal");
            } finally {
                pats.setStackInSlot(1, ItemStack.EMPTY);
                pats.setStackInSlot(0, oldBlanks);
                term.setCraftingMode(oldMode);
                term.setSubstitute(oldSub);
                for (int i = 0; i < oldGrid.length; i++) grid.setStackInSlot(i, oldGrid[i]);
                for (int i = 0; i < oldOuts.length; i++) outs.setStackInSlot(i, oldOuts[i]);
                job.giveBackIfUnused();
            }
        } finally {
            if (screen != null) {
                try {
                    screen.onContainerClosed(player);
                } catch (RuntimeException ignored) {
                    // a screen that dislikes being closed by a fake player: nothing of ours is in it
                }
            }
            player.reset();
        }
    }

    private static IItemHandlerModifiable inv(PartPatternTerminal part, String name) throws ScreenException {
        IItemHandler h = part.getInventoryByName(name);
        if (!(h instanceof IItemHandlerModifiable)) throw new ScreenException("This Pattern Terminal has no " + name + " slots the lens knows");
        return (IItemHandlerModifiable) h;
    }

    private static ItemStack[] copy(IItemHandler h) {
        ItemStack[] out = new ItemStack[h.getSlots()];
        for (int i = 0; i < out.length; i++) out[i] = h.getStackInSlot(i).copy();
        return out;
    }

    // ---------- AE2 Stuff Pattern Encoder ----------

    /**
     * The block keeps its "encoded" slot filled with a preview whenever it has a recipe and a blank; a player taking
     * the preview gets a copy and the block eats one blank. This does the same with the caller's blank.
     */
    private static Map<String, Object> encoder(WorldServer world, BlockPos pos, EnumFacing face, TileEntity te, IInventory inv,
                                               Patterns.Spec spec, IItemHandler buffer) throws ScreenException {
        ItemStack oldBlanks = inv.getStackInSlot(BLANKS).copy();
        if (!oldBlanks.isEmpty() && !isBlank(oldBlanks)) throw new ScreenException("The encoder's blank pattern slot holds something else");
        ItemStack result = craft(world, spec);
        int blankSlot = blankSlot(spec, buffer);
        ItemStack[] old = new ItemStack[RESULT + 1];
        for (int i = 0; i < old.length; i++) old[i] = inv.getStackInSlot(i).copy();
        Job job = new Job(world, pos.offset(face), spec, buffer, blankSlot);
        try {
            for (int i = 0; i < 9; i++) inv.setInventorySlotContents(i, spec.inputs[i].copy());
            inv.setInventorySlotContents(RESULT, result.copy());
            inv.setInventorySlotContents(BLANKS, job.takeBlank());
            te.markDirty();
            ItemStack made = inv.getStackInSlot(PREVIEW).copy();
            inv.setInventorySlotContents(BLANKS, ItemStack.EMPTY); // the blank this pattern is made of
            return job.deliver(made, result, "encoder");
        } finally {
            for (int i = 0; i < old.length; i++) inv.setInventorySlotContents(i, old[i]);
            inv.setInventorySlotContents(BLANKS, oldBlanks);
            te.markDirty();
            job.giveBackIfUnused();
        }
    }

    // ---------- shared ----------

    /** One blank out, one encoded pattern in, or the blank back. */
    private static final class Job {
        private final WorldServer world;
        private final BlockPos floor;
        private final Patterns.Spec spec;
        private final IItemHandler buffer;
        private final int blankSlot;
        private ItemStack held = ItemStack.EMPTY;

        Job(WorldServer world, BlockPos floor, Patterns.Spec spec, IItemHandler buffer, int blankSlot) {
            this.world = world;
            this.floor = floor;
            this.spec = spec;
            this.buffer = buffer;
            this.blankSlot = blankSlot;
        }

        /** Takes the blank out of the buffer; the machine gets a copy, the real one is kept here until a pattern is delivered. */
        ItemStack takeBlank() throws ScreenException {
            held = buffer.extractItem(blankSlot, 1, false);
            if (held.isEmpty()) throw new ScreenException("No blank pattern in slot " + (blankSlot + 1));
            return held.copy();
        }

        Map<String, Object> deliver(ItemStack made, ItemStack result, String target) throws ScreenException {
            if (made.isEmpty() || made.getCount() != 1 || !(made.getItem() instanceof ICraftingPatternItem)) {
                throw new ScreenException("The machine did not encode that recipe");
            }
            ICraftingPatternDetails d = details(world, made);
            if (d.isCraftable() != spec.crafting) throw new ScreenException("The machine encoded the wrong kind of pattern");
            if (spec.crafting && !same(d.getOutputs(), result)) throw new ScreenException("The machine encoded a different output");
            Map<String, Object> out = describe(d);
            int into = -1;
            if (spec.intoSlot >= 0) {
                if (buffer.insertItem(spec.intoSlot, made, true).isEmpty()) into = spec.intoSlot;
                else throw new ScreenException("No room for the pattern in slot " + (spec.intoSlot + 1));
            } else {
                for (int i = 0; i < buffer.getSlots() && into < 0; i++) if (buffer.insertItem(i, made, true).isEmpty()) into = i;
                if (into < 0) throw new ScreenException("No room for the encoded pattern");
            }
            if (!buffer.insertItem(into, made, false).isEmpty()) throw new ScreenException("No room for the encoded pattern");
            held = ItemStack.EMPTY; // used
            out.put("slot", into + 1);
            out.put("blankSlot", blankSlot + 1);
            out.put("target", target);
            return out;
        }

        void giveBackIfUnused() {
            if (held.isEmpty()) return;
            ItemStack rest = buffer.insertItem(blankSlot, held, false);
            for (int i = 0; i < buffer.getSlots() && !rest.isEmpty(); i++) rest = buffer.insertItem(i, rest, false);
            held = ItemStack.EMPTY;
            if (!rest.isEmpty()) InventoryHelper.spawnItemStack(world, floor.getX() + 0.5, floor.getY() + 0.5, floor.getZ() + 0.5, rest);
        }
    }

    private static boolean same(IAEItemStack[] outputs, ItemStack want) {
        for (IAEItemStack o : outputs) if (o != null) return ItemStack.areItemStacksEqual(o.createItemStack(), want);
        return false;
    }

    /** What the grid makes, worked out the way a crafting table does. Nothing has been touched yet when this says no. */
    private static ItemStack craft(WorldServer world, Patterns.Spec spec) throws ScreenException {
        InventoryCrafting grid = new InventoryCrafting(new Container() {
            @Override
            public boolean canInteractWith(EntityPlayer playerIn) {
                return false;
            }

            @Override
            public void onCraftMatrixChanged(IInventory inventoryIn) {
            }
        }, 3, 3);
        for (int i = 0; i < 9; i++) grid.setInventorySlotContents(i, spec.inputs[i].copy());
        IRecipe r = CraftingManager.findMatchingRecipe(grid, world);
        ItemStack out = r == null ? ItemStack.EMPTY : r.getCraftingResult(grid);
        if (out.isEmpty()) throw new ScreenException("no recipe");
        if (!spec.outputs.isEmpty()) {
            ItemStack want = spec.outputs.get(0);
            if (want.getItem() != out.getItem() || want.getMetadata() != out.getMetadata() || want.getCount() != out.getCount()) {
                throw new ScreenException("That grid makes " + out.getCount() + " " + out.getDisplayName() + " (" + out.getItem().getRegistryName()
                    + " " + out.getMetadata() + "), not what outputs says");
            }
        }
        return out;
    }

    private static int blankSlot(Patterns.Spec spec, IItemHandler buffer) throws ScreenException {
        if (spec.intoSlot >= buffer.getSlots()) throw new ScreenException("No slot " + (spec.intoSlot + 1));
        if (spec.blankSlot >= 0) {
            if (spec.blankSlot >= buffer.getSlots()) throw new ScreenException("No slot " + (spec.blankSlot + 1));
            if (!isBlank(buffer.getStackInSlot(spec.blankSlot))) throw new ScreenException("No blank pattern in slot " + (spec.blankSlot + 1));
            return spec.blankSlot;
        }
        for (int i = 0; i < buffer.getSlots(); i++) if (isBlank(buffer.getStackInSlot(i))) return i;
        throw new ScreenException("No blank pattern");
    }

    private static boolean isBlank(ItemStack st) {
        IItemDefinition blank = AEApi.instance().definitions().materials().blankPattern();
        return !st.isEmpty() && blank.isSameAs(st);
    }

    private static ICraftingPatternDetails details(WorldServer world, ItemStack st) throws ScreenException {
        if (st.isEmpty() || !(st.getItem() instanceof ICraftingPatternItem)) throw new ScreenException("That is not an encoded pattern");
        ICraftingPatternDetails d = ((ICraftingPatternItem) st.getItem()).getPatternForItem(st, world);
        if (d == null) throw new ScreenException("That pattern is not valid");
        return d;
    }

    @Override
    public Map<String, Object> info(WorldServer world, ItemStack pattern) throws ScreenException {
        if (isBlank(pattern)) throw new ScreenException("That pattern is blank");
        Map<String, Object> out = describe(details(world, pattern));
        out.put("count", pattern.getCount());
        return out;
    }

    private static Map<String, Object> describe(ICraftingPatternDetails d) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("mode", d.isCraftable() ? "crafting" : "processing");
        out.put("substitute", d.canSubstitute());
        List<Object> in = new ArrayList<>();
        for (IAEItemStack s : d.getInputs()) in.add(s == null ? Boolean.FALSE : describe(s)); // same 3x3 places as lensPattern takes
        while (!in.isEmpty() && Boolean.FALSE.equals(in.get(in.size() - 1))) in.remove(in.size() - 1);
        out.put("inputs", in);
        List<Object> made = new ArrayList<>();
        for (IAEItemStack s : d.getOutputs()) if (s != null) made.add(describe(s));
        out.put("outputs", made);
        return out;
    }

    private static Map<String, Object> describe(IAEItemStack s) {
        ItemStack st = s.createItemStack();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", String.valueOf(st.getItem().getRegistryName()));
        m.put("meta", st.getMetadata());
        m.put("count", s.getStackSize());
        m.put("label", st.getDisplayName());
        if (st.hasTagCompound()) m.put("nbt", String.valueOf(st.getTagCompound()));
        return m;
    }
}
