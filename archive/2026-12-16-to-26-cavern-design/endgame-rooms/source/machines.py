"""The real multiblocks. Modular Machinery shapes come from the test server's machine files; the others are drawn from the mods' own rules."""
import json, sys
from kit import K, REG
_D = json.load(open('/mnt/project-files/tekxit-update/modular-machinery-fix/multiblock-test/machines.json'))


def _a(k, block, meta, rgb, kd="s", label="", sure="s"):
    assert block in REG, block
    K[k] = (block, meta, rgb, kd, label, sure)


_B = {  # block@meta -> (colour, kind, label)
 "thermalfoundation:storage@3": ((109, 120, 154), "s", "Block of lead"), "thermalfoundation:storage@4": ((190, 192, 202), "s", "Block of aluminum"),
 "thermalfoundation:storage_alloy@0": ((134, 134, 134), "s", "Block of steel"), "thermalfoundation:storage_alloy@2": ((148, 157, 153), "s", "Block of invar"),
 "thermalfoundation:storage_alloy@4": ((205, 162, 95), "s", "Block of constantan"), "thermalfoundation:storage_alloy@5": ((202, 89, 35), "s", "Block of signalum"),
 "thermalfoundation:storage_alloy@6": ((234, 229, 158), "l", "Block of lumium"), "thermalfoundation:storage_alloy@7": ((42, 117, 117), "s", "Block of enderium"),
 "thermalfoundation:glass@3": ((100, 104, 120), "g", "Hardened glass"), "thermalfoundation:glass_alloy@0": ((176, 182, 190), "g", "Hardened steel glass"),
 "ic2:blockutility@2": ((112, 112, 106), "s", "Reinforced stone"), "ic2:blockutility@3": ((120, 124, 114), "g", "Reinforced glass"), "ic2:blockutility@5": ((140, 146, 138), "g", "Reinforced clear glass"),
 "enderio:block_fused_quartz": ((236, 240, 244), "g", "Fused quartz"), "enderio:block_alloy@0": ((170, 170, 170), "s", "Electrical steel block"), "enderio:block_alloy@5": ((70, 156, 94), "s", "Pulsating iron block"),
 "enderio:block_alloy@6": ((84, 84, 88), "s", "Dark steel block"), "enderio:block_alloy@8": ((209, 203, 152), "s", "End steel block"),
 "draconicevolution:draconium_block@0": ((97, 50, 138), "s", "Draconium block"), "appliedenergistics2:quartz_glass": ((214, 232, 240), "g", "Quartz glass"),
 "galacticraftcore:basic_block_core": ((138, 136, 134), "s", "Tin decoration block"), "avaritia:block_resource@0": ((26, 28, 34), "s", "Neutronium block"),
 "bigreactors:blockgraphite": ((48, 48, 50), "s", "Graphite block"), "tconstruct:seared@3": ((62, 60, 58), "s", "Seared bricks"),
 "botania:livingwood@1": ((64, 32, 20), "s", "Livingwood planks"), "botania:livingrock@1": ((214, 212, 196), "s", "Livingrock brick"), "botania:managlass": ((177, 189, 255), "g", "Managlass"),
}
GC_META = 3                                              # any value forms the machine (checked in the machine files); 3 = Tin Decoration Block
for _k, (_c, _kd, _l) in _B.items():
    _n, _, _m = _k.partition("@"); _a("M|" + _k, _n, int(_m or 0) if "basic_block_core" not in _n else GC_META, _c, _kd, _l, "w")
_SZ = ["Tiny", "Small", "Normal", "Reinforced", "Big", "Huge", "Ludicrous", "Ultimate"]
_H = {"energy": ("blockenergyinputhatch", (232, 178, 60), "energy input hatch"), "eout": ("blockenergyoutputhatch", (240, 120, 50), "energy output hatch"),
      "fluid": ("blockfluidinputhatch", (70, 130, 220), "fluid input hatch"), "fout": ("blockfluidoutputhatch", (80, 200, 220), "fluid output hatch"),
      "item": ("blockinputbus", (150, 200, 90), "item input bus"), "iout": ("blockoutputbus", (230, 150, 200), "item output bus"), "mana": ("blockmanaproviderinput", (90, 220, 240), "mana input")}
