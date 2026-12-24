-- job: the one shared turtle program (Turtle Lens 0.6). Ships in the mod as /rom/programs/turtlelens/job.lua and
-- also runs as a plain job.lua on a turtle's own disk (it only needs the Turtle Lens 0.6.0 lens module).
--   job <name>        run jobs/<name>.job (or carry on with it after a restart)
--   job               carry on with the job that was running, else wait for one
-- A job file is a small Lua table (textutils.serialise), for example:
--   { kind = "dig", box = { 10, 40, 20, 19, 40, 29 }, home = { 230, 73, 314, "east" }, dump = "ender" }
--   kind  "dig"  dig the cells layer by layer from the top (serpentine). NATURAL blocks only: stone, dirt,
--                gravel, ores and the like. Anything else (a block someone placed, sandstone plugs...) is left
--                alone, logged and counted. take = { "quark:basalt:1", "chisel:basalt" } adds block types
--                ("name" = any meta, "name:meta" = that meta only). Placed plain stone looks natural: leave cells
--                with blocks Cougar placed out of the job (or put them in `avoid`).
--         "fill" place `block` (`meta`) into every air cell, bottom layer first; a cell that holds another
--                block is logged and left; it stands one above the cell it fills, so it never walls itself in
--         "walk" go to `to` = { x, y, z } and stay
--         "swap" floor swap: each natural block of the box is dug and `block` (with `meta`) put in its place at once,
--                one cell at a time, so a shortage never leaves a hole; skips blocks that are not natural, blocks a
--                torch hangs on (server rule) and cells that already hold the block.
--   cells (instead of box): run-length rows { y, z, x0, count } ... for irregular areas
--   avoid = { { x0, y0, z0, x1, y1, z1 }, ... }  boxes whose cells are never dug or filled
--   dump  "ender" (ender chest in slot 16, placed above or below and picked up again) or "home" (chest behind home)
--   restock = "dock"  out of blocks or fuel (or full, without an ender chest): go home, take what is missing from
--                the loader chest above home or the chest behind it (and ask the depot, as tasklib's T.kit does),
--                then go back to where it stopped. Without it, or when nothing comes, it waits.
--   restockWait  seconds to wait at the dock (default 300); fuel: fuel to keep after the job (default 200)
--   keep = { "minecraft:torch", ... } items never dumped. Fuel: charcoal only.
-- Every move between places goes through the server route (never digs on the way). A cell with another turtle
-- in it is done at the end instead of given up. Stop / carry on by rednet (any protocol):
--   { type = "stop", job = "<name>" }   stop between cells, park (makes way), keep the progress
--   { type = "resume", job = "<name>" } carry on (also: the file jobs/restart)
--   { type = "job", name = "<name>", job = { ... } }  start a new job; { type = "leave" } back to the old startup
-- Why it waits or stopped: fleet.json (state, why), fleet-status.txt and jobs/<name>.log.
local VERSION = "job 0.6.1"
local lens = require("turtlelens.lens")
local args = { ... }

local LOGCAP = 64 * 1024        -- a log stops growing at this size (the end is kept: it shows how it ended)
local KEEP_DONE = 3             -- finished job files kept per turtle; older ones go (after a history line)
local LATER_ROUNDS = 6          -- cells a turtle stood in: tried again this many times at the end, 15 s apart

local function readTable(f)
  if not fs.exists(f) then return nil end
  local h = fs.open(f, "r") local s = h.readAll() h.close()
  return textutils.unserialise(s)
end
local function writeTable(f, t)
  local h = fs.open(f .. ".tmp", "w") h.write(textutils.serialise(t)) h.close()
  if fs.exists(f) then fs.delete(f) end
  fs.move(f .. ".tmp", f)
end
local function writeFile(f, s) local h = fs.open(f, "w") h.write(s) h.close() end
local function readName(f)
  if not fs.exists(f) then return nil end
  local h = fs.open(f, "r") local s = h.readAll():gsub("%s", "") h.close()
  return s
end

-- no job given and none to carry on with: do nothing at all (no files written, rednet left as it is)
local name = args[1] or readName("jobs/current")
if not name or name == "" then print("no job: job <name> runs jobs/<name>.job") return end
local JOB = readTable("jobs/" .. name .. ".job")
if not JOB then error("no jobs/" .. name .. ".job", 0) end
if not fs.exists("jobs") then fs.makeDir("jobs") end

-- stop / resume messages only arrive when rednet is open (old startups never open it)
for _, side in ipairs(peripheral.getNames()) do
  if peripheral.getType(side) == "modem" and not rednet.isOpen(side) then pcall(rednet.open, side) end
end
local STATE = readTable("jobs/" .. name .. ".state") or { i = 1, started = os.epoch("utc"), done = 0 }
STATE.later = STATE.later or {}
writeFile("jobs/current", name)

------------------------------------------------------------------ log, status, inbox
local function log(msg)
  local line = ("[%s] %s"):format(os.date and os.date("!%m-%d %H:%M:%S") or tostring(os.epoch("utc")), msg)
  print(line)
  local f = "jobs/" .. name .. ".log"
  if fs.exists(f) and fs.getSize(f) > LOGCAP then
    -- keep the last half: the end of a log says how the job went
    local r = fs.open(f, "r") local s = r.readAll() r.close()
    local w = fs.open(f, "w") w.write("(older lines cut at " .. LOGCAP .. " bytes)\n" .. s:sub(-math.floor(LOGCAP / 2))) w.close()
  end
  local a = fs.open(f, "a") a.writeLine(line) a.close()
end

local TOTAL = 0
local function status(state, why)
  local pct = TOTAL > 0 and math.floor(100 * STATE.done / TOTAL) or 0
  lens.status({ job = name .. " " .. tostring(JOB.kind), pct = pct, state = state, why = why, prog = VERSION })
end

local INBOX = {}
local function listener()
  while true do
    local _, from, msg, proto = os.pullEvent("rednet_message")
    INBOX[#INBOX + 1] = { from = from, msg = msg, proto = proto }  -- kept while the turtle moves; read between steps
  end
end
-- takes the first message of this type out of the inbox (only one for this job, unless any)
local function take(kind, any)
  for k, m in ipairs(INBOX) do
    if type(m.msg) == "table" and m.msg.type == kind and (any or m.msg.job == nil or m.msg.job == name) then
      table.remove(INBOX, k) return m.msg
    end
  end
end
local function stopAsked() return take("stop") ~= nil end

------------------------------------------------------------------ what may be dug
local NATURAL = { ["minecraft:stone"] = true, ["minecraft:dirt"] = true, ["minecraft:grass"] = true,
  ["minecraft:gravel"] = true, ["minecraft:sand"] = true, ["minecraft:clay"] = true, ["minecraft:netherrack"] = true,
  ["minecraft:mycelium"] = true, ["minecraft:end_stone"] = true, ["railcraft:abyssal_stone"] = true }
local PLAIN = { ["quark:basalt"] = true, ["quark:slate"] = true, ["quark:jasper"] = true, ["quark:marble"] = true,
  ["quark:limestone"] = true }   -- worldgen at meta 0; the polished (meta 1) kind is made by players
local TAKE = {}
for _, t in ipairs(JOB.take or {}) do TAKE[t] = true end
local function natural(d)
  if not d or not d.name then return false end
  local n, m = d.name, d.metadata or 0
  if TAKE[n] or TAKE[n .. ":" .. m] then return true end
  if NATURAL[n] then return true end
  if PLAIN[n] then return m == 0 end
  return (n:find("[_:]ore$") or n:find("[_:]ore_") or n:find(":ores?$")) ~= nil
end

local function inBox(c, b)
  return c[1] >= math.min(b[1], b[4]) and c[1] <= math.max(b[1], b[4]) and c[2] >= math.min(b[2], b[5])
    and c[2] <= math.max(b[2], b[5]) and c[3] >= math.min(b[3], b[6]) and c[3] <= math.max(b[3], b[6])
end
local function avoided(c)
  for _, b in ipairs(JOB.avoid or {}) do if inBox(c, b) then return true end end
  return false
end

------------------------------------------------------------------ the cells of the job
local AVOIDED = 0
local function cells()
  local list = {}
  local bottomUp = JOB.kind == "fill"       -- fill bottom layer first: it stands on the layer above, still air
  if JOB.box then
    local x0, y0, z0, x1, y1, z1 = table.unpack(JOB.box)
    if x0 > x1 then x0, x1 = x1, x0 end
    if y0 > y1 then y0, y1 = y1, y0 end
    if z0 > z1 then z0, z1 = z1, z0 end
    local flip = false
    local ya, yb, ys = y1, y0, -1             -- top down, so nothing is left hanging
    if bottomUp then ya, yb, ys = y0, y1, 1 end
    for y = ya, yb, ys do
      for z = z0, z1 do
        local row = {}
        for x = x0, x1 do row[#row + 1] = { x, y, z } end
        if flip then for a = 1, math.floor(#row / 2) do row[a], row[#row + 1 - a] = row[#row + 1 - a], row[a] end end
        for _, c in ipairs(row) do list[#list + 1] = c end
        flip = not flip
      end
    end
  elseif JOB.cells then
    for _, r in ipairs(JOB.cells) do
      local y, z, x0, n = r[1], r[2], r[3], r[4]
      for k = 0, n - 1 do list[#list + 1] = { x0 + k, y, z } end
    end
    -- layers in order (fill bottom first, the others top first), rows kept as given within a layer
    for k, c in ipairs(list) do c[4] = k end
    table.sort(list, function(a, b)
      if a[2] ~= b[2] then if bottomUp then return a[2] < b[2] end return a[2] > b[2] end
      return a[4] < b[4]
    end)
    for _, c in ipairs(list) do c[4] = nil end
  elseif JOB.to then
    list[1] = JOB.to
  end
  local out = {}
  for _, c in ipairs(list) do if avoided(c) then AVOIDED = AVOIDED + 1 else out[#out + 1] = c end end
  return out
end
local CELLS = cells()
TOTAL = #CELLS

------------------------------------------------------------------ supplies
local function isBlock(d) return d ~= nil and d.name == JOB.block and (JOB.meta == nil or d.damage == JOB.meta) end
local function isCharcoal(d) return d ~= nil and d.name == "minecraft:coal" and d.damage == 1 end
local function count(pred)
  local n = 0
  for s = 1, 16 do local d = turtle.getItemDetail(s) if pred(d) then n = n + d.count end end
  return n
end
local function slotOf(pred)
  for s = 1, 15 do if pred(turtle.getItemDetail(s)) then return s end end
end
local function freeSlots()
  local n = 0
  for s = 1, 15 do if turtle.getItemCount(s) == 0 then n = n + 1 end end
  return n
end
local function kept(d)
  for _, k in ipairs(JOB.keep or {}) do if k == d.name then return true end end
  return isBlock(d) or isCharcoal(d) or d.name:find("enderstorage:", 1, true) ~= nil
end
-- charcoal only (Cougar's rule for the dock turtles)
local function refuel()
  if turtle.getFuelLevel() == "unlimited" then return end
  for s = 1, 16 do if isCharcoal(turtle.getItemDetail(s)) then turtle.select(s) turtle.refuel() end end
  turtle.select(1)
end
local function needsBlocks() return JOB.kind == "fill" or JOB.kind == "swap" end
local function left() return TOTAL - STATE.done end
local function fuelNeed(extra)
  return (JOB.fuel or 200) + left() * (JOB.kind == "dig" and 2 or 1) + (extra or 0)
end

-- empties into the ender chest from slot 16 (placed up, else down, then picked up again)
local function dumpEnder()
  local d = turtle.getItemDetail(16)
  if not d or not d.name:find("enderstorage:ender_storage", 1, true) then return false, "inventory full and no ender chest in slot 16" end
  local place, drop, dig = turtle.placeUp, turtle.dropUp, turtle.digUp
  turtle.select(16)
  if not place() then place, drop, dig = turtle.placeDown, turtle.dropDown, turtle.digDown
    if not place() then turtle.select(1) return false, "no room above or below to set the ender chest down" end
  end
  local full = false
  for s = 1, 15 do
    local it = turtle.getItemDetail(s)
    if it and not kept(it) then turtle.select(s) if not drop() then full = true end end
  end
  turtle.select(16)
  local back = dig()
  for _ = 1, 10 do if back then break end sleep(1) back = dig() end
  turtle.select(1)
  if not back then error("could not take my ender chest back: staying next to it", 0) end
  if full then return false, "the ender chest is full" end
  return true
end

-- what this job still needs before it can go on: nil when nothing is missing, else the reason
local function missing(fromHere)
  local fuel = turtle.getFuelLevel()
  local need = fuelNeed(fromHere)
  if fuel ~= "unlimited" and fuel < need then return ("fuel: %d needed, %d in the tank"):format(need, fuel) end
  if needsBlocks() and left() > 0 and count(isBlock) == 0 then
    return ("out of %s: %d still to place"):format(JOB.block, left())
  end
  if (JOB.kind == "dig" or JOB.kind == "swap") and freeSlots() == 0 then
    if JOB.dump == "ender" then
      local ok, why = dumpEnder()
      if ok then return nil end
      return why
    end
    return "inventory full"
  end
  return nil
end

------------------------------------------------------------------ moving
local FACE = { north = 0, east = 1, south = 2, west = 3 }
local function faceTo(f)
  local p = lens.pose()
  local d = (f - p.f) % 4
  if d == 1 then turtle.turnRight() elseif d == 2 then turtle.turnRight() turtle.turnRight() elseif d == 3 then turtle.turnLeft() end
end
local waitFor
local function go(x, y, z, tries)
  while true do
    local ok, why, extra = lens.goTo(x, y, z, { tries = tries,
      say = function(t) status(t:find("^waiting") and "waiting" or "working", t) log(t) end })
    if ok then return true end
    if extra and extra.fuelNeeded then
      waitFor(("fuel: %d needed for the route, %d in the tank"):format(extra.fuelNeeded + (JOB.fuel or 200), turtle.getFuelLevel()))
    elseif tostring(why):find("reserved by turtle", 1, true) or tostring(why):find("keeps changing", 1, true) then
      status("waiting", tostring(why)) os.sleep(5)
    else
      return nil, why
    end
  end
end

------------------------------------------------------------------ the dock: unload and restock (as tasklib's T.kit)
local function atHome()
  local p = lens.pose()
  return JOB.home ~= nil and p.x == JOB.home[1] and p.y == JOB.home[2] and p.z == JOB.home[3]
end
local function isStore(d) return d ~= nil and (d.name:find("chest", 1, true) or d.name:find("interface", 1, true)) ~= nil end
-- the chest behind home (facing away from the dock room), else beside it; never the loader above
local function homeChestSide()
  if not JOB.home or not JOB.home[4] then return nil end
  local back = (FACE[JOB.home[4]] + 2) % 4
  for _, f in ipairs({ back, (back + 1) % 4, (back + 3) % 4 }) do
    faceTo(f)
    local has, d = turtle.inspect()
    if has and isStore(d) then return f end
  end
end
local function wants()
  local w = {}
  local fuel = turtle.getFuelLevel()
  if fuel ~= "unlimited" and fuel < fuelNeed(0) then
    local n = math.min(64, math.ceil((fuelNeed(0) - fuel) / 80)) - count(isCharcoal)
    if n > 0 then w[#w + 1] = { name = "minecraft:coal", damage = 1, count = n } end
  end
  if needsBlocks() then
    local room = 0
    for s = 1, 15 do local d = turtle.getItemDetail(s) if not d then room = room + 64 elseif isBlock(d) then room = room + 64 - d.count end end
    local n = math.min(left() - count(isBlock), room)
    if n > 0 then w[#w + 1] = { name = JOB.block, damage = JOB.meta, count = n } end
  end
  return w
end
-- takes only blocks and charcoal from one side; anything else it pulled goes straight back
local function pull(suck, drop)
  for _ = 1, 16 do
    if #wants() == 0 or freeSlots() == 0 then return end
    local before = {}
    for s = 1, 16 do before[s] = turtle.getItemCount(s) end
    if not suck() then return end
    local junk = false
    for s = 1, 16 do
      local d = turtle.getItemDetail(s)
      if d and turtle.getItemCount(s) > before[s] and not isBlock(d) and not isCharcoal(d) then
        turtle.select(s) drop(turtle.getItemCount(s) - before[s]) junk = true
      end
    end
    turtle.select(1)
    refuel()
    if junk then return end   -- the next suck would take the same stack again
  end
end
-- one dock visit: empty what was dug into the chest behind, take blocks and charcoal from the loader above and
-- the chest behind, ask the depot for the rest; true when nothing is missing any more
local function atDock(onlyUnload)
  local cs = homeChestSide()
  if (JOB.kind == "dig" or JOB.kind == "swap") and cs then
    faceTo(cs)
    for s = 1, 15 do local d = turtle.getItemDetail(s) if d and not kept(d) then turtle.select(s) turtle.drop() end end
    turtle.select(1)
  end
  if onlyUnload then return true end
  local waited, limit, asked = 0, JOB.restockWait or 300, nil
  while true do
    local up, ud = turtle.inspectUp()
    if up and isStore(ud) then pull(turtle.suckUp, turtle.dropUp) end
    if cs then faceTo(cs) pull(turtle.suck, turtle.drop) end
    refuel()
    local w = wants()
    if #w == 0 then return true end
    local names = {}
    for _, it in ipairs(w) do names[#names + 1] = it.count .. " x " .. it.name end
    local list = table.concat(names, ", ")
    if not asked or waited - asked >= 60 then
      asked = waited
      rednet.broadcast({ type = "need", job = "job:" .. name, items = w, dock = true }, "build")
      log("at the dock: asked for " .. list)
    end
    if waited >= limit then log("the dock did not send " .. list .. " in " .. limit .. " s") return false end
    status("waiting", "at the dock for " .. list)
    if stopAsked() then error("stopped on request while restocking", 0) end
    os.sleep(2) waited = waited + 2
  end
end
local function toDock(why)
  if JOB.restock ~= "dock" or not JOB.home then return false end
  local p = lens.pose()
  local back = { p.x, p.y, p.z, p.f }
  log("going to the dock: " .. why)
  status("working", "to the dock: " .. why)
  local ok, w = go(JOB.home[1], JOB.home[2], JOB.home[3])
  if not ok then log("no route to the dock: " .. tostring(w)) return false end
  STATE.dockTrips = (STATE.dockTrips or 0) + 1
  if not atDock() then return false end   -- then it waits at the dock: the best place to be supplied
  log("supplied at the dock: going back to " .. back[1] .. "," .. back[2] .. "," .. back[3])
  local ok2, w2 = go(back[1], back[2], back[3])
  if not ok2 then error("supplied, but no route back to where I stopped: " .. tostring(w2), 0) end
  faceTo(back[4])
  return true
end

-- waits where it stands (a safe spot) until supplied; says why in the fleet file
waitFor = function(why)
  log("waiting: " .. why)
  local t = 0
  while true do
    status("waiting", why)
    for _ = 1, 5 do   -- waiting turtles still make way when another one needs this cell
      if lens.makeWay() then log("made way for another turtle while waiting") end
      os.sleep(2)
    end
    t = t + 10
    if stopAsked() then error("stopped on request while waiting", 0) end
    refuel()
    if JOB.restock == "dock" and atHome() then atDock() end
    local still = missing()
    if not still then log("supplied after " .. t .. " s: carrying on") status("working") return end
    why = still
  end
end
-- something is missing: the dock first (when the job may go there), else wait where it is
local function supply(why)
  if toDock(why) and not missing() then status("working") return end
  local still = missing()
  if still then waitFor(still) end
end

------------------------------------------------------------------ one cell
local function isTurtle(d) return d ~= nil and d.name ~= nil and d.name:find("computercraft:turtle", 1, true) ~= nil end
-- from my cell into the next dig cell (next to me): "ok", "skip" (left alone, why) or "later" (a turtle, why)
local function digInto(c)
  local p = lens.pose()
  local dx, dy, dz = c[1] - p.x, c[2] - p.y, c[3] - p.z
  local inspect, digf, move
  if dy == 1 then inspect, digf, move = turtle.inspectUp, turtle.digUp, turtle.up
  elseif dy == -1 then inspect, digf, move = turtle.inspectDown, turtle.digDown, turtle.down
  else
    faceTo(dx == 1 and 1 or dx == -1 and 3 or dz == 1 and 2 or 0)
    inspect, digf, move = turtle.inspect, turtle.dig, turtle.forward
  end
  for _ = 1, 20 do
    local has, d = inspect()
    if has and isTurtle(d) then return "later", "a turtle stands in it" end
    if has then
      if not natural(d) then return "skip", ("%s is not natural rock (placed?)"):format(d.name) end
      local ok, why = digf()
      if not ok then return "skip", ("%s: %s"):format(d.name, tostring(why)) end   -- server rules: water, torch, machine...
    end
    if move() then return "ok" end
    os.sleep(0.5)   -- gravel or sand falling in, or a mob
  end
  return "later", "could not step in"
end

local function doCell(c)
  local p = lens.pose()
  local near = math.abs(c[1] - p.x) + math.abs(c[2] - p.y) + math.abs(c[3] - p.z)
  if JOB.kind == "walk" then
    local ok, w = go(c[1], c[2], c[3])
    if not ok then error(w, 0) end
    return "ok"
  elseif JOB.kind == "dig" then
    if near == 0 then return "ok" end
    if near > 1 then
      -- route to an open cell beside it (the last dig left one), then dig in
      local ok, w
      for _, d in ipairs({ { 0, 1, 0 }, { 1, 0, 0 }, { -1, 0, 0 }, { 0, 0, 1 }, { 0, 0, -1 }, { 0, -1, 0 } }) do
        ok, w = go(c[1] + d[1], c[2] + d[2], c[3] + d[3], 1)   -- one try each: the next side may be open
        if ok then break end
      end
      if not ok then return "later", "no route next to it: " .. tostring(w) end
    end
    return digInto(c)
  end
  -- fill and swap stand one above the cell
  if near > 1 or p.y ~= c[2] + 1 or p.x ~= c[1] or p.z ~= c[3] then
    local ok, w = go(c[1], c[2] + 1, c[3])
    if not ok then return "later", "no route above it: " .. tostring(w) end
  end
  local has, d = turtle.inspectDown()
  if has and isTurtle(d) then return "later", "a turtle stands in it" end
  if has and d.name == JOB.block and (JOB.meta == nil or d.metadata == JOB.meta) then return "ok" end
  if JOB.kind == "fill" and has then return "skip", ("holds %s already"):format(d.name) end
  if JOB.kind == "swap" and has and not natural(d) then return "skip", ("%s is not natural rock (placed?)"):format(d.name) end
  local slot = slotOf(isBlock)
  if not slot then
    supply(("out of %s: %d still to place"):format(JOB.block, left()))
    return doCell(c)    -- it may have been to the dock: look again from above the cell
  end
  if has then
    local dug, why = turtle.digDown()
    if not dug then return "skip", tostring(why) end   -- swap: torch, water, keep zone...
  end
  turtle.select(slot)
  local placed = turtle.placeDown()
  turtle.select(1)
  if placed then return "ok" end
  local h2, d2 = turtle.inspectDown()
  if h2 and isTurtle(d2) then return "later", "a turtle stands in it" end
  if JOB.kind == "swap" and has then
    -- put back what came out, so no hole stays open
    for s = 1, 15 do local it = turtle.getItemDetail(s)
      if it and it.name == d.name then turtle.select(s) turtle.placeDown() break end end
    turtle.select(1)
    error("could not place " .. JOB.block .. " at " .. table.concat(c, ",") .. ": put the dug block back and stopped", 0)
  end
  return "skip", "could not place"
end

------------------------------------------------------------------ the job
local function history(how, why)
  local line = { turtle = os.getComputerID(), label = os.getComputerLabel(), job = name, kind = JOB.kind,
    area = JOB.box or (JOB.cells and ("cells " .. #CELLS)) or JOB.to, start = STATE.started, ["end"] = os.epoch("utc"),
    done = STATE.done, total = TOTAL, how = how, why = why, prog = VERSION }
  pcall(lens.call, "lensHistory", line)
end

local function cleanup()
  -- finished jobs: keep the newest few; a history line is written on the server before each goes.
  -- Only jobs/ is touched: the old programs' files (tasks/, where.txt...) are never read or removed.
  local done = {}
  for _, f in ipairs(fs.list("jobs")) do
    local n = f:match("^(.+)%.finished$")
    if n then
      local a = fs.attributes and fs.attributes("jobs/" .. f) or {}
      -- the job that just finished is always the newest (file times are not always there)
      done[#done + 1] = { n = n, t = n == name and math.huge or (a.modified or a.modification or 0) }
    end
  end
  table.sort(done, function(a, b) return a.t > b.t end)
  for k = KEEP_DONE + 1, #done do
    for _, ext in ipairs({ ".job", ".state", ".log", ".finished" }) do
      if fs.exists("jobs/" .. done[k].n .. ext) then fs.delete("jobs/" .. done[k].n .. ext) end
    end
  end
end

local function checkJob()
  local kinds = { dig = true, fill = true, walk = true, swap = true }
  if not kinds[JOB.kind] then return "unknown kind " .. tostring(JOB.kind) end
  if needsBlocks() and type(JOB.block) ~= "string" then return JOB.kind .. " needs block = \"<name>\"" end
  if JOB.kind == "walk" and type(JOB.to) ~= "table" then return "walk needs to = { x, y, z }" end
  if JOB.kind ~= "walk" and not JOB.box and not JOB.cells then return JOB.kind .. " needs box or cells" end
  if (JOB.restock == "dock" or JOB.dump == "home") and not (JOB.home and FACE[JOB.home[4] or ""]) then
    return "restock = \"dock\" and dump = \"home\" need home = { x, y, z, \"east\" }"
  end
end

local function result()
  return ("%d of %d done, %d left alone%s"):format(STATE.done - (STATE.skipped or 0), TOTAL, STATE.skipped or 0,
    AVOIDED > 0 and (", " .. AVOIDED .. " in avoid boxes") or "")
end

-- one cell; false when it has to come back to it later
local function step(idx, final)
  local c = CELLS[idx]
  local r, w = doCell(c)
  if r == "later" and not final then
    log(("later: %s (%s)"):format(table.concat(c, ","), tostring(w)))
    return false
  end
  if r ~= "ok" then
    log(("left alone at %s: %s%s"):format(table.concat(c, ","), tostring(w), r == "later" and " (gave up)" or ""))
    STATE.skipped = (STATE.skipped or 0) + 1
  end
  STATE.done = STATE.done + 1
  return true
end

local function body()
  local bad = checkJob()
  if bad then error("job file: " .. bad, 0) end
  log(("%s %s (%s): %d cells, at cell %d%s"):format(STATE.i > 1 and "carrying on with" or "start", name, VERSION, TOTAL,
    STATE.i, AVOIDED > 0 and (", " .. AVOIDED .. " cells in avoid boxes not counted") or ""))
  if needsBlocks() then
    log(("needs up to %d x %s (one per cell still to do), carrying %d"):format(left(), JOB.block, count(isBlock)))
  end
  status("working")
  refuel()
  local why = missing(TOTAL > 0 and 64 or 0)
  if why then supply(why) end
  while STATE.i <= TOTAL do
    if stopAsked() then error("stopped on request", 0) end
    if not step(STATE.i, false) then STATE.later[#STATE.later + 1] = STATE.i end
    STATE.i = STATE.i + 1
    if STATE.i % 16 == 0 or STATE.i > TOTAL then
      writeTable("jobs/" .. name .. ".state", STATE)
      status("working")
      local m = missing()
      if m then supply(m) end
    end
  end
  -- the cells a turtle stood in (or with no way in yet): again at the end, a few rounds apart
  STATE.round = STATE.round or 1
  while #STATE.later > 0 do
    if STATE.round > 1 then status("working", #STATE.later .. " cells to come back to") os.sleep(15) end
    local final = STATE.round >= LATER_ROUNDS
    local again = {}
    for _, idx in ipairs(STATE.later) do
      if stopAsked() then error("stopped on request", 0) end
      if not step(idx, final) then again[#again + 1] = idx end
      local m = missing()
      if m then supply(m) end
    end
    STATE.later = again
    STATE.round = STATE.round + 1
    writeTable("jobs/" .. name .. ".state", STATE)
  end
  if JOB.home then
    local ok, w = go(JOB.home[1], JOB.home[2], JOB.home[3])
    if not ok then error("job done but no route home: " .. tostring(w), 0) end
    if JOB.home[4] then faceTo(FACE[JOB.home[4]]) end
    if JOB.dump == "home" or JOB.restock == "dock" then atDock(true) end
  end
  return result()
end

-- parked: makes way when asked; ends when there is something to do: a new job or carry on ("resume"), or "leave"
local function park()
  local hadCurrent = fs.exists("jobs/current")
  while true do
    if fs.exists("jobs/leave") then return "leave" end
    if fs.exists("jobs/restart") then fs.delete("jobs/restart") writeFile("jobs/current", name) return "resume" end
    local cur = readName("jobs/current")
    if cur and (cur ~= name or not hadCurrent) then return "resume" end
    local m = take("resume", true)
    if m then writeFile("jobs/current", type(m.job) == "string" and m.job or name) return "resume" end
    m = take("job", true)
    if m and type(m.name) == "string" and type(m.job) == "table" then
      writeTable("jobs/" .. m.name .. ".job", m.job)
      if fs.exists("jobs/" .. m.name .. ".state") then fs.delete("jobs/" .. m.name .. ".state") end
      writeFile("jobs/current", m.name) log("new job " .. m.name) return "resume"
    end
    if take("leave", true) then writeFile("jobs/leave", "") return "leave" end
    if lens.makeWay() then log("made way for another turtle") end
    os.sleep(1)
  end
end

local ok, res, after
parallel.waitForAny(function()
  ok, res = pcall(body)
  writeTable("jobs/" .. name .. ".state", STATE)
  lens.routeDone()
  if ok then
    log("finished: " .. tostring(res))
    status("done", res)
    history("finished", res)
    writeFile("jobs/" .. name .. ".finished", res)
    if fs.exists("jobs/current") then fs.delete("jobs/current") end
    cleanup()
  else
    -- stopped or broken: the log stays in full (up to the cap) until someone has looked
    log("STOPPED: " .. tostring(res))
    status("stuck", tostring(res))
    history("stopped", tostring(res))
    if tostring(res):find("stopped on request", 1, true) and fs.exists("jobs/current") then fs.delete("jobs/current") end
  end
  after = park()
end, listener)
return ok, res, after
