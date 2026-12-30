-- tasklib: the safe toolbox for turtle tasks Claude (or you) writes. A task is a small program in the
-- turtle's tasks/ folder, started by buildd when planlink says "task <turtle> <file> [args]":
--
--   local T = dofile("tasklib.lua")
--   T.start("mytask")                  -- finds where it is (home.txt from buildd, or GPS)
--   T.forward(); T.up(); T.goTo(x, y, z); T.mineVeins(); ...
--   T.finish("dug 40 blocks")          -- goes home, unloads, reports
--
-- Rules every move keeps, whatever the task says:
--   * it only digs natural blocks (stone, dirt, ores, ...): anything a person placed stops the task
--   * it never moves or digs inside a Project Bench no-dig zone
--   * it keeps enough fuel to get home, refuels from coal it carries, and goes home before it runs out
--   * when it is full it goes home and empties into the chest or ME Interface behind its dock (or slot 16 ender chest)
--   * every task ends back at the dock, emptied: the next task loads its kit there (T.kit) from the loader
--     chest above the dock, which the depot fills straight out of AE2
--   * any error: it logs it, tries to get home, and reports "stopped" so the foreman and Claude see it
--
-- Fleet brain (ideas from SWARM and Mastermine):
--   * shared map: everything a turtle sees (open, stone, ore, "don't touch") goes to the hub (planlink),
--     and every turtle loads what the hub knows before it plans a route
--   * T.goTo plans its route with A* over that map: through known tunnels first, around anything it may
--     not dig, and plans again when it finds a new obstacle on the way
--   * another turtle in the way is waited for (or gone around), never treated as a wall
--   * T.want(...) mines only the ores you want and leaves the rest; T.dropJunk() throws away cobble,
--     dirt and gravel instead of hauling them home

local T = {}

-- dir 0 = south (+z), 1 = west (-x), 2 = north (-z), 3 = east (+x)
local DIRS = { south = 0, west = 1, north = 2, east = 3 }
local NAMES = { [0] = "south", "west", "north", "east" }
local DX = { [0] = 0, -1, 0, 1 }
local DZ = { [0] = 1, 0, -1, 0 }
T.DIRS, T.DX, T.DZ = DIRS, DX, DZ

local P            -- position {x, y, z, d}
local HOME         -- {x, y, z, d}
local NAME = "task"
local ZONES = {}
local stats = { moved = 0, dug = 0, ores = 0, unloads = 0 }
T.stats = stats
local modem

------------------------------------------------------------------ log and report
local function stamp() return ("day %d %s"):format(os.day(), textutils.formatTime(os.time(), true)) end
function T.log(msg)
  local line = "[" .. stamp() .. "] " .. tostring(msg)
  print(line)
  if not fs.exists("tasks") then fs.makeDir("tasks") end
  local h = fs.open("tasks/" .. NAME .. ".log", "a"); h.writeLine(line); h.close()
end
function T.report(kind, extra)
  if not modem then return end
  local m = extra or {}
  m.type, m.job = kind, "task:" .. NAME
  if P then m.x, m.y, m.z = P.x, P.y, P.z end
  m.fuel = turtle.getFuelLevel()
  rednet.broadcast(m, "build")
end

------------------------------------------------------------------ what may be dug
local NATURAL = { "minecraft:stone", "minecraft:dirt", "minecraft:grass", "minecraft:gravel", "minecraft:sand",
  "minecraft:clay", "minecraft:cobblestone", "minecraft:mossy_cobblestone", "minecraft:monster_egg", "minecraft:tallgrass",
  "minecraft:netherrack", "minecraft:end_stone", "minecraft:soul_sand", "minecraft:magma", "minecraft:obsidian",
  "minecraft:sandstone", "minecraft:red_sandstone", "minecraft:hardened_clay", "minecraft:stained_hardened_clay",
  "minecraft:vine", "minecraft:snow", "minecraft:ice", "minecraft:packed_ice", "minecraft:mycelium",
  "minecraft:brown_mushroom", "minecraft:red_mushroom", "minecraft:glowstone", "minecraft:quartz_ore",
  "_ore", ":ore", "ore_", "chisel:marble", "chisel:limestone", "chisel:basalt", "speleothem", "quark:basalt",
  "quark:slate", "quark:jasper", "quark:marble", "quark:limestone", "quark:biome_cobblestone", "railcraft:abyssal_stone",
  "railcraft:quarried_stone", "galacticraftcore:basic_block_core", "appliedenergistics2:sky_stone_block",
  "ic2:blockore", "ic2:resource", "thermalfoundation:ore", "astralsorcery:blockcustomore", "astralsorcery:blockcustomsandore" }
