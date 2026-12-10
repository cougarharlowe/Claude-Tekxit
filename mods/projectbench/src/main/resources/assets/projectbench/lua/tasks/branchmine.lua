-- branchmine: written by Claude. A 1x2 main tunnel, with side branches left and right every few
-- blocks; every ore it sees on the way (and the whole vein) is mined.
--   task <turtle> branchmine [main length] [branch length] [spacing] [at=x,y,z,facing] [want=a,b,...] [junk=drop]
--     (default 24 8 3, starting at the dock)
--   at=     start the tunnel there instead of at the dock (the turtle finds its way with A*)
--   want=   only mine ores with one of these in the name (e.g. want=diamond,iron,copper); others stay put
--   junk=drop  throw away cobble, dirt and gravel instead of carrying them home
-- The fleet hub's "mine" command queues several of these side by side, one per free turtle.
-- Loads fuel for the job at the dock first, and ends back at the dock emptied out.
local T = dofile("tasklib.lua")
local args = { ... }
local nums, opt = {}, {}
for _, a in ipairs(args) do
  local k, v = a:match("^(%w+)=(.*)$")
  if k then opt[k] = v else nums[#nums + 1] = a end
end
local MAIN = tonumber(nums[1]) or 24
local BRANCH = tonumber(nums[2]) or 8
local SPACING = tonumber(nums[3]) or 3

T.start("branchmine")
T.run(function()
  local sx, sy, sz, sd
  if opt.at then
    local x, y, z, f = opt.at:match("^(%-?%d+),(%-?%d+),(%-?%d+),?(%a*)")
    assert(x, "at= must be x,y,z,facing")
    sx, sy, sz, sd = tonumber(x), tonumber(y), tonumber(z), T.DIRS[f]
  end
  if opt.want then
    local l = {}
    for w in opt.want:gmatch("[^,]+") do l[#l + 1] = w end
    T.want(l)
  end
  if opt.junk == "drop" then T.dropJunk() end
  -- fuel for the whole job: every block of tunnel is about 4 moves there and back, plus veins, plus the trip
  local trip = sx and (math.abs(sx - T.home().x) + math.abs(sy - T.home().y) + math.abs(sz - T.home().z)) * 2 or 0
  T.kit({}, { fuel = (MAIN + MAIN / SPACING * 2 * BRANCH) * 6 + 500 + trip })
  if sx then
    T.log(("going to the start %d,%d,%d"):format(sx, sy, sz))
    T.goTo(sx, sy, sz, sd)
  end
  local x0, y0, z0, dirName = T.pos()
  local d = T.DIRS[dirName]
  T.log(("main tunnel %d long, branches %d each side every %d%s"):format(MAIN, BRANCH, SPACING,
    opt.want and (", only " .. opt.want) or ""))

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
    T.goTo(bx, by, bz, d) -- back down the branch (A* keeps to the tunnel it just dug)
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
end)
