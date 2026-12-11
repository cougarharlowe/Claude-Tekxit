-- Draconic Evolution 2.3 reactor (via a Reactor Stabilizer or Injector).
-- getReactorInfo() returns temperature, field strength, saturation, fuel conversion, status.
local A = require("adapters.util")
return {
  name = "draconic_reactor",
  detect = function(ptype, m) return m.getReactorInfo ~= nil end,
  read = function(p)
    local info = A.try(p, "getReactorInfo") or {}
    local d = {}
    for k, v in pairs(info) do d[k] = v end
    d.fieldPct = A.pct(info.fieldStrength, info.maxFieldStrength)
    d.saturationPct = A.pct(info.energySaturation, info.maxEnergySaturation)
    d.fuelPct = A.pct(info.fuelConversion, info.maxFuelConversion)
    return d
  end,
  control = {
    charge = function(p) return p.chargeReactor() end,
    activate = function(p) return p.activateReactor() end,
    stop = function(p) return p.stopReactor() end,
    setFailSafe = function(p, on) return p.setFailSafe(on and true or false) end,
  },
}
