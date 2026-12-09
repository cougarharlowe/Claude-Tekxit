package tekxit.projectbench;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import tekxit.projectbench.block.BlockProjectBench;
import tekxit.projectbench.block.BlockPlanningBench;
import tekxit.projectbench.block.BlockProjectionBench;
import tekxit.projectbench.block.BlockSimulationStation;
import tekxit.projectbench.block.TileProjectBench;
import tekxit.projectbench.block.TilePlanningBench;
import tekxit.projectbench.block.TileProjectionBench;
import tekxit.projectbench.block.TileSimulationStation;
import tekxit.projectbench.item.ItemBlueprint;
import tekxit.projectbench.item.ItemPlanningDocument;
import tekxit.projectbench.item.ItemSurveyor;

@Mod.EventBusSubscriber(modid = Tags.MOD_ID)
public final class ModContent {

    public static final CreativeTabs TAB = new CreativeTabs(Tags.MOD_ID) {
        @Override
        public ItemStack createIcon() {
            return new ItemStack(SURVEYOR);
        }
    };

    public static Block PROJECT_BENCH;
    public static Block PROJECTION_BENCH;
    public static Block PLANNING_BENCH;
    public static Block SIMULATION_STATION;
    public static Item SURVEYOR;
    public static Item BLANK_BLUEPRINT;
    public static Item BLUEPRINT;
    public static Item PLANNING_DOCUMENT;

    private ModContent() {
    }

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        PROJECT_BENCH = named(new BlockProjectBench(), "project_bench");
        event.getRegistry().register(PROJECT_BENCH);
        GameRegistry.registerTileEntity(TileProjectBench.class, new ResourceLocation(Tags.MOD_ID, "project_bench"));
        PROJECTION_BENCH = named(new BlockProjectionBench(), "projection_bench");
        event.getRegistry().register(PROJECTION_BENCH);
        GameRegistry.registerTileEntity(TileProjectionBench.class, new ResourceLocation(Tags.MOD_ID, "projection_bench"));
        PLANNING_BENCH = named(new BlockPlanningBench(), "planning_bench");
        event.getRegistry().register(PLANNING_BENCH);
        GameRegistry.registerTileEntity(TilePlanningBench.class, new ResourceLocation(Tags.MOD_ID, "planning_bench"));
        SIMULATION_STATION = named(new BlockSimulationStation(), "simulation_station");
        event.getRegistry().register(SIMULATION_STATION);
        GameRegistry.registerTileEntity(TileSimulationStation.class, new ResourceLocation(Tags.MOD_ID, "simulation_station"));
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        SURVEYOR = named(new ItemSurveyor(), "surveyor");
        BLANK_BLUEPRINT = named(new Item(), "blank_blueprint");
        BLUEPRINT = named(new ItemBlueprint(), "blueprint");
        PLANNING_DOCUMENT = named(new ItemPlanningDocument(), "planning_document");
        Item benchItem = new ItemBlock(PROJECT_BENCH).setRegistryName(PROJECT_BENCH.getRegistryName());
        Item projectorItem = new ItemBlock(PROJECTION_BENCH).setRegistryName(PROJECTION_BENCH.getRegistryName());
        Item planningItem = new ItemBlock(PLANNING_BENCH).setRegistryName(PLANNING_BENCH.getRegistryName());
        Item stationItem = new ItemBlock(SIMULATION_STATION).setRegistryName(SIMULATION_STATION.getRegistryName());
        event.getRegistry().registerAll(benchItem, projectorItem, planningItem, stationItem, SURVEYOR, BLANK_BLUEPRINT, BLUEPRINT,
                PLANNING_DOCUMENT);
    }

    private static Block named(Block block, String name) {
        block.setRegistryName(Tags.MOD_ID, name);
        block.setTranslationKey(Tags.MOD_ID + "." + name);
        block.setCreativeTab(TAB);
        return block;
    }

    private static Item named(Item item, String name) {
        item.setRegistryName(Tags.MOD_ID, name);
        item.setTranslationKey(Tags.MOD_ID + "." + name);
        item.setCreativeTab(TAB);
        return item;
    }
}