for _k, (_n, _c, _l) in _H.items():
    for _i, _s in enumerate(_SZ): _a(f"H|{_k}{_i}", "modularmachinery:" + _n, 0 if _k == "mana" else _i, _c, "hatch", (_s + " " + _l) if _k != "mana" else "Mana input", "s")
for _m in _D: 
    if f"modularmachinery:{_m}_controller" in REG: _a("C|" + _m, f"modularmachinery:{_m}_controller", 0, (70, 200, 190), "ctrl", _D[_m]["name"] + " controller", "s")

# Suggested hatches: {(x, y, z) in the machine's own grid (controller at 0,0,0, body behind it in +z): kind + size}
S5 = {"bottom": (0, -1, 1), "top": (0, 1, 1), "left": (-1, 0, 1), "right": (1, 0, 1), "back": (0, 0, 2)}
HATCH = {
 "hyperalloy_foundry": {(0, -1, 2): "energy3", (-2, 0, 2): "item2", (2, 0, 2): "iout0", (0, 0, 4): "fluid1"},
 "electrolytic_cell": {S5["bottom"]: "energy3", S5["top"]: "fout2", S5["left"]: "fout2", S5["right"]: "fout2", S5["back"]: "fluid2"},
 "air_separation_plant": {S5["bottom"]: "energy4", (-1, 1, 1): "fout2", (1, 1, 1): "fout2", (-1, 0, 1): "fout2", (1, 0, 1): "fout2"},
 "distillation_tower": {S5["bottom"]: "energy3", (0, 0, 2): "fluid2", (-1, 1, 1): "fout1", (1, 2, 1): "fout1", (-1, 3, 1): "fout1", (1, 4, 1): "fout1"},
 "chemical_reactor": {S5["bottom"]: "energy3", S5["left"]: "fluid3", S5["right"]: "fluid3", S5["back"]: "fout2", S5["top"]: "item0"},
 "cryogenic_liquefier": {S5["bottom"]: "energy4", S5["left"]: "fluid2", S5["right"]: "fluid2", S5["back"]: "fout2", S5["top"]: "item0"},
 "ore_leacher": {S5["bottom"]: "energy4", S5["left"]: "item0", S5["right"]: "iout1", S5["back"]: "fluid2"},
 "cleanroom": {(0, -1, 2): "energy4", (-2, 0, 2): "item2", (2, 0, 2): "iout0", (-1, 0, 4): "fluid2", (1, 0, 4): "fluid2"},
 "assembly_line": {(0, -1, 4): "energy5", (-1, 0, 3): "item4", (1, 0, 7): "iout0"},
 "launch_station": {(0, -1, 2): "energy6", (-1, -1, 2): "fluid6", (-2, 0, 2): "item0", (2, 0, 2): "iout4"},
 "bio_reactor": {S5["bottom"]: "energy3", S5["top"]: "mana0", S5["left"]: "item1", S5["right"]: "iout0", S5["back"]: "fluid2"},
 "cryogenic_mixer": {S5["bottom"]: "energy3", S5["left"]: "fluid2", S5["right"]: "fluid2", S5["back"]: "fout2", S5["top"]: "item1"},
 "chemical_power_plant": {(0, -1, 2): "eout7", (-2, 0, 2): "fluid2", (2, 0, 2): "fluid2", (0, 0, 4): "fout2"},
 "star_forge": {(0, -1, 3): "energy6", (0, 2, 6): "fluid6", (-3, 1, 3): "item4", (3, 1, 3): "iout0"},
}


def cells(name, hatches=None):
    m = _D[name]; H = HATCH.get(name, {}) if hatches is None else hatches; out = {}
    for x, y, z, opts in m["cells"]:
        if (x, y, z) == (0, 0, 0): continue
        b = [o for o in opts if not o.startswith("modularmachinery:")]
        if (x, y, z) in H:
            kd = _H[H[(x, y, z)][:-1]][0]; assert any(o.split("@")[0].endswith(":" + kd) for o in opts), (name, (x, y, z), kd, opts[:3])
            out[(x, y, z)] = ("H|" + H[(x, y, z)], None)
        else: out[(x, y, z)] = ("M|" + b[0], None)
    out[(0, 0, 0)] = ("C|" + name, "n"); return out