local NEVER = { "computercraft:", "projectbench:", "chest", "ender", "spawner", "bedrock", "portal" }
function T.isNatural(data)
  if not data or not data.name then return true end
  for _, p in ipairs(NEVER) do if data.name:find(p, 1, true) then return false end end
  if data.name == "ic2:blockmetal" then return (data.metadata or 0) <= 3 end
  for _, p in ipairs(NATURAL) do if data.name:find(p, 1, true) then return true end end
  return false
end
function T.isOre(data)
  if not data or not data.name then return false end
  local n = data.name
  if n:find("ore", 1, true) and not n:find("core", 1, true) and not n:find("store", 1, true) then return true end
  return n == "ic2:resource" or n == "minecraft:glowstone"
end
local function isFluid(n) return n and (n:find("water", 1, true) or n:find("lava", 1, true) or n:find("fluid", 1, true) or n:find("oil", 1, true)) end

function T.inZone(x, y, z)
  for _, b in ipairs(ZONES) do
    if x >= math.min(b.x0, b.x1) and x <= math.max(b.x0, b.x1) and y >= math.min(b.y0, b.y1) and y <= math.max(b.y0, b.y1)
        and z >= math.min(b.z0, b.z1) and z <= math.max(b.z0, b.z1) then return b.name or "zone" end
  end
end

------------------------------------------------------------------ position
-- where.txt: where the turtle is and which way it faces, saved after every move and turn, so the next
-- task (or buildd after a server restart) knows where it really is: "x y z facing task"
local function savePos()
  local h = fs.open("where.txt", "w")
  h.write(("%d %d %d %s %s"):format(P.x, P.y, P.z, NAMES[P.d], NAME)); h.close()
