# Platform skeleton for the turtles (Dec 24 2026)

Cougar, 2026-12-24 09:30 UTC: "start the server up and get the turtles started on painting cobble and focusing on the platforms first, focus on the skeleton ... just focus on the getting the platforms done and everything cleared as needed"

- `skeleton-floor-1..5.txt`: the one-block decks of version 7 (plots + paths). First line: deck y and cell count. Then one line per block: `name:meta count: x/z or x1-x2/z1-z2 ...` (inclusive).
- Left open on purpose: the service spine and the deck block in front of 31 full control cabinets.
- Not included: rims, gardens, stairs, buildings (their footprints stay open), sky walk, arboretum.
- `dig-floor-1.csv`: rock still standing on floor 1's circle (434).

## Order files (design thread's check, 09:35 UTC)
- `plots-floor-N.txt` first (floors 1 to 5), then `paths-floor-N.txt` from the top down, floor 5 paths last (marble short).
- `*-later-floor-N.txt`: the 3,718 cells of `check-first.csv` (within 3 of water or oil, or cobble that may be an old plug). Last, and only after a look.
- Sea lantern cells stay open (none in storage).
- Update 09:56 UTC (design thread): every `minecraft:sea_lantern` cell in these lists becomes `enderio:block_painted_glowstone_solid:0` painted as sea lantern. Marble stays real. Both stay open until Cougar brings the marble, the glowstone and one sea lantern.

## As built (Dec 24 2026)
- Plot basalt laid: floor 1 1,272 of 1,316, floor 2 4,641 of 4,684, floor 3 4,850 of 4,950. Open cells = torch supports and placed blocks.
- 34 of the floor 3 cells are cobble painted as polished basalt (x,z at y35): 229,221 229,220 230,218 230,217 230,216 229,216 229,215 230,215 230,214 230,213 230,212 230,211 230,210 231,210 231,209 231,208 231,207 231,206 230,206 230,208 230,209 231,211 232,205 232,203 231,203 231,202 231,201 232,201 232,202 232,193 263,221 262,222 264,224 287,254
- Floors 4 and 5: the 476 real-basalt plot cells also get painted cobble (real basalt is used up).
- Painted patch of 200 on floor 4 (x184-208 z263-287): 20 TPS, overworld 8.87 ms before, 8.62 ms after 5 minutes.

## Marble: dent and panel (Cougar, 2026-12-26 05:36 UTC)
"for the linings of the pathways use marble dent, and then use marble panel for filling in any white gaps that you might need as well."
- Replaces `quark:marble:1` in every deck list. Split per floor in `marble/floor-N.txt`.
- Lining = path marble with at least one of its 8 neighbours outside the paths: Chisel marble dent, 24618 cells.
- Every other marble cell (path fill behind the lining, plot edges): Chisel marble panel, 16156 cells.
- Lights, glass and polished andesite are unchanged. The old rock is dug out first ("mine out all of the old rock", 05:36 UTC).

## Arboretum room (Cougar, 2026-12-26 05:59 and 06:12 UTC), folder `arboretum-room/`
The arboretum now stands on floor 2's deck as a room with a glass floor. These lists go before every older list on the same cells.
- `floor-1-new-cells.txt`: 69 deck cells at y53 with their block (closes floor 1's circle, path up to the arboretum door). `floor-1-old-cells.txt`: what the old lists had there.
- `floor-2-new-cells.txt`: 902 deck cells at y44 with their block (room floor x254-285 z256-294, path south of it x270-277 z295-301). `floor-2-old-cells.txt`: what to strike from the old lists.
- `floor-2-basalt-out.txt`: 288 cells where the old list had polished basalt and the new one has glass, path or a light. Laid basalt comes out there.
- `arboretum-dig.csv`: every rock cell that must be open for the arboretum (1,091; `new_since_v7` = 1 for the 307 new ones, among them the rock right under the glass, y43). `arboretum-dig-dropped.csv`: 51 cells that may stay now.
- Walls, balcony, stairs and planters are plan files (`cav7-arboretum-1, 3, 5, 6, 7`), not deck lists.
