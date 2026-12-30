"""Palette, shapes and building helpers for the stand-alone endgame rooms.

Local grid: x east, z south, h up. h = 0 is the floor plate, h = 1 the first block standing on it.
Every room is entered from the south unless it says otherwise."""
import json, math, os, random
import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
REG = set(json.load(open(HERE + "/blocks.json")))

# key: (block, meta, colour, kind, label, sure)
# kind: s solid, g glass, l lamp (solid and glowing), e glowing glass, plus shapes below
# sure: s = plain colour or single form, w = seen in the world, h = data value still to be checked
K = {}
_16 = ["white", "orange", "magenta", "lblue", "yellow", "lime", "pink", "gray", "silver", "cyan", "purple", "blue", "brown", "green", "red", "black"]
_NAME = ["White", "Orange", "Magenta", "Light blue", "Yellow", "Lime", "Pink", "Gray", "Light gray", "Cyan", "Purple", "Blue", "Brown", "Green", "Red", "Black"]
_CON = [(207, 213, 214), (224, 97, 1), (169, 48, 159), (36, 137, 199), (241, 175, 21), (94, 169, 25), (214, 101, 143), (55, 58, 62), (125, 125, 115), (21, 119, 136), (100, 32, 156), (45, 47, 143), (96, 60, 32), (73, 91, 36), (142, 33, 33), (8, 10, 15)]
_GLA = [(245, 248, 250), (240, 128, 40), (200, 86, 220), (110, 176, 236), (244, 214, 60), (140, 214, 50), (244, 140, 180), (92, 96, 100), (168, 172, 174), (44, 160, 176), (140, 70, 196), (60, 88, 200), (112, 80, 52), (96, 130, 50), (196, 50, 46), (30, 32, 36)]
_LIT = [(255, 250, 240), (255, 138, 36), (255, 90, 235), (110, 200, 255), (255, 220, 80), (150, 255, 60), (255, 150, 200), (150, 160, 170), (220, 225, 230), (50, 230, 240), (170, 90, 255), (70, 110, 255), (200, 130, 70), (90, 220, 90), (255, 60, 44), (60, 60, 80)]
_TER = [(209, 178, 161), (162, 84, 38), (149, 88, 109), (113, 109, 138), (186, 133, 35), (103, 118, 53), (162, 78, 79), (57, 42, 36), (135, 107, 98), (87, 91, 91), (118, 70, 86), (74, 60, 91), (77, 51, 36), (76, 83, 42), (143, 61, 47), (37, 23, 16)]
for i, c in enumerate(_16):
    K["c_" + c] = ("minecraft:concrete", i, _CON[i], "s", _NAME[i] + " concrete", "s")
    K["g_" + c] = ("minecraft:stained_glass", i, _GLA[i], "g", _NAME[i] + " glass", "s")
    K["e_" + c] = ("enderio:block_enlightened_fused_glass", i, _LIT[i], "e", _NAME[i] + " enlightened glass", "s")
    K["t_" + c] = ("minecraft:stained_hardened_clay", i, _TER[i], "s", _NAME[i] + " terracotta", "s")
    K["p_" + c] = ("minecraft:carpet", i, _CON[i], "carpet", _NAME[i] + " carpet", "s")
    K["pane_" + c] = ("minecraft:stained_glass_pane", i, _GLA[i], "pane", _NAME[i] + " glass pane", "s")


def add(k, block, meta, rgb, kind="s", label="", sure="s"):
    assert block in REG, block
    K[k] = (block, meta, rgb, kind, label or block.split(":")[1].replace("_", " "), sure)


