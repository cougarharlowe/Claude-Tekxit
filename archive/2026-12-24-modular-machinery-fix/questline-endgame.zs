// questline-endgame.zs - endgame recipes for the Tekxit Factory quest book (test copy).
// Components, machine controllers, Modular Machinery recipes, Extended Crafting / Avaritia recipes.
// Alchemistry elements: tungsten in hyperalloy, osmium/tungsten/iridium/platinum in the Matter fragment, phosphorus in doped wafers.
// Older note: before Alchemistry, Dungeon Tactics tungsten/osmium dust,
// Thermal iridium/platinum and the questline chemistry (doped wafers, ammonium nitrate, liquid helium) stand in.
import crafttweaker.item.IItemStack;
import crafttweaker.item.IIngredient;
import mods.modularmachinery.RecipeBuilder;
import mods.extendedcrafting.TableCrafting;
import mods.extendedcrafting.CombinationCrafting;
import mods.avaritia.ExtremeCrafting;

// ---------------------------------------------------------------- short names
val hyper = <contenttweaker:hyperalloy_ingot>;
val qc = <contenttweaker:quantum_circuit>;
val ic = <contenttweaker:integrated_circuit>;
val sc = <contenttweaker:stellar_circuit>;
val lm = <contenttweaker:living_matrix>;
val ds = <contenttweaker:dimensional_shard>;
val doped = <contenttweaker:doped_wafer>;
val poly = <contenttweaker:polyethylene_sheet>;
val nitrate = <contenttweaker:ammonium_nitrate>;
val wire = <contenttweaker:superconducting_wire>;
val sludge = <contenttweaker:platinum_group_sludge>;

val ctrl = <modularmachinery:blockcontroller>;
val teFrame = <thermalexpansion:frame>;
val engProc = <appliedenergistics2:material:24>;
val calcProc = <appliedenergistics2:material:23>;
val logicProc = <appliedenergistics2:material:22>;
val advCirc = <ic2:itemmisc:452>;
val advWafer = <galacticraftcore:basic_item:14>;
val basicWafer = <galacticraftcore:basic_item:13>;
val hGlass = <thermalfoundation:glass:3>;
val neutronium = <avaritia:resource:4>;
val infinity = <avaritia:resource:6>;
val ultIngot = <extendedcrafting:material:32>;
val crystaltine = <extendedcrafting:material:24>;

// ---------------------------------------------------------------- ore names
val pristine = <ore:pristineMatter>;
for p in [<deepmoblearning:pristine_matter_blaze>, <deepmoblearning:pristine_matter_creeper>, <deepmoblearning:pristine_matter_dragon>,
          <deepmoblearning:pristine_matter_enderman>, <deepmoblearning:pristine_matter_ghast>, <deepmoblearning:pristine_matter_guardian>,
          <deepmoblearning:pristine_matter_illager>, <deepmoblearning:pristine_matter_shulker>, <deepmoblearning:pristine_matter_skeleton>,
          <deepmoblearning:pristine_matter_slime>, <deepmoblearning:pristine_matter_spider>, <deepmoblearning:pristine_matter_thermal_elemental>,
          <deepmoblearning:pristine_matter_tinker_slime>, <deepmoblearning:pristine_matter_twilight_darkwood>, <deepmoblearning:pristine_matter_twilight_forest>,
          <deepmoblearning:pristine_matter_twilight_glacier>, <deepmoblearning:pristine_matter_twilight_swamp>, <deepmoblearning:pristine_matter_witch>,
          <deepmoblearning:pristine_matter_wither>, <deepmoblearning:pristine_matter_wither_skeleton>, <deepmoblearning:pristine_matter_zombie>] as IItemStack[] {
    pristine.add(p);
}
<ore:ingotHyperalloy>.add(hyper);

// ---------------------------------------------------------------- crafting-table components
// Integrated Circuit: made in the Cleanroom (questline-nomi.zs)

// ---------------------------------------------------------------- machine controllers (crafted; no blueprint needed)
recipes.addShaped("questline_ctrl_hyperalloy_foundry", <modularmachinery:hyperalloy_foundry_controller>, [
    [<ore:ingotDarkSteel>, engProc, <ore:ingotDarkSteel>],
    [teFrame, ctrl, <ic2:blockmachinemv>],
    [<galacticraftplanets:item_basic_mars:5>, hGlass, <galacticraftplanets:item_basic_mars:5>]]);
recipes.addShaped("questline_ctrl_bio_reactor", <modularmachinery:bio_reactor_controller>, [
    [<botania:manaresource:4>, <botania:manaresource:1>, <botania:manaresource:4>],
    [<botania:livingrock:1>, ctrl, <botania:livingrock:1>],
    [<deepmoblearning:polymer_clay>, <harvestcraft:presser>, <deepmoblearning:polymer_clay>]]);
