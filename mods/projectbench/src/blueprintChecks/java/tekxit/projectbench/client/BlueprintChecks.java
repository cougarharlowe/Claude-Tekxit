package tekxit.projectbench.client;

import net.minecraft.block.BlockLever;
import net.minecraft.block.BlockStairs;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraft.world.chunk.IChunkProvider;
import tekxit.projectbench.item.ItemBlueprint;
import tekxit.projectbench.survey.BuildCheck;
import tekxit.projectbench.survey.PartIdentity;
import tekxit.projectbench.plan.PlanControl;
import tekxit.projectbench.client.printer.BuildIntent;
import tekxit.projectbench.survey.Placement;
import tekxit.projectbench.survey.SchematicFormats;
import tekxit.projectbench.survey.SurveyStore;
import tekxit.projectbench.survey.Survey;
import tekxit.projectbench.survey.SurveySummary;
import tekxit.projectbench.survey.SurveyTransform;
import tekxit.projectbench.util.BlockStateHelper;

import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.UUID;

/** Fast regression checks with real 1.12.2 block states. Run gradlew checkBlueprints. */
public final class BlueprintChecks {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        Bootstrap.register();
        placements();
        materials();
        transforms();
        files();
        worldComparison();
        activePlans();
        parts();
        sections();
        previews();
        DepotChecks.run();
        System.out.println("Project Bench blueprint checks passed");
    }

    private static void activePlans() {
        Placement p = new Placement(BlockPos.ORIGIN, 0, false, 1, 1, 1);
        GhostRenderer.Ghost a = new GhostRenderer.Ghost("a", p, 0, 0);
        GhostRenderer.Ghost b = new GhostRenderer.Ghost("a", p, 0, 0);
        a.source = "shared|0|a";
        b.source = "item|0|1|a";
        ActivePlans.update(Arrays.asList(a, b));
        ActivePlans.select(b);
        check(ActivePlans.active().size() == 1 && ActivePlans.active().contains(b), "pin personal over shared");
        ActivePlans.update(Arrays.asList(a));
        check(ActivePlans.active().isEmpty(), "missing pin pauses assistance");
        ActivePlans.select(null);
        check(ActivePlans.active().contains(a), "clear pin");
        ActivePlans.reset();
        Survey s = new Survey();
        s.palette.add(Blocks.WOOL.getStateFromMeta(2));
        s.palette.add(Blocks.WOOL.getStateFromMeta(3));
        s.palette.add(Blocks.AIR.getDefaultState());
        check(BuildIntent.agree(s, 0, p, s, 0, p), "identical overlap");
        check(!BuildIntent.agree(s, 0, p, s, 1, p), "overlap dye conflict");
        check(!BuildIntent.agree(s, 0, p, s, 2, p), "overlap air conflict");
    }

    private static void parts() {
        String want = "a:cable@1,b:bus@2,b:bus@2";
        check(PartIdentity.compare(want, null, want) == BuildCheck.DONE, "bundle");
        check(PartIdentity.compare(want, null, null) == BuildCheck.UNKNOWN, "unreadable bundle");
        check(PartIdentity.compare(null, "b:bus@2", want) == BuildCheck.DONE, "legacy single part");
        check(PartIdentity.compare(null, "a:cable@4", want) == BuildCheck.REPLACE, "legacy colour");
        String have = "a:cable@1,b:bus@2";
        check(PartIdentity.compare(want, null, have) == BuildCheck.REPLACE, "partial bundle");
        check("b:bus@2".equals(PartIdentity.missingPart(want, have)), "guide suggests missing part");
        check(PartIdentity.missingPart(have, want) == null, "extra part, no shortage");
        java.util.List<String> need = new java.util.ArrayList<>();
        PartIdentity.count(want, have, BuildCheck.REPLACE, (k, c) -> { if (c == BuildCheck.PLACE) need.add(k); });
        check(need.equals(Arrays.asList("b:bus@2")), "one duplicate missing");
        Survey s = new Survey();
        s.name = "bundle";
        s.sizeX = s.sizeY = s.sizeZ = 1;
        s.palette.add(Blocks.STONE.getDefaultState());
        s.blocks = new int[]{0};
        s.paletteParts.put(0, want);
        s.paletteItems.put(0, "a:cable@1");
        Survey t = SurveyTransform.rotate(Survey.readFromNBT(s.writeToNBT()), EnumFacing.UP);
        check(want.equals(t.paletteParts.get(0)), "parts survive rotation and save");
        t.paletteParts.put(0, have);
        Placement p = new Placement(BlockPos.ORIGIN, 0, false, 1, 1, 1);
        check(!BuildIntent.agree(s, 0, p, t, 0, p), "different multipart intent");
    }

    private static void sections() {
        Placement p = new Placement(new BlockPos(-48, 64, -32), 1, true, 128, 64, 128);
        GhostSections grid = new GhostSections(p);
        int cells = 0;
        while (!grid.pending.isEmpty()) {
            GhostSections.Section sec = grid.take();
            cells += (sec.x1 - sec.x0) * (sec.y1 - sec.y0) * (sec.z1 - sec.z0);
        }
        check(cells == 1048576 && grid.remaining == 0 && grid.all.size() == 256, "million-cell initial scan");
        for (int i = 0; i < 1000; i++) grid.dirty(-40, 72, -25, -40, 72, -25);
        check(grid.pending.size() == 1 && grid.take().x0 == 0, "deduplicate interior edits");
        grid.dirty(-32, 72, -25, -32, 72, -25);
        check(grid.pending.size() == 2, "neighbour at boundary");
        grid.dirty(-32, 80, -16, -32, 80, -16);
        check(grid.pending.size() == 8, "three-way boundary");
        grid.dirty(1000, 90, 1000, 1002, 100, 1002);
        check(grid.pending.size() == 8 && grid.remaining == 0, "distant edits");
        GhostRenderer.Ghost g = new GhostRenderer.Ghost("test", p, 0, 0);
        GhostSections.Section section = grid.take();
        section.missing = 10;
        section.apply(g, 1);
        section.apply(g, -1);
        section.done = 6;
        section.missing = 4;
        section.apply(g, 1);
        check(g.toBuild == 4 && g.done == 6, "section replacement counts");
    }

    private static void previews() {
        Survey s = new Survey();
        s.name = "Greenhouse";
        s.author = "Maya";
        s.sizeX = 129;
        s.sizeY = s.sizeZ = 1;
        s.palette.add(Blocks.AIR.getDefaultState());
        s.palette.add(Blocks.STRUCTURE_VOID.getDefaultState());
        s.palette.add(Blocks.GLASS.getDefaultState());
        s.blocks = new int[129];
        s.blocks[20] = 1;
        s.blocks[128] = 2;
        SurveySummary summary = SurveySummary.of(s);
        check(SurveyPreview.matches(summary, "  MAY ") && SurveyPreview.matches(summary, "hOuSe")
                && !SurveyPreview.matches(summary, "barn"), "library search");
        Survey mini = SurveyPreview.miniature(s);
        check(mini.sizeX == 32 && mini.countNonAir() == 1 && mini.getState(31, 0, 0).getBlock() == Blocks.GLASS,
                "miniature preserves isolated blocks");
    }

    private static void placements() {
        BlockPos anchor = new BlockPos(-12, 64, 7);
        for (int turn = 0; turn < 4; turn++) {
            for (boolean mirror : new boolean[]{false, true}) {
                Placement p = new Placement(anchor, turn, mirror, 3, 2, 5);
                for (int x = 0; x < 3; x++) for (int z = 0; z < 5; z++) {
                    BlockPos at = p.toWorld(x, 1, z);
                    check(Arrays.equals(p.fromWorld(at), new int[]{x, 1, z}), "inverse placement");
                    BitSet cells = new BitSet();
                    BlockPos offset = at.subtract(anchor);
                    cells.set((p.worldSizeZ() + offset.getZ()) * p.worldSizeX() + offset.getX());
                    cells.set(0);
                    check(at.equals(BuildGuide.nearest(cells, p, at, 100)), "world-facing guide target");
                    check(BuildGuide.nearest(cells, p, at.up(20), 100) == null, "guide distance");
                }
                BlockPos origin = p.toLocal(0, 0, 0);
                check(origin.offset(EnumFacing.byName(p.transformFace("east"))).equals(p.toLocal(1, 0, 0)), "machine facing");
            }
        }
        GhostRenderer.Ghost g = new GhostRenderer.Ghost("test", new Placement(anchor, 0, false, 1, 2, 1), 1, 1);
        g.built = true;
        g.done = 1;
        g.unchecked = 1;
        check(g.progressLabel().contains("50%") && !g.showLayer(0) && g.showLayer(1), "partial progress and layers");
    }

    private static void materials() {
        MaterialList.Line line = new MaterialList.Line(new ItemStack(Blocks.OAK_STAIRS));
        line.count(2, BuildCheck.DONE);
        line.count(1, BuildCheck.TURN);
        line.count(1, BuildCheck.REPLACE);
        line.count(1, null);
        line.count(3, BuildCheck.PLACE);
        line.inventory = 2;
        check(line.total == 8 && line.placed == 2 && line.adjust == 1 && line.unchecked == 1 && line.missing() == 2, "shortage");
        line.inventory = -1;
        check(line.missing() == 0, "creative");
        check(MaterialList.unitsFor(Blocks.DOUBLE_STONE_SLAB.getDefaultState()) == 2, "double slabs");
        check(!MaterialList.sameMaterial(Blocks.WOOL.getStateFromMeta(1), Blocks.WOOL.getStateFromMeta(2)), "different dyes");
        check(MaterialList.sameMaterial(Blocks.OAK_STAIRS.getStateFromMeta(1), Blocks.OAK_STAIRS.getStateFromMeta(2)), "reuse rotated stairs");
        check(BlockStateHelper.areBlockStatesEqual(Blocks.LEVER.getDefaultState(),
                Blocks.LEVER.getDefaultState().withProperty(BlockLever.POWERED, true)), "ignore power");
        check(!BlockStateHelper.areBlockStatesEqual(Blocks.LEVER.getStateFromMeta(1), Blocks.LEVER.getStateFromMeta(2)), "keep facing");
    }

    private static void transforms() {
        Survey s = new Survey();
        s.name = "test";
        s.sizeX = 2;
        s.sizeY = 1;
        s.sizeZ = 3;
        s.palette.add(Blocks.STONE.getDefaultState());
        s.palette.add(Blocks.STRUCTURE_VOID.getDefaultState());
        s.blocks = new int[]{0, 1, 0, 1, 0, 1};
        NBTTagCompound tag = new NBTTagCompound();
        ItemBlueprint.setSurvey(tag, SurveySummary.of(s));
        Survey t = SurveyTransform.rotate(s, EnumFacing.EAST);
        ItemBlueprint.setSurvey(tag, SurveySummary.of(t));
        check(tag.getInteger("SizeY") == 3 && tag.getInteger("SizeZ") == 1 && tag.getInteger("Blocks") == 3, "turned item size");
        check(Arrays.equals(s.blocks, SurveyTransform.rotate(t, EnumFacing.WEST).blocks), "turn round trip");
        s.palette.set(0, Blocks.OAK_STAIRS.getDefaultState());
        Survey flipped = SurveyTransform.flip(s, EnumFacing.UP);
        check(flipped.palette.get(0).getValue(BlockStairs.HALF) == BlockStairs.EnumHalf.TOP, "ceiling stairs");
    }

    private static void files() throws Exception {
        Survey s = new Survey();
        s.name = "export";
        s.origin = new BlockPos(-23, 80, 15);
        s.sizeX = 3;
        s.sizeY = s.sizeZ = 1;
        s.palette.add(Blocks.WOOL.getStateFromMeta(5));
        s.palette.add(Blocks.STRUCTURE_VOID.getDefaultState());
        s.palette.add(Blocks.AIR.getDefaultState());
        s.blocks = new int[]{0, 1, 2};
        Survey copy = SchematicFormats.readFile(SchematicFormats.writeAlpha(s), "import");
        check(copy.name.equals("import") && s.origin.equals(copy.origin), "schematic origin");
        check(s.palette.equals(copy.palette) && copy.countNonAir() == 1, "schematic state and void");
        check("hut-3".equals(SurveyStore.availableName("hut", n -> n.equals("hut") || n.equals("hut-2"))), "duplicate upload");
        String longName = "123456789012345678901234567890123456789012345678";
        String renamed = SurveyStore.availableName(longName, longName::equals);
        check(renamed.endsWith("-2") && renamed.equals(SurveyStore.cleanName(renamed)), "preserve suffix");
        NBTTagCompound structure = new NBTTagCompound();
        NBTTagList size = new NBTTagList();
        for (int i : new int[]{65536, 65536, 1}) size.appendTag(new NBTTagInt(i));
        structure.setTag("size", size);
        try {
            SchematicFormats.readStructure(structure);
            throw new AssertionError("oversized structure accepted");
        } catch (java.io.IOException expected) {
            check(expected.getMessage().contains("too big"), "volume checked before allocation");
        }
    }

    private static void worldComparison() {
        // Match WorldClient's placeholder behaviour. Reading a placeholder is a test failure.
        World world = new World(null, null, new WorldProviderSurface(), null, true) {
            @Override protected IChunkProvider createChunkProvider() { return null; }
            @Override protected boolean isChunkLoaded(int x, int z, boolean allowEmpty) { return allowEmpty || x == 0; }
            @Override public BlockPos getSpawnPoint() { return BlockPos.ORIGIN; }
            @Override public IBlockState getBlockState(BlockPos pos) {
                check(pos.getX() < 16, "unloaded chunk read");
                if (pos.getX() == 10) return Blocks.WOOL.getStateFromMeta(5);
                if (pos.getX() == 11) return Blocks.OAK_STAIRS.getStateFromMeta(1);
                return pos.getX() == 13 ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState();
            }
        };
        EntityPlayer player = new EntityPlayer(world, new com.mojang.authlib.GameProfile(new UUID(0, 1), "Builder")) {
            @Override public boolean isCreative() { return false; }
            @Override public boolean isSpectator() { return false; }
        };
        Survey s = new Survey();
        s.name = "test";
        s.sizeX = 4;
        s.sizeY = s.sizeZ = 1;
        s.blocks = new int[4];
        s.palette.add(Blocks.STONE.getDefaultState());
        BlockPos corner = new BlockPos(13, 64, 1);
        ItemStack blueprint = new ItemStack(net.minecraft.init.Items.PAPER);
        NBTTagCompound data = new NBTTagCompound();
        ItemBlueprint.setSurvey(data, SurveySummary.of(s));
        blueprint.setTagCompound(data);
        ItemBlueprint.setAnchor(blueprint, player, corner);
        check(BuildCheck.at(world, corner, Blocks.AIR.getDefaultState(), null) == BuildCheck.DIG, "extra");
        check(BuildCheck.at(world, corner, Blocks.DIRT.getDefaultState(), null) == BuildCheck.REPLACE, "wrong");
        check(BuildCheck.at(world, corner.west(3), Blocks.WOOL.getStateFromMeta(1), null) == BuildCheck.REPLACE, "replace wrong wool");
        check(BuildCheck.at(world, corner.west(2), Blocks.OAK_STAIRS.getStateFromMeta(0), null) == BuildCheck.TURN, "turn stairs");
        check(!BuildCheck.canInspect(world, corner.up(256)), "height check");
        player.inventory.offHandInventory.set(0, new ItemStack(Blocks.STONE));
        List<MaterialList.Line> lines = MaterialList.compute(s, ItemBlueprint.getPlacement(blueprint), blueprint, world, player);
        MaterialList.Line l = lines.get(0);
        check(l.placed == 1 && l.inventory == 1 && l.unchecked == 1 && l.missing() == 1, "offhand and unloaded chunks");
        PlanControl.OrderPreview preview = PlanControl.orderPreview(s, world, corner);
        check(preview.confirmed.get("minecraft:stone@0") == 2 && preview.unchecked.get("minecraft:stone@0") == 1
                && preview.combined().get("minecraft:stone@0") == 3, "confirmed and unchecked order");
        s.palette.set(0, Blocks.DOUBLE_STONE_SLAB.getDefaultState());
        preview = PlanControl.orderPreview(s, world, corner);
        check(preview.confirmed.containsValue(6) && preview.unchecked.containsValue(2), "slab quote in item units");
        s.palette.set(0, Blocks.STONE.getDefaultState());
        data.setInteger("Dim", -1);
        l = MaterialList.compute(s, ItemBlueprint.getPlacement(blueprint), blueprint, world, player).get(0);
        check(l.unchecked == 4 && l.missing() == 0, "other dimension");
        for (int turn = 0; turn < 4; turn++) {
            for (boolean mirror : new boolean[]{false, true}) {
                for (boolean zAxis : new boolean[]{false, true}) {
                    data.setInteger("Rot", turn);
                    data.setBoolean("Mirror", mirror);
                    Placement before = ItemBlueprint.getPlacement(blueprint);
                    ItemBlueprint.flip(blueprint, player, zAxis);
                    BlockPos orig = before.toLocal(0, 0, 0);
                    BlockPos after = ItemBlueprint.getPlacement(blueprint).toLocal(0, 0, 0);
                    check(after.getX() == (zAxis ? orig.getX() : before.worldSizeX() - 1 - orig.getX()), "world X flip");
                    check(after.getZ() == (zAxis ? before.worldSizeZ() - 1 - orig.getZ() : orig.getZ()), "world Z flip");
                }
            }
        }
    }
}