end
local function readWhere()
  if not fs.exists("where.txt") then return nil end
  local h = fs.open("where.txt", "r"); local w = {}
  for v in h.readAll():gmatch("%S+") do w[#w + 1] = v end
  h.close()
  local x, y, z, d = tonumber(w[1]), tonumber(w[2]), tonumber(w[3]), DIRS[w[4] or ""]
  if x and y and z and d then return { x = x, y = y, z = z, d = d, task = w[5] } end
end
T.readWhere = readWhere
function T.atHome() return P.x == HOME.x and P.y == HOME.y and P.z == HOME.z end
function T.pos() return P.x, P.y, P.z, NAMES[P.d] end
function T.home() return HOME end

local function ahead(side)
  if side == "up" then return P.x, P.y + 1, P.z
  elseif side == "down" then return P.x, P.y - 1, P.z end
  return P.x + DX[P.d], P.y, P.z + DZ[P.d]
end
local INSPECT = { fwd = turtle.inspect, up = turtle.inspectUp, down = turtle.inspectDown }
local DIG = { fwd = turtle.dig, up = turtle.digUp, down = turtle.digDown }
local MOVE = { fwd = turtle.forward, up = turtle.up, down = turtle.down }
local DROP = { fwd = turtle.drop, up = turtle.dropUp, down = turtle.dropDown }
local PLACE = { fwd = turtle.place, up = turtle.placeUp, down = turtle.placeDown }
local SUCK = { fwd = turtle.suck, up = turtle.suckUp, down = turtle.suckDown }
T.INSPECT, T.DIG = INSPECT, DIG

------------------------------------------------------------------ the shared map
-- each cell: 0 open (air, fluid, tunnel), 1 natural (can be dug), 2 ore, 3 don't touch (placed by
-- someone, no-dig zone, or can't be dug). The hub (planlink) keeps the map for the whole fleet.
local MAP, MAPOUT = {}, {}
T.MAP = MAP
local function key(x, y, z) return x .. "," .. y .. "," .. z end
T.key = key
function T.flushMap()
  if modem and #MAPOUT > 0 then rednet.broadcast({ type = "map", cells = MAPOUT }, "fleetmap") end
  MAPOUT = {}
end
local function mark(x, y, z, v)
  local k = key(x, y, z)
  if MAP[k] ~= v then
    MAP[k] = v
    MAPOUT[#MAPOUT + 1] = { x, y, z, v }
    if #MAPOUT >= 64 then T.flushMap() end
  end
end
T.mark = mark
local function classify(has, data, x, y, z)
  if not has or isFluid(data.name) then return 0 end
  if data.name:find("computercraft:turtle", 1, true) then return nil end -- another turtle: it will move
  if T.inZone(x, y, z) then return 3 end
  if not T.isNatural(data) then return 3 end
  if T.isOre(data) then return 2 end
  return 1
end
-- look at one side and put it on the map
function T.see(side)
  side = side or "fwd"
  local has, data = INSPECT[side]()
  local x, y, z = ahead(side)
  local v = classify(has, data, x, y, z)
  if v then mark(x, y, z, v) end
  return has, data
end
-- ask the hub for what the fleet knows inside a box
function T.loadMap(x0, y0, z0, x1, y1, z1)
  if not modem then return 0 end
  local me = os.getComputerID()
  rednet.broadcast({ type = "mapget", x0 = math.min(x0, x1), y0 = math.min(y0, y1), z0 = math.min(z0, z1),
    x1 = math.max(x0, x1), y1 = math.max(y0, y1), z1 = math.max(z0, z1) }, "fleetmap")
  local deadline = os.clock() + 3
  while true do
    local left = deadline - os.clock()
    if left <= 0 then return 0 end
    local id, r = rednet.receive("fleetmap", left)
    if not id then return 0 end
    if type(r) == "table" and r.type == "mapdata" and r.to == me then
      local n = 0
      for _, c in ipairs(r.cells or {}) do
        local k = key(c[1], c[2], c[3])
        if MAP[k] == nil then MAP[k] = c[4]; n = n + 1 end
      end
      return n
    end
  end
end

------------------------------------------------------------------ what to keep
-- T.want("diamond", "iron", ...): mine only ores whose name has one of these in it (nil: every ore)
local WANT
function T.want(...)
  local l = { ... }
  if type(l[1]) == "table" then l = l[1] end
  WANT = #l > 0 and l or nil
end
function T.wanted(data)
  if not T.isOre(data) then return false end
  if not WANT then return true end
  for _, p in ipairs(WANT) do if data.name:find(p, 1, true) then return true end end
  return false
end
-- T.dropJunk(): throw away blocks nobody needs instead of carrying them home (list = name patterns)
local JUNK
function T.dropJunk(list)
  JUNK = list or { "minecraft:cobblestone", "minecraft:dirt", "minecraft:gravel", "minecraft:netherrack",
    "minecraft:sand", "chisel:", "quark:", "minecraft:stone" }
end
local function tossJunk()
  if not JUNK then return 0 end
  local n = 0
  for s = 1, 15 do
    local d = turtle.getItemDetail(s)
    if d then
      for _, p in ipairs(JUNK) do
        if d.name:find(p, 1, true) and not d.name:find("ore", 1, true) then
          turtle.select(s); turtle.dropUp(); n = n + 1; break
        end
      end
    end
  end
  turtle.select(1)
  return n
end
T.tossJunk = tossJunk

-- when a move fails because the way is shut: where, and whether for good (placed block) or for now (turtle, mob)
local blockedAt

function T.turnTo(d)
  if type(d) == "string" then d = DIRS[d] end
  if (d - P.d) % 4 == 3 then turtle.turnLeft(); P.d = (P.d + 3) % 4 end
  while P.d ~= d do turtle.turnRight(); P.d = (P.d + 1) % 4 end
  savePos()
end
function T.turnRight() turtle.turnRight(); P.d = (P.d + 1) % 4; savePos() end
function T.turnLeft() turtle.turnLeft(); P.d = (P.d + 3) % 4; savePos() end

------------------------------------------------------------------ inventory and fuel
local function freeSlots()
  local n = 0
  for s = 1, 15 do if turtle.getItemCount(s) == 0 then n = n + 1 end end
  return n
end
T.freeSlots = freeSlots
function T.refuel()
  if turtle.getFuelLevel() == "unlimited" then return end
  for s = 1, 15 do
    if turtle.getFuelLevel() >= turtle.getFuelLimit() - 1000 then break end
    local d = turtle.getItemDetail(s)
    if d and (d.name == "minecraft:coal" or d.name == "minecraft:coal_block" or d.name:find("coke", 1, true)) then
      turtle.select(s); turtle.refuel()
    end
  end
  turtle.select(1)
end
local function distHome()
  return math.abs(P.x - HOME.x) + math.abs(P.y - HOME.y) + math.abs(P.z - HOME.z)
end
T.distHome = distHome

------------------------------------------------------------------ digging and moving
local busyHome = false
local checkFuelAndRoom -- defined below

-- clear the cell on one side; false + reason if it may not be dug
function T.dig(side)
  side = side or "fwd"
  local x, y, z = ahead(side)
  local turtleWait = 0
  local tries = 0
  while tries < 30 do
    local has, data = INSPECT[side]()
    if not has then mark(x, y, z, 0); return true end
    if isFluid(data.name) then mark(x, y, z, 0); return true end -- a fluid can be moved into
    if data.name:find("computercraft:turtle", 1, true) then
      -- another turtle of the fleet: give it a moment to move on, then go round it
      if turtleWait >= 10 then
        blockedAt = { k = key(x, y, z), forGood = false }
        return false, "another turtle stays at " .. x .. "," .. y .. "," .. z
      end
      sleep(1); turtleWait = turtleWait + 1
    else
      tries = tries + 1
      local zone = T.inZone(x, y, z)
      if zone then
        mark(x, y, z, 3); blockedAt = { k = key(x, y, z), forGood = true }
        return false, "no-dig zone " .. zone .. " at " .. x .. "," .. y .. "," .. z
      end
      if not T.isNatural(data) then
        mark(x, y, z, 3); blockedAt = { k = key(x, y, z), forGood = true }
        return false, data.name .. " (placed by someone) at " .. x .. "," .. y .. "," .. z
      end
      turtle.select(1)
      if DIG[side]() then
        stats.dug = stats.dug + 1
        if T.isOre(data) then stats.ores = stats.ores + 1 end
      end
      sleep(0.05)
    end
  end
  local _, data = INSPECT[side]()
  mark(x, y, z, 3); blockedAt = { k = key(x, y, z), forGood = true }
  return false, "cannot dig " .. tostring(data and data.name) .. " at " .. x .. "," .. y .. "," .. z
    .. " (spawn protection, a claimed chunk, or it keeps coming back)"
end

local function move(side)
  if not busyHome then checkFuelAndRoom() end
  blockedAt = nil
  if turtle.getFuelLevel() ~= "unlimited" and turtle.getFuelLevel() < 1 then error("out of fuel", 0) end
  local x, y, z = ahead(side)
  local zone = T.inZone(x, y, z)
  if zone then
    mark(x, y, z, 3); blockedAt = { k = key(x, y, z), forGood = true }
    error("will not enter no-dig zone " .. zone .. " at " .. x .. "," .. y .. "," .. z, 0)
  end
  for _ = 1, 20 do
    local ok, why = T.dig(side)
    if not ok then error(why, 0) end
    if MOVE[side]() then
      P.x, P.y, P.z = x, y, z; stats.moved = stats.moved + 1; savePos(); mark(x, y, z, 0)
      return true
    end
    turtle.attack(); sleep(0.5) -- a mob or another turtle
  end
  blockedAt = { k = key(x, y, z), forGood = false }
  error("cannot move to " .. x .. "," .. y .. "," .. z .. " (something keeps standing there)", 0)
end
function T.forward() return move("fwd") end
function T.up() return move("up") end
function T.down() return move("down") end

-- go to a spot the simple way, one axis at a time (up first when climbing, down last when descending)
function T.goStraight(tx, ty, tz, d)
  while P.y < ty do move("up") end
  if P.x ~= tx then T.turnTo(tx > P.x and 3 or 1); while P.x ~= tx do move("fwd") end end
  if P.z ~= tz then T.turnTo(tz > P.z and 0 or 2); while P.z ~= tz do move("fwd") end end
  while P.y > ty do move("down") end
  if d then T.turnTo(d) end
end

------------------------------------------------------------------ A* routes over the shared map
-- cost of stepping into a cell: open 1, unknown 2, stone or ore 3 (it has to be dug), don't-touch: never
local function heapPush(h, n)
  h[#h + 1] = n
  local i = #h
  while i > 1 do
    local p = math.floor(i / 2)
    if h[p].f <= h[i].f then break end
    h[p], h[i] = h[i], h[p]; i = p
  end
end
local function heapPop(h)
  local top = h[1]
  local last = table.remove(h)
  if #h > 0 then
    h[1] = last
    local i = 1
    while true do
      local l, r, s = i * 2, i * 2 + 1, i
      if h[l] and h[l].f < h[s].f then s = l end
      if h[r] and h[r].f < h[s].f then s = r end
      if s == i then break end
      h[s], h[i] = h[i], h[s]; i = s
    end
  end
  return top
end
local NB = { { 1, 0, 0 }, { -1, 0, 0 }, { 0, 0, 1 }, { 0, 0, -1 }, { 0, 1, 0 }, { 0, -1, 0 } }
-- a list of cells from here to tx,ty,tz (not including here), or nil
function T.findPath(tx, ty, tz, avoid, limit)
  avoid = avoid or {}
  limit = limit or 40000
  local m = 8
  local bx0, bx1 = math.min(P.x, tx) - m, math.max(P.x, tx) + m
  local by0, by1 = math.max(1, math.min(P.y, ty) - 4), math.min(255, math.max(P.y, ty) + 4)
  local bz0, bz1 = math.min(P.z, tz) - m, math.max(P.z, tz) + m
  local function cost(x, y, z)
    if x < bx0 or x > bx1 or y < by0 or y > by1 or z < bz0 or z > bz1 then return nil end
    local k = key(x, y, z)
    if avoid[k] then return nil end
    local v = MAP[k]
    if v == 3 then return nil end
    if v == 0 then return 1 end
    if v == nil then
      if T.inZone(x, y, z) then return nil end
      return 2
    end
    return 3
  end
  local function h(x, y, z) return (math.abs(x - tx) + math.abs(y - ty) + math.abs(z - tz)) * 1.5 end
  local start = key(P.x, P.y, P.z)
  local goal = key(tx, ty, tz)
  local g, from, closed = { [start] = 0 }, {}, {}
  local open = {}
  heapPush(open, { x = P.x, y = P.y, z = P.z, k = start, f = h(P.x, P.y, P.z) })
  local n = 0
  while #open > 0 do
    local c = heapPop(open)
    if c.k == goal then
      local path, k = {}, goal
      while k ~= start do
        local x, y, z = k:match("^(%-?%d+),(%-?%d+),(%-?%d+)$")
        table.insert(path, 1, { tonumber(x), tonumber(y), tonumber(z) })
        k = from[k]
      end
      return path
    end
    if not closed[c.k] then
      closed[c.k] = true
      n = n + 1
      if n > limit then return nil end
      if n % 1500 == 0 then os.queueEvent("astar"); os.pullEvent("astar") end -- don't hog the server
      for _, d in ipairs(NB) do
        local x, y, z = c.x + d[1], c.y + d[2], c.z + d[3]
        local k = key(x, y, z)
        if not closed[k] then
          local s = cost(x, y, z)
          if s then
            local ng = g[c.k] + s
            if g[k] == nil or ng < g[k] then
              g[k] = ng; from[k] = c.k
              heapPush(open, { x = x, y = y, z = z, k = k, f = ng + h(x, y, z) })
            end
          end
        end
      end
    end
  end
  return nil
end

-- go to a spot by the cheapest known route; plans again around anything new in the way
function T.goTo(tx, ty, tz, d)
  if P.x == tx and P.y == ty and P.z == tz then if d then T.turnTo(d) end; return end
  local far = math.abs(P.x - tx) + math.abs(P.y - ty) + math.abs(P.z - tz)
  if far > 2 then
    T.loadMap(math.min(P.x, tx) - 8, math.min(P.y, ty) - 4, math.min(P.z, tz) - 8,
      math.max(P.x, tx) + 8, math.max(P.y, ty) + 4, math.max(P.z, tz) + 8)
  end
  local avoid = {}
  for attempt = 1, 10 do
    local path = T.findPath(tx, ty, tz, avoid)
    if not path then
      if attempt == 1 then return T.goStraight(tx, ty, tz, d) end
      error(("no way through to %d,%d,%d (walled in by blocks I may not dig)"):format(tx, ty, tz), 0)
    end
    local clear = true
    for _, c in ipairs(path) do
      local side
      if c[2] > P.y then side = "up"
      elseif c[2] < P.y then side = "down"
      else
        local dx, dz = c[1] - P.x, c[3] - P.z
        T.turnTo(dz == 1 and 0 or dx == -1 and 1 or dz == -1 and 2 or 3)
        side = "fwd"
      end
      local ok, err = pcall(move, side)
      if not ok then
        if not blockedAt then error(err, 0) end -- fuel, full, ...: not a route problem
        avoid[blockedAt.k] = true
        T.log("route blocked (" .. tostring(err) .. "): planning again")
        clear = false
        break
      end
    end
    if clear then
      if d then T.turnTo(d) end
      return
    end
  end
  error(("could not get to %d,%d,%d after 10 routes"):format(tx, ty, tz), 0)
end

------------------------------------------------------------------ ore veins
-- dig every ore touching the turtle, and the ores touching those (up to max blocks), then come back
function T.mineVeins(max)
  max = max or 64
  local got = 0
  local function look(depth)
    if got >= max or depth > 16 then return end
    for _, side in ipairs({ "up", "down" }) do
      local has, data = T.see(side)
      if has and T.wanted(data) and not T.inZone(ahead(side)) then
        move(side); got = got + 1
        look(depth + 1)
        move(side == "up" and "down" or "up")
      end
    end
    for _ = 1, 4 do
      local has, data = T.see("fwd")
      if has and T.wanted(data) and not T.inZone(ahead("fwd")) then
        local d = P.d
        move("fwd"); got = got + 1
        look(depth + 1)
        T.turnTo((d + 2) % 4); move("fwd"); T.turnTo(d)
      end
      T.turnRight()
    end
  end
  look(0)
  return got
end

------------------------------------------------------------------ unloading
local KEEP = { ["minecraft:coal"] = true, ["minecraft:torch"] = true }
function T.keep(name) KEEP[name] = true end
local function dumpInto(side, all)
  for s = 1, 16 do
    local d = turtle.getItemDetail(s)
    local enderInSlot16 = s == 16 and d and d.name:find("ender", 1, true)
    if d and not enderInSlot16 and (all or not KEEP[d.name]) then turtle.select(s); DROP[side]() end
  end
  turtle.select(1)
end
local function isStore(data) return data and (data.name:find("chest", 1, true) or data.name:find("interface", 1, true)) end

------------------------------------------------------------------ the kit, from the loader above the dock
local function countOf(name, damage)
  local n = 0
  for s = 1, 16 do
    local d = turtle.getItemDetail(s)
    if d and d.name == name and (damage == nil or d.damage == damage) then n = n + d.count end
  end
  return n
end
T.countOf = countOf
-- At the dock: make sure the turtle carries `list` ({{name=, damage=, count=}, ...}) and fuel for the job
-- (opts.fuel, default 2000). What is missing is asked of the depot, which sends it out of AE2 into this
-- dock's loader chest (above the turtle); the turtle takes it from there. Stops the task if it never comes.
function T.kit(list, opts)
  opts = opts or {}
  list = list or {}
  if not T.atHome() then error("T.kit only works at the dock", 0) end
  local fuelWant = opts.fuel or 2000
  local function short()
    local want = {}
    for _, it in ipairs(list) do
      KEEP[it.name] = true
      local s = it.count - countOf(it.name, it.damage)
      if s > 0 then want[#want + 1] = { name = it.name, damage = it.damage, count = s } end
    end
    if turtle.getFuelLevel() ~= "unlimited" and turtle.getFuelLevel() < fuelWant then
      local coal = math.min(64, math.ceil((fuelWant - turtle.getFuelLevel()) / 80)) - countOf("minecraft:coal")
      if coal > 0 then want[#want + 1] = { name = "minecraft:coal", damage = 0, count = coal } end
    end
    return want
  end
  local want = short()
  if #want == 0 then return true end
  local names = {}
  for _, it in ipairs(want) do names[#names + 1] = it.count .. " x " .. it.name end
  T.log("kit: asking the depot for " .. table.concat(names, ", "))
  if modem then rednet.broadcast({ type = "need", job = "task:" .. NAME, items = want, dock = true }, "build") end
  local waited, limit = 0, opts.wait or 300
  while true do
    while turtle.suckUp() do end -- take everything the loader has
    T.refuel()
    want = short()
    if #want == 0 then T.log("kit loaded"); return true end
    if waited >= limit then
      names = {}
      for _, it in ipairs(want) do names[#names + 1] = it.count .. " x " .. it.name end
      error("kit never arrived: still missing " .. table.concat(names, ", "), 0)
    end
    if waited % 60 == 0 then T.report("waiting", { missing = names }) end
    sleep(2); waited = waited + 2
  end
end
-- empty into the ender chest from slot 16 (placed above, then taken back), or the chest behind home
function T.unload()
  stats.unloads = stats.unloads + 1
  local ec = turtle.getItemDetail(16)
  if ec and ec.name:find("ender", 1, true) then
    local has = turtle.inspectUp()
    if not has or T.dig("up") then
      turtle.select(16)
      if turtle.placeUp() then
        dumpInto("up"); turtle.select(16); turtle.digUp(); turtle.select(1)
        T.log("emptied into the ender chest")
        return true
      end
    end
  end
  local bx, by, bz, bd = P.x, P.y, P.z, P.d
  busyHome = true
  T.goTo(HOME.x, HOME.y, HOME.z, (HOME.d + 2) % 4)
  local has, data = turtle.inspect()
  if has and isStore(data) then
    dumpInto("fwd")
    T.log("emptied into the chest behind home")
  else
    T.log("no chest behind home: keeping what I carry")
  end
  T.refuel()
  if (bx ~= P.x or by ~= P.y or bz ~= P.z) then T.goTo(bx, by, bz, bd) end
  busyHome = false
  return true
end

checkFuelAndRoom = function()
  if turtle.getFuelLevel() ~= "unlimited" and turtle.getFuelLevel() < distHome() + 100 then
    T.refuel()
    if turtle.getFuelLevel() < distHome() + 100 then
      busyHome = true
      T.log("fuel " .. turtle.getFuelLevel() .. ": going home while I still can")
      T.goTo(HOME.x, HOME.y, HOME.z, HOME.d)
      blockedAt = nil
      error("low on fuel (" .. turtle.getFuelLevel() .. "): put coal in me", 0)
    end
  end
  if freeSlots() < 2 and JUNK then tossJunk() end
  if freeSlots() < 1 then
    T.unload()
    if freeSlots() < 1 then error("inventory full and nowhere to empty it", 0) end
  end
end

------------------------------------------------------------------ start and finish
function T.start(name, opts)
  NAME = name or NAME
  opts = opts or {}
  modem = peripheral.find("modem", function(_, m) return m.isWireless == nil or m.isWireless() end)
  if modem then rednet.open(peripheral.getName(modem)) end
  if not fs.exists("tasks") then fs.makeDir("tasks") end
  -- home: home.txt (buildd writes it) or GPS + a test step
  if fs.exists("home.txt") then
    local h = fs.open("home.txt", "r"); local w = {}
    for v in h.readAll():gmatch("%S+") do w[#w + 1] = v end
    h.close()
    HOME = { x = tonumber(w[1]), y = tonumber(w[2]), z = tonumber(w[3]), d = DIRS[w[4]] }
  end
  if not HOME or not HOME.x then
    local x, y, z = gps and gps.locate(5)
    assert(x, "no home.txt and no GPS: start buildd with x y z facing")
    HOME = { x = x, y = y, z = z, d = DIRS[opts.facing or "north"] }
  end
  -- start from where the last task left the turtle (where.txt), else home; GPS, if there is one, wins
  local w = readWhere()
  P = w and { x = w.x, y = w.y, z = w.z, d = w.d } or { x = HOME.x, y = HOME.y, z = HOME.z, d = HOME.d }
  local gx, gy, gz = gps and gps.locate(2)
  if gx and (gx ~= P.x or gy ~= P.y or gz ~= P.z) then
    T.log(("GPS says %d,%d,%d, my notes said %d,%d,%d: going by GPS"):format(gx, gy, gz, P.x, P.y, P.z))
    P.x, P.y, P.z = gx, gy, gz
  end
  savePos()
  mark(P.x, P.y, P.z, 0)
  -- no-dig zones from planserver
  if modem then
    rednet.broadcast({ type = "marks" }, "plan")
    local _, r = rednet.receive("plan", 5)
    if type(r) == "table" and r.type == "marks" then
      for _, mk in ipairs(r.marks or {}) do
        if mk.kind == "zone" then ZONES[#ZONES + 1] = { name = mk.name, x0 = mk.x, y0 = mk.y, z0 = mk.z, x1 = mk.x1, y1 = mk.y1, z1 = mk.z1 } end
      end
    end
  end
  T.refuel()
  T.log("start " .. NAME .. " at " .. P.x .. "," .. P.y .. "," .. P.z .. " facing " .. NAMES[P.d] .. ", fuel " .. tostring(turtle.getFuelLevel())
    .. ", " .. #ZONES .. " no-dig zone(s)")
  T.report("start")
end

function T.progress(text, extra)
  T.log(text)
  local m = extra or {}
  m.note = text
  T.report("layer", m)
end

local function writeResult(status, text)
  local h = fs.open("tasks/" .. NAME .. ".result", "w")
  h.write(textutils.serialize({ status = status, text = text, stats = stats, id = os.epoch and os.epoch("utc") or os.clock(),
    at = P and { P.x, P.y, P.z } }))
  h.close()
end

-- run a task body safely: errors are caught, the turtle heads home, the result is written and reported
-- Runs the task, then always goes back to the dock and empties out (Cougar's rule: every turtle
-- returns to its docking station after every task, to be loaded for the next one).
function T.run(body, opts)
  opts = opts or {}
  local ok, err = pcall(body)
  local text = ok and (type(err) == "string" and err or "done") or tostring(err)
  if not ok then T.log("STOPPED: " .. text) end
  busyHome = true
  -- every task ends at the dock, emptied into the chest / ME Interface behind it, ready for the next kit
  local hok, herr = pcall(function()
    T.goTo(HOME.x, HOME.y, HOME.z, (HOME.d + 2) % 4)
    local has, data = turtle.inspect()
    if has and isStore(data) then dumpInto("fwd", true) end
    T.turnTo(HOME.d)
  end)
  T.flushMap()
  if not hok then
    local failure = "could not get home: " .. tostring(herr) .. " - I am at " .. P.x .. "," .. P.y .. "," .. P.z
    T.log(failure)
    text = (ok and "task completed: " or "task failed: ") .. text .. " - " .. failure
    ok = false
  end
  local summary = string.format("%s - moved %d, dug %d, ores %d, unloads %d, fuel %s", text, stats.moved, stats.dug, stats.ores,
    stats.unloads, tostring(turtle.getFuelLevel()))
  T.log((ok and "finished: " or "stopped: ") .. summary)
  writeResult(ok and "finished" or "stopped", summary)
  T.report(ok and "finished" or "stopped", { reason = summary, stats = stats })
  return ok, text
end

return T
