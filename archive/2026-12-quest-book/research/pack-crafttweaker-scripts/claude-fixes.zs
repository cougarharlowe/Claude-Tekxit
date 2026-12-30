// claude-fixes.zs - server stability fixes for the Tekxit 3.14 Pi custom server
// ProjectRed Teleposer (projectred-expansion:machine2:7) crashes a dedicated server with
// NoSuchMethodError EntityItem.func_174872_o in TileTeleposer.makeEntityHeld,
// so its crafting recipe is removed. No Teleposers are placed in the world.
recipes.remove(<projectred-expansion:machine2:7>);