# ------------------------------------------------------------ the multiblocks of the other mods, from the rules read out of the mod files
for _k, _b, _m, _c, _kd, _l in (
    ("decore", "draconicevolution:energy_storage_core", 0, (170, 79, 88), "s", "Energy core"), ("dstab", "draconicevolution:particle_generator", 2, (124, 132, 73), "s", "Core stabilizer"),
    ("dpyl", "draconicevolution:energy_pylon", 0, (112, 70, 150), "s", "Energy pylon"), ("dglass", "minecraft:glass", 0, (226, 238, 242), "g", "Glass on the pylon"),
    ("drcore", "draconicevolution:reactor_core", 0, (240, 120, 40), "l", "Reactor core"), ("drstab", "draconicevolution:reactor_component", 0, (92, 150, 172), "s", "Reactor stabilizer"), ("drinj", "draconicevolution:reactor_component", 1, (70, 64, 74), "s", "Reactor energy injector"),
    ("dfus", "draconicevolution:fusion_crafting_core", 0, (96, 120, 144), "s", "Fusion crafting core"), ("dinj", "draconicevolution:crafting_injector", 0, (150, 170, 176), "ctrl", "Fusion crafting injector"),
    ("fica", "alchemistry:fission_casing", 0, (122, 122, 122), "s", "Fission chamber casing"), ("fico", "alchemistry:fission_core", 0, (110, 70, 70), "s", "Fission core"), ("fict", "alchemistry:fission_controller", 0, (120, 220, 90), "ctrl", "Fission controller"),
    ("fuca", "alchemistry:fusion_casing", 0, (52, 52, 56), "s", "Fusion chamber casing"), ("fuco", "alchemistry:fusion_core", 0, (90, 60, 60), "s", "Fusion core"), ("fuct", "alchemistry:fusion_controller", 0, (250, 150, 60), "ctrl", "Fusion controller"),
    ("xcore", "extendedcrafting:crafting_core", 0, (30, 96, 96), "ctrl", "Crafting core"), ("xped", "extendedcrafting:pedestal", 0, (34, 34, 38), "ped", "Pedestal"), ("xult", "extendedcrafting:table_ultimate", 0, (34, 84, 48), "s", "Ultimate table"),
    ("qq", "extrautils2:quarry", 0, (90, 84, 120), "s", "Quantum Quarry"), ("qa", "extrautils2:quarryproxy", 0, (150, 140, 190), "ctrl", "Quantum Quarry actuator"),
    ("lbase", "industrialforegoing:laser_base", 0, (110, 112, 118), "s", "Laser base"), ("ldrill", "industrialforegoing:laser_drill", 0, (170, 172, 178), "ctrl", "Laser drill"),
    ("qring", "appliedenergistics2:quantum_ring", 0, (64, 70, 92), "s", "Quantum ring"), ("qlink", "appliedenergistics2:quantum_link", 0, (150, 210, 255), "e", "Quantum link chamber")):
    _a("X|" + _k, _b, _m, _c, _kd, _l)


def core8():
    """Tier 8 energy core as this server builds it (hard mode): layers bottom to middle, then mirrored."""
    e = "............."; T = {".": None, "X": "awak", "D": "dracon", "C": "X|decore"}
    a, b, c = "....XXXXX....", "...XXXXXXX...", "..XXXXXXXXX.."
    d5, d7, d9 = "..XXDDDDDXX..", ".XXDDDDDDDXX.", "XXDDDDDDDDDXX"
    L = [[e] * 4 + [a] * 5 + [e] * 4, [e] * 3 + [b] * 7 + [e] * 3, [e, e, b, c] + [d5] * 5 + [c, b, e, e], [e, b, c] + [d7] * 7 + [c, b, e], [a, b, d5, d7] + [d9] * 5 + [d7, d5, b, a]]
    L += [L[4], L[4]]; mid = [list(r) for r in L[4]]; mid[6][6] = "C"; L[6] = ["".join(r) for r in mid]; L = L + L[5::-1]; out = {}
    for h, lay in enumerate(L):
        for x, row in enumerate(lay):
            for z, ch in enumerate(row):
                if T[ch]: out[(x - 6, h - 6, z - 6)] = (T[ch], None)
    return out


if __name__ == "__main__":
    for n in HATCH: c = cells(n); print(n, len(c))
