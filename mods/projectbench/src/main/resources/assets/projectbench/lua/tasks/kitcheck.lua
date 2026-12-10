-- kitcheck: written by Claude. Loads a kit at the dock and reports what it got (tests the loader).
--   task <turtle> kitcheck [item] [count]
local T = dofile("tasklib.lua")
local args = { ... }
local ITEM, COUNT = args[1] or "minecraft:torch", tonumber(args[2]) or 16
T.start("kitcheck")
T.run(function()
  T.kit({ { name = ITEM, count = COUNT } }, { fuel = 1000 })
  return ("kit ok: %d x %s, fuel %s"):format(T.countOf(ITEM), ITEM, tostring(turtle.getFuelLevel()))
end)
