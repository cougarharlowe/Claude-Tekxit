-- Turtle defaults. Per-turtle values go in /config.lua, at least `home`:
--   return { home = { x = 240, y = 64, z = 310, f = 0 } }   -- f: 0 north, 1 east, 2 south, 3 west
return {
  home = nil,             -- where the turtle lives (and starts, the first time)
  baseId = nil,           -- computer id of the base computer (nil = find it by broadcast)
  heartbeat = 10,         -- seconds between status reports
  fuelReserve = 200,      -- always keep this much fuel on top of the way home
  chestSlot = 16, fuelSlot = 15,
  chestPattern = "^enderstorage:",
  noDig = {               -- boxes turtles never dig in (your base). Planner fills these in.
    -- { min = { 200, 50, 280 }, max = { 290, 120, 340 } },
  },
  echoLog = true,
  -- Block map (base/modules/map.lua): what the turtle sends about the blocks it sees.
  mapAll = false,     -- false: only notable blocks (ores, liquids, machines, anything not plain stone/dirt)
  mapSurvey = false,  -- true: also look up/down/ahead after every move (about 0.15 s more per block)
}
