-- visit: written by Claude. Go to a spot by the best known route, look around, come back to the dock.
--   task <turtle> visit x y z
local T = dofile("tasklib.lua")
local a = { ... }
T.start("visit")
T.run(function()
  local x, y, z = tonumber(a[1]), tonumber(a[2]), tonumber(a[3])
  T.goTo(x, y, z)
  for _, s in ipairs({ "up", "down", "fwd" }) do T.see(s) end
  return ("visited %d,%d,%d"):format(x, y, z)
end)