recipes.addShaped("questline_ctrl_cryogenic_mixer", <modularmachinery:cryogenic_mixer_controller>, [
    [<bigreactors:ingotcyanite>, <thermalfoundation:material:1025>, <bigreactors:ingotcyanite>],
    [<bigreactors:blockgraphite>, ctrl, <ic2:blockchambers>],
    [<draconicevolution:draconium_ingot>, hGlass, <draconicevolution:draconium_ingot>]]);
recipes.addShaped("questline_ctrl_launch_station", <modularmachinery:launch_station_controller>, [
    [<galacticraftcore:heavy_plating>, <galacticraftcore:fuel_loader>, <galacticraftcore:heavy_plating>],
    [teFrame, ctrl, <ic2:blockmachinemv>],
    [<galacticraftcore:aluminum_wire>, basicWafer, <galacticraftcore:aluminum_wire>]]);
recipes.addShaped("questline_ctrl_electrolytic_cell", <modularmachinery:electrolytic_cell_controller>, [
    [<ore:ingotLead>, <ic2:blockmachinelv:8>, <ore:ingotLead>],
    [<ic2:blockutility:3>, ctrl, <ic2:blockutility:3>],
    [<galacticraftcore:basic_item:8>, teFrame, <galacticraftcore:basic_item:8>]]);
recipes.addShaped("questline_ctrl_air_separation_plant", <modularmachinery:air_separation_plant_controller>, [
    [<ore:ingotAluminum>, <galacticraftcore:air_vent>, <ore:ingotAluminum>],
    [<enderio:block_fused_quartz>, ctrl, <enderio:block_fused_quartz>],
    [<ic2:blockutility:2>, teFrame, <ic2:blockutility:2>]]);
recipes.addShaped("questline_ctrl_distillation_tower", <modularmachinery:distillation_tower_controller>, [
    [<ore:ingotSteel>, <thermalexpansion:machine:7>, <ore:ingotSteel>],
    [hGlass, ctrl, hGlass],
    [<ore:ingotSteel>, teFrame, <ore:ingotSteel>]]);
recipes.addShaped("questline_ctrl_chemical_reactor", <modularmachinery:chemical_reactor_controller>, [
    [<ore:ingotElectricalSteel>, calcProc, <ore:ingotElectricalSteel>],
    [<appliedenergistics2:quartz_glass>, ctrl, <appliedenergistics2:quartz_glass>],
    [<ore:ingotInvar>, teFrame, <ore:ingotInvar>]]);
recipes.addShaped("questline_ctrl_cryogenic_liquefier", <modularmachinery:cryogenic_liquefier_controller>, [
    [<ore:ingotConstantan>, <thermalfoundation:material:1025>, <ore:ingotConstantan>],
    [hGlass, ctrl, hGlass],
    [<bigreactors:blockgraphite>, teFrame, <bigreactors:blockgraphite>]]);
recipes.addShaped("questline_ctrl_ore_leacher", <modularmachinery:ore_leacher_controller>, [
    [<tconstruct:seared:3>, <ic2:blockmachinelv:3>, <tconstruct:seared:3>],
    [<thermalfoundation:glass_alloy>, ctrl, <thermalfoundation:glass_alloy>],
    [<ore:ingotLead>, teFrame, <ore:ingotLead>]]);
// Star Forge controller on the Elite (7x7) table, needs Stellar Circuits
TableCrafting.addShaped(3, <modularmachinery:star_forge_controller>, [
    [neutronium, <draconicevolution:draconic_ingot>, crystaltine, sc, crystaltine, <draconicevolution:draconic_ingot>, neutronium],
    [<draconicevolution:draconic_ingot>, hyper, qc, lm, qc, hyper, <draconicevolution:draconic_ingot>],
    [crystaltine, qc, <enderio:item_basic_capacitor:2>, ds, <enderio:item_basic_capacitor:2>, qc, crystaltine],
    [sc, lm, ds, ctrl, ds, lm, sc],
    [crystaltine, qc, <thermalfoundation:upgrade:3>, ds, <thermalfoundation:upgrade:3>, qc, crystaltine],
    [<draconicevolution:draconic_ingot>, hyper, qc, lm, qc, hyper, <draconicevolution:draconic_ingot>],
    [neutronium, <draconicevolution:draconic_ingot>, crystaltine, sc, crystaltine, <draconicevolution:draconic_ingot>, neutronium]]);

