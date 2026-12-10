-- planserver: lets turtles build straight from the plans shown in the world, and orders their
-- blocks from AE2. Run it on a computer next to a Projection Bench, with a wireless modem.
--
--   planserver               keep answering turtles ("build bench <plan>") until you stop it
--   planserver order <plan>  ask the depot (depot.lua next to AE2) to make what <plan> still needs, and show its answer
--   planserver need <plan>   just list what <plan> still needs
--
-- Turtles ask on rednet protocol "plan"; orders go to the depot on protocol "build".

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

local function needList(name)
  local items, err = pb.items(name)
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

local function order(name, wait)
  local list, total = needList(name)
  if not list then print("Can't: " .. tostring(total)) return end
  if #list == 0 then print(name .. " needs nothing more") return end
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

if args[1] == "order" then
  order(assert(args[2], "usage: planserver order <plan>"), true)
  return
elseif args[1] == "need" then
  local list, total = needList(assert(args[2], "usage: planserver need <plan>"))
  if not list then print("Can't: " .. tostring(total)) return end
  for _, it in ipairs(list) do print(("%6d  %s@%s"):format(it.count, it.name, tostring(it.damage))) end
  print(("%d items in all"):format(total))
  return
end

log("planserver ready")
while true do
  local from, m = rednet.receive("plan")
  if type(m) == "table" and m.type == "get" and type(m.name) == "string" then
    local plan, err = pb.export(m.name)
    if plan then
      local items = pb.items(m.name) or {}
      rednet.send(from, { type = "plan", name = m.name, ok = true, plan = plan, items = items }, "plan")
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
