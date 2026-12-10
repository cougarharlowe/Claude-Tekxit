-- build.lua: builds a plan block by block, with any block in the pack that has an item.
-- For a CC: Tweaked 1.89 turtle (a mining turtle, so it can clear rock in the plan area).
-- Usage: build <planfile>      (plan files are made by plan2build.py from the same plan as the schematic)
--        build bench <plan> [x y z facing]
--                               builds the plan that is shown in the world right now, wherever it is shown:
--                               it asks the computer running planserver (next to the Projection Bench) for it,
--                               and asks the depot to have AE2 make whatever is missing. Without x y z facing it
--                               finds itself with GPS. It may tunnel through natural rock between where it starts
--                               and the plan; inside the plan it never touches cells the plan leaves alone.
--
-- Slot 16: an EnderStorage ender chest. Its colours = the "supply" chest the depot fills (or you fill by hand).
-- Optional: a wireless or ender modem on the turtle. Then it asks the depot computer (depot.lua) for exactly
--           the items each layer needs, and reports its progress (protocol "build").
-- Without a modem it prints and logs "waiting for: ..." and keeps checking the supply chest.
--
-- Safety: it only enters or digs cells inside the plan (where the plan says air or a block) or in the plan's
-- travel boxes. It never touches a cell the plan marks 0 ("keep"). It only digs natural blocks; anything else
-- in the way stops it with the reason in <name>.log. It saves its position after every move in <name>.pos,
-- so after a server restart you just run the same command again and it carries on.

local args = {...}
local planFile = assert(args[1], "usage: build <planfile>  or  build bench <plan> [x y z facing]")
local J
if planFile == "bench" then
  local name = assert(args[2], "usage: build bench <plan> [x y z facing]")
  planFile = "bench:" .. name
  local m = peripheral.find("modem", function(_, mm) return mm.isWireless == nil or mm.isWireless() end)
  assert(m, "build bench needs a wireless or ender modem on the turtle")
  rednet.open(peripheral.getName(m))
  -- where am I? from the command line, from where it stopped last time, or from GPS
  local start
  if args[6] then
    start = {x = tonumber(args[3]), y = tonumber(args[4]), z = tonumber(args[5]), facing = args[6]}
  elseif fs.exists(name .. ".pos") then
    local h = fs.open(name .. ".pos", "r"); local sp = textutils.unserialize(h.readAll()); h.close()
    start = sp and sp.home
  end
  if not start then
    local x, y, z = gps.locate(5)
    assert(x, "no GPS: give the position, e.g. build bench " .. name .. " 224 62 270 north")
    local facing
    for _ = 1, 4 do
      if turtle.forward() then
        local x2, _, z2 = gps.locate(5)
        turtle.back()
        if x2 then facing = (x2 > x and "east") or (x2 < x and "west") or (z2 > z and "south") or "north" end
        break
      end
      turtle.turnRight()
    end
    assert(facing, "could not work out which way I face: give it, e.g. build bench " .. name .. " " .. x .. " " .. y .. " " .. z .. " north")
    start = {x = x, y = y, z = z, facing = facing}
  end
  -- fetch the plan as it is shown now
  local reply
  for _ = 1, 3 do
    rednet.broadcast({type = "get", name = name}, "plan")
    local _, r = rednet.receive("plan", 10)
    if type(r) == "table" and r.type == "plan" and r.name == name then reply = r break end
  end
  assert(reply, "no answer from planserver (run planserver on the computer next to the Projection Bench)")
  assert(reply.ok, "planserver: " .. tostring(reply.error))
  J = reply.plan
  J.name, J.start, J.minFuel, J.keepWins = name, start, 1000, true
  -- travel: between the start and the plan's box (natural blocks only are ever dug)
  local y0, y1 = 1e9, -1e9
  for ys in pairs(J.layers) do local y = tonumber(ys); y0 = math.min(y0, y); y1 = math.max(y1, y) end
  J.box = {x0 = J.x0, x1 = J.x0 + J.w - 1, y0 = y0, y1 = y1, z0 = J.z0, z1 = J.z0 + J.d - 1}
  J.travel = {{x0 = math.min(start.x, J.box.x0) - 1, x1 = math.max(start.x, J.box.x1) + 1,
               y0 = math.min(start.y, y0) - 1, y1 = math.max(start.y, y1) + 1,
               z0 = math.min(start.z, J.box.z0) - 1, z1 = math.max(start.z, J.box.z1) + 1}}
  J.order = reply.items
  J.zones = reply.zones