// ---------------------------------------------------------------- Modular Machinery: the four megastructures
RecipeBuilder.newBuilder("ql_hyperalloy", "hyperalloy_foundry", 200)
    .addEnergyPerTickInput(2000)
    .addItemInput(<thermalfoundation:material:167>)          // enderium ingot (Thermal)
    .addItemInput(<enderio:item_alloy_ingot:8>)               // end steel ingot (EnderIO)
    .addItemInput(<galacticraftplanets:item_basic_mars:2>)    // desh ingot (Galacticraft)
    .addItemInput(<tconstruct:ingots:2>)                      // manyullyn ingot (Tinkers)
    .addItemInput(<ore:ingotIridium> * 1)                     // iridium (aqua-regia refining or ore)
    .addItemInput(<alchemistry:element:74> * 4)              // tungsten (Alchemistry element)
    .addFluidInput(<liquid:cryotheum> * 250)
    .addItemOutput(hyper * 2)
    .build();

RecipeBuilder.newBuilder("ql_living_matrix", "bio_reactor", 200)
    .addEnergyPerTickInput(1000)
    .addManaInput(20000, false)
    .addItemInput(<botania:manaresource:4>)                   // terrasteel (Botania)
    .addItemInput(<ore:pristineMatter> * 4)                    // any pristine matter (Deep Mob Learning)
    .addItemInput(<harvestcraft:southernstylebreakfastitem>)  // HarvestCraft
    .addItemInput(nitrate)                                     // questline chemistry
    .addFluidInput(<liquid:water> * 1000)
    .addItemOutput(lm)
    .build();

RecipeBuilder.newBuilder("ql_stabilised_coolant", "cryogenic_mixer", 100)
    .addEnergyPerTickInput(1000)
    .addFluidInput(<liquid:cryotheum> * 1000)
    .addFluidInput(<liquid:liquid_helium> * 1000)
    .addItemInput(<bigreactors:ingotcyanite> * 2)
    .addItemInput(<draconicevolution:draconium_dust>)
    .addFluidOutput(<liquid:stabilised_coolant> * 1000)
    .build();

RecipeBuilder.newBuilder("ql_star_core", "star_forge", 10000)
    .addEnergyPerTickInput(100000)                            // 1,000,000,000 RF in total
    .addItemInput(<contenttweaker:star_fragment_power>)
    .addItemInput(<contenttweaker:star_fragment_logic>)
    .addItemInput(<contenttweaker:star_fragment_industry>)
    .addItemInput(<contenttweaker:star_fragment_fission>)
    .addItemInput(<contenttweaker:star_fragment_space>)
    .addItemInput(<contenttweaker:star_fragment_life>)
    .addItemInput(<contenttweaker:star_fragment_adventure>)
    .addItemInput(<contenttweaker:star_fragment_chaos>)
    .addItemInput(<contenttweaker:star_fragment_matter>)
    .addItemInput(infinity)
    .addItemInput(sc * 4)
    .addFluidInput(<liquid:stabilised_coolant> * 16000)
    .addItemOutput(<contenttweaker:star_core>)
    .build();

// ---------------------------------------------------------------- Modular Machinery: chemistry plants
RecipeBuilder.newBuilder("ql_electrolysis_water", "electrolytic_cell", 100)
    .addEnergyPerTickInput(2000)
    .addFluidInput(<liquid:water> * 1000)
    .addFluidOutput(<liquid:hydrogen> * 1000)
    .addFluidOutput(<liquid:oxygen> * 500)
    .build();
RecipeBuilder.newBuilder("ql_electrolysis_brine", "electrolytic_cell", 100)
    .addEnergyPerTickInput(2000)
    .addFluidInput(<liquid:brine> * 1000)
    .addFluidOutput(<liquid:chlorine> * 500)
    .addFluidOutput(<liquid:sodium_hydroxide> * 500)
    .addFluidOutput(<liquid:hydrogen> * 500)
    .build();

RecipeBuilder.newBuilder("ql_air_separation", "air_separation_plant", 200)
    .addEnergyPerTickInput(4000)
    .addFluidOutput(<liquid:nitrogen> * 1000)
    .addFluidOutput(<liquid:oxygen> * 300)
    .addFluidOutput(<liquid:argon> * 50)
    .addFluidOutput(<liquid:helium> * 10)
    .build();

RecipeBuilder.newBuilder("ql_distill_oil", "distillation_tower", 100)
    .addEnergyPerTickInput(2000)
    .addFluidInput(<liquid:oil> * 1000)
    .addFluidOutput(<liquid:methane> * 400)
    .addFluidOutput(<liquid:ethylene> * 300)
    .addFluidOutput(<liquid:oil_residue> * 200)
    .addFluidOutput(<liquid:helium> * 20)
    .build();