# the cavern's own materials
add("basalt", "quark:basalt", 1, (66, 63, 68), "s", "Polished basalt", "w")
add("marble", "quark:marble", 1, (238, 234, 228), "s", "Polished marble", "w")
add("slate", "minecraft:stone", 6, (134, 135, 137), "s", "Polished andesite", "w")
add("pale", "minecraft:stone", 4, (196, 196, 198), "s", "Polished diorite", "s")
add("light", "minecraft:sea_lantern", 0, (226, 246, 240), "l", "Sea lantern (painted glowstone)", "w")
add("warm", "minecraft:glowstone", 0, (255, 206, 120), "l", "Glowstone", "s")
add("shale", "chisel:glass", 8, (190, 222, 230), "g", "Shale glass", "w")
add("clear", "minecraft:glass", 0, (226, 238, 242), "g", "Glass", "s")
add("mst", "quark:stone_marble_stairs", 0, (232, 228, 221), "stair", "Marble stairs", "s")
add("bst", "quark:stone_basalt_stairs", 0, (74, 71, 76), "stair", "Basalt stairs", "s")
add("msl", "quark:stone_marble_slab", 0, (235, 231, 225), "slab", "Marble slab", "s")
add("bsl", "quark:stone_basalt_slab", 0, (70, 67, 72), "slab", "Basalt slab", "s")
add("asl", "quark:stone_andesite_slab", 0, (136, 137, 139), "slab", "Andesite slab", "s")
add("ast", "quark:stone_andesite_stairs", 0, (136, 137, 139), "stair", "Andesite stairs", "s")
add("mwall", "quark:marble_wall", 0, (232, 228, 221), "post", "Marble wall post", "s")
add("bwall", "quark:basalt_wall", 0, (74, 71, 76), "post", "Basalt wall post", "s")
add("bars", "minecraft:iron_bars", 0, (142, 146, 146), "bars", "Iron bars", "s")
add("ladder", "minecraft:ladder", 0, (150, 116, 70), "ladder", "Ladder", "s")
add("rod", "minecraft:end_rod", 1, (255, 244, 226), "rod", "End rod", "s")
add("iron", "minecraft:iron_block", 0, (220, 220, 220), "s", "Block of iron", "s")
add("gold", "minecraft:gold_block", 0, (246, 208, 61), "s", "Block of gold", "s")
add("copper", "thermalfoundation:storage", 0, (204, 112, 62), "s", "Block of copper", "s")
add("bronze", "thermalfoundation:storage_alloy", 3, (196, 134, 54), "s", "Block of bronze", "s")
add("plate", "quark:iron_plate", 0, (150, 152, 156), "s", "Iron plate", "w")
add("rusty", "quark:iron_plate", 1, (164, 96, 62), "s", "Rusty iron plate", "s")
add("grate", "quark:grate", 0, (78, 78, 82), "grate", "Grate", "s")
add("quartz", "minecraft:quartz_block", 0, (238, 233, 226), "s", "Block of quartz", "s")
add("qpil", "minecraft:quartz_block", 2, (236, 231, 224), "s", "Quartz pillar", "s")
add("obsid", "minecraft:obsidian", 0, (24, 20, 36), "s", "Obsidian", "s")
add("pice", "minecraft:packed_ice", 0, (150, 190, 246), "s", "Packed ice", "s")
add("snow", "minecraft:snow", 0, (242, 250, 252), "s", "Snow", "s")
add("snowl", "minecraft:snow_layer", 0, (242, 250, 252), "carpet", "Snow layer", "s")
add("magma", "minecraft:magma", 0, (150, 66, 30), "l", "Magma block", "s")
add("nbrick", "minecraft:nether_brick", 0, (48, 24, 28), "s", "Nether brick", "s")
add("rnbrick", "minecraft:red_nether_brick", 0, (72, 8, 10), "s", "Red nether brick", "s")
add("purpur", "minecraft:purpur_block", 0, (169, 125, 169), "s", "Purpur", "s")
add("purpil", "minecraft:purpur_pillar", 0, (172, 128, 172), "s", "Purpur pillar", "s")
add("prism", "minecraft:prismarine", 1, (99, 171, 158), "s", "Prismarine bricks", "s")
add("dprism", "minecraft:prismarine", 2, (59, 87, 75), "s", "Dark prismarine", "s")
add("bone", "minecraft:bone_block", 0, (226, 222, 200), "s", "Bone block", "s")
add("sand", "minecraft:sandstone", 2, (218, 206, 158), "s", "Smooth sandstone", "s")
add("rsand", "minecraft:red_sandstone", 2, (182, 98, 32), "s", "Smooth red sandstone", "s")
add("qlime", "quark:limestone", 1, (186, 172, 150), "s", "Polished limestone", "s")
add("livrock", "botania:livingrock", 1, (214, 212, 196), "s", "Livingrock brick", "s")
add("livwood", "botania:livingwood", 1, (86, 48, 36), "s", "Livingwood planks", "s")
add("livlog", "botania:livingwood", 0, (72, 40, 32), "s", "Livingwood", "s")
add("dreamw", "botania:dreamwood", 1, (190, 214, 200), "s", "Dreamwood planks", "s")
add("managl", "botania:managlass", 0, (110, 220, 236), "g", "Managlass", "s")
add("elfgl", "botania:elfglass", 0, (244, 170, 214), "g", "Alfglass", "s")
add("star", "nyx:star_block", 0, (190, 200, 236), "l", "Fallen star block", "s")
add("cstar", "nyx:chiseled_star_block", 0, (184, 196, 236), "l", "Chiseled star block", "s")
add("frez", "nyx:frezarite_block", 0, (90, 190, 236), "s", "Frezarite block", "s")
add("kreb", "nyx:kreknorite_block", 0, (206, 74, 44), "s", "Kreknorite block", "s")
add("vibgl", "appliedenergistics2:quartz_vibrant_glass", 0, (240, 250, 255), "e", "Vibrant quartz glass", "s")
add("qgl", "appliedenergistics2:quartz_glass", 0, (214, 232, 240), "g", "Quartz glass", "s")
add("sky", "appliedenergistics2:smooth_sky_stone_block", 0, (44, 46, 48), "s", "Sky stone", "s")
add("cryblu", "quark:crystal", 5, (110, 160, 255), "e", "Blue cave crystal", "w")
add("crywhi", "quark:crystal", 0, (244, 246, 255), "e", "White cave crystal", "w")
add("cryvio", "quark:crystal", 7, (190, 120, 255), "e", "Violet cave crystal", "w")
add("cryind", "quark:crystal", 6, (110, 110, 240), "e", "Indigo cave crystal", "w")
add("crygre", "quark:crystal", 4, (120, 240, 130), "e", "Green cave crystal", "w")
add("fblue", "futuremc:honey_block", 0, (240, 170, 50), "g", "Honey block", "s")
add("dice", "galacticraftplanets:dense_ice", 0, (120, 170, 220), "s", "Dense ice", "s")
add("rime", "netherex:rime_block", 0, (150, 206, 240), "s", "Rime block", "s")
add("amet", "netherex:amethyst_block", 0, (150, 84, 206), "s", "Amethyst block", "s")
add("fiery", "netherex:fiery_nether_brick", 0, (170, 72, 30), "s", "Fiery nether brick", "s")
add("manyu", "tconstruct:metal", 2, (152, 92, 178), "s", "Block of manyullyn", "s")
add("cobal", "tconstruct:metal", 0, (44, 104, 190), "s", "Block of cobalt", "s")
add("iridi", "thermalfoundation:storage", 7, (206, 206, 222), "s", "Block of iridium", "s")
add("plati", "thermalfoundation:storage", 6, (110, 176, 214), "s", "Block of platinum", "s")
add("tin", "thermalfoundation:storage", 1, (150, 176, 196), "s", "Block of tin", "s")
add("silv", "thermalfoundation:storage", 2, (196, 214, 224), "s", "Block of silver", "s")
add("lead", "thermalfoundation:storage", 3, (109, 120, 154), "s", "Block of lead", "s")
add("nick", "thermalfoundation:storage", 5, (222, 214, 162), "s", "Block of nickel", "s")
add("invar", "thermalfoundation:storage_alloy", 2, (148, 157, 153), "s", "Block of invar", "s")
add("elec", "thermalfoundation:storage_alloy", 1, (236, 212, 92), "s", "Block of electrum", "s")
add("coalb", "minecraft:coal_block", 0, (22, 22, 24), "s", "Block of coal", "s")
add("siliB", "galacticraftcore:basic_block_core", 13, (62, 74, 104), "s", "Silicon block", "s")
add("tindeco", "galacticraftcore:basic_block_core", 3, (138, 136, 134), "s", "Tin decoration block", "s")
add("walkw", "galacticraftcore:grating", 0, (120, 120, 124), "grate", "Grating", "s")
add("emerb", "minecraft:emerald_block", 0, (64, 212, 110), "s", "Block of emerald", "s")
add("lapisb", "minecraft:lapis_block", 0, (38, 76, 168), "s", "Lapis block", "s")
add("redsb", "minecraft:redstone_block", 0, (176, 24, 10), "s", "Redstone block", "s")
add("bpool", "botania:pool", 0, (206, 204, 190), "pool", "Mana pool", "s")
add("dirt2", "minecraft:dirt", 1, (120, 86, 60), "s", "Coarse dirt", "s")
add("bampil", "minecraft:hay_block", 0, (184, 150, 32), "s", "Hay bale", "s")
add("nwart", "minecraft:nether_wart_block", 0, (118, 6, 6), "s", "Nether wart block", "s")
add("endb", "minecraft:end_bricks", 0, (226, 230, 170), "s", "End stone bricks", "s")
add("argon", "alchemistry:argon_light", 0, (190, 120, 255), "l", "Argon light", "s")
add("neon", "alchemistry:neon_light", 0, (255, 92, 50), "l", "Neon light", "s")
add("helium", "alchemistry:helium_light", 0, (255, 190, 150), "l", "Helium light", "s")
add("krypton", "alchemistry:krypton_light", 0, (220, 240, 255), "l", "Krypton light", "s")
add("xenon", "alchemistry:xenon_light", 0, (120, 160, 255), "l", "Xenon light", "s")
add("dracon", "draconicevolution:draconium_block", 0, (88, 34, 150), "s", "Draconium block", "s")
add("awak", "draconicevolution:draconic_block", 0, (240, 110, 30), "s", "Awakened draconium block", "s")
add("infob", "draconicevolution:infused_obsidian", 0, (62, 26, 92), "s", "Draconium infused obsidian", "s")
add("graph", "bigreactors:blockgraphite", 0, (64, 64, 68), "s", "Graphite block", "s")
add("cyan_b", "bigreactors:blockcyanite", 0, (60, 130, 190), "s", "Cyanite block", "s")
add("yell_b", "bigreactors:blockyellorium", 0, (214, 220, 60), "s", "Yellorium block", "s")
add("lumium", "thermalfoundation:storage_alloy", 6, (244, 226, 120), "l", "Block of lumium", "s")
add("signal", "thermalfoundation:storage_alloy", 5, (214, 92, 44), "s", "Block of signalum", "s")
add("ender", "thermalfoundation:storage_alloy", 7, (24, 112, 104), "s", "Block of enderium", "s")
add("steelb", "thermalfoundation:storage_alloy", 0, (108, 110, 116), "s", "Block of steel", "s")
add("alum", "thermalfoundation:storage", 4, (214, 216, 222), "s", "Block of aluminum", "s")
add("darkst", "enderio:block_alloy", 6, (60, 60, 64), "s", "Dark steel block", "s")
add("endst", "enderio:block_alloy", 8, (222, 224, 170), "s", "End steel block", "s")
add("hopper", "minecraft:hopper", 0, (76, 76, 80), "hopper", "Hopper", "s")
add("anvil", "minecraft:anvil", 0, (70, 70, 74), "anvil", "Anvil", "s")
add("conv", "industrialforegoing:conveyor", 0, (70, 72, 78), "carpet", "Conveyor belt", "s")
add("rail", "minecraft:rail", 0, (150, 130, 100), "carpet", "Rail", "s")
add("pist", "minecraft:piston", 1, (150, 130, 96), "s", "Piston", "s")
add("obser", "minecraft:observer", 0, (102, 102, 102), "s", "Observer", "s")
add("stoneb", "minecraft:stonebrick", 0, (122, 122, 122), "s", "Stone bricks", "s")
add("stone", "minecraft:stone", 0, (126, 126, 126), "s", "Stone", "s")
add("cobble", "minecraft:cobblestone", 0, (122, 122, 122), "s", "Cobblestone", "s")
add("gravel", "minecraft:gravel", 0, (134, 128, 126), "s", "Gravel", "s")
add("birch", "minecraft:planks", 2, (196, 180, 124), "s", "Birch planks", "s")
add("darkoak", "minecraft:planks", 5, (66, 43, 21), "s", "Dark oak planks", "s")
add("spruce", "minecraft:planks", 1, (115, 85, 49), "s", "Spruce planks", "s")
add("ironore", "minecraft:iron_ore", 0, (150, 138, 130), "s", "Iron ore", "s")
add("goldore", "minecraft:gold_ore", 0, (156, 150, 126), "s", "Gold ore", "s")
add("copore", "thermalfoundation:ore", 0, (150, 118, 96), "s", "Copper ore", "s")
add("lapore", "minecraft:lapis_ore", 0, (104, 114, 140), "s", "Lapis ore", "s")
add("panel", "computercraft:computer", 0, (190, 190, 196), "s", "Control computer", "s")
add("screen", "computercraft:peripheral", 10, (120, 220, 160), "l", "Monitor", "h")
# planting (same picks as the version 7 gardens)
add("grass", "minecraft:grass", 0, (104, 148, 62), "s", "Grass", "s")
add("moss", "minecraft:mossy_cobblestone", 0, (98, 116, 84), "s", "Mossy cobblestone", "s")
add("vivid", "botania:altgrass", 2, (84, 190, 70), "s", "Vivid grass", "s")
add("podzol", "minecraft:dirt", 2, (112, 82, 50), "s", "Podzol", "s")
add("dirt", "minecraft:dirt", 0, (134, 96, 67), "s", "Dirt", "s")
add("aegrass", "aether_legacy:aether_grass", 0, (170, 216, 176), "s", "Aether grass", "s")
add("leaf", "minecraft:leaves", 4, (72, 126, 46), "leaf", "Oak leaves (placed)", "s")
add("leafs", "minecraft:leaves", 5, (48, 92, 60), "leaf", "Spruce leaves (placed)", "s")
add("leafb", "minecraft:leaves", 6, (142, 172, 98), "leaf", "Birch leaves (placed)", "s")
add("hedge", "cfm:hedge_dark_oak", 0, (44, 98, 40), "leaf", "Hedge", "s")
add("sakleaf", "natura:overworld_leaves2", 7, (244, 172, 204), "leaf", "Sakura leaves", "w")
add("silleaf", "natura:overworld_leaves", 5, (196, 222, 214), "leaf", "Silverbell leaves", "w")
add("cryleaf", "aether_legacy:crystal_leaves", 0, (150, 222, 250), "leaf", "Crystal tree leaves", "s")
add("golleaf", "aether_legacy:aether_leaves", 1, (238, 200, 72), "leaf", "Golden oak leaves", "h")
add("redaut", "traverse:red_autumnal_leaves", 0, (190, 52, 40), "leaf", "Red autumn leaves", "s")
add("oraaut", "traverse:orange_autumnal_leaves", 0, (226, 122, 40), "leaf", "Orange autumn leaves", "s")
add("slipurp", "tconstruct:slime_leaves", 5, (172, 92, 222), "leaf", "Purple slime leaves", "w")
add("log", "minecraft:log", 0, (104, 82, 50), "s", "Oak log", "s")
add("dlog", "minecraft:log2", 1, (60, 46, 26), "s", "Dark oak log", "s")
add("sillog", "natura:overworld_logs", 1, (196, 196, 186), "s", "Silverbell log", "w")
add("saklog", "natura:overworld_logs2", 3, (124, 78, 66), "s", "Sakura log", "w")
add("vine", "minecraft:vine", 0, (70, 130, 46), "vine", "Vines", "s")
add("fern", "minecraft:tallgrass", 2, (92, 148, 70), "plant", "Fern", "s")
add("tgrass", "minecraft:tallgrass", 1, (112, 160, 72), "plant", "Tall grass", "s")
add("my_whi", "botania:flower", 0, (242, 242, 244), "plant", "White mystical flower", "w")
add("my_cya", "botania:flower", 9, (50, 176, 190), "plant", "Cyan mystical flower", "s")
add("my_pur", "botania:flower", 10, (160, 80, 210), "plant", "Purple mystical flower", "w")
add("my_yel", "botania:flower", 4, (246, 214, 60), "plant", "Yellow mystical flower", "w")
add("my_ora", "botania:flower", 1, (240, 136, 40), "plant", "Orange mystical flower", "w")
add("my_red", "botania:flower", 14, (214, 50, 50), "plant", "Red mystical flower", "w")
add("my_lim", "botania:flower", 5, (150, 220, 60), "plant", "Lime mystical flower", "w")
add("my_pin", "botania:flower", 6, (246, 160, 196), "plant", "Pink mystical flower", "s")
for _k, _m, _c, _n in (("gl_whi", 0, (250, 250, 250), "white"), ("gl_ora", 1, (255, 150, 60), "orange"), ("gl_lbl", 3, (150, 214, 255), "light blue"), ("gl_yel", 4, (255, 226, 90), "yellow"), ("gl_lim", 5, (180, 246, 90), "lime"), ("gl_cya", 9, (80, 210, 224), "cyan"), ("gl_pur", 10, (196, 120, 246), "purple"), ("gl_red", 14, (255, 90, 80), "red")):
    add(_k, "botania:shinyflower", _m, _c, "gplant", f"Glimmering {_n} flower", "s")