else
  local f = assert(fs.open(planFile, "r"), "no plan file " .. planFile)
  J = textutils.unserialize(f.readAll()); f.close()
end
local NAME = J.name or "build"
local LOG, POSF = NAME .. ".log", NAME .. ".pos"

local function log(msg)
  local line = string.format("[day %d %s] %s", os.day(), textutils.formatTime(os.time(), true), msg)
  print(line)
  local h = fs.open(LOG, "a"); h.writeLine(line); h.close()
end

-- dir 0 = south (+z), 1 = west (-x), 2 = north (-z), 3 = east (+x)
local DIRS = {south = 0, west = 1, north = 2, east = 3}
local DX = {[0] = 0, -1, 0, 1}
local DZ = {[0] = 1, 0, -1, 0}

------------------------------------------------------------------ plan
local W, D = J.w, J.d
local PAL = J.palette            -- [i] = {item=, damage=, block=, bmeta=, face=}; index 0 = keep
local AIR = {}
for i, e in ipairs(PAL) do
  e.block = e.block or e.item
  if e.item == "minecraft:air" then AIR[i] = true end
end
local GRID = {}                   -- GRID[y][(z-z0)*W + (x-x0) + 1] = palette index
local YS = {}
for ys, rle in pairs(J.layers) do
  local y = tonumber(ys); YS[#YS + 1] = y
  local row, n = {}, 0
  for c, p in rle:gmatch("(%d+):(%d+)") do
    p = tonumber(p)
    for _ = 1, tonumber(c) do n = n + 1; row[n] = p end
  end
  assert(n == W * D, "layer " .. y .. " has " .. n .. " cells, expected " .. W * D)
  GRID[y] = row
end
table.sort(YS)

local function planAt(x, y, z)
  local row = GRID[y]; if not row then return 0 end
  local ix, iz = x - J.x0, z - J.z0
  if ix < 0 or iz < 0 or ix >= W or iz >= D then return 0 end
  return row[iz * W + ix + 1]
end
local function key(x, y, z) return x .. "," .. y .. "," .. z end
local CUR = {y = -1e9, i = 0}
local DONE = {}                   -- cell indexes finished in the current layer     -- the cell being built now; plan blocks before it are done (bottom-up order)

local function inTravel(x, y, z)
  if x == J.start.x and y == J.start.y and z == J.start.z then return true end
  for _, b in ipairs(J.travel or {}) do
    if x >= b.x0 and x <= b.x1 and y >= b.y0 and y <= b.y1 and z >= b.z0 and z <= b.z1 then return true end
  end
  return false
end
-- may the turtle stand in (and so dig) this cell?
local function inZone(x, y, z)
  for _, b in ipairs(J.zones or {}) do
    if x >= b.x0 and x <= b.x1 and y >= b.y0 and y <= b.y1 and z >= b.z0 and z <= b.z1 then return true end
  end
  return false
end
local function walkable(x, y, z)
  if J.zones and inZone(x, y, z) then return false end  -- no-dig zones: never enter or dig
  local p = planAt(x, y, z)
  -- bench plans: inside the plan's box, a cell the plan leaves alone is never entered
  local inBox = J.keepWins and x >= J.box.x0 and x <= J.box.x1 and y >= J.box.y0 and y <= J.box.y1
      and z >= J.box.z0 and z <= J.box.z1
  if inBox then
    -- bench plans: inside the plan's box only the plan counts; cells it leaves alone are never entered
    if x == J.start.x and y == J.start.y and z == J.start.z then return true end
    if p == 0 then return false end
  elseif inTravel(x, y, z) then return true end
  if p == 0 then return false end
  if AIR[p] then return true end
  -- a planned block: only enterable while it is still to be built
  if y ~= CUR.y then return y > CUR.y end
  return (z - J.z0) * W + (x - J.x0) + 1 ~= CUR.i and not DONE[(z - J.z0) * W + (x - J.x0) + 1]
end

------------------------------------------------------------------ position
local P = {x = J.start.x, y = J.start.y, z = J.start.z, d = DIRS[J.start.facing]}
local function savePos()
  local h = fs.open(POSF, "w"); h.writeLine(textutils.serialize({x = P.x, y = P.y, z = P.z, d = P.d, plan = planFile, home = J.start})); h.close()
end
if fs.exists(POSF) then
  local h = fs.open(POSF, "r"); local s = textutils.unserialize(h.readAll()); h.close()
  if s and s.plan == planFile then P = {x = s.x, y = s.y, z = s.z, d = s.d}; log("resuming at " .. key(P.x, P.y, P.z)) end
end

------------------------------------------------------------------ blocks
local NATURAL = {"minecraft:stone", "minecraft:dirt", "minecraft:grass", "minecraft:gravel", "minecraft:sand",
  "minecraft:clay", "minecraft:cobblestone", "minecraft:mossy_cobblestone", "minecraft:monster_egg", "minecraft:tallgrass",
  "minecraft:vine", "minecraft:brown_mushroom", "minecraft:red_mushroom", "minecraft:torch", "_ore", ":ore",
  "chisel:marble", "chisel:limestone", "chisel:basalt", "speleothem", "quark:basalt", "quark:slate", "quark:jasper",
  "quark:marble", "quark:limestone", "quark:roots", "quark:crystal", "quark:biome_cobblestone", "railcraft:abyssal_stone",
  "railcraft:quarried_stone", "railcraft:ore", "galacticraftcore:basic_block_core", "thermalfoundation:ore",
  "appliedenergistics2:quartz_ore", "appliedenergistics2:charged_quartz_ore", "appliedenergistics2:sky_stone_block",
  "draconicevolution:draconium_ore", "minecraft:magma", "minecraft:obsidian"}
local function isNatural(data)
  if data.name == "ic2:blockmetal" then return (data.metadata or 0) <= 3 end
  for _, p in ipairs(NATURAL) do if data.name:find(p, 1, true) then return true end end
  return false
end
local function isFluid(n) return n:find("water", 1, true) or n:find("lava", 1, true) or n:find("fluid", 1, true) or n:find("oil", 1, true) end
-- on/off doesn't count: a lever, button or pressure plate switched the other way is still right
local SWITCH = {["minecraft:lever"] = 8, ["minecraft:stone_button"] = 8, ["minecraft:wooden_button"] = 8,
  ["minecraft:stone_pressure_plate"] = 1, ["minecraft:wooden_pressure_plate"] = 1}
local function matches(data, e)
  if data.name ~= e.block then return false end
  if e.bmeta == nil or data.metadata == e.bmeta then return true end
  local bit = SWITCH[data.name]
  return bit ~= nil and data.metadata % bit == e.bmeta % bit
end

local INSPECT = {fwd = turtle.inspect, up = turtle.inspectUp, down = turtle.inspectDown}
local DIG = {fwd = turtle.dig, up = turtle.digUp, down = turtle.digDown}
local PLACE = {fwd = turtle.place, up = turtle.placeUp, down = turtle.placeDown}
local DROP = {fwd = turtle.drop, up = turtle.dropUp, down = turtle.dropDown}
local SUCK = {fwd = turtle.suck, up = turtle.suckUp, down = turtle.suckDown}

local stats = {placed = 0, dug = 0, skipped = 0}

-- empty a neighbouring cell we are allowed to enter; false + reason if it must not be dug
local function clearForMove(side, nx, ny, nz)
  for _ = 1, 30 do
    local ok, data = INSPECT[side]()
    if not ok then return true end
    -- a block of the plan that is already right (built earlier, or before a restart): never dig it, go around
    local pp = nx and planAt(nx, ny, nz) or 0
    if pp > 0 and not AIR[pp] and matches(data, PAL[pp]) then
      if ny == CUR.y then DONE[(nz - J.z0) * W + (nx - J.x0) + 1] = true end
      return false, "finished " .. data.name
    end
    if isFluid(data.name) then return false, "fluid " .. data.name .. " in the way" end
    if not isNatural(data) then return false, "protected block " .. data.name .. " in the way" end
    turtle.select(1)
    if DIG[side]() then stats.dug = stats.dug + 1 end
    sleep(0.05)
  end
  return false, "block keeps falling"
end

------------------------------------------------------------------ inventory
local function itemKey(item, damage) return damage and (item .. "@" .. damage) or item end
local function findSlot(e)
  for s = 1, 15 do
    local d = turtle.getItemDetail(s)
    if d and d.name == e.item and (e.damage == nil or d.damage == e.damage) then return s end
  end
end
local function refuel()
  if turtle.getFuelLevel() == "unlimited" then return end
  for s = 1, 15 do
    if turtle.getFuelLevel() > 2000 then break end
    local d = turtle.getItemDetail(s)
    if d and (d.name == "minecraft:coal" or d.name == "minecraft:coal_block") then turtle.select(s); turtle.refuel() end
  end
  turtle.select(1)
end

local modem = peripheral.find and peripheral.find("modem", function(_, m) return m.isWireless == nil or m.isWireless() end)
if modem then rednet.open(peripheral.getName(modem)) end
local function report(kind, extra)
  if not modem then return end
  local m = {type = kind, job = NAME, x = P.x, y = P.y, z = P.z, fuel = turtle.getFuelLevel(),
    placed = stats.placed, dug = stats.dug}
  for k, v in pairs(extra or {}) do m[k] = v end
  rednet.broadcast(m, "build")
end

------------------------------------------------------------------ movement
local function face(d) while P.d ~= d do turtle.turnRight(); P.d = (P.d + 1) % 4 end end
local function step(nx, ny, nz)
  if turtle.getFuelLevel() ~= "unlimited" and turtle.getFuelLevel() < 100 then
    refuel(); if turtle.getFuelLevel() < 100 then return false, "out of fuel" end
  end
  local side, move
  if ny > P.y then side, move = "up", turtle.up elseif ny < P.y then side, move = "down", turtle.down
  else
    for d = 0, 3 do if P.x + DX[d] == nx and P.z + DZ[d] == nz then face(d) end end
    side, move = "fwd", turtle.forward
  end
  for _ = 1, 10 do
    local ok, why = clearForMove(side, nx, ny, nz); if not ok then return false, why .. " at " .. key(nx, ny, nz) end
    if move() then P.x, P.y, P.z = nx, ny, nz; savePos(); return true end
    sleep(0.5)
  end
  return false, "cannot move (mob or entity) at " .. key(nx, ny, nz)
end

local NB = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 1, 0}, {0, -1, 0}}
-- shortest path through walkable cells (breadth-first), then walk it
local BLOCKED = {} -- cells a turtle, mob or protected block stood in the way at; routed around
local function goTo1(tx, ty, tz)
  if P.x == tx and P.y == ty and P.z == tz then return true end
  local start, goal = key(P.x, P.y, P.z), key(tx, ty, tz)
  local prev, q, qi, n = {[start] = false}, {{P.x, P.y, P.z}}, 1, 0
  while qi <= #q do
    local c = q[qi]; qi = qi + 1
    n = n + 1; if n % 2000 == 0 then sleep(0) end
    if key(c[1], c[2], c[3]) == goal then break end
    for _, o in ipairs(NB) do
      local x, y, z = c[1] + o[1], c[2] + o[2], c[3] + o[3]
      local k = key(x, y, z)
      if prev[k] == nil and not BLOCKED[k] and walkable(x, y, z) then prev[k] = c; q[#q + 1] = {x, y, z} end
    end
  end
  if prev[goal] == nil then return false, "no path to " .. goal end
  local path, c = {}, {tx, ty, tz}
  while c do path[#path + 1] = c; c = prev[key(c[1], c[2], c[3])] end
  for i = #path - 1, 1, -1 do
    local ok, why = step(path[i][1], path[i][2], path[i][3])
    if not ok then return false, why, key(path[i][1], path[i][2], path[i][3]) end
  end
  return true
end
local function goTo(tx, ty, tz)
  local ok, why, at
  for _ = 1, 6 do
    ok, why, at = goTo1(tx, ty, tz)
    if ok or not at or why == "out of fuel" or at == key(tx, ty, tz) then return ok, why end
    BLOCKED[at] = true -- something we may not dig or push is there: go around it
  end
  return ok, why
end

------------------------------------------------------------------ supply
local function needsFrom(y, fromIndex)
  local need, order = {}, {}
  for yy = y, y do
    local row = GRID[yy]
    for i = 1, #row do
      local p = row[i]
      if p > 0 and not AIR[p] and not DONE[i] then
        local e = PAL[p]; local k = itemKey(e.item, e.damage)
        if not need[k] then need[k] = {name = e.item, damage = e.damage, count = 0}; order[#order + 1] = k end
        need[k].count = need[k].count + 1
      end
    end
  end
  return need, order
end
local function have(it)
  local n = 0
  for s = 1, 15 do
    local d = turtle.getItemDetail(s)
    if d and d.name == it.name and (it.damage == nil or d.damage == it.damage) then n = n + d.count end
  end
  return n
end
local function freeSlots() local n = 0 for s = 1, 15 do if turtle.getItemCount(s) == 0 then n = n + 1 end end return n end

-- put the supply chest in an empty neighbouring cell we may use; returns its side
local function placeChest()
  turtle.select(16)
  for _, side in ipairs({"up", "down", "fwd"}) do
    local x, y, z = P.x, P.y, P.z
    if side == "up" then y = y + 1 elseif side == "down" then y = y - 1 else x, z = x + DX[P.d], z + DZ[P.d] end
    if walkable(x, y, z) and not INSPECT[side]() and PLACE[side]() then return side end
  end
  for _ = 1, 3 do -- try the other horizontal directions
    turtle.turnRight(); P.d = (P.d + 1) % 4
    local x, z = P.x + DX[P.d], P.z + DZ[P.d]
    if walkable(x, P.y, z) and not turtle.inspect() and turtle.place() then return "fwd" end
  end
end

-- get the items for the rest of layer y (as much as fits); waits for the depot or for you
local function restock(y, fromIndex)
  if turtle.getItemCount(16) == 0 then return false, "no supply ender chest in slot 16" end
  local need, order = needsFrom(y, fromIndex)
  local want, slotsLeft = {}, 15
  for _, k in ipairs(order) do
    local it = need[k]; local short = it.count - have(it)
    if short > 0 and slotsLeft > 0 then
      local stacks = math.min(math.ceil(short / 64), slotsLeft)
      want[#want + 1] = {name = it.name, damage = it.damage, count = math.min(short, stacks * 64)}
      slotsLeft = slotsLeft - stacks
    end
  end
  local lowFuel = turtle.getFuelLevel() ~= "unlimited" and turtle.getFuelLevel() < (J.minFuel or 1000)
  if lowFuel and have({name = "minecraft:coal"}) < 16 then want[#want + 1] = {name = "minecraft:coal", count = 32} end
  if #want == 0 then return true end
  local side = placeChest()
  if not side then turtle.select(1) return false, "no free cell next to the turtle for the supply chest" end
  if modem then rednet.broadcast({type = "need", job = NAME, items = want}, "build") end
  local waited = 0
  while true do
    refuel()
    for s = 1, 15 do if turtle.getItemCount(s) == 0 then turtle.select(s); SUCK[side]() end end
    local missing = {}
    for _, it in ipairs(want) do
      local short = it.count - have(it)
      if short > 0 and have(it) == 0 then missing[#missing + 1] = short .. " x " .. itemKey(it.name, it.damage) end
    end
    if #missing == 0 then break end
    if freeSlots() == 0 then turtle.select(16); DIG[side](); turtle.select(1) return false, "inventory full of items the layer does not use" end
    if waited % 60 == 0 then log("waiting for: " .. table.concat(missing, ", ")); report("waiting", {missing = missing}) end
    sleep(5); waited = waited + 5
    if waited >= 1800 then turtle.select(16); DIG[side](); turtle.select(1) return false, "nothing arrived for 30 minutes" end
  end
  turtle.select(16); DIG[side](); turtle.select(1)
  return true
end

------------------------------------------------------------------ placing
local OPP = {[0] = 2, 3, 0, 1}
-- ways to reach cell (x,y,z): stand at a cell and use a side. A faced block is placed from above (turtle turned
-- so the block faces e.face) or from the cell in front of it; others also from below or any side.
-- blocks that hang on the side of another (wall torches, levers, buttons, ladders, wall signs)
local function attached(e)
  local b = e.block or ""
  return b:find("torch", 1, true) or b:find("lever", 1, true) or b:find("button", 1, true)
      or b:find("ladder", 1, true) or b:find("wall_sign", 1, true) or b:find("tripwire_hook", 1, true)
end
local function approaches(x, y, z, e)
  local list = {}
  local f = e.face and DIRS[e.face]
  -- A faced block goes in from the cell in front first: machines that can also face up or down
  -- (IC2 transformers) would face up if placed from above. A wall torch only ever from the front.
  if f then list[#list + 1] = {x + DX[f], y, z + DZ[f], "fwd", OPP[f]} end
  if not (f and attached(e)) then list[#list + 1] = {x, y + 1, z, "down", f and OPP[f]} end
  if not f then
    list[#list + 1] = {x, y - 1, z, "up"}
    for d = 0, 3 do list[#list + 1] = {x - DX[d], y, z - DZ[d], "fwd", d} end
  end
  return list
end

local zoneSkipped = 0
local function doCell(x, y, z, p, y_, idx)
  if J.zones and inZone(x, y, z) then
    zoneSkipped = zoneSkipped + 1
    if zoneSkipped == 1 then log("leaving cells in a no-dig zone alone, first at " .. key(x, y, z)) end
    return true
  end
  if turtle.getFuelLevel() ~= "unlimited" and turtle.getFuelLevel() < (J.minFuel or 1000) then
    refuel()
    if turtle.getFuelLevel() < (J.minFuel or 1000) then
      local ok, why = restock(y_, idx); if not ok then return false, why end
      refuel()
    end
  end
  -- idx: this cell's index in its layer
  local e = PAL[p]
  local lastWhy = "no way to reach " .. key(x, y, z)
  for _, a in ipairs(approaches(x, y, z, e)) do
    if walkable(a[1], a[2], a[3]) then
      local ok, why = goTo(a[1], a[2], a[3])
      if ok then
        if a[5] then face(a[5]) end
        local side = a[4]
        local has, data = INSPECT[side]()
        if AIR[p] then
          if has then
            if not isNatural(data) then return false, "plan says air but " .. data.name .. " is at " .. key(x, y, z) end
            turtle.select(1); DIG[side](); stats.dug = stats.dug + 1
          end
          return true
        end
        if has and matches(data, e) then stats.skipped = stats.skipped + 1; DONE[idx] = true; return true end
        if has then
          if isFluid(data.name) or not isNatural(data) then return false, data.name .. " is at " .. key(x, y, z) .. " where the plan wants " .. e.block end
          turtle.select(1); DIG[side](); stats.dug = stats.dug + 1
        end
        local s = findSlot(e)
        if not s then
          local rok, rwhy = restock(y_, idx); if not rok then return false, rwhy end
          if a[5] then face(a[5]) end
          s = findSlot(e); if not s then return false, "still no " .. itemKey(e.item, e.damage) end
        end
        turtle.select(s)
        if PLACE[side]() then
          stats.placed = stats.placed + 1; DONE[idx] = true
          local _, d2 = INSPECT[side]()
          if d2 and d2.name ~= e.block then log("note: placed " .. e.item .. " at " .. key(x, y, z) .. ", block reads " .. tostring(d2.name)) end
          return true
        end
        lastWhy = "could not place " .. e.item .. " at " .. key(x, y, z) .. " from " .. side
      else lastWhy = why end
    end
  end
  return false, lastWhy
end

------------------------------------------------------------------ main
log("start " .. NAME .. " fuel " .. tostring(turtle.getFuelLevel()))
refuel()
report("start")
-- bench plans: ask the depot to have AE2 make everything still missing, before we need it
if J.order and modem then
  local list = {}
  for k, n in pairs(J.order) do
    local item, dmg = k:match("^(.-)@(%d+)$")
    list[#list + 1] = {name = item or k, damage = tonumber(dmg), count = n}
  end
  rednet.broadcast({type = "order", job = NAME, items = list}, "build")
  log("asked the depot for " .. #list .. " kinds of items")
end
local okAll, reason = true, nil
-- One bad block no longer stops the build: the cell is set aside with its reason, everything else is
-- built, then set-aside cells are tried again (end of their layer, and once more at the very end).
-- Only running out of fuel stops the turtle at once.
local LEFT = {}                   -- {x, y, z, p, idx, why}
local DONEL = {}                  -- y -> DONE table of that layer
local NOITEM = {}                 -- item key -> reason it could not be had (don't wait 30 minutes again)
local function fatal(why) return tostring(why):find("out of fuel", 1, true) ~= nil end
local function tryCell(c, y)
  CUR.i = c[3]
  local e = PAL[c[4]]
  local k = e and itemKey(e.item, e.damage)
  if k and not AIR[c[4]] and NOITEM[k] and not findSlot(e) then return false, NOITEM[k] end
  local ok, why = doCell(c[1], y, c[2], c[4], y, c[3])
  if not ok and k and not AIR[c[4]] and (tostring(why):find("supply", 1, true) or tostring(why):find("nothing arrived", 1, true)
      or tostring(why):find("still no", 1, true)) then
    NOITEM[k] = "no " .. k .. " (" .. tostring(why) .. ")"
  end
  return ok, why
end
local function retryLayer(y)
  local again = {}
  for _, c in ipairs(LEFT) do
    if c[2] == y then
      local ok, why = tryCell({c[1], c[3], c[5], c[4]}, y)
      if not ok then
        if fatal(why) then return false, why end
        c[6] = why; again[#again + 1] = c
      end
    else again[#again + 1] = c end
  end
  LEFT = again
  return true
end
for _, y in ipairs(YS) do
  local row = GRID[y]
  CUR.y = y; DONE = {}; DONEL[y] = DONE
  log("layer y" .. y)
  -- order: serpentine, but cells that can only be reached from the side (e.g. a ceiling's rim above the walls)
  -- go first, while the cells next to them can still be stood in
  local first, rest = {}, {}
  for iz = 0, D - 1 do
    local flip = iz % 2 == 1
    for j = 0, W - 1 do
      local ix = flip and (W - 1 - j) or j
      local idx = iz * W + ix + 1
      local p = row[idx]
      if p > 0 then
        local x, z = J.x0 + ix, J.z0 + iz
        CUR.i = idx
        local vertical = walkable(x, y + 1, z) or (not PAL[p].face and walkable(x, y - 1, z))
        local list = vertical and rest or first
        list[#list + 1] = {x, z, idx, p}
      end
    end
  end
  -- rim cells reached through other rim cells: farthest from the open cells first
  local isFirst, dist, q = {}, {}, {}
  for _, c in ipairs(first) do isFirst[key(c[1], y, c[2])] = true end
  for _, c in ipairs(first) do
    for d = 0, 3 do
      local nx, nz = c[1] + DX[d], c[2] + DZ[d]
      if not isFirst[key(nx, y, nz)] and (walkable(nx, y, nz) or planAt(nx, y, nz) > 0 and not DONE[(nz - J.z0) * W + (nx - J.x0) + 1]) then
        if not dist[key(c[1], y, c[2])] then dist[key(c[1], y, c[2])] = 1; q[#q + 1] = c end
      end
    end
  end
  local qi = 1
  while qi <= #q do
    local c = q[qi]; qi = qi + 1
    for d = 0, 3 do
      local k = key(c[1] + DX[d], y, c[2] + DZ[d])
      if isFirst[k] and not dist[k] then
        dist[k] = dist[key(c[1], y, c[2])] + 1
        for _, o in ipairs(first) do if o[1] == c[1] + DX[d] and o[2] == c[2] + DZ[d] then q[#q + 1] = o end end
      end
    end
  end
  table.sort(first, function(a, b) return (dist[key(a[1], y, a[2])] or 1e9) > (dist[key(b[1], y, b[2])] or 1e9) end)
  -- torches, levers and buttons last, once the blocks they hang on are there
  local plain, hang = {}, {}
  for _, c in ipairs(rest) do local l = attached(PAL[c[4]]) and hang or plain; l[#l + 1] = c end
  for _, c in ipairs(hang) do plain[#plain + 1] = c end
  rest = plain
  for _, list in ipairs({first, rest}) do
    for _, c in ipairs(list) do
      local ok, why = tryCell(c, y)
      if not ok then
        if fatal(why) then okAll, reason = false, why break end
        log("set aside " .. key(c[1], y, c[2]) .. ": " .. tostring(why))
        LEFT[#LEFT + 1] = {c[1], y, c[2], c[4], c[3], why}
      end
    end
    if not okAll then break end
  end
  if not okAll then break end
  local rok, rwhy = retryLayer(y)
  if not rok then okAll, reason = false, rwhy break end
  report("layer", {layer = y})
end
-- last chance for everything set aside: blocks above may now give a way in, items may have arrived
if okAll and #LEFT > 0 then
  log("trying again " .. #LEFT .. " set-aside block(s)")
  for _, y in ipairs(YS) do
    CUR.y = y; DONE = DONEL[y] or {}
    local rok, rwhy = retryLayer(y)
    if not rok then okAll, reason = false, rwhy break end
  end
end
local leftList = {}
for _, c in ipairs(LEFT) do
  local e = PAL[c[4]]
  leftList[#leftList + 1] = key(c[1], c[2], c[3]) .. " " .. tostring(e and e.item) .. ": " .. tostring(c[6])
end
local status = not okAll and "stopped" or (#LEFT > 0 and "partial" or "finished")
-- a block a person put there (not natural, so never dug) won't go away by trying again
local function personOnly(why)
  why = tostring(why)
  return why:find("where the plan wants", 1, true) or why:find("plan says air but", 1, true) or why:find("protected block", 1, true)
end
local needsPerson = #LEFT > 0
for _, c in ipairs(LEFT) do if not personOnly(c[6]) then needsPerson = false end end
if status == "stopped" then
  log("STOPPED: " .. tostring(reason) .. string.format(" - placed %d, already right %d, dug %d", stats.placed, stats.skipped, stats.dug))
elseif status == "partial" then
  log(string.format("finished all but %d block(s) - placed %d, already right %d, dug %d", #LEFT, stats.placed, stats.skipped, stats.dug))
  for n, l in ipairs(leftList) do if n <= 30 then log("  left: " .. l) end end
else
  log(string.format("finished - placed %d, already right %d, dug %d", stats.placed, stats.skipped, stats.dug))
end
local h = fs.open(NAME .. ".result", "w")
local resultId = os.epoch and os.epoch("utc") or os.clock()
h.write(textutils.serialize({status = status, reason = reason, left = leftList, placed = stats.placed, id = resultId,
  job = NAME, needsPerson = needsPerson or nil}))
h.close()
report(status, {reason = reason or (#LEFT > 0 and (#LEFT .. " block(s) left: " .. tostring(leftList[1])) or nil), left = leftList,
  needsPerson = needsPerson or nil, resultId = resultId})
local ok, why = goTo(J.start.x, J.start.y, J.start.z)
if ok then face(DIRS[J.start.facing]); log("back home"); if okAll then fs.delete(POSF) end
else log("could not return home: " .. tostring(why) .. " - turtle is at " .. key(P.x, P.y, P.z)) end