RecipeBuilder.newBuilder("ql_distill_crude", "distillation_tower", 100)
    .addEnergyPerTickInput(2000)
    .addFluidInput(<liquid:crude_oil> * 1000)
    .addFluidOutput(<liquid:methane> * 400)
    .addFluidOutput(<liquid:ethylene> * 300)
    .addFluidOutput(<liquid:helium> * 20)
    .build();

RecipeBuilder.newBuilder("ql_brine", "chemical_reactor", 40)
    .addEnergyPerTickInput(500)
    .addItemInput(<ore:dustSalt> * 4)
    .addFluidInput(<liquid:water> * 1000)
    .addFluidOutput(<liquid:brine> * 1000)
    .build();
RecipeBuilder.newBuilder("ql_sulfur_dioxide", "chemical_reactor", 60)
    .addEnergyPerTickInput(1000)
    .addItemInput(<ore:dustSulfur> * 1)
    .addFluidInput(<liquid:oxygen> * 1000)
    .addFluidOutput(<liquid:sulfur_dioxide> * 1000)
    .build();
RecipeBuilder.newBuilder("ql_sulfuric_acid", "chemical_reactor", 60)
    .addEnergyPerTickInput(1000)
    .addFluidInput(<liquid:sulfur_dioxide> * 1000)
    .addFluidInput(<liquid:water> * 1000)
    .addFluidOutput(<liquid:sulphuricacid> * 1000)
    .build();
RecipeBuilder.newBuilder("ql_hydrochloric_acid", "chemical_reactor", 60)
    .addEnergyPerTickInput(1000)
    .addFluidInput(<liquid:hydrogen> * 500)
    .addFluidInput(<liquid:chlorine> * 500)
    .addFluidOutput(<liquid:hydrochloric_acid> * 1000)
    .build();
RecipeBuilder.newBuilder("ql_ammonia", "chemical_reactor", 80)
    .addEnergyPerTickInput(1500)
    .addFluidInput(<liquid:nitrogen> * 500)
    .addFluidInput(<liquid:hydrogen> * 1500)
    .addFluidOutput(<liquid:ammonia> * 1000)
    .build();
RecipeBuilder.newBuilder("ql_nitric_acid", "chemical_reactor", 80)
    .addEnergyPerTickInput(1500)
    .addFluidInput(<liquid:ammonia> * 1000)
    .addFluidInput(<liquid:oxygen> * 2000)
    .addFluidInput(<liquid:water> * 1000)
    .addFluidOutput(<liquid:nitric_acid> * 1000)
    .build();
RecipeBuilder.newBuilder("ql_aqua_regia", "chemical_reactor", 60)
    .addEnergyPerTickInput(1000)
    .addFluidInput(<liquid:nitric_acid> * 250)
    .addFluidInput(<liquid:hydrochloric_acid> * 750)
    .addFluidOutput(<liquid:aqua_regia> * 1000)
    .build();
RecipeBuilder.newBuilder("ql_polyethylene", "chemical_reactor", 80)
    .addEnergyPerTickInput(1500)
    .addFluidInput(<liquid:ethylene> * 1000)
    .addFluidInput(<liquid:oxygen> * 100)
    .addFluidOutput(<liquid:molten_polyethylene> * 1000)
    .build();
RecipeBuilder.newBuilder("ql_polyethylene_sheet", "chemical_reactor", 20)
    .addEnergyPerTickInput(500)
    .addFluidInput(<liquid:molten_polyethylene> * 144)
    .addItemOutput(poly)
    .build();
RecipeBuilder.newBuilder("ql_trichlorosilane", "chemical_reactor", 80)
    .addEnergyPerTickInput(1500)
    .addItemInput(<ore:itemSilicon> * 1)
    .addFluidInput(<liquid:hydrochloric_acid> * 1000)
    .addFluidOutput(<liquid:trichlorosilane> * 1000)
    .build();
RecipeBuilder.newBuilder("ql_ammonium_nitrate", "chemical_reactor", 80)
    .addEnergyPerTickInput(1500)
    .addFluidInput(<liquid:ammonia> * 1000)
    .addFluidInput(<liquid:nitric_acid> * 1000)
    .addItemOutput(nitrate * 4)
    .build();
// Doped wafers: made in the Cleanroom (questline-nomi.zs)

RecipeBuilder.newBuilder("ql_liquefy_nitrogen", "cryogenic_liquefier", 60)
    .addEnergyPerTickInput(3000)
    .addFluidInput(<liquid:nitrogen> * 1000)
    .addFluidOutput(<liquid:liquidnitrogen> * 1000)
    .build();
RecipeBuilder.newBuilder("ql_liquefy_oxygen", "cryogenic_liquefier", 60)
    .addEnergyPerTickInput(3000)
    .addFluidInput(<liquid:oxygen> * 1000)
    .addFluidOutput(<liquid:liquidoxygen> * 1000)
    .build();
