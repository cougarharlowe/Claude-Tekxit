# Review of your Tekxit changes, Dec 20 to 23

Dec 23, 2026 · Cougar  Harlowe

## Summary

Nothing you built is a risk to the server: it ran at 20 TPS, about 10 ms per tick, with no crashes since Dec 19. Your only play in this stretch was Dec 20, 3:18 to 11:04 PM PST; you didn’t log in on Dec 21 or 22. In that time you built a rubber tree farm and took down the mob slaughter factory.

The things to look at are giant mushrooms spreading across the cleared cavern, three small water leaks, some crude oil, missing torches, and the Auto Chisel’s chisel, which wore out. The mob factory is packed away safely in the crystal chest by the dock. The server is off since 2:46 AM today and saved cleanly.

How this was checked: the live world (x 0 to 511, z 0 to 511) was compared block by block with the backup from Dec 20 at 12:10 AM, with the turtles’ own work set aside (30,596 natural blocks dug, 8,688 swapped to polished basalt), plus the server logs, mods, configs and computer files.

## What you changed

You built a rubber tree farm and packed the mob factory away. None of the polished basalt in the cavern is yours: the turtles placed all of it.

| Change | Where (x, y, z) | Size |
| --- | --- | --- |
| Rubber tree farm | 255–282, 59–78, 260–291 | 863 tree blocks, 37 rubber saplings |
| Farm machines | Industrial Foregoing sower and collector at y 62/64, z 268; 3 IC2 machines with levers at 258, 64, 278–280; iron chest at 258, 63, 276 | 2 tree tappers, EU to FE bridge at 265–267, 61, 273, 313 ducts and cables |
| Farm decoration | around the farm | 136 painted stone, marble and glowstone blocks |
| Mob slaughter factory taken down | factory at 210, 45–46, 289; soul cages 208–211, 45, 280–283; tanks 209–211, 48–49, 290–291 | 2 factories, 2 soul cages and 3 black hole tanks, now in the crystal chest at 234, 63, 326; 120 ducts |
| Torches | mostly in the base, y 62–71 | 81 new |
| Skulls | 225–250, 63–65, 289–316 | 4 |
| Trapdoor, slabs, glass and marble swaps | 277–282, 62–64, 273–281 | a handful |

The polished basalt comes to about 14,700 blocks: 5,976 from my floor swap on y 44 and y 35, and about 8,750 from other turtle floor and path jobs on y 17, 26, 35, 44 and 53. Between them they used up the Auto Chisel’s output, which is why the floor swap ran out.

The Auto Chisel at 228, 69, 331 has an empty chisel slot, so its chisel wore out. It still holds 768 raw basalt, has polished basalt set as the target, and its power is full.

No mods, configs or computer programs changed. The Infernal Mobs config changed on Dec 22 at 7:35 PM with nobody online; that is the mod rewriting its own file, not an edit.

## Concerns

None of these is urgent while the server is off, and the turtles can fix most of them when you’re back.

1. **Giant mushrooms are taking over the cleared cavern.** There are 7,327 new mushroom blocks and 424 more mycelium. The biggest patches are at x 206–340, y 18–42, z 155–250 (1,773 blocks) and x 265–343, y 15–35, z 241–389 (about 1,800). Mycelium in the dark keeps them spreading onto the floors you want to build on.
2. **Water is leaking in again in three places**, 219 blocks in all, most likely from outside:
   - x 111–125, y 27–57, z 305–319: 147 blocks, falling from y 57 down to y 27
   - x 325–333, y 27–55, z 324–326: 38 blocks
   - x 399–400, y 45–57, z 316–318: 33 blocks
3. **Crude oil is spreading** at the bottom below the waterfall area: 198 blocks at x 205–217, y 18–28, z 172–193.
4. **157 torches are gone from the cavern floors**, mostly at y 27 (53) and y 36 (24), since Dec 20 at 12:10 AM. 56 popped off because the block they hung on changed: 22 of those blocks were dug out by the turtles, and 34 became polished basalt, all from turtle jobs. For the other 101, the block they hung on is still there and there was no water or explosion nearby, so the files can’t show what removed them. Turtles can’t dig torches, and none is carrying any.
5. **The count from my Dec 20 RCON fill.** Just after midnight on Dec 20, before you said to use turtles only, my fill turned 2,776 water blocks into stone at x 280–382, y 44–56, z 325–450. That stone now forms part of the wall around the south water, so I’d leave it.

The mob slaughter factory is safe: the crystal chest at 234, 63, 326 holds 2 factories, 2 soul cages and 3 black hole tanks. The tanks kept their fluid: 33.7 million mB of meat, 7.4 million mB of pink slime and 809,420 mB of essence.

Not a problem: 59 lava blocks are gone at x 286–292, y 36–43, z 294–302. Each start also logs the same harmless errors as before (a silicon facade property, missing Mystcraft classes, one IC2 recipe), and the only lag spike was at startup on Dec 20 at 3:16 PM.

## Suggestions

The one that matters most is dealing with the mushrooms before they spread further. The polished basalt was a placeholder, so the turtles pick it up when they start again, and no new chisel or extra basalt is needed.

1. **Clear the mushrooms and light the floors.** The mushrooms and mycelium are natural blocks, so the turtles can clear them under your current rules. Lighting the cleared floors afterwards keeps them from coming back.
2. **Let the turtles plug the three leaks and the oil** when the server is next on. You could also pump the oil into your refinery instead.
3. **Finish the power fix from Dec 19.** The ducts at 219, 68, 289; 220, 68, 289; and 224, 68, 289 still aren’t placed, and the battery at 226, 70, 336 still has ducts on its east and west sides only. These were part of why the ME lost power on Dec 19, and power has been fine since, but the next time the lava generators run low it could happen again.
4. **Check the voltage feeding the farm’s IC2 machines.** IC2 machines explode if they get more voltage than their tier takes, so keep that in mind before adding a bigger generator to that line.

When the turtles pick up the basalt, they skip any block a torch hangs on, so no more torches get knocked off. Which basalt stays, if any, follows the new floor plan.

Comments on your builds:

- The rubber farm sits at y 59 and up, beside the pond. Turtles never dig at y 61 or above and leave all blocks you placed, so it’s safe from them.

## Server state and when you’re back

The server stopped at 2:46:31 AM PST on Dec 23. It saved the overworld, the nether, the quarry dimension and the AE2 storage with no errors. All 20 turtles are at home and every turtle loop is off. It stays off until you say.

When you’re back, start the server as usual and tell me; I’ll start the turtle loops again then. These are waiting on you:

- [ ] Start the server tomorrow so the turtles can pick up the placeholder basalt
- [ ] Say whether the turtles should clear the mushrooms and plug the leaks and oil
