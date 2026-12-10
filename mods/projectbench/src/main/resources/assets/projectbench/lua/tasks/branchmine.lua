-- branchmine: written by Claude. A 1x2 main tunnel straight ahead from home, with side branches
-- left and right every few blocks; every ore it sees on the way (and the whole vein) is mined.
--   task <turtle> branchmine [main length] [branch length] [spacing] [stay]     (default 24 8 3)
-- "stay": stay at the end of the tunnel afterwards (for a follow-up task) instead of going home.
local T = dofile("tasklib.lua")
local args = { ... }
local MAIN = tonumber(args[1]) or 24
local BRANCH = tonumber(args[2]) or 8
local SPACING = tonumber(args[3]) or 3
local STAY = args[4] == "stay"

T.start("branchmine")
T.run(function()
  local x0, y0, z0, dirName = T.pos()
  local d = T.DIRS[dirName]
  T.log(("main tunnel %d long, branches %d each side every %d"):format(MAIN, BRANCH, SPACING))

  -- one step of tunnel: forward, clear the block above (2 high), mine veins around both cells
  local function step()
    T.forward()
    local ok, why = T.dig("up")
    if not ok then error(why, 0) end
    T.mineVeins()
    T.up(); T.mineVeins(); T.down()
  end

  local function branch(side)
    local bx, by, bz = T.pos()
    T.turnTo((d + side) % 4)
    for _ = 1, BRANCH do step() end
    T.goTo(bx, by, bz, d) -- straight back down the branch
  end

  for i = 1, MAIN do
    step()
    if i % SPACING == 0 then
      branch(1)  -- one side
      branch(3)  -- the other
      T.progress(("main tunnel %d/%d, ores so far %d"):format(i, MAIN, T.stats.ores))
    end
  end
  return ("branch mine done: %d main + branches every %d"):format(MAIN, SPACING)
end, { stay = STAY })
