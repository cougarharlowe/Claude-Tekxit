# Cavern platform work: state on Dec 27 2026

- Dig state Dec 27 12:30 PST: 2,094 diggable cells left (F1 3, F2 4, F4 286, F5 1,801), 2,075 reachable but the old planner can't route them (1,475 far west x96-127 z128-191); a faster planner was being built. On hold: F1 13,011 under the base, waterfall 951, pond, near liquid.
- Near water (Cougar, Dec 27 12:39 PST): "yes, dig all the safe blocks and let only those jobs past the water rule" (3,621 passed the spill check, 2,120 stay).
- Waiting on ~6,400 marble panel (the ME had 26).
- Trees (Cougar, Dec 27): clear the 111 logs + 19 oak leaves in the cavern, not garden or surface trees.
- Never take a floor block out before the ME holds the replacement.
- Lessons: a cell is done only when a fresh save shows it gone, never when it's handed out. Turtles without an ender chest in slot 16 stop when full. Leftover busy marks stalled the fleet twice: clear them automatically and watch the pace.
- No Python planners or loops with windows while Cougar's game runs (he needs the RAM).
- Painting: turtle 17 paints cobble as basalt (~1,440/h); pauses at 60,000 painted or 50,000 cobble.
- If the ME shows 0 items, check the Big Reactor (controller 218,69,284) first; it was found switched off on Dec 18 and Dec 26.
- No /fill on water: it crashed the live server twice on Dec 19.