RecipeBuilder.newBuilder("ql_liquefy_hydrogen", "cryogenic_liquefier", 80)
    .addEnergyPerTickInput(4000)
    .addFluidInput(<liquid:hydrogen> * 1000)
    .addFluidOutput(<liquid:liquid_hydrogen> * 1000)
    .build();
RecipeBuilder.newBuilder("ql_liquefy_helium", "cryogenic_liquefier", 100)
    .addEnergyPerTickInput(6000)
    .addFluidInput(<liquid:helium> * 1000)
    .addFluidOutput(<liquid:liquid_helium> * 1000)
    .build();
RecipeBuilder.newBuilder("ql_cryogenic_rocket_fuel", "cryogenic_liquefier", 60)
    .addEnergyPerTickInput(3000)
    .addFluidInput(<liquid:liquid_hydrogen> * 500)
    .addFluidInput(<liquid:liquidoxygen> * 500)
    .addFluidOutput(<liquid:cryogenic_rocket_fuel> * 1000)
    .build();
RecipeBuilder.newBuilder("ql_superconducting_wire", "cryogenic_liquefier", 100)
    .addEnergyPerTickInput(5000)
    .addItemInput(hyper)
    .addFluidInput(<liquid:liquid_helium> * 1000)
    .addItemOutput(wire * 8)
    .build();

// Ore Leacher: ore + sulfuric acid -> 4 dust, sometimes platinum group sludge
var leach as IIngredient[IItemStack] = {
    <thermalfoundation:material> : <minecraft:iron_ore>,
    <thermalfoundation:material:1> : <minecraft:gold_ore>,
    <thermalfoundation:material:64> : <thermalfoundation:ore>,
    <thermalfoundation:material:65> : <thermalfoundation:ore:1>,
    <thermalfoundation:material:66> : <thermalfoundation:ore:2>,
    <thermalfoundation:material:67> : <thermalfoundation:ore:3>,
    <thermalfoundation:material:68> : <thermalfoundation:ore:4>,
    <thermalfoundation:material:69> : <thermalfoundation:ore:5>,
    <thermalfoundation:material:70> : <thermalfoundation:ore:6>,
    <thermalfoundation:material:71> : <thermalfoundation:ore:7>
};
var n = 0;
for dust, oreIn in leach {
    RecipeBuilder.newBuilder("ql_leach_" ~ n, "ore_leacher", 100)
        .addEnergyPerTickInput(1500)
        .addItemInput(oreIn)
        .addFluidInput(<liquid:sulphuricacid> * 250)
        .addItemOutput(dust * 4)
        .addItemOutput(sludge).setChance(0.25)
        .build();
    n += 1;
}
RecipeBuilder.newBuilder("ql_refine_sludge", "ore_leacher", 200)
    .addEnergyPerTickInput(3000)
    .addItemInput(sludge * 4)
    .addFluidInput(<liquid:aqua_regia> * 1000)
    .addItemOutput(<thermalfoundation:material:134>)          // platinum ingot
    .addItemOutput(<thermalfoundation:material:135>)          // iridium ingot
    .addItemOutput(<dungeontactics:osmium_dust>).setChance(0.5)
    .build();

// ---------------------------------------------------------------- Micro Miners (Launch Station)
recipes.addShaped("questline_micro_miner_t1", <contenttweaker:micro_miner_t1>, [
    [<galacticraftcore:heavy_plating>, basicWafer, <galacticraftcore:heavy_plating>],
    [<galacticraftcore:basic_item:9>, <minecraft:diamond_pickaxe>, <galacticraftcore:basic_item:9>],
    [<galacticraftcore:heavy_plating>, <galacticraftcore:engine>, <galacticraftcore:heavy_plating>]]);
recipes.addShaped("questline_micro_miner_t2", <contenttweaker:micro_miner_t2>, [
    [<galacticraftplanets:item_basic_mars:5>, advCirc, <galacticraftplanets:item_basic_mars:5>],
    [advCirc, <galacticraftplanets:item_basic_mars:3>, advCirc],
    [<galacticraftplanets:item_basic_mars:5>, <contenttweaker:micro_miner_t1>, <galacticraftplanets:item_basic_mars:5>]]);
recipes.addShaped("questline_micro_miner_t3", <contenttweaker:micro_miner_t3>, [
    [<galacticraftplanets:item_basic_asteroids:6>, ic, <galacticraftplanets:item_basic_asteroids:6>],
    [ic, <galacticraftplanets:item_basic_asteroids:5>, ic],
    [<galacticraftplanets:item_basic_asteroids:6>, <contenttweaker:micro_miner_t2>, <galacticraftplanets:item_basic_asteroids:6>]]);
