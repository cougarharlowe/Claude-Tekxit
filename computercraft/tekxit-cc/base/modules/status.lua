-- Reads every attached peripheral through an adapter and writes status.json,
-- history.csv and the alert list. Also measures server TPS.
local registry = require("adapters.registry")
local M = { name = "status" }

local cache = {} -- peripheral name -> { ptype, adapter }

local function aliasFor(ctx, name) return ctx.cfg.labels[name] or name end

local function refresh(ctx)
  local ignore = {}
  for _, n in ipairs(ctx.cfg.status.ignore or {}) do ignore[n] = true end
  local seen = {}
  for _, name in ipairs(peripheral.getNames()) do
    local ptype = peripheral.getType(name)
    if not ignore[name] and ptype ~= "modem" and ptype ~= "monitor" and ptype ~= "speaker" then
      local c = cache[name]
      if not c or c.ptype ~= ptype then
        c = { ptype = ptype, adapter = registry.find(ptype, registry.methodSet(name)) }
        cache[name] = c
      end
      local alias = aliasFor(ctx, name)
      seen[alias] = true
      local entry = { name = name, type = ptype, adapter = c.adapter and c.adapter.name or nil, t = ctx.now() }
      if c.adapter then
        local p = peripheral.wrap(name)
        local ok, data = pcall(c.adapter.read, p)
        if ok then entry.data = data else entry.error = tostring(data) end
      end
      ctx.state.readings[alias] = entry
    end
  end
  for alias in pairs(ctx.state.readings) do
    if not seen[alias] then ctx.state.readings[alias] = nil end
  end
end

local function checkAlerts(ctx)
  local list = {}
  for _, a in ipairs(ctx.cfg.alerts or {}) do
    local v = ctx.get(a.value)
    if type(v) == "number" then
      if (a.below and v < a.below) or (a.above and v > a.above) then
        list[#list + 1] = { level = a.level or "warn", msg = a.msg or (a.value .. " = " .. v), value = v, t = ctx.now() }
      end
    elseif a.missing and v == nil then
      list[#list + 1] = { level = "warn", msg = a.msg or (a.value .. " missing"), t = ctx.now() }
    end
  end
  for _, prob in pairs(ctx.state.problems) do
    list[#list + 1] = { level = "warn", msg = prob.msg, t = prob.t }
  end
  -- keep crash alerts from the last 10 minutes
  for _, old in ipairs(ctx.state.alerts) do
    if old.level == "error" and ctx.now() - (old.t or 0) < 600000 then list[#list + 1] = old end
  end
  ctx.state.alerts = list
end

local function writeStatus(ctx)
  local s = ctx.state
  ctx.store.writeJSON(ctx.cfg.status.file, {
    computer = os.getComputerID(), label = os.getComputerLabel(), t = ctx.now(),
    started = s.started, tps = s.tps, readings = s.readings, alerts = s.alerts,
    actions = ctx.actions:list(), fleet = s.fleet, problems = s.problems,
    ae2 = s.ae2, deliveries = s.deliveries, screens = s.screens, plans = s.plans,
  }, true)
end

local function writeHistory(ctx)
  local h = ctx.cfg.history
  if not h.metrics or #h.metrics == 0 then return end
  if not fs.exists(h.file) then
    ctx.store.appendLine(h.file, "t," .. table.concat(h.metrics, ","))
  end
  local row = { tostring(ctx.now()) }
  for _, m in ipairs(h.metrics) do
    local v = ctx.get(m)
    row[#row + 1] = type(v) == "number" and tostring(v) or ""
  end
  ctx.store.appendLine(h.file, table.concat(row, ","))
  ctx.store.trimLines(h.file, h.keep + 1)
end

-- Count game ticks in ~5 real seconds using 1-tick timers.
local function measureTps(ctx)
  local start = ctx.now()
  local ticks = 0
  local timer = os.startTimer(0.05)
  while ctx.now() - start < 5000 do
    local _, id = os.pullEvent("timer")
    if id == timer then ticks = ticks + 1; timer = os.startTimer(0.05) end
  end
  local secs = (ctx.now() - start) / 1000
  ctx.state.tps = math.floor(math.min(20, ticks / secs) * 10 + 0.5) / 10
end

function M.run(ctx)
  local lastHistory, lastTps = 0, 0
  while true do
    refresh(ctx)
    local tpsEvery = ctx.cfg.status.tpsEvery or 0
    if tpsEvery > 0 and ctx.now() - lastTps >= tpsEvery * 1000 then
      measureTps(ctx); lastTps = ctx.now()
    end
    checkAlerts(ctx)
    writeStatus(ctx)
    if ctx.now() - lastHistory >= ctx.cfg.history.interval * 1000 then
      writeHistory(ctx); lastHistory = ctx.now()
    end
    sleep(ctx.cfg.status.interval)
  end
end

M.handlers = {
  status = function(ctx, args)
    if args and args.refresh then refresh(ctx); checkAlerts(ctx); writeStatus(ctx) end
    return true, { readings = ctx.state.readings, alerts = ctx.state.alerts, tps = ctx.state.tps,
      actions = ctx.actions:list(), fleet = ctx.state.fleet }
  end,
  -- Machine control through an adapter's control table:
  --   { kind = "reactor", args = { target = "reactor", op = "setRods", value = 40 } }
  reactor = function(ctx, args)
    local alias = args.target
    local r = ctx.state.readings[alias]
    local name = r and r.name or alias
    local c = cache[name]
    if not c or not c.adapter or not c.adapter.control then return false, "no controllable machine '" .. tostring(alias) .. "'" end
    local fn = c.adapter.control[args.op]
    if not fn then return false, "unknown op '" .. tostring(args.op) .. "' for " .. c.adapter.name end
    local ok, res = pcall(fn, peripheral.wrap(name), args.value)
    if not ok then return false, tostring(res) end
    ctx.log.info("control %s.%s(%s)", alias, args.op, tostring(args.value))
    return true, res
  end,
}

-- exposed for tests
M._refresh, M._checkAlerts, M._writeStatus = refresh, checkAlerts, writeStatus
return M
