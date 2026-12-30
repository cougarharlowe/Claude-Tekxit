-- job: the one shared turtle program (Turtle Lens 0.6). Ships in the mod as /rom/programs/turtlelens/job.lua.
--   job <name>        run jobs/<name>.job (or carry on with it after a restart)
--   job               carry on with the job that was running, else wait for one
-- A job file is a small Lua table (textutils.serialise), for example:
--   { kind = "dig", box = { 10, 40, 20, 19, 44, 29 }, home = { 230, 73, 314, "east" }, dump = "ender" }
--   kind  "dig"  dig every cell of the box, layer by layer from the top (serpentine)
--         "fill" place blocks of `block` into every air cell of the box (needs = count is checked first)
--         "walk" go to `to` = { x, y, z } and stay
--         "swap" floor swap: each natural block of the box is dug and `block` (with `meta`) put in its place at once,
--                one cell at a time, so a shortage never leaves a hole; skips blocks someone placed, blocks a torch
--                hangs on (server rule) and cells that already hold the block. Checks it holds one before each dig.
--   cells (instead of box): run-length rows { y, z, x0, count } ... for irregular areas; size = true cell count
--   dump  "ender" (ender chest in slot 16, placed above or below and picked up again) or "home" (chest at home)
--   fuel  fuel to keep after the job (default 200); keep = { "minecraft:torch", ... } items never dumped
-- Every move between places goes through the server route (never digs on the way). Before leaving and during
-- the job it checks fuel, needed blocks and room for what it digs; when something is missing it waits at a
-- safe spot, says why in the fleet file, and carries on by itself once supplied.
local VERSION = "job 0.6.0"
local lens = require("turtlelens.lens")
local args = { ... }

local LOGCAP = 64 * 1024        -- a log stops growing at this size (the end is kept: it shows how it ended)
local KEEP_DONE = 3             -- finished job files kept per turtle; older ones go (after a history line)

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

if not fs.exists("jobs") then fs.makeDir("jobs") end
local name = args[1]
if not name and fs.exists("jobs/current") then
  local h = fs.open("jobs/current", "r") name = h.readAll():gsub("%s", "") h.close()
end
if not name or name == "" then
  lens.status({ state = "idle", why = "no job", prog = VERSION })
  print("no job: job <name> runs jobs/<name>.job") return
end
local JOB = readTable("jobs/" .. name .. ".job")
if not JOB then error("no jobs/" .. name .. ".job", 0) end
local STATE = readTable("jobs/" .. name .. ".state") or { i = 1, started = os.epoch("utc"), done = 0 }
local h = fs.open("jobs/current", "w") h.write(name) h.close()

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
  lens.status({ job = name .. " " .. JOB.kind, pct = pct, state = state, why = why, prog = VERSION })
end

