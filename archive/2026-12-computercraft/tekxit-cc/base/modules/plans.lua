-- World plans (Project Bench 0.7): Claude's plans shown as ghosts at their real x y z.
-- Needs a Projection Bench next to this computer or on its wired network (peripheral type
-- "projection_bench"). The plan files themselves live on the server in world/projectbench/plans/.
-- Every `every` seconds the shown plans (or the ones in config.plans.watch) get a progress check,
-- which lands in status.json under "plans": done / total / percent / missing / wrong / extra.
-- Order kind "plan" (from Claude's inbox):
--   { op = "list" }                                     every plan, where it is, shown or not
--   { op = "info", name = "turtle-dock" }
--   { op = "show", name = "turtle-dock", y = 76 }       y optional: show that layer (world height)
--   { op = "hide", name = "turtle-dock" }
--   { op = "layers", name, mode = "all"|"single"|"below", y }
--   { op = "progress", name, y }                        y optional: only that layer
--   { op = "todo", name, limit = 64, y, kinds = "missing,wrong" }   blocks still to do
--   { op = "project", name }                            the bench's own hologram shows the plan
--   { op = "reload" }                                   read the plans folder again now
local M = { name = "plans" }

local function benchName(ctx)
  local want = (ctx.cfg.plans or {}).peripheral
  if want then
    if peripheral.isPresent(want) and peripheral.getType(want) == "projection_bench" then return want end
    return nil, "no Projection Bench called " .. want
  end
  for _, n in ipairs(peripheral.getNames()) do
    if peripheral.getType(n) == "projection_bench" then return n end
  end
  return nil, "no Projection Bench next to this computer or on its network"
end

-- Call the bench; errors from the mod ("No world plan called x") come back as nil, reason.
local function call(ctx, method, ...)
  local name, err = benchName(ctx)
  if not name then return nil, err end
  local ok, res = pcall(peripheral.call, name, method, ...)
  if not ok then return nil, (tostring(res):gsub("^[^:]*:%d+: ", "")) end
  return res
end
M.call = call

-- The mod hands back 1-based maps; make them plain lists.
local function list(t)
  local out = {}
  if type(t) ~= "table" then return out end
  local i = 1
  while t[i] ~= nil do out[i] = t[i]; i = i + 1 end
  return out
end

local function summary(p, prog)
  local s = { shown = p.shown, layers = p.layers, layerY = p.layerY,
    at = { p.x, p.y, p.z }, to = { p.x2, p.y2, p.z2 } }
  if prog then
    for _, k in ipairs({ "done", "total", "percent", "missing", "wrong", "facing", "extra", "unloaded" }) do
      s[k] = prog[k]
    end
  end
  return s
end

local OPS = {
  list = function(ctx) local r, e = call(ctx, "plans"); if r == nil then return nil, e end; return list(r) end,
  info = function(ctx, a) return call(ctx, "info", a.name) end,
  show = function(ctx, a) return call(ctx, "show", a.name, a.y) end,
  hide = function(ctx, a) return call(ctx, "hide", a.name) end,
  layers = function(ctx, a)
    if not a.mode then return nil, "mode missing: all, single or below" end
    return call(ctx, "layers", a.name, a.mode, a.y)
  end,
  progress = function(ctx, a) return call(ctx, "progress", a.name, a.y) end,
  todo = function(ctx, a)
    local r, e = call(ctx, "todo", a.name, a.limit or 64, a.y, a.kinds)
    if r == nil then return nil, e end
    r.todo = list(r.todo)
    return r
  end,
  project = function(ctx, a) return call(ctx, "project", a.name) end,
  reload = function(ctx) return call(ctx, "reload") end,
}

function M.init(ctx)
  ctx.state.plans = ctx.state.plans or {}
end

M.handlers = {
  plan = function(ctx, a)
    a = a or {}
    local op = OPS[a.op or "list"]
    if not op then return false, "op must be list, info, show, hide, layers, progress, todo, project or reload" end
    if a.op ~= "list" and a.op ~= "reload" and a.op ~= nil and not a.name then
      return false, "name missing (see op = list)"
    end
    local res, err = op(ctx, a)
    if res == nil then return false, err end
    if a.name and (a.op == "show" or a.op == "hide" or a.op == "layers") and type(res) == "table" then
      ctx.state.plans[res.name or a.name] = summary(res, nil)
    end
    return true, res
  end,
}

-- One pass: progress of each shown (or watched) plan into ctx.state.plans.
function M.refresh(ctx)
  local cfg = ctx.cfg.plans or {}
  local all, err = call(ctx, "plans")
  if all == nil then
    ctx.state.plans = { error = err }
    return
  end
  local watch = {}
  for _, n in ipairs(cfg.watch or {}) do watch[n] = true end
  local out = {}
  for _, p in ipairs(list(all)) do
    if p.shown or watch[p.name] then
      local prog, perr = call(ctx, "progress", p.name)
      out[p.name] = summary(p, prog)
      if not prog then out[p.name].error = perr end
    else
      out[p.name] = summary(p, nil)
    end
  end
  ctx.state.plans = out
end

function M.run(ctx)
  local every = (ctx.cfg.plans or {}).every or 60
  while true do
    M.refresh(ctx)
    sleep(every)
  end
end

return M