add("sh_blu", "botania:mushroom", 11, (96, 120, 240), "gplant", "Blue shimmering mushroom", "w")
add("sh_lim", "botania:mushroom", 5, (170, 240, 90), "gplant", "Lime shimmering mushroom", "w")
add("firefly", "twilightforest:firefly_jar", 0, (236, 250, 120), "lamp", "Firefly jar", "s")
add("blazel", "quark:blaze_lantern", 0, (255, 190, 70), "l", "Blaze lantern", "s")
add("paperl", "quark:paper_lantern", 0, (255, 236, 196), "l", "Paper lantern", "s")
add("lantern", "futuremc:lantern", 0, (255, 190, 90), "lamp", "Lantern", "s")
add("brazier", "dungeontactics:brazier", 0, (255, 140, 50), "lamp", "Brazier", "s")
add("bench", "cfm:park_bench_dark_oak", 0, (96, 66, 42), "seat", "Park bench", "s")
add("lily", "minecraft:waterlily", 0, (60, 140, 60), "carpet", "Lily pad", "s")
add("water", "minecraft:water", 0, (58, 120, 220), "water", "Water (by bucket)", "s")
add("cloud", "natura:clouds", 0, (246, 248, 252), "g", "Cloud block", "s")
add("aercl", "aether_legacy:aercloud", 1, (176, 210, 250), "g", "Blue aercloud", "s")
for _i, _n, _c in ((0, "copper", (150, 118, 96)), (1, "tin", (138, 146, 154)), (2, "silver", (150, 160, 166)), (3, "lead", (112, 116, 134)), (4, "aluminum", (150, 150, 156)), (5, "nickel", (150, 148, 124)), (6, "platinum", (120, 144, 158)), (7, "iridium", (150, 150, 162))):
    add(f"ore{_i}", "thermalfoundation:ore", _i, _c, "s", f"{_n.capitalize()} ore", "s")