local INBOX = {}
local function listener()
  while true do
    local _, from, msg, proto = os.pullEvent("rednet_message")
    INBOX[#INBOX + 1] = { from = from, msg = msg, proto = proto }  -- kept while the turtle moves; read between steps
  end
end
local function stopAsked()
  for k, m in ipairs(INBOX) do
    if type(m.msg) == "table" and m.msg.type == "stop" and (m.msg.job == nil or m.msg.job == name) then
      table.remove(INBOX, k) return true
    end
  end
  return false
end

------------------------------------------------------------------ the cells of the job
local function cells()
  local list = {}
  if JOB.box then
    local x0, y0, z0, x1, y1, z1 = table.unpack(JOB.box)
    if x0 > x1 then x0, x1 = x1, x0 end
    if y0 > y1 then y0, y1 = y1, y0 end
    if z0 > z1 then z0, z1 = z1, z0 end
    local flip = false
    for y = y1, y0, -1 do                     -- top down, so nothing is left hanging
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
  elseif JOB.to then
    list[1] = JOB.to
  end
  return list
end
local CELLS = cells()
TOTAL = #CELLS

------------------------------------------------------------------ supplies
local function count(item)
  local n = 0
  for s = 1, 16 do local d = turtle.getItemDetail(s)
    if d and d.name == item and (JOB.meta == nil or d.damage == JOB.meta) then n = n + d.count end end
  return n
end
local function slotOf(item)
  for s = 1, 15 do local d = turtle.getItemDetail(s)
    if d and d.name == item and (JOB.meta == nil or d.damage == JOB.meta) then return s end end
end
local function freeSlots()
  local n = 0
  for s = 1, 15 do if turtle.getItemCount(s) == 0 then n = n + 1 end end
  return n
end
local function kept(item)
  for _, k in ipairs(JOB.keep or {}) do if k == item then return true end end
  return item == JOB.block or item:find("enderstorage:", 1, true) ~= nil
end

-- empties into the ender chest from slot 16 (placed up, else down, then picked up again) or the chest at home
local function dump()
  if JOB.dump ~= "ender" then return false, "inventory full: no ender chest job (dump = \"ender\")" end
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
    if it and not kept(it.name) then
      turtle.select(s)
      if not drop() then full = true end
    end
  end
  turtle.select(16) dig() turtle.select(1)
  if full then return false, "the ender chest is full" end
  return true
end

-- what this job still needs before it can go on: nil when nothing is missing, else the reason
local function missing(fromHere)
  local fuel = turtle.getFuelLevel()
  local need = (JOB.fuel or 200) + (TOTAL - STATE.done) * (JOB.kind == "dig" and 2 or 1) + (fromHere or 0)
  if fuel ~= "unlimited" and fuel < need then return ("fuel: %d needed, %d in the tank"):format(need, fuel), "fuel" end
  if JOB.kind == "fill" or JOB.kind == "swap" then
    local left = TOTAL - STATE.done
    local have = count(JOB.block)
    if have == 0 and left > 0 then return ("out of %s: %d still to place"):format(JOB.block, left), "blocks" end
  end
  if (JOB.kind == "dig" or JOB.kind == "swap") and freeSlots() == 0 then
    local ok, why = dump()
    if not ok then return why, "room" end
  end
  return nil
end

-- waits where it stands (a safe spot) until supplied; says why in the fleet file
local function waitFor(why)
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
    for s = 1, 16 do
      local d = turtle.getItemDetail(s)
      if d and (d.name == "minecraft:coal" or d.name:find("coal_block", 1, true)) and turtle.getFuelLevel() ~= "unlimited" then
        turtle.select(s) turtle.refuel() turtle.select(1)
      end
    end
    local still = missing()
    if not still then log("supplied after " .. t .. " s: carrying on") status("working") return end
    why = still
  end
end

------------------------------------------------------------------ moving
local function go(x, y, z)
  while true do
    local ok, why, extra = lens.goTo(x, y, z, { say = function(t) status(t:find("^waiting") and "waiting" or "working", t) log(t) end })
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

local FACE = { north = 0, east = 1, south = 2, west = 3 }
local function faceTo(f)
  local p = lens.pose()
  local d = (f - p.f) % 4
  if d == 1 then turtle.turnRight() elseif d == 2 then turtle.turnRight() turtle.turnRight() elseif d == 3 then turtle.turnLeft() end
end
-- from my cell to the next job cell (next to me): dig it (dig jobs) or step into it
local function stepTo(c, dig)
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
    if has and dig then
      if d.name:find("computercraft:turtle", 1, true) then os.sleep(1)
      else
        local ok, why = digf()
        if not ok then return nil, ("could not dig %s at %d,%d,%d: %s"):format(d.name, c[1], c[2], c[3], tostring(why)) end
      end
    elseif has then
      return nil, d.name .. " stands in the way at " .. table.concat(c, ",")
    end
    if move() then return true end
    os.sleep(0.5)
  end
  return nil, "could not step into " .. table.concat(c, ",")
end

------------------------------------------------------------------ the job
local function history(how, why)
  local line = { turtle = os.getComputerID(), label = os.getComputerLabel(), job = name, kind = JOB.kind,
    area = JOB.box or (JOB.cells and ("cells " .. #CELLS)) or JOB.to, start = STATE.started, ["end"] = os.epoch("utc"),
    done = STATE.done, total = TOTAL, how = how, why = why, prog = VERSION }
  pcall(lens.call, "lensHistory", line)
end

local function cleanup()
  -- finished jobs: keep the newest few; a history line is written on the server before each goes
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

local function body()
  log(("%s %s: %d cells, at cell %d"):format(STATE.i > 1 and "carrying on with" or "start", name, TOTAL, STATE.i))
  status("working")
  local why = missing(TOTAL > 0 and 64 or 0)
  if why then waitFor(why) end
  -- walk to the first cell still to do (or the spot next to it, for dig jobs: the cell itself is solid)
  while STATE.i <= TOTAL do
    if stopAsked() then error("stopped on request", 0) end
    local c = CELLS[STATE.i]
    local p = lens.pose()
    local near = math.abs(c[1] - p.x) + math.abs(c[2] - p.y) + math.abs(c[3] - p.z)
    if JOB.kind == "walk" then
      local ok, w = go(c[1], c[2], c[3])
      if not ok then error(w, 0) end
    elseif JOB.kind == "dig" then
      if near > 1 then
        -- route to the air cell beside it that the last dig left, or any open neighbour
        local ok, w
        for _, d in ipairs({ { 0, 1, 0 }, { 1, 0, 0 }, { -1, 0, 0 }, { 0, 0, 1 }, { 0, 0, -1 }, { 0, -1, 0 } }) do
          ok, w = go(c[1] + d[1], c[2] + d[2], c[3] + d[3])
          if ok then break end
        end
        if not ok then error("no route to the job: " .. tostring(w), 0) end
      end
      if near ~= 0 then
        local ok, w = stepTo(c, true)
        if not ok then
          -- a refusal by the safety rules (a keep zone, a machine, water near...) leaves that cell and goes on
          log("left alone: " .. tostring(w))
          STATE.skipped = (STATE.skipped or 0) + 1
        end
      end
    elseif JOB.kind == "swap" then
      if near > 1 or p.y ~= c[2] + 1 or p.x ~= c[1] or p.z ~= c[3] then
        local ok, w = go(c[1], c[2] + 1, c[3])
        if not ok then error("no route above the floor cell: " .. tostring(w), 0) end
      end
      local has, d = turtle.inspectDown()
      if has and d.name == JOB.block and (JOB.meta == nil or d.metadata == JOB.meta) then
        -- already done
      elseif has and not lens.natural(d) then
        log(("left alone: %s at %s was placed by someone"):format(d.name, table.concat(c, ",")))
        STATE.skipped = (STATE.skipped or 0) + 1
      else
        local slot = slotOf(JOB.block)
        while not slot do
          waitFor(("out of %s: %d floor cells still to swap"):format(JOB.block, TOTAL - STATE.done))
          slot = slotOf(JOB.block)
        end
        local dug, why = true, nil
        if has then dug, why = turtle.digDown() end
        if not dug then
          log(("left alone at %s: %s"):format(table.concat(c, ","), tostring(why)))   -- torch, water, keep zone...
          STATE.skipped = (STATE.skipped or 0) + 1
        else
          turtle.select(slot)
          local placed = turtle.placeDown()
          turtle.select(1)
          if not placed then
            -- put back what came out, so no hole stays open
            for s = 1, 15 do local it = turtle.getItemDetail(s)
              if it and has and it.name == d.name then turtle.select(s) turtle.placeDown() break end end
            turtle.select(1)
            error("could not place " .. JOB.block .. " at " .. table.concat(c, ",") .. ": put the dug block back and stopped", 0)
          end
        end
      end
    elseif JOB.kind == "fill" then
      local above = { c[1], c[2] + 1, c[3] }
      if near > 1 or p.y ~= c[2] + 1 then
        local ok, w = go(above[1], above[2], above[3])
        if not ok then error("no route above the cell to fill: " .. tostring(w), 0) end
      end
      local has = turtle.inspectDown()
      if not has then
        local slot
        for s = 1, 15 do local d = turtle.getItemDetail(s) if d and d.name == JOB.block then slot = s break end end
        if not slot then waitFor(("out of %s: %d still to place"):format(JOB.block, TOTAL - STATE.done)) else
          turtle.select(slot)
          if not turtle.placeDown() then log("could not place at " .. table.concat(c, ",")) STATE.skipped = (STATE.skipped or 0) + 1 end
          turtle.select(1)
        end
      end
    end
    STATE.i = STATE.i + 1
    STATE.done = STATE.done + 1
    if STATE.done % 16 == 0 or STATE.i > TOTAL then
      writeTable("jobs/" .. name .. ".state", STATE)
      status("working")
      local w = missing()
      if w then waitFor(w) end
    end
  end
  if JOB.home then
    local ok, w = go(JOB.home[1], JOB.home[2], JOB.home[3])
    if not ok then error("job done but no route home: " .. tostring(w), 0) end
    if JOB.home[4] then faceTo(FACE[JOB.home[4]]) end
  end
  return ("%d of %d done, %d left alone"):format(STATE.done - (STATE.skipped or 0), TOTAL, STATE.skipped or 0)
end

local ok, result
parallel.waitForAny(function() ok, result = pcall(body) end, listener)
writeTable("jobs/" .. name .. ".state", STATE)
lens.routeDone()
if ok then
  log("finished: " .. tostring(result))
  status("done", result)
  history("finished", result)
  local f = fs.open("jobs/" .. name .. ".finished", "w") f.write(result) f.close()
  if fs.exists("jobs/current") then fs.delete("jobs/current") end
  cleanup()
  -- stay out of the way: make way when asked, until a new job is given
  lens.park(function() return fs.exists("jobs/current") end, log)
else
  -- stopped or broken: the log stays in full (up to the cap) until someone has looked; carry on after a restart
  log("STOPPED: " .. tostring(result))
  status("stuck", tostring(result))
  history("stopped", tostring(result))
  if tostring(result):find("stopped on request", 1, true) and fs.exists("jobs/current") then fs.delete("jobs/current") end
  -- a stopped turtle never blocks for good: it still makes way when asked
  lens.park(function() return fs.exists("jobs/restart") end, log)
end
return ok, result