recipes.addShaped("questline_micro_miner_t4", <contenttweaker:micro_miner_t4>, [
    [hyper, qc, hyper],
    [qc, <galacticraftplanets:item_basic_asteroids:1>, qc],
    [hyper, <contenttweaker:micro_miner_t3>, hyper]]);
recipes.addShaped("questline_micro_miner_t5", <contenttweaker:micro_miner_t5>, [
    [ds, lm, ds],
    [lm, qc, lm],
    [ds, <contenttweaker:micro_miner_t4>, ds]]);
recipes.addShaped("questline_micro_miner_t6", <contenttweaker:micro_miner_t6>, [
    [neutronium, sc, neutronium],
    [sc, ds, sc],
    [neutronium, <contenttweaker:micro_miner_t5>, neutronium]]);

RecipeBuilder.newBuilder("ql_miner_t1", "launch_station", 200)
    .addEnergyPerTickInput(2000)
    .addItemInput(<contenttweaker:micro_miner_t1>)
    .addFluidInput(<liquid:fuel> * 1000)
    .addItemOutputs(<minecraft:iron_ore> * 32, <thermalfoundation:ore> * 32, <thermalfoundation:ore:1> * 32,
                    <minecraft:gold_ore> * 16, <thermalfoundation:ore:3> * 16, <minecraft:coal> * 32)
    .build();
RecipeBuilder.newBuilder("ql_miner_t2", "launch_station", 300)
    .addEnergyPerTickInput(4000)
    .addItemInput(<contenttweaker:micro_miner_t2>)
    .addFluidInput(<liquid:fuel> * 2000)
    .addItemOutputs(<bigreactors:oreyellorite> * 32, <ic2:blockmetal:2> * 32, <thermalfoundation:ore:6> * 16,
                    <thermalfoundation:ore:2> * 16, <thermalfoundation:ore:5> * 16)
    .build();
RecipeBuilder.newBuilder("ql_miner_t3", "launch_station", 400)
    .addEnergyPerTickInput(8000)
    .addItemInput(<contenttweaker:micro_miner_t3>)
    .addFluidInput(<liquid:cryogenic_rocket_fuel> * 3000)
    .addItemOutputs(<thermalfoundation:ore:7> * 8, <appliedenergistics2:material> * 64, <appliedenergistics2:sky_stone_block> * 32,
                    <minecraft:quartz_ore> * 32)
    .build();
RecipeBuilder.newBuilder("ql_miner_t4", "launch_station", 500)
    .addEnergyPerTickInput(16000)
    .addItemInput(<contenttweaker:micro_miner_t4>)
    .addFluidInput(<liquid:cryogenic_rocket_fuel> * 4000)
    .addItemOutputs(<draconicevolution:draconium_ore> * 16, <galacticraftcore:meteoric_iron_raw> * 32,
                    <galacticraftplanets:item_basic_mars> * 32, <galacticraftplanets:item_basic_asteroids:4> * 32)
    .build();
RecipeBuilder.newBuilder("ql_miner_t5", "launch_station", 600)
    .addEnergyPerTickInput(32000)
    .addItemInput(<contenttweaker:micro_miner_t5>)
    .addFluidInput(<liquid:cryogenic_rocket_fuel> * 5000)
    .addItemOutputs(<twilightforest:carminite> * 16, <twilightforest:knightmetal_ingot> * 16, <aether_legacy:zanite_gemstone> * 16,
                    <aether_legacy:ambrosium_shard> * 16, <atum:dusty_bone> * 16, <netherex:orange_salamander_hide> * 16,
                    <dimdoors:world_thread> * 16, <minecraft:ghast_tear> * 16, <minecraft:shulker_shell> * 16,
                    <galacticraftcore:item_basic_moon> * 16)
    .build();
RecipeBuilder.newBuilder("ql_miner_t6", "launch_station", 800)
    .addEnergyPerTickInput(50000)
    .addItemInput(<contenttweaker:micro_miner_t6>)
    .addFluidInput(<liquid:cryogenic_rocket_fuel> * 6000)
    .addItemOutputs(<draconicevolution:chaos_shard:2> * 4, <thermalfoundation:material:135> * 8, <thermalfoundation:material:134> * 8,
                    <dungeontactics:osmium_dust> * 8, <dungeontactics:tungsten_dust> * 8, <minecraft:nether_star>)
    .build();

// ---------------------------------------------------------------- Assembly Line helper
function assemble(name as string, out as IItemStack, core as IItemStack, parts as IItemStack[], ticks as int, rft as int) {
    var b = RecipeBuilder.newBuilder(name, "assembly_line", ticks);
    b.addEnergyPerTickInput(rft);
    b.addItemInput(core);
    for p in parts { b.addItemInput(p); }
    b.addItemOutput(out);
    b.build();
}

