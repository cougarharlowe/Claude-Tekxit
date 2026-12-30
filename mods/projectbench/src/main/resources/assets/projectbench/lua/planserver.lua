-- planserver: lets turtles build straight from the plans shown in the world, and orders their
-- blocks from AE2. Run it on a computer next to a Projection Bench, with a wireless modem.
--
--   planserver               keep answering turtles ("build bench <plan>") until you stop it
--   planserver preview <plan>  check confirmed needs against stock and patterns without ordering
--   planserver order <plan> confirmed  order only verified needs, ignoring unchecked cells
--   planserver order <plan>  ask the depot (depot.lua next to AE2) to make what <plan> still needs, and show its answer
--   planserver need <plan>   just list what <plan> still needs
--
-- Turtles ask on rednet protocol "plan"; orders go to the depot on protocol "build".
-- It also answers the build board ("status": every shown plan, how far along, what is missing),
-- and turtles going to a waypoint ("marks": waypoints and no-dig zones). Before a turtle starts on a
-- plan it saves a snapshot, so "/pbplan undo <plan>" can put things back.

local args = { ... }
local pb = peripheral.find("projection_bench")
if not pb then error("No Projection Bench next to this computer", 0) end
local modem = peripheral.find("modem", function(_, m) return m.isWireless == nil or m.isWireless() end)
if not modem then error("No wireless or ender modem on this computer", 0) end
rednet.open(peripheral.getName(modem))

local function log(msg)
  local line = ("[day %d %s] %s"):format(os.day(), textutils.formatTime(os.time(), true), msg)
  print(line)
  local h = fs.open("planserver.log", "a"); h.writeLine(line); h.close()
end

