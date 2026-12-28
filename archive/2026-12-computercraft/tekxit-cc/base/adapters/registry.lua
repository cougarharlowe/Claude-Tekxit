-- Adapters turn a peripheral into a plain table of readings.
-- Each adapter: { name, detect(ptype, methods) -> bool, read(p) -> table }
-- `methods` is a set { methodName = true }. The first adapter that detects wins,
-- so specific adapters come before generic ones. Add a new file here and list it
-- below to support another machine.
local M = {}

M.list = {
  require("adapters.info_panel"),
  require("adapters.extreme_reactor"),
  require("adapters.extreme_turbine"),
  require("adapters.draconic_reactor"),
  require("adapters.flux_gate"),
  require("adapters.ae2_plethora"),
  require("adapters.energy"),
  require("adapters.fluid"),
  require("adapters.inventory"),
}


local util = require("adapters.util")
M.try = util.try
M.pct = util.pct

function M.methodSet(name)
  local set = {}
  local ok, methods = pcall(peripheral.getMethods, name)
  if ok and methods then for _, m in ipairs(methods) do set[m] = true end end
  return set
end

function M.find(ptype, methods)
  for _, a in ipairs(M.list) do
    local ok, yes = pcall(a.detect, ptype, methods)
    if ok and yes then return a end
  end
  return nil
end

return M