// ---------------------------------------------------------------- Extended Crafting: combination crafting (pedestals)
// Quantum Circuit (500,000 RF)
CombinationCrafting.addRecipe(qc, 500000, 10000, engProc,
    [advCirc, advCirc, advWafer, advWafer, <enderio:item_material:15>, <enderio:item_material:15>, hyper,
     ic, ic, <contenttweaker:processor_chip>, <contenttweaker:processor_chip>, poly, poly, poly, poly]);
// Stellar Circuit (5,000,000 RF)
assemble("ql_al_stellar", sc, qc, [qc, ds, <minecraft:nether_star>, neutronium, wire * 8, <contenttweaker:processor_chip> * 4], 500, 10000);

// Star Fragments and Stellar Circuits: Assembly Line (25,000,000 / 5,000,000 RF)
assemble("ql_al_frag_power", <contenttweaker:star_fragment_power>, <draconicevolution:energy_storage_core>, [<bigreactors:blockludicrite>, <thermalexpansion:cell>.withTag({Level: 4 as byte}), <ic2:itembatlamacrystal>, <draconicevolution:draconic_core>, hyper * 4], 2500, 10000);
assemble("ql_al_frag_logic", <contenttweaker:star_fragment_logic>, <appliedenergistics2:storage_cell_64k>, [<appliedenergistics2:material:48> * 2, <enderio:item_material:41>, <computercraft:computer:16384>, qc * 4], 2500, 10000);
assemble("ql_al_frag_industry", <contenttweaker:star_fragment_industry>, <extendedcrafting:singularity_ultimate>, [<thermalfoundation:upgrade:3>, <enderio:item_material:66>, <ic2:blockmachinemv>, <industrialforegoing:laser_lens:*>, <extrautils2:quarryproxy>, hyper * 2], 2500, 10000);
assemble("ql_al_frag_fission", <contenttweaker:star_fragment_fission>, <bigreactors:blockblutonium>, [<bigreactors:blockludicrite>, <ic2:itemreactorrods:14>, <ic2:itemheatstorage:2>, hyper * 4, <forge:bucketfilled>.withTag({FluidName: "stabilised_coolant", Amount: 1000})], 2500, 10000);
assemble("ql_al_frag_space", <contenttweaker:star_fragment_space>, <galacticraftplanets:item_basic_asteroids:5>, [<galacticraftplanets:item_basic_mars:5>, <galacticraftplanets:item_basic_asteroids:6>, <ic2:itemmisc:258>, <galacticraftplanets:astro_miner>, qc * 4], 2500, 10000);
assemble("ql_al_frag_life", <contenttweaker:star_fragment_life>, <botania:manaresource:5>, [<botania:storage:1>, <harvestcraft:southernstylebreakfastitem>, <animania:holstein_cheese_wheel>, <botania:manatablet>, lm * 4], 2500, 10000);
assemble("ql_al_frag_adventure", <contenttweaker:star_fragment_adventure>, ds, [<twilightforest:trophy>, <twilightforest:trophy:1>, <twilightforest:trophy:2>, <twilightforest:trophy:3>, <twilightforest:trophy:4>, <twilightforest:trophy:5>, <twilightforest:trophy:6>, <minecraft:nether_star>, <cqrepoured:king_crown>, ds * 4], 2500, 10000);
assemble("ql_al_frag_chaos", <contenttweaker:star_fragment_chaos>, <draconicevolution:chaotic_core>, [neutronium * 4, <deepmoblearning:pristine_matter_wither>, <deepmoblearning:pristine_matter_dragon>, <draconicevolution:dragon_heart>], 2500, 10000);
assemble("ql_al_frag_matter", <contenttweaker:star_fragment_matter>, <thermalfoundation:storage:7>, [<thermalfoundation:storage:6>, <ic2:itemmisc:258>, <ic2:blockmetal:10>, <alchemistry:element:76> * 16, <alchemistry:element:74> * 16, <alchemistry:element:77> * 16, <alchemistry:element:78> * 16, sc, hyper * 2], 2500, 10000);

