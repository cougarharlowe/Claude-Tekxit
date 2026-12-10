-- depot.lua: sends building turtles the blocks they ask for, straight out of the ME system. Needs Plethora.
-- Setup (one computer next to your ME system):
--   * a wired modem on an ME Interface (or any AE2 block with a network connection) and a wired modem on the
--     "supply" ender chest (same colours as the chest in the turtles' slot 16), all on one cable;
--   * a wireless or ender modem on the computer, to hear the turtles.
-- Orders: a turtle starting "build bench <plan>", or "planserver order <plan>", sends the whole list a plan
--   still needs; the depot has AE2 craft whatever it is short of (always, "craft" or not) and answers
--   with what is in stock, what is being crafted and what it can't get.
-- Usage: depot [craft] [chest]   "craft" also starts AE2 crafting jobs for blocks the system has too few of;
--        chest = the supply chest's peripheral name, if it is not found by itself (see "peripherals").
-- Everything the turtles report is printed here and appended to depot.log (one line per event).

local allowCraft, chestArg = false, nil
for _, a in ipairs({...}) do if a == "craft" then allowCraft = true else chestArg = a end end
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
assert(me, "no ME block found on the network (needs Plethora and a wired modem on an ME Interface)")
assert(chestName, "no ender chest found on the network (put a wired modem on the supply ender chest)")
local wireless = peripheral.find("modem", function(_, m) return m.isWireless() end)
assert(wireless, "no wireless or ender modem on this computer")
rednet.open(peripheral.getName(wireless))
log("depot ready: ME " .. meName .. ", supply chest " .. chestName .. (allowCraft and ", crafting on" or ""))

local function send(it)
  local id = it.damage and (it.name .. "@" .. it.damage) or it.name
  local ref = me.findItem(id)
  local sent = 0
  if ref then
    while sent < it.count do
      local n = ref.export(chestName, it.count - sent)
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

local function order(from, m)
  local crafting, missing, stocked = {}, {}, 0
  for _, it in ipairs(m.items or {}) do
    local id = it.damage and (it.name .. "@" .. it.damage) or it.name
    local ref = me.findItem(id)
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
    if m.type == "order" then
      order(from, m)
    elseif m.type == "ordered" then
      -- another depot's answer: nothing to do
    elseif m.type == "need" then
      local short = {}
      for _, it in ipairs(m.items or {}) do
        local sent, id = send(it)
        if sent < it.count then short[#short + 1] = (it.count - sent) .. " x " .. id end
      end
      log(string.format("turtle %d (%s) asked for %d kinds; %s", from, tostring(m.job), #(m.items or {}),
        #short == 0 and "all sent" or ("SHORT: " .. table.concat(short, ", "))))
    else
      log(string.format("turtle %d (%s) %s at %s,%s,%s fuel %s placed %s%s%s", from, tostring(m.job), tostring(m.type),
        tostring(m.x), tostring(m.y), tostring(m.z), tostring(m.fuel), tostring(m.placed),
        m.layer and (" layer y" .. m.layer) or "", m.reason and (" - " .. m.reason) or ""))
    end
  end
end