K["air"] = ("minecraft:air", 0, (0, 0, 0), "air", "Must be open", "s")

GLOW = {"l": 1.0, "e": 0.8, "rod": 1.0, "lamp": 1.0, "gplant": 0.35}
DIM = {"magma": .35, "lavast": .8, "star": .75, "cstar": .75, "cryblu": .42, "crywhi": .34, "cryvio": .42, "cryind": .42, "crygre": .42, "screen": .5, "lumium": .9}
LEVEL = {"magma": 3, "lavast": 14, "star": 15, "cstar": 15, "cryblu": 11, "crywhi": 11, "cryvio": 11, "cryind": 11, "crygre": 11, "screen": 6, "futcy": 8, "rod": 14, "gplant": 15}

D8 = {"n": (0, -1), "s": (0, 1), "e": (1, 0), "w": (-1, 0)}
OPP = {"n": "s", "s": "n", "e": "w", "w": "e"}
TURN = {"n": "e", "e": "s", "s": "w", "w": "n"}


def kind(k): return K[k][3]


class Room:
    """A dict of cells. put() refuses to overwrite silently unless over=True; the machine is kept apart."""

    def __init__(self, slug, title, **m):
        self.slug, self.title, self.m = slug, title, m
        self.c = {}; self.mach = {}; self.machines = []; self.marks = {}; self.cams = []; self.rg = random.Random(slug); self.ghost = {}

    # -------------------------------------------------------- single cells
    def put(self, x, h, z, k, f=None, over=True):
        p = (int(round(x)), int(round(h)), int(round(z)))
        if k is None:
            self.c.pop(p, None); return
        assert k in K, k
        if over or p not in self.c: self.c[p] = (k, f)

    def get(self, x, h, z): return self.c.get((x, h, z), (None, None))[0]
    def rm(self, x, h, z): self.c.pop((x, h, z), None)

    # -------------------------------------------------------- volumes
    def box(self, x0, x1, h0, h1, z0, z1, k, f=None, over=True):
        for h in range(h0, h1 + 1):
            for z in range(z0, z1 + 1):
                for x in range(x0, x1 + 1): self.put(x, h, z, k, f, over)

    def clear(self, x0, x1, h0, h1, z0, z1):
        for h in range(h0, h1 + 1):
            for z in range(z0, z1 + 1):
                for x in range(x0, x1 + 1): self.rm(x, h, z)

    def frame(self, x0, x1, h, z0, z1, k, f=None, over=True):
        for x in range(x0, x1 + 1):
            for z in (z0, z1): self.put(x, h, z, k, f, over)
        for z in range(z0, z1 + 1):
            for x in (x0, x1): self.put(x, h, z, k, f, over)

    def walls(self, x0, x1, h0, h1, z0, z1, k):
        for h in range(h0, h1 + 1): self.frame(x0, x1, h, z0, z1, k)

    def disc(self, r, h, k, cx=0, cz=0, r0=-1, over=True, f=None):
        n = int(r + 1)
        for z in range(-n, n + 1):
            for x in range(-n, n + 1):
                d = math.hypot(x, z)
                if r0 < d <= r: self.put(cx + x, h, cz + z, k, f, over)

    def line(self, a, b, k, over=True, thick=0):
        n = int(max(abs(p - q) for p, q in zip(a, b)) * 2) or 1
        for i in range(n + 1):
            t = i / n; p = [q + (w - q) * t for q, w in zip(a, b)]
            if thick <= 0: self.put(*p, k, over=over)
            else:
                m = int(thick + 1)
                for dx in range(-m, m + 1):
                    for dh in range(-m, m + 1):
                        for dz in range(-m, m + 1):
                            if math.sqrt(dx * dx + dh * dh + dz * dz) <= thick: self.put(p[0] + dx, p[1] + dh, p[2] + dz, k, over=over)

    def curve(self, pts, k, over=True, n=200, thick=0):
        """Catmull-Rom through pts."""
        P = [pts[0]] + list(pts) + [pts[-1]]
        for i in range(1, len(P) - 2):
            for s in range(n // (len(P) - 3) + 1):
                t = s / (n // (len(P) - 3)); a, b, c, d = P[i - 1:i + 3]
                q = [.5 * (2 * b[j] + (c[j] - a[j]) * t + (2 * a[j] - 5 * b[j] + 4 * c[j] - d[j]) * t * t + (3 * b[j] - a[j] - 3 * c[j] + d[j]) * t ** 3) for j in range(3)]
                if thick <= 0: self.put(*q, k, over=over)
                else: self.line(q, q, k, over, thick)

    # -------------------------------------------------------- cavern pieces
    def floor(self, half, k="basalt", edge="marble", round_=0, h=0, halfz=None):
        """Square pad with a marble rim and rounded corners."""
        hz = half if halfz is None else halfz
        inside = lambda x, z, e: abs(x) <= half - e and abs(z) <= hz - e and (max(0, abs(x) - (half - round_)) ** 2 + max(0, abs(z) - (hz - round_)) ** 2 <= (round_ - e + .35) ** 2 if round_ and abs(x) > half - round_ and abs(z) > hz - round_ else True)
        for z in range(-hz, hz + 1):
            for x in range(-half, half + 1):
                if inside(x, z, 0): self.put(x, h, z, k if inside(x, z, 1) else edge)

    def path(self, a, b, glass="g_white", h=0, lights=True):
        """3 wide: marble, glass, marble, with a lamp every 8 blocks in the glass line. a, b = (x, z) on one axis."""
        (x0, z0), (x1, z1) = a, b; n = max(abs(x1 - x0), abs(z1 - z0)) or 1
        dx, dz = (x1 - x0) / n, (z1 - z0) / n
        for i in range(n + 1):
            x, z = round(x0 + dx * i), round(z0 + dz * i)
            for s in (-1, 0, 1):
                p = (x + s * abs(dz), z + s * abs(dx)); self.put(p[0], h, p[1], ("light" if lights and i % 8 == 4 else glass) if s == 0 else "marble")
                for q in (1, 2, 3):
                    if kind(self.get(p[0], h + q, p[1]) or "air") in ("plant", "gplant", "carpet", "leaf"): self.rm(p[0], h + q, p[1])

    def ringpath(self, r, glass="g_white", h=0, cx=0, cz=0, lights=True):
        for z in range(-int(r + 3), int(r + 4)):
            for x in range(-int(r + 3), int(r + 4)):
                d = math.hypot(x, z)
                if abs(d - r) <= .55: self.put(cx + x, h, cz + z, glass)
                elif abs(d - r) <= 1.6: self.put(cx + x, h, cz + z, "marble", over=False) if self.get(cx + x, h, cz + z) in (None, "basalt", "marble") else None
        if lights:
            n = max(4, round(2 * math.pi * r / 8))
            for i in range(n):
                t = 2 * math.pi * (i + .5) / n; self.put(cx + r * math.sin(t), h, cz + r * math.cos(t), "light")

    def door(self, x, z, d="s", high=4, half=1, frame="marble", depth=1, key=None):
        """Opening 2*half+1 wide with a frame, through a wall at (x, z) facing d."""
        ux, uz = D8[d]; px, pz = abs(uz), abs(ux)
        for q in range(-depth, depth + 1):
            for s in range(-half, half + 1):
                for h in range(1, high + 1): self.rm(x + ux * q + px * s, h, z + uz * q + pz * s)
        if frame:
            for h in range(1, high + 1):
                for s in (-half - 1, half + 1): self.put(x + px * s, h, z + pz * s, frame)
            for s in range(-half - 1, half + 2): self.put(x + px * s, high + 1, z + pz * s, key if key and s == 0 else frame)
        self.marks.setdefault("doors", []).append((x, z, d))

    def service(self, x, z, d, wall="slate"):
        """Service wall: solid 3x3 with a marble frame, the control computer one block in front of its middle, standing over an open deck block.
        (x, z) is the middle of the wall, d the way it faces."""
        ux, uz = D8[d]; px, pz = abs(uz), abs(ux)
        for s in (-1, 0, 1):
            for h in (1, 2, 3): self.put(x + px * s, h, z + pz * s, wall)
        for s in (-2, 2):
            for h in (1, 2, 3, 4): self.put(x + px * s, h, z + pz * s, "marble", over=False)
        for s in range(-2, 3): self.put(x + px * s, 4, z + pz * s, "light" if s == 0 else "marble", over=False)
        self.rm(x + ux, 0, z + uz); self.c[(x + ux, 0, z + uz)] = ("air", None)
        self.ghost[(x + ux, 1, z + uz)] = ("panel", None)
        self.ghost[(x, 2, z)] = None
        self.marks["service"] = (x, z, d)

    def machine(self, name, x=0, z=0, h=1, face="s", hatches=None, inside=None):
        """Drop in the real multiblock. h = height of its lowest layer. face = the way the controller looks."""
        from machines import cells
        m = cells(name, hatches)
        q = {"n": 0, "e": 1, "s": 2, "w": 3}[face]; out = {}
        for (mx, my, mz), v in m.items():
            for _ in range(q): mx, mz = -mz, mx
            out[(x + mx, h + 1 + my, z + mz)] = v
        for p in out: self.c.pop(p, None)
        self.mach.update(out); self.machines.append(dict(name=name, x=x, z=z, h=h, face=face)); return out

    def hand(self, name, cells, look=None):
        """Machines of other mods: {(x, h, z): key or (key, facing)}. look = what to draw instead (a running core)."""
        import machines
        c = {p: (v if isinstance(v, tuple) else (v, None)) for p, v in cells.items()}
        for p in c: self.c.pop(p, None)
        self.mach.update(c); self.machines.append(dict(name=name, hand=True, n=len(c)))
        if look is not None:
            if not hasattr(self, "look"): self.look = {}
            self.look.update({p: (v if isinstance(v, tuple) else (v, None)) for p, v in look.items()})
        else:
            if hasattr(self, "look"): self.look.update(c)

    def mirror(self, axis="x", lo=1):
        """Copy the x > 0 half onto x < 0 (or z)."""
        flip = {"e": "w", "w": "e"} if axis == "x" else {"n": "s", "s": "n"}
        for (x, h, z), (k, f) in list(self.c.items()):
            if (x if axis == "x" else z) >= lo:
                g = "".join(flip.get(ch, ch) for ch in f) if f else f
                self.c[(-x, h, z) if axis == "x" else (x, h, -z)] = (k, g)

    def rot4(self, cells=None):
        """Repeat the given cells (or everything) in all four quarter turns."""
        src = dict(cells or self.c)
        for (x, h, z), (k, f) in src.items():
            for _ in range(3):
                x, z = -z, x; f = "".join(TURN.get(ch, ch) for ch in f) if f else f
                if (x, h, z) not in src: self.c[(x, h, z)] = (k, f)

    def tree(self, x, z, k="leaf", log="log", t=4, r=2.3, h=0):
        for i in range(1, t + 1): self.put(x, h + i, z, log)
        n = int(r + 1)
        for a in range(-n, n + 1):
            for b in range(-n, n + 1):
                for c in range(-n, n + 1):
                    if math.sqrt(a * a + (c * 1.15) ** 2 + b * b) < r + self.rg.random() * .4 - .1: self.put(x + a, h + t + c + 1, z + b, k, over=False)

    def bounds(self):
        a = np.array(list(self.c) + list(self.mach)); return a.min(0), a.max(0)


# ------------------------------------------------------------ pipes: drawn as ghosts, never written into the plan
PCOL = {"power": ((236, 170, 60), "Power line"), "me": ((150, 90, 210), "ME cable"), "item": ((160, 205, 100), "Item pipe"), "water": ((70, 130, 230), "Water pipe"), "cryo": ((90, 200, 240), "Coolant pipe"),
        "h2": ((240, 120, 130), "Hydrogen pipe"), "o2": ((110, 190, 250), "Oxygen pipe"), "n2": ((120, 130, 230), "Nitrogen pipe"), "ar": ((190, 120, 240), "Argon pipe"), "he": ((250, 210, 150), "Helium pipe"),
        "acid": ((190, 220, 60), "Acid pipe"), "oil": ((60, 48, 40), "Oil pipe"), "gas": ((230, 150, 90), "Gas pipe"), "fuel": ((250, 120, 60), "Fuel pipe"), "mana": ((90, 220, 240), "Mana line"), "red": ((210, 60, 50), "Redstone line")}


def pipe(self, pts, col):
    """Axis-aligned run through pts. Cuts its own way through floors and walls (those cells stay out of the plan)."""
    if not hasattr(self, "pipes"): self.pipes = {}; self.runs = []
    self.runs.append((col, [tuple(p) for p in pts])); cells = []
    for a, b in zip(pts, pts[1:]):
        d = [(q > p) - (q < p) for p, q in zip(a, b)]; assert sum(map(abs, d)) == 1, (a, b)
        c = tuple(a)
        while c != tuple(b): cells.append((c, d)); c = tuple(p + q for p, q in zip(c, d))
        cells.append((c, None))
    nm = {(1, 0, 0): "e", (-1, 0, 0): "w", (0, 1, 0): "u", (0, -1, 0): "d", (0, 0, 1): "s", (0, 0, -1): "n"}; op = {"e": "w", "w": "e", "u": "d", "d": "u", "n": "s", "s": "n"}
    for i, (c, d) in enumerate(cells):
        self.pipes.setdefault(c, (col, set()))
    seq = [c for c, _ in cells]; seq = [c for i, c in enumerate(seq) if i == 0 or c != seq[i - 1]]
    for a, b in zip(seq, seq[1:]):
        d = nm[tuple(q - p for p, q in zip(a, b))]; self.pipes[a][1].add(d); self.pipes[b][1].add(op[d])
    for c in seq:
        if c in self.mach: self.pipes.pop(c); continue
        k = self.get(*c)
        if k and k != "air": self.c[c] = ("air", None)
        for d, v in {"e": (1, 0, 0), "w": (-1, 0, 0), "u": (0, 1, 0), "d": (0, -1, 0), "n": (0, 0, -1), "s": (0, 0, 1)}.items():      # snap to the hatch it ends at
            q = tuple(p + w for p, w in zip(c, v))
            if c in (seq[0], seq[-1]) and q in self.mach and self.mach[q][0].startswith("H|"): self.pipes[c][1].add(d)


Room.pipe = pipe


def polar(r, deg):
    """Compass bearing: 0 north, 90 east. Returns (x, z)."""
    t = math.radians(deg); return r * math.sin(t), -r * math.cos(t)


def ring3(R, c, r, u, v, k, a0=0, a1=360, width=0, lamp=None, every=0, minh=None, over=True):
    """Circle of radius r round c in the plane of unit vectors u and v (x, h, z)."""
    n = int(r * 14); last = None
    for i in range(int(n * a0 / 360), int(n * a1 / 360) + 1):
        t = 2 * math.pi * i / n; p = [c[j] + r * (math.cos(t) * u[j] + math.sin(t) * v[j]) for j in range(3)]
        if minh is not None and p[1] < minh - .5: continue
        q = tuple(int(round(w)) for w in p)
        if q == last: continue
        last = q; deg = 360 * i / n
        R.put(*q, lamp if lamp and every and (deg % every) < 360 / n * 2.2 else k, over=over)


def wheel(R, plane, c, r, k, thick=1.0, lamp=None, n=12, minh=1, over=True, deg0=0):
    """Clean circle standing in the x-h plane ("z": its normal is z), the z-h plane ("x") or lying flat ("h")."""
    m = int(r + 2)
    for a in range(-m, m + 1):
        for b in range(-m, m + 1):
            d = math.hypot(a, b)
            if abs(d - r) > thick / 2 + .001: continue
            p = (c[0] + a, c[1] + b, c[2]) if plane == "z" else (c[0], c[1] + b, c[2] + a) if plane == "x" else (c[0] + a, c[1], c[2] + b)
            if p[1] < minh: continue
            t = (math.degrees(math.atan2(a, b)) - deg0) % (360 / n)
            on = lamp and min(t, 360 / n - t) * math.pi / 180 * r < .52
            R.put(*p, lamp if on else k, over=over)


def dome(R, c, r, rib, glass, sq=1.0, n=8, rings=(0,), h0=1, over=True, thick=1.0, top=None, cut=None):
    """Half ball shell. n ribs, rings = heights that are solid too. sq > 1 makes it flatter."""
    m = int(r + 2); cx, ch, cz = c
    for h in range(h0, ch + int(r / sq) + 2):
        for z in range(-m, m + 1):
            for x in range(-m, m + 1):
                d = math.sqrt(x * x + z * z + ((h - ch) * sq) ** 2)
                if not (r - thick < d - .3 <= r): continue
                if cut and cut(cx + x, h, cz + z): continue
                q = math.hypot(x, z); t = (math.degrees(math.atan2(x, z))) % (360 / n); on = min(t, 360 / n - t) * math.pi / 180 * q < .62
                R.put(cx + x, h, cz + z, rib if on or (h - ch) in rings or (top and q < 1.6) else glass, over=over)


def hall(R, x0, x1, z0, z1, H, step=5, pier="marble", base="basalt", glass="shale", beam="marble", roof=None, off=0, sill=1):
    """Glass hall: marble piers every few blocks, a low base course, a beam on top. roof(x, z) -> key or None."""
    for h in range(1, H):
        for x in range(x0, x1 + 1):
            for z in (z0, z1): R.put(x, h, z, pier if x in (x0, x1) or (x - x0 + off) % step == 0 else base if h <= sill else beam if h == H - 1 else glass)
        for z in range(z0, z1 + 1):
            for x in (x0, x1): R.put(x, h, z, pier if z in (z0, z1) or (z - z0 + off) % step == 0 else base if h <= sill else beam if h == H - 1 else glass)
    if roof:
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                k = roof(x, z)
                if k: R.put(x, H, z, k)


def cyl(R, x, z, r, h0, h1, wall, core=None, cap=None, over=True):
    """Upright tank."""
    n = int(r + 1)
    for a in range(-n, n + 1):
        for b in range(-n, n + 1):
            d = math.hypot(a, b)
            if d > r + .3: continue
            for h in range(h0, h1 + 1):
                edge = d > r - .7; k = (cap or wall) if h in (h0, h1) and cap else wall if edge else core
                if k: R.put(x + a, h, z + b, k, over=over)


def ball(R, c, r, k, core=None, band=None, over=True):
    n = int(r + 1)
    for a in range(-n, n + 1):
        for h in range(-n, n + 1):
            for b in range(-n, n + 1):
                d = math.sqrt(a * a + b * b + h * h)
                if d <= r + .2: R.put(c[0] + a, c[1] + h, c[2] + b, (band(a, h, b) if band and band(a, h, b) else k) if d > r - .9 else core or k, over=over)


def bed(R, x0, x1, z0, z1, soil="grass", plants=("fern", "tgrass"), rim=None, dens=.7, h=0):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            R.put(x, h, z, soil)
            if R.rg.random() < dens: R.put(x, h + 1, z, R.rg.choice(plants), over=False)
    if rim: R.frame(x0 - 1, x1 + 1, h, z0 - 1, z1 + 1, rim)


def trail(R, pts, k, over=True, alt=None, minh=1):
    """A line of blocks through pts where every block touches the next one by a full face."""
    last = None; n = 0; cells = []
    for a, b in zip(pts, pts[1:]):
        m = max(1, int(math.dist(a, b) * 6))
        for i in range(m + 1):
            p = tuple(int(round(q + (w - q) * i / m)) for q, w in zip(a, b))
            if last is not None and p != last:
                c = list(last)
                for ax in sorted(range(3), key=lambda j: -abs(p[j] - last[j])):
                    while c[ax] != p[ax]: c[ax] += 1 if p[ax] > c[ax] else -1; cells.append(tuple(c))
            elif last is None: cells.append(p)
            last = p
    out = []
    for c in cells:
        if c[1] >= minh and (not out or c != out[-1]): out.append(c)
    for i, c in enumerate(out): R.put(*c, alt(i, len(out)) or k if alt else k, over=over)
    return out
