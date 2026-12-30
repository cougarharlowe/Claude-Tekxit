// mm-hatches.zs - crafting recipes for the larger Modular Machinery hatches and buses, and the mana input.
// Modular Machinery only ships recipes for the Tiny and Small sizes. Tested 2026-12-24: 26 of the quest book's 65 machine
// recipes cannot start with those: electrolysis, 10 of 11 chemical reactor recipes, all of the liquefier, coolant, sludge
// refining, micro miners 6-10, and the Bio-Reactor (its mana input has no recipe at all).
// Every size is made from the size below it: 4 ingots, 2 modularium and 2 parts that match the hatch.
import crafttweaker.item.IItemStack;
import crafttweaker.item.IIngredient;

val modularium = <modularmachinery:itemmodularium>;
val coilIn = <thermalfoundation:material:513>;    // redstone reception coil
val coilOut = <thermalfoundation:material:514>;   // redstone transmission coil

// ingot for each step: Normal, Reinforced, Big, Huge, Ludicrous, Ultimate (Vacuum for fluid hatches)
val metals = [<ore:ingotInvar>, <ore:ingotElectrum>, <ore:ingotSignalum>, <ore:ingotEnderium>,
              <contenttweaker:hyperalloy_ingot>, <draconicevolution:draconic_ingot>] as IIngredient[];

function sizes(name as string, small as IItemStack, part as IIngredient, last as int, metals as IIngredient[], modularium as IItemStack) {
    var size = 2;
    for m in metals {
        if (size <= last) {
            val smaller = small.definition.makeStack(size - 1);
            recipes.addShaped("questline_mm_" ~ name ~ "_" ~ size, small.definition.makeStack(size), [
                [m, part, m],
                [modularium, smaller, modularium],
                [m, part, m]]);
        }
        size += 1;
    }
}

sizes("energy_in", <modularmachinery:blockenergyinputhatch:1>, coilIn, 7, metals, modularium);
sizes("energy_out", <modularmachinery:blockenergyoutputhatch:1>, coilOut, 7, metals, modularium);
sizes("fluid_in", <modularmachinery:blockfluidinputhatch:1>, <minecraft:bucket>, 7, metals, modularium);
sizes("fluid_out", <modularmachinery:blockfluidoutputhatch:1>, <minecraft:bucket>, 7, metals, modularium);
sizes("item_in", <modularmachinery:blockinputbus:1>, <ore:chestWood>, 6, metals, modularium);
sizes("item_out", <modularmachinery:blockoutputbus:1>, <ore:chestWood>, 6, metals, modularium);

// Mana input for the Bio-Reactor
recipes.addShaped("questline_mm_mana_in", <modularmachinery:blockmanaproviderinput>, [
    [<botania:manaresource>, <botania:spreader>, <botania:manaresource>],
    [<botania:livingrock>, <modularmachinery:blockcasing>, <botania:livingrock>],
    [<botania:manaresource>, <botania:pool>, <botania:manaresource>]]);
