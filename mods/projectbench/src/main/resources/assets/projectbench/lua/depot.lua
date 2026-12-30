-- depot.lua: sends building turtles the blocks they ask for, straight out of the ME system. Needs Plethora.
-- Setup (one computer next to your ME system):
--   * a wired modem on an ME Interface (or any AE2 block with a network connection) and a wired modem on the
--     "supply" ender chest (same colours as the chest in the turtles' slot 16), all on one cable;
--   * a wireless or ender modem on the computer, to hear the turtles.
-- "planserver preview <plan>" only reads stock and pattern availability.
-- Orders: a turtle starting "build bench <plan>", or "planserver order <plan>", sends the whole list a plan
--   still needs; the depot has AE2 craft whatever it is short of (always, "craft" or not) and answers
--   with what is in stock, what is being crafted and what it can't get.
-- Usage: depot [craft] [chest]   "craft" also starts AE2 crafting jobs for blocks the system has too few of;
--        chest = the supply chest's peripheral name, if it is not found by itself (see "peripherals").
-- Everything the turtles report is printed here and appended to depot.log (one line per event).
--
-- Docking stations: a turtle at its dock asks for its task's kit ("need" with dock = true); the depot
-- sends it into that dock's loader chest (the chest above the turtle). docks.txt on this computer says
-- which loader chest belongs to which turtle, one per line:  <turtle id> <peripheral name of its loader>
-- e.g. "904 minecraft:chest_3" (wired modem on the loader) or "904 bottom" (the loader touches this computer).
-- Without an ME system, "depot stock <name>" sends from a plain chest instead (Plethora), for testing.

local allowCraft, chestArg, stockName = false, nil, nil
local argv = {...}
for i, a in ipairs(argv) do
  if a == "craft" then allowCraft = true
  elseif a == "stock" then stockName = argv[i + 1]
  elseif argv[i - 1] ~= "stock" then chestArg = a end
end
local LOG = "depot.log"
local function log(msg)
  local line = string.format("[day %d %s] %s", os.day(), textutils.formatTime(os.time(), true), msg)
  print(line)
  local h = fs.open(LOG, "a"); h.writeLine(line); h.close()
end

local me, meName, chestName
for _, name in ipairs(peripheral.getNames()) do
  local p = peripheral.wrap(name)
  if p.findItem and not me then me, meName = p, name end
  if (name == chestArg or not chestArg and peripheral.getType(name):find("ender")) and p.list then chestName = name end
end
local stock = stockName and peripheral.wrap(stockName)
assert(me or stock, "no ME block found on the network (needs Plethora and a wired modem on an ME Interface)")
meName = meName or ("stock chest " .. stockName)
-- docks.txt: turtle id -> its loader chest
local docks = {}
if fs.exists("docks.txt") then
  local h = fs.open("docks.txt", "r")
  for line in h.readAll():gmatch("[^\r\n]+") do
    local id, name = line:match("^%s*(%d+)%s+(%S+)")
    if id then docks[tonumber(id)] = name end
  end
  h.close()
end
local nDocks = 0
for _ in pairs(docks) do nDocks = nDocks + 1 end
assert(chestName or nDocks > 0, "no supply ender chest and no docks.txt: nowhere to send items")
local wireless = peripheral.find("modem", function(_, m) return m.isWireless() end)
assert(wireless, "no wireless or ender modem on this computer")
rednet.open(peripheral.getName(wireless))
log("depot ready: ME " .. meName .. ", supply chest " .. tostring(chestName) .. ", " .. nDocks .. " dock(s)" .. (allowCraft and ", crafting on" or ""))

local function send(it, target)
  target = target or chestName
  local id = it.damage and (it.name .. "@" .. it.damage) or it.name
  local sent = 0
  if not me then
    -- plain stock chest (Plethora): push matching stacks across
    for slot, st in pairs(stock.list()) do
      if sent >= it.count then break end
      if st.name == it.name and (it.damage == nil or st.damage == it.damage) then
        sent = sent + (stock.pushItems(target, slot, it.count - sent) or 0)
      end
    end
    return sent, id
  end
  local ref = me.findItem(id)
  if ref then
    while sent < it.count do
      local n = ref.export(target, it.count - sent)
      if not n or n == 0 then break end
      sent = sent + n
    end
  end
  if sent < it.count and allowCraft and ref then
    local meta = ref.getMetadata()
    if meta.isCraftable then ref.craft(it.count - sent); log("  crafting " .. (it.count - sent) .. " x " .. id) end
  end
  return sent, id
end

-- This path never calls craft, export or pushItems. A failed lookup remains unknown.
local function preview(from, m)
  if type(m.ids) ~= "table" or type(m.request) ~= "string" then return end
  local rows, counts = {}, {}
  local available = me or pcall(function()
    for _, stack in pairs(stock.list()) do
      local key = stack.name .. "@" .. (stack.damage or 0)
      counts[key] = (counts[key] or 0) + stack.count
    end
  end)
  for _, id in ipairs(m.ids) do
    if type(id) == "string" and available then
      local ok, row = pcall(function()
        if not me then return {have = counts[id] or 0, craftable = false} end
        local ref = me.findItem(id)
        if not ref then return {have = 0, craftable = false} end
        local meta = ref.getMetadata()
        if meta and type(meta.count) == "number" then
          return {have = meta.count, craftable = meta.isCraftable == true}
        end
      end)
      if ok then rows[id] = row end
    end
  end
  rednet.send(from, {type = "previewed", job = m.job, request = m.request, rows = rows}, "build")
end

local function order(from, m)
  local crafting, missing, stocked = {}, {}, 0
  for _, it in ipairs(m.items or {}) do
    local id = it.damage and (it.name .. "@" .. it.damage) or it.name
    local ref = me and me.findItem(id)
    local meta = ref and ref.getMetadata() or nil
    local have = meta and meta.count or 0
    local short = (it.count or 0) - have
    if short <= 0 then
      stocked = stocked + 1
    elseif meta and meta.isCraftable then
      local ok, err = pcall(ref.craft, short)
      if ok then crafting[#crafting + 1] = short .. " x " .. id
      else missing[#missing + 1] = short .. " x " .. id .. " (craft failed: " .. tostring(err) .. ")" end
    else
      missing[#missing + 1] = short .. " x " .. id .. (ref and " (no pattern)" or " (none in the system, no pattern)")
    end
  end
  log(string.format("order for %s from %d: %d in stock, crafting %d, short %d", tostring(m.job), from, stocked, #crafting, #missing))
  for _, l in ipairs(crafting) do log("  crafting " .. l) end
  for _, l in ipairs(missing) do log("  SHORT " .. l) end
  rednet.send(from, {type = "ordered", job = m.job, stocked = stocked, crafting = crafting, missing = missing}, "build")
end

while true do
  local from, m = rednet.receive("build")
  if type(m) == "table" then
    if m.type == "preview" then
      preview(from, m)
    elseif m.type == "order" then
      order(from, m)
    elseif m.type == "ordered" or m.type == "previewed" then
      -- another depot's answer: nothing to do
    elseif m.type == "need" then
      local short = {}
      local target = m.dock and docks[from] or chestName
      if m.dock and not docks[from] then log("turtle " .. from .. " asked at its dock, but docks.txt has no loader for it") end
      for _, it in ipairs(m.items or {}) do
        local sent, id = 0, it.damage and (it.name .. "@" .. it.damage) or it.name
        if target then sent, id = send(it, target) end
        if sent < it.count then short[#short + 1] = (it.count - sent) .. " x " .. id end
      end
      log(string.format("turtle %d (%s) asked for %d kinds%s; %s", from, tostring(m.job), #(m.items or {}),
        m.dock and (" at its dock (" .. tostring(target) .. ")") or "",
        #short == 0 and "all sent" or ("SHORT: " .. table.concat(short, ", "))))
    else
      log(string.format("turtle %d (%s) %s at %s,%s,%s fuel %s placed %s%s%s", from, tostring(m.job), tostring(m.type),
        tostring(m.x), tostring(m.y), tostring(m.z), tostring(m.fuel), tostring(m.placed),
        m.layer and (" layer y" .. m.layer) or "", m.reason and (" - " .. m.reason) or ""))
    end
  end
end