// ---------------------------------------------------------------- Dimensional Shard x2 (Elite 7x7)
TableCrafting.addShaped(3, ds * 2, [
    [<minecraft:obsidian>, <twilightforest:carminite>, <minecraft:obsidian>, <aether_legacy:zanite_gemstone>, <minecraft:obsidian>, <atum:dusty_bone>, <minecraft:obsidian>],
    [<twilightforest:knightmetal_ingot>, crystaltine, null, <minecraft:ghast_tear>, null, crystaltine, <aether_legacy:ambrosium_shard>],
    [<minecraft:obsidian>, null, <minecraft:shulker_shell>, hyper, <minecraft:dragon_breath>, null, <minecraft:obsidian>],
    [<netherex:orange_salamander_hide>, <galacticraftcore:item_basic_moon>, hyper, <minecraft:ender_eye>, hyper, <galacticraftcore:item_basic_moon>, <dimdoors:world_thread>],
    [<minecraft:obsidian>, null, <minecraft:dragon_breath>, hyper, <minecraft:shulker_shell>, null, <minecraft:obsidian>],
    [<aether_legacy:ambrosium_shard>, crystaltine, null, <minecraft:ghast_tear>, null, crystaltine, <twilightforest:knightmetal_ingot>],
    [<minecraft:obsidian>, <atum:dusty_bone>, <minecraft:obsidian>, <aether_legacy:zanite_gemstone>, <minecraft:obsidian>, <twilightforest:carminite>, <minecraft:obsidian>]]);

// ---------------------------------------------------------------- Avaritia Infinity Catalyst: original ingredients + the 4 components
ExtremeCrafting.remove(<avaritia:resource:5>);
ExtremeCrafting.addShapeless("questline_infinity_catalyst", <avaritia:resource:5>, [
    <avaritia:resource>, <avaritia:resource:1>, <avaritia:resource:2>, <avaritia:resource:3>, neutronium,
    <avaritia:ultimate_stew>, <avaritia:cosmic_meatballs>, <avaritia:endest_pearl>, <avaritia:resource:7>,
    <avaritia:singularity>, <avaritia:singularity:1>, <avaritia:singularity:2>, <avaritia:singularity:3>, <avaritia:singularity:4>,
    <avaritia:singularity:5>, <avaritia:singularity:6>, <avaritia:singularity:7>, <avaritia:singularity:8>, <avaritia:singularity:9>,
    <avaritia:singularity:10>, <avaritia:singularity:11>, <avaritia:singularity:12>, <avaritia:singularity:13>, <avaritia:singularity:14>,
    hyper, qc, lm, ds]);

// ---------------------------------------------------------------- The Tekxit Star (Ultimate 9x9 table)
TableCrafting.addShaped(4, <contenttweaker:tekxit_star>, [
    [neutronium, ultIngot, ultIngot, hyper, sc, hyper, ultIngot, ultIngot, neutronium],
    [ultIngot, infinity, null, qc, ds, qc, null, infinity, ultIngot],
    [ultIngot, null, lm, null, sc, null, lm, null, ultIngot],
    [hyper, qc, null, crystaltine, ds, crystaltine, null, qc, hyper],
    [sc, ds, sc, ds, <contenttweaker:star_core>, ds, sc, ds, sc],
    [hyper, qc, null, crystaltine, lm, crystaltine, null, qc, hyper],
    [ultIngot, null, lm, null, sc, null, lm, null, ultIngot],
    [ultIngot, infinity, null, qc, hyper, qc, null, infinity, ultIngot],
    [neutronium, ultIngot, ultIngot, hyper, sc, hyper, ultIngot, ultIngot, neutronium]]);

// ---------------------------------------------------------------- Beyond the Star (creative items, each costs 1 Tekxit Star)
function beyond(out as IItemStack, key as IItemStack) {
    val infinity = <avaritia:resource:6>;
    val sc = <contenttweaker:stellar_circuit>;
    val ds = <contenttweaker:dimensional_shard>;
    val lm = <contenttweaker:living_matrix>;
    val omnium = <contenttweaker:omnium_ingot>;
    TableCrafting.addShaped(4, out, [
        [omnium, infinity, infinity, infinity, key, infinity, infinity, infinity, omnium],
        [infinity, sc, sc, sc, sc, sc, sc, sc, infinity],
        [infinity, sc, ds, ds, ds, ds, ds, sc, infinity],
        [infinity, sc, ds, lm, lm, lm, ds, sc, infinity],
        [key, sc, ds, lm, <contenttweaker:tekxit_star>, lm, ds, sc, key],
        [infinity, sc, ds, lm, lm, lm, ds, sc, infinity],
        [infinity, sc, ds, ds, ds, ds, ds, sc, infinity],
        [infinity, sc, sc, sc, sc, sc, sc, sc, infinity],
        [omnium, infinity, infinity, infinity, key, infinity, infinity, infinity, omnium]]);
}
beyond(<appliedenergistics2:creative_storage_cell>, <appliedenergistics2:storage_cell_64k>);
beyond(<appliedenergistics2:creative_energy_cell>, <appliedenergistics2:dense_energy_cell>);
beyond(<draconicevolution:draconium_capacitor:2>, <draconicevolution:draconium_capacitor:1>);
beyond(<botania:pool:1>, <botania:pool:3>);
beyond(<extrautils2:drum:4>, <extrautils2:drum:3>);
