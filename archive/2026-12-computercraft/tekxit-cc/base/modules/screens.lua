-- Machine screens on the base computer (Turtle Lens 0.2, see lib/screens.lua).
-- Looks at the machines in config.screens.watch every `every` seconds and puts a one-line
-- summary of each in status.json (section "screens"). Every look also lands on the
-- add-on's live feed (world/turtlelens/live/), which is what Claude and the
-- Energy Control "Claude's View" card read.
-- Order kind "screen" (from Claude's inbox):
--   { op = "list" }                                  machines this computer can reach
--   { op = "view", name = "lens_link_0:north" }      one machine's screen
--   { op = "move", name, from, to, count }           slot to slot
--   { op = "put", name, bufferSlot, slot, count }    link buffer -> machine
--   { op = "take", name, slot, bufferSlot, count }   machine -> link buffer
--   { op = "button", name, id }
--   { op = "watch", name, seconds, everyTicks }
local screens = require("screens")
local M = { name = "screens" }

function M.init(ctx)
  ctx.state.screens = ctx.state.screens or {}
end

local OPS = {
  list = function() return true, screens.list() end,
  view = function(a) return screens.view(a.name) end,
  move = function(a) return screens.move(a.name, a.from, a.to, a.count) end,
  put = function(a) return screens.put(a.name, a.bufferSlot, a.slot, a.count) end,
  take = function(a) return screens.take(a.name, a.slot, a.bufferSlot, a.count) end,
  button = function(a) return screens.button(a.name, a.id) end,
  watch = function(a) return screens.watch(a.name, a.seconds, a.everyTicks) end,
}

M.handlers = {
  screen = function(ctx, a)
    local op = OPS[a.op or "view"]
    if not op then return false, "op must be list, view, move, put, take, button or watch" end
    if a.op ~= "list" and not a.name then return false, "name missing (see op = list)" end
    local res, err = op(a)
    if res == nil then return false, err end
    if res == true then return true, err end
    return true, res
  end,
}

function M.run(ctx)
  local cfg = ctx.cfg.screens or {}
  local every = cfg.every or 30
  while true do
    for _, name in ipairs(cfg.watch or {}) do
      local v, err = screens.view(name)
      ctx.state.screens[name] = v and screens.summary(v) or ("error: " .. tostring(err))
    end
    sleep(every)
  end
end

return M