local function needList(name, confirmed)
  local items, err
  if confirmed then
    if not pb.preview then return nil, "Update Project Bench for confirmed orders" end
    local result
    result, err = pb.preview(name)
    items = result and result.confirmed
  else
    items, err = pb.items(name)
  end
  if not items then return nil, err end
  local list, total = {}, 0
  for k, n in pairs(items) do
    local item, dmg = k:match("^(.-)@(%d+)$")
    list[#list + 1] = { name = item or k, damage = tonumber(dmg), count = n }
    total = total + n
  end
  table.sort(list, function(a, b) return a.count > b.count end)
  return list, total
end

-- Keep the quantities on this computer. The depot only needs the item IDs for a quote.
local function preview(name)
  if not pb.preview then print("Update Project Bench for order previews") return end
  local q, err = pb.preview(name)
  if not q then print(tostring(err)) return end
  local ids, total, unchecked = {}, 0, 0
  for id, n in pairs(q.confirmed) do ids[#ids + 1] = id; total = total + n end
  for id, n in pairs(q.unchecked) do
    if not q.confirmed[id] then ids[#ids + 1] = id end
    unchecked = unchecked + n
  end
  if (q.unidentified or 0) > 0 then
    print(("%d cells with unidentified parts, inspect manually"):format(q.unidentified))
  end
  if #ids == 0 then print("No item quantities to preview") return end
  table.sort(ids)
  local request = os.getComputerID() .. "-" .. os.epoch("utc")
  rednet.broadcast({type = "preview", job = name, request = request, ids = ids}, "build")
  local deadline, rows = os.clock() + 15, {}
  while os.clock() < deadline do
    local from, reply = rednet.receive("build", math.max(0, deadline - os.clock()))
    if not from then break end
    if type(reply) == "table" and reply.type == "previewed" and reply.request == request
       and reply.job == name and type(reply.rows) == "table" then
      rows = reply.rows
      print("Stock from depot " .. from)
      break
    end
  end
  if not next(rows) then print("No depot quote. Check depot.lua and modem.") end
  local craft, short, unknown = 0, 0, 0
  for _, id in ipairs(ids) do
    local n, row = q.confirmed[id] or 0, rows[id]
    print(("%s  need %d, unchecked %d"):format(id, n, q.unchecked[id] or 0))
    if type(row) == "table" and type(row.have) == "number" then
      local gap = math.max(0, n - row.have)
      local action = row.craftable and "would craft" or "short"
      print(("  stock %d, %s %d"):format(row.have, action, gap))
      if row.craftable then craft = craft + gap else short = short + gap end
    else
      print("  stock unknown")
      unknown = unknown + n
    end
  end
  print(("%d confirmed, %d unchecked"):format(total, unchecked))
  print(("Would craft %d, short %d, unknown %d"):format(craft, short, unknown))
  print("No order sent. To order confirmed items run")
  print("planserver order " .. name .. " confirmed")
end

local function order(name, wait, confirmed)
  local list, total = needList(name, confirmed)
  if not list then print("Can't: " .. tostring(total)) return end
  if #list == 0 then print(confirmed and "No confirmed shortages" or name .. " needs nothing more") return end
  rednet.broadcast({ type = "order", job = name, items = list }, "build")
  log(("ordered %d items (%d kinds) for %s"):format(total, #list, name))
  if not wait then return end
  local _, r = rednet.receive("build", 15)
  while r and not (type(r) == "table" and r.type == "ordered" and r.job == name) do
    _, r = rednet.receive("build", 15)
  end
  if not r then print("No answer from the depot (is depot.lua running next to AE2?)") return end
  print(("In stock: %d kinds. AE2 is crafting: %d kinds. Can't get: %d kinds."):format(r.stocked or 0, #(r.crafting or {}), #(r.missing or {})))
  for _, l in ipairs(r.crafting or {}) do print("  crafting " .. l) end
  for _, l in ipairs(r.missing or {}) do print("  MISSING " .. l) end
end

if args[1] == "preview" then
  preview(assert(args[2], "usage: planserver preview <plan>"))
  return
elseif args[1] == "order" then
  assert(args[2] and (not args[3] or args[3] == "confirmed") and not args[4], "usage: planserver order <plan> [confirmed]")
  order(args[2], true, args[3] == "confirmed")
  return
elseif args[1] == "need" then
  local list, total = needList(assert(args[2], "usage: planserver need <plan>"))
  if not list then print("Can't: " .. tostring(total)) return end
  for _, it in ipairs(list) do print(("%6d  %s@%s"):format(it.count, it.name, tostring(it.damage))) end
  print(("%d items in all"):format(total))
  return
end

local function zones()
  local out = {}
  for _, mk in ipairs(pb.marks() or {}) do
    if mk.kind == "zone" then out[#out + 1] = { name = mk.name, x0 = mk.x, y0 = mk.y, z0 = mk.z, x1 = mk.x1, y1 = mk.y1, z1 = mk.z1 } end
  end
  return out
end

local function status()
  local plans = {}
  for _, p in ipairs(pb.status() or {}) do
    local e = { name = p.name, x = p.x, y = p.y, z = p.z, watch = p.watch, finished = p.finished, progress = p.progress }
    local list = needList(p.name)
    if list then
      e.top = {}
      for i = 1, math.min(3, #list) do e.top[i] = list[i].count .. " " .. list[i].name:gsub("^.-:", "") end
    end
    plans[#plans + 1] = e
  end
  return plans
end

log("planserver ready")
while true do
  local from, m = rednet.receive("plan")
  if type(m) == "table" and m.type == "status" then
    rednet.send(from, { type = "status", plans = status() }, "plan")
  elseif type(m) == "table" and m.type == "marks" then
    rednet.send(from, { type = "marks", marks = pb.marks() or {} }, "plan")
  elseif type(m) == "table" and m.type == "get" and type(m.name) == "string" then
    local plan, err = pb.export(m.name)
    if plan then
      local items = pb.items(m.name) or {}
      local snap = pb.snapshot(m.name, "turtle" .. from)
      if snap then log("snapshot " .. snap .. " of " .. m.name .. " (undo: /pbplan undo " .. m.name .. ")") end
      rednet.send(from, { type = "plan", name = m.name, ok = true, plan = plan, items = items, zones = zones() }, "plan")
      log(("sent %s to turtle %d (%d x %d, %d kinds of block)"):format(m.name, from, plan.w, plan.d, #plan.palette))
      if plan.noItem and #plan.noItem > 0 then log("  no item places: " .. table.concat(plan.noItem, ", ") .. " (left alone)") end
    else
      rednet.send(from, { type = "plan", name = m.name, ok = false, error = err }, "plan")
      log(("turtle %d asked for %s: %s"):format(from, m.name, tostring(err)))
    end
  elseif type(m) == "table" and m.type == "order" and type(m.name) == "string" then
    order(m.name, false)
  end
end
