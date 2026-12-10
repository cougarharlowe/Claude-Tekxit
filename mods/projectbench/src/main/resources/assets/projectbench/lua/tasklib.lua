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
--   * when it is full it goes home and empties into the chest behind its home spot (or slot 16 ender chest)
--   * any error: it logs it, tries to get home, and reports "stopped" so the foreman and Claude see it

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
  for _ = 1, 30 do
    local has, data = INSPECT[side]()
    if not has then return true end
    if isFluid(data.name) then return true end -- a fluid can be moved into
    local zone = T.inZone(x, y, z)
    if zone then return false, "no-dig zone " .. zone .. " at " .. x .. "," .. y .. "," .. z end
    if not T.isNatural(data) then return false, data.name .. " (placed by someone) at " .. x .. "," .. y .. "," .. z end
    turtle.select(1)
    if DIG[side]() then
      stats.dug = stats.dug + 1
      if T.isOre(data) then stats.ores = stats.ores + 1 end
    end
    sleep(0.05)
  end
  local _, data = INSPECT[side]()
  return false, "cannot dig " .. tostring(data and data.name) .. " at " .. x .. "," .. y .. "," .. z
    .. " (spawn protection, a claimed chunk, or it keeps coming back)"
end

local function move(side)
  if not busyHome then checkFuelAndRoom() end
  if turtle.getFuelLevel() ~= "unlimited" and turtle.getFuelLevel() < 1 then error("out of fuel", 0) end
  local x, y, z = ahead(side)
  local zone = T.inZone(x, y, z)
  if zone then error("will not enter no-dig zone " .. zone .. " at " .. x .. "," .. y .. "," .. z, 0) end
  for _ = 1, 20 do
    local ok, why = T.dig(side)
    if not ok then error(why, 0) end
    if MOVE[side]() then
      P.x, P.y, P.z = x, y, z; stats.moved = stats.moved + 1; savePos()
      return true
    end
    turtle.attack(); sleep(0.5) -- a mob or another turtle
  end
  error("cannot move to " .. x .. "," .. y .. "," .. z .. " (something keeps standing there)", 0)
end
function T.forward() return move("fwd") end
function T.up() return move("up") end
function T.down() return move("down") end

-- go to a spot, one axis at a time (up first when climbing, down last when descending)
function T.goTo(tx, ty, tz, d)
  while P.y < ty do move("up") end
  if P.x ~= tx then T.turnTo(tx > P.x and 3 or 1); while P.x ~= tx do move("fwd") end end
  if P.z ~= tz then T.turnTo(tz > P.z and 0 or 2); while P.z ~= tz do move("fwd") end end
  while P.y > ty do move("down") end
  if d then T.turnTo(d) end
end

------------------------------------------------------------------ ore veins
-- dig every ore touching the turtle, and the ores touching those (up to max blocks), then come back
function T.mineVeins(max)
  max = max or 64
  local got = 0
  local function look(depth)
    if got >= max or depth > 16 then return end
    for _, side in ipairs({ "up", "down" }) do
      local has, data = INSPECT[side]()
      if has and T.isOre(data) and not T.inZone(ahead(side)) then
        move(side); got = got + 1
        look(depth + 1)
        move(side == "up" and "down" or "up")
      end
    end
    for _ = 1, 4 do
      local has, data = turtle.inspect()
      if has and T.isOre(data) and not T.inZone(ahead("fwd")) then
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
local function dumpInto(side)
  for s = 1, 15 do
    local d = turtle.getItemDetail(s)
    if d and not KEEP[d.name] then turtle.select(s); DROP[side]() end
  end
  turtle.select(1)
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
  if has and data.name:find("chest", 1, true) then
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
      error("low on fuel (" .. turtle.getFuelLevel() .. "): put coal in me", 0)
    end
  end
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
-- opts.stay = true: when the task ends well, stay where it is (the next task carries on from here).
-- After an error it always heads home.
function T.run(body, opts)
  opts = opts or {}
  local ok, err = pcall(body)
  local text = ok and (type(err) == "string" and err or "done") or tostring(err)
  if not ok then T.log("STOPPED: " .. text) end
  busyHome = true
  if ok and opts.stay then
    local summary = string.format("%s - moved %d, dug %d, ores %d, unloads %d, fuel %s; staying at %d,%d,%d", text, stats.moved,
      stats.dug, stats.ores, stats.unloads, tostring(turtle.getFuelLevel()), P.x, P.y, P.z)
    T.log("finished: " .. summary)
    writeResult("finished", summary)
    T.report("finished", { reason = summary, stats = stats })
    return true, text
  end
  local hok, herr = pcall(function()
    T.goTo(HOME.x, HOME.y, HOME.z, (HOME.d + 2) % 4)
    local has, data = turtle.inspect()
    if has and data.name:find("chest", 1, true) then dumpInto("fwd") end
    T.turnTo(HOME.d)
  end)
  if not hok then T.log("could not get home: " .. tostring(herr) .. " - I am at " .. P.x .. "," .. P.y .. "," .. P.z) end
  local summary = string.format("%s - moved %d, dug %d, ores %d, unloads %d, fuel %s", text, stats.moved, stats.dug, stats.ores,
    stats.unloads, tostring(turtle.getFuelLevel()))
  T.log((ok and "finished: " or "stopped: ") .. summary)
  writeResult(ok and "finished" or "stopped", summary)
  T.report(ok and "finished" or "stopped", { reason = summary, stats = stats })
  return ok, text
end

return T
