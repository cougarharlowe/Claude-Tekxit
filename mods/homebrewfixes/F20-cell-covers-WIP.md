# F20 covers on energy cells: WORK IN PROGRESS (paused 2026-12-30 04:35 PST, Cougar: "save the rest for tomorrow")

Cougar's request (12:21 UTC "Build it"): put Thermal Dynamics covers on the faces of Thermal Expansion energy cells. Cosmetic only, test copy first, nothing on live/Technic until he says so.

## Where things are
- Source: `homebrew\patch-mod-0.5.2-covers-cells` (= live's 0.5.2-covers + F20). Version string `0.5.2-covers-cells`. Build: `bash build.sh "<dir>/src" "<dir>/homebrewfixes-0.5.2-covers-cells.jar"`.
- Jar built (compiles): `homebrew\patch-mod-0.5.2-covers-cells\homebrewfixes-0.5.2-covers-cells.jar`. **Installed nowhere** (not staging, test client, live or Technic). Only in the isolated test folder `homebrew\coverfix-test` (its own run\mods).
- Test rig: `homebrew\coverfix-test\run-cells.ps1 -Mode celloff|cellseed|cellcheck -Cells true|false`, probe source `coverfix-test\probe\cells\CellProbe.java` (jar `build\hbcellprobe.jar`). run\mods now also holds the TE 5.5.7.1 jar.

## What F20 does (code)
- `mixins.homebrewfixes.tecells.json`, gated to thermalexpansion 5.5.7 + thermaldynamics 2.5.6 + cofhcore 4.6.6 (HBLateLoader gates can now list several mods). Switch `thermaldynamics.cellCovers` (default true).
- `TileCellCoversMixin` (common): `IBlockState[6]` per cell (interface `homebrewfixes.ICellCovers`); NBT tag `hbfCovers` in writeToNBT/readFromNBT; cover block appended at the END of `getTilePacket`; read at TAIL of `handleTilePacket` (client only: it is stripped on a server, so `require = 0`), redraw only when covers changed.
- `BlockCoreTileCellMixin` (common, CoFH Core): breakBlock HEAD drops the covers; getLightValue RETURN = max(stock, cover light). NOT TileCell.getLightValue: that value is the cell's meter scale and is used in the model key.
- `homebrewfixes.CellCovers`: RightClickBlock handler. Cover item on a cell face -> place (one item, not in creative; refused if the face has one; security via canPlayerAccess). Wrench, not sneaking, on a covered face -> cover back to the inventory, side config untouched. Sneak-wrench still dismantles.
- Client: `BlockCellModelKeyMixin` appends covers + hidden-edge masks to BlockCell's model key (`lambda$registerModels$0`, CCL ModelBakery cache). `BakeryCellCoverMixin` + `client.CellCoverRender`: in `bakeLayerFace(null, layer, state)` remove the cell's quads lying on a covered outer face and add the cover block's quads cut to a 1/16 slab (TD `CoverRenderer.sliceQuads`, `Cover.bounds`), in CUTOUT (solid/cutout covers) or TRANSLUCENT. Edge faces hidden by a neighbouring cell/duct with the same cover or an opaque block are dropped. Tint is dropped (grass covers would be grey).
- `CoverLightQueue` generalised to any TileEntity (cells queue themselves in readFromNBT when a cover glows).

## Findings about TileCell / rendering
- Cell model = CCL bakery (`BakeryCell implements ILayeredBlockBakery`), ALL general quads (face == null only), DefaultVertexFormats.ITEM, frame in CUTOUT, core in TRANSLUCENT; BlockCell renders only in those two layers.
- Sync: TileCore getUpdatePacket/getUpdateTag both go through `getTilePacket()` -> client `handleTilePacket`.
- Non-sneak wrench = `TileCore.onWrench` (side config); sneak = dismantle (BlockTEBase.onBlockActivated). BlockTEBase re-posts its own RightClickBlock inside onBlockActivated.
- Compile classpath lacks Forge-patched client classes (no BakedQuad.getFormat, EnumFacing.Axis/AxisDirection unusable): worked around.

## Test status
- celloff (switch false): PASS (mixins queued, cell takes no cover, item kept).
- cellseed: was starting when paused (interrupted, no result). Nothing else run yet.

## Next steps
1. Run `cellseed` then `cellcheck`: place/refuse/light 15/NBT, restart keeps covers + energy 123456 + side config, packet ends with the cover block, wrench removal, dismantle (cell item without covers, cover dropped), break drops 3 covers. Check that dismantle goes through breakBlock (else covers are lost).
2. Visual check needs a game: test client on staging, only with Cougar's OK (never open a game window without it). Check glass/stone/glowstone covers on several faces, two covered cells side by side, meter/side colours on covered faces hidden, a second player sees them.
3. Then notes (REPORT.md, FIXES.md) and ask Cougar before anything goes live/Technic (needs server + every client).
