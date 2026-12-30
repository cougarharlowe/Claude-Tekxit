# Fluid and chemistry quests walkthrough

Dec 11, 2026 · Cougar  Harlowe

## Where the book stands

The expanded 599-quest book is on the test copy only. Your real server still runs the 387-quest book it loaded on December 9. The real server already has the same chemistry machines and quest scripts, so going live only replaces the 22 chapter files and adds the ? help jar to each player's game.

## Handing in fluids

A fluid task fills in only two ways: a Task Screen for bulk, or a Quest Chest for buckets and tanks. The 23 fluid tasks ask for 4,000 to 256,000 mB, so almost all of them want a Task Screen.

| Way | How to use it | Best for |
| --- | --- | --- |
| Task Screen | Place it. The player who placed it, or an op, opens its settings and picks the quest's task. It then acts as a tank for that one task on every side. It also has "indestructible" and "input only" switches. | Big amounts: pipe straight in from machines, tanks or AE2 |
| Quest Chest | Put filled buckets or tanks in by hand. It drains them 1,000 mB at a time into the matching task and gives the empties back. | Small amounts and first tries |

### Rules the quest mod enforces

- Only the exact fluid counts. A pipe carrying anything else is refused and backs up.
- The quest must be unlocked first. Fluid sent before that is refused, not saved.
- The screen stops at the target amount and leaves the rest in the pipe. There is no speed cap.
- Progress belongs to the team.
- There is no Submit button for fluids, and a filled tank in your inventory doesn't count.
- Right-clicking a Task Screen with a bucket only shows progress.
- Filled containers piped into a Quest Chest do count, but their empties are destroyed.

### Easy mix-ups

| Quest | Wants | Not this |
| --- | --- | --- |
| Thin Air | nitrogen gas | liquid nitrogen |
| Cryo Reserve (its nitrogen task) | liquid nitrogen | nitrogen gas |
| Fluid Line | Galacticraft fuel, from the Refinery | BuildCraft fuel |
| Fuel Delivery | BuildCraft light fuel | Galacticraft fuel |

Keep spare fluid in a normal tank, not in the screen.

## The chemistry machines

Every chemistry machine is a Modular Machinery multiblock: JEI or the controller's tooltip shows its shape. Rates are for one machine.

| Machine | Takes | Makes | Speed |
| --- | --- | --- | --- |
| Electrolytic Cell | 1,000 mB water | 1,000 mB hydrogen + 500 mB oxygen | every 5 s |
| Electrolytic Cell | brine | chlorine + sodium hydroxide + hydrogen |  |
| Air Separation Plant | nothing (air) | 1,000 mB nitrogen, 300 oxygen, 50 argon, 10 helium | every 10 s |
| Distillation Tower (7 blocks tall) | 1,000 mB oil | 400 mB methane, 300 ethylene, 200 residue, 20 helium | every 5 s |
| Chemical Reactor | see the recipe list below | acids, ammonia, polyethylene and more |  |
| Cryogenic Liquefier | nitrogen, oxygen, hydrogen or helium | the same amount of its liquid |  |
| Cryogenic Liquefier | liquid hydrogen + liquid oxygen | cryogenic rocket fuel |  |
| Cryogenic Liquefier | its ingredients (check JEI) | superconducting wire |  |
| Cryogenic Mixer | 1,000 mB cryotheum + 1,000 mB liquid helium + 2 cyanite + draconium dust | 1,000 mB stabilised coolant |  |
| Cleanroom | trichlorosilane + nitrogen (or argon) + raw silicon + phosphorus | wafers, then chips, then integrated circuits |  |
| Ore Leacher | ore + sulphuric acid | 4 dusts, sometimes platinum group sludge |  |
| Ore Leacher | sludge + aqua regia | platinum, iridium and osmium |  |
| Chemical Power Plant | liquid hydrogen + liquid oxygen | 30,000 RF/t |  |
| Chemical Power Plant | cryogenic rocket fuel | 20,000 RF/t |  |

### Chemical Reactor recipes

- Brine: 4 salt + water.
- Sulfur dioxide: sulfur + oxygen.
- Sulphuric acid: sulfur dioxide + water.
- Hydrochloric acid: hydrogen + chlorine.
- Ammonia: 1 part nitrogen to 3 parts hydrogen.
- Nitric acid: ammonia + 2 parts oxygen + water.
- Aqua regia: 1 part nitric acid to 3 parts hydrochloric acid.
- Polyethylene: ethylene + a little oxygen, 144 mB per sheet.
- Trichlorosilane: silicon + hydrochloric acid.
- Ammonium nitrate: ammonia + nitric acid.

## The order to play it

Work through the chemistry quests in this order. Every amount in chapter 8 onward was doubled on December 11; if a number here differs from the game, the quest's ? help page has the current one. Times are for one machine running nonstop.

1. **Electrolysis:** 32,000 mB hydrogen from the Electrolytic Cell, about 160 seconds.
2. **Thin Air:** 16,000 mB nitrogen gas from the Air Separation Plant, about 3 minutes.
3. **Cracking:** 16,000 mB ethylene from the Distillation Tower. That takes about 54,000 mB of oil and 4.5 minutes.
4. **Chemistry Set:** 16 polyethylene sheets from the Chemical Reactor.
5. **Cleanroom:** build it, then make doped wafers.
6. **Side quests, cheapest first:**
   - Chlorine
   - Ammonia
   - Nitric Acid
   - Aqua Regia
   - Liquid Hydrogen
   - Sulphur Dioxide
   - Hydrochloric Acid
   - Methane
   - Noble Gases: 4,000 mB helium, about 17 minutes on one tower
7. **Cryogenics:** 16,000 mB liquid helium, about 67 minutes on one tower.
8. **Coolant:** 16,000 mB stabilised coolant, which uses 16,000 mB liquid helium: about 67 minutes of helium on one tower.
9. **Cryogenic Fuel:** 16,000 mB cryogenic rocket fuel.
10. **Megafactory goals:** Acid Works (512,000 mB sulphuric acid + 128,000 mB nitric acid), Cryo Reserve, Fuel Depot and Coolant Reserve (512,000 mB coolant).

## Helium is the choke point

Helium limits the late chemistry quests: one Distillation Tower makes 4 mB of helium a second, and one Air Separation Plant only 1 mB. The two big helium goals take 18 and 36 hours on one tower.

| Goal | Liquid helium needed | One tower | Four towers | Oil burned |
| --- | --- | --- | --- | --- |
| Cryo Reserve | 256,000 mB | about 18 hours | about 4.4 hours | 12.8 million mB |
| Coolant Reserve (512,000 mB coolant) | 512,000 mB | about 36 hours | about 8.9 hours | 25.6 million mB |

Each tower burns 1,000 mB of oil every 5 seconds, which is 10 mB/t. That is more than three times the 3 mB/t of crude your refinery uses today, so oil supply grows with the towers.

These are endgame megafactory goals, so the long times push you to build many towers, which fits the hard endgame you asked for. Both amounts were doubled with the rest of the endgame on December 11. If they feel too slow, the two fixes are raising the towers' helium output or lowering these two amounts, tested on the test copy first.

## Putting the new book live

The new book goes live in four steps, after a typed go-ahead in the thread:

1. Back up the real server's quest folder.
2. Copy in the 22 chapter files from the test copy, and check them.
3. Restart the real server with nobody online.
4. Each player adds questhelp-1.0.0.jar to their mods folder for the ? help button. The server doesn't need it, and without it the button does nothing.

The ? button hasn't been clicked in a test game yet, so a short test on the test client comes first.
