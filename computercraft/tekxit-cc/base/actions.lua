-- Named outputs the base computer can switch: plain redstone, one colour of a
-- bundled cable, or a short pulse. Names come from config.actions, e.g.
--   lava_gens = { type = "bundled", side = "back", color = "orange" }
--   refinery  = { type = "redstone", side = "left", invert = true }
-- `invert = true` means "on" = no signal (many machines run until powered).
-- Manual orders (from Claude, chat or the foreman) hold for a while so the
-- automatic rules don't flip them straight back.
local store = require("store")
local log = require("log")

local M = {}
local STATE_FILE = "state/actions.json"

function M.new(cfg)
  local self = { defs = cfg.actions or {}, holdMinutes = cfg.manualHoldMinutes or 60, state = {} }
  local saved = store.readJSON(STATE_FILE)
  if type(saved) == "table" then self.state = saved end
  return setmetatable(self, { __index = M })
end

local function colourValue(name)
  if type(name) == "number" then return name end
  local c = colors[name] or colours[name]
  if not c then error("unknown colour '" .. tostring(name) .. "'", 0) end
  return c
end

local function now() return os.epoch and os.epoch("utc") or 0 end

function M:apply(name)
  local def = self.defs[name]
  local st = self.state[name]
  if not def or not st then return end
  local signal = st.on
  if def.invert then signal = not signal end
  if def.type == "redstone" then
    redstone.setOutput(def.side, signal)
  elseif def.type == "bundled" then
    local c = colourValue(def.color)
    local cur = redstone.getBundledOutput(def.side)
    if signal then cur = colors.combine(cur, c) else cur = colors.subtract(cur, c) end
    redstone.setBundledOutput(def.side, cur)
  end
end

-- Put every output back the way it was saved (after a reboot or chunk reload).
function M:restore()
  for name in pairs(self.defs) do
    if self.state[name] then pcall(self.apply, self, name) end
  end
end

function M:save() store.writeJSON(STATE_FILE, self.state) end

function M:isHeld(name)
  local st = self.state[name]
  return st and st.holdUntil and st.holdUntil > now()
end

-- source: "rule" or "manual". Rules can't change a held output.
function M:set(name, on, source)
  local def = self.defs[name]
  if not def then return false, "unknown action '" .. tostring(name) .. "'" end
  if def.type == "pulse" then return false, "'" .. name .. "' is a pulse action; use pulse" end
  source = source or "manual"
  if source == "rule" and self:isHeld(name) then return false, "held by a manual order" end
  local st = self.state[name] or {}
  local changed = st.on ~= on
  st.on = on and true or false
  st.by = source
  st.at = now()
  if source == "manual" then st.holdUntil = now() + self.holdMinutes * 60000 else st.holdUntil = st.holdUntil end
  self.state[name] = st
  self:apply(name)
  self:save()
  if changed then log.info("action %s -> %s (%s)", name, on and "on" or "off", source) end
  return true, { name = name, on = st.on, holdUntil = st.holdUntil }
end

-- Release a manual hold so rules take over again.
function M:clear(name)
  local st = self.state[name]
  if not st then return false, "no state for '" .. tostring(name) .. "'" end
  st.holdUntil = nil
  self:save()
  return true, { name = name, released = true }
end

function M:pulse(name, count, interval)
  local def = self.defs[name]
  if not def then return false, "unknown action '" .. tostring(name) .. "'" end
  count = math.max(1, math.min(tonumber(count) or 1, def.maxPulses or 256))
  interval = interval or def.interval or 0.2
  for _ = 1, count do
    if def.color then
      local c = colourValue(def.color)
      redstone.setBundledOutput(def.side, colors.combine(redstone.getBundledOutput(def.side), c))
      sleep(interval)
      redstone.setBundledOutput(def.side, colors.subtract(redstone.getBundledOutput(def.side), c))
    else
      redstone.setOutput(def.side, true)
      sleep(interval)
      redstone.setOutput(def.side, false)
    end
    sleep(interval)
  end
  log.info("action %s pulsed %d", name, count)
  return true, { name = name, pulses = count }
end

function M:list()
  local out = {}
  for name, def in pairs(self.defs) do
    local st = self.state[name] or {}
    out[name] = { type = def.type, on = st.on, by = st.by, held = self:isHeld(name) or false,
      note = def.note }
  end
  return out
end

return M
