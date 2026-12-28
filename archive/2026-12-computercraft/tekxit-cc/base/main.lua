-- Base computer: loads the modules named in config and runs them side by side.
-- Each module (base/modules/<name>.lua) returns:
--   { name, init(ctx)?, run(ctx)?, handlers = { kind = function(ctx, args, req) -> ok, result, output }? }
-- run() is a loop; if it crashes it is logged and restarted after 5 seconds,
-- so one broken module never stops the others.
package.path = "lib/?.lua;base/?.lua;" .. package.path

local store = require("store")
local log = require("log")
local json = require("json")

local cfg = store.loadConfig("base/config.default.lua", "config.lua")
log.setup("logs/base.log", 64 * 1024, cfg.echoLog)
log.verbose = cfg.verboseLog

local ctx = {
  cfg = cfg, log = log, store = store, json = json,
  shell = shell, -- the shell API only exists in the program's environment
  state = { readings = {}, alerts = {}, fleet = {}, problems = {}, started = log.now() },
  handlers = {},
  modules = {},
}

function ctx.now() return log.now() end

-- Read a value by path: "<alias>.<field>.<sub>" from the latest readings,
-- or a top-level state value such as "tps".
function ctx.get(path)
  local parts = {}
  for p in tostring(path):gmatch("[^%.]+") do parts[#parts + 1] = p end
  local node
  local r = ctx.state.readings[parts[1]]
  if r then node = r.data else node = ctx.state[parts[1]] end
  for i = 2, #parts do
    if type(node) ~= "table" then return nil end
    node = node[parts[i]] or node[tonumber(parts[i]) or parts[i]]
  end
  return node
end

local Actions = require("actions")
ctx.actions = Actions.new(cfg)
ctx.actions:restore()

for _, name in ipairs(cfg.modules) do
  local ok, mod = pcall(require, "modules." .. name)
  if not ok then
    log.error("module %s failed to load: %s", name, tostring(mod))
  else
    ctx.modules[name] = mod
    for kind, fn in pairs(mod.handlers or {}) do ctx.handlers[kind] = fn end
    if mod.init then
      local okInit, err = pcall(mod.init, ctx)
      if not okInit then log.error("module %s init: %s", name, tostring(err)) end
    end
  end
end

local loops = {}
for _, name in ipairs(cfg.modules) do
  local mod = ctx.modules[name]
  if mod and mod.run then
    loops[#loops + 1] = function()
      while true do
        local ok, err = pcall(mod.run, ctx)
        if not ok then
          log.error("module %s crashed: %s", name, tostring(err))
          ctx.state.alerts[#ctx.state.alerts + 1] = { level = "error", msg = "module " .. name .. " crashed: " .. tostring(err), t = ctx.now() }
        else
          log.warn("module %s returned; restarting", name)
        end
        sleep(5)
      end
    end
  end
end

log.info("base computer %d (%s) started with %d modules", os.getComputerID(), tostring(os.getComputerLabel()), #loops)
print("Tekxit base running. Logs: logs/base.log")
local unpack = table.unpack or unpack
parallel.waitForAll(unpack(loops))
