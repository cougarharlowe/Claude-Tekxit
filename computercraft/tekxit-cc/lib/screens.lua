-- Machine screens for the base computer, through the Turtle Lens add-on (0.2):
--   * Lens Link blocks (peripheral type "lens_link"), each touching one or more machines
--   * any machine Plethora wraps (it gains getScreen / screenMove / screenButton / screenWatch)
-- A "machine" here is a name: "<link peripheral>:<side>" for a link, or the Plethora peripheral name.
--   list()                       every machine this computer can see, { name = info }
--   view(name)                   the screen: { name, block, screen = { slots, bars, progress }, energy, tanks }
--   move(name, from, to, count)  slot to slot
--   put(name, bufferSlot, slot, count)   link buffer -> machine (links only)
--   take(name, slot, bufferSlot, count)  machine -> link buffer (links only)
--   button(name, id)
--   watch(name, seconds, everyTicks)     keep the live feed updated for a while
--   summary(view)                one line of text
local M = {}

local function split(name)
  local link, side = tostring(name):match("^(.-):(%a+)$")
  if link and peripheral.getType(link) == "lens_link" then return link, side end
  return nil
end

local function isPlethoraMachine(n)
  local ok, methods = pcall(peripheral.getMethods, n)
  if not ok or type(methods) ~= "table" then return false end
  for _, m in ipairs(methods) do if m == "getScreen" then return true end end
  return false
end

function M.list()
  local out = {}
  for _, n in ipairs(peripheral.getNames()) do
    if peripheral.getType(n) == "lens_link" then
      local ok, sides = pcall(peripheral.call, n, "sides")
      if ok and type(sides) == "table" then
        for side, info in pairs(sides) do
          if info.machine then out[n .. ":" .. side] = { via = "link", block = info.block, label = info.name } end
        end
      end
    elseif isPlethoraMachine(n) then
      out[n] = { via = "plethora", type = peripheral.getType(n) }
    end
  end
  return out
end

local function call(name, linkMethod, plethoraMethod, ...)
  local link, side = split(name)
  if link then
    local ok, a, b = pcall(peripheral.call, link, linkMethod, side, ...)
    if not ok then return nil, a end
    return a, b
  end
  if not plethoraMethod then return nil, "only a Lens Link can do that (use Plethora pushItems / pullItems instead)" end
  if not peripheral.isPresent(name) then return nil, "no machine called " .. tostring(name) end
  local ok, a, b = pcall(peripheral.call, name, plethoraMethod, ...)
  if not ok then return nil, a end
  return a, b
end

function M.view(name) return call(name, "view", "getScreen") end
function M.move(name, from, to, count) return call(name, "move", "screenMove", from, to, count) end
function M.put(name, bslot, slot, count) return call(name, "put", nil, bslot, slot, count) end
function M.take(name, slot, bslot, count) return call(name, "take", nil, slot, bslot, count) end
function M.button(name, id) return call(name, "button", "screenButton", id) end
function M.watch(name, seconds, every) return call(name, "watch", "screenWatch", seconds, every) end

function M.summary(v)
  if type(v) ~= "table" then return tostring(v) end
  local parts = { (v.name or v.block or "?") .. " @ " .. tostring(v.x) .. "," .. tostring(v.y) .. "," .. tostring(v.z) }
  local s = v.screen
  if type(s) == "table" and s.open then
    if s.progress then parts[#parts + 1] = s.progress .. "%" end
    local shown = 0
    for _, slot in pairs(s.slots or {}) do
      if slot.item and shown < 4 then
        parts[#parts + 1] = (slot.label or slot.item) .. " x" .. tostring(slot.count)
        shown = shown + 1
      end
    end
  elseif type(s) == "table" then
    parts[#parts + 1] = "no screen"
  end
  if type(v.energy) == "table" then parts[#parts + 1] = tostring(v.energy.stored) .. " FE" end
  return table.concat(parts, " | ")
end

return M
