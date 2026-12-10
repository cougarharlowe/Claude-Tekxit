-- Extreme Reactors Turbine Computer Port.
local A = require("adapters.util")
return {
  name = "extreme_turbine",
  detect = function(ptype, m) return m.getRotorSpeed and m.getInductorEngaged end,
  read = function(p)
    local d = {
      active = A.try(p, "getActive"),
      rpm = A.try(p, "getRotorSpeed"),
      inductor = A.try(p, "getInductorEngaged"),
      rfPerTick = A.try(p, "getEnergyProducedLastTick"),
      energy = A.try(p, "getEnergyStored"),
      capacity = A.try(p, "getEnergyCapacity") or 1000000,
      flow = A.try(p, "getFluidFlowRate"),
      flowMax = A.try(p, "getFluidFlowRateMax"),
    }
    d.pct = A.pct(d.energy, d.capacity)
    return d
  end,
  control = {
    setActive = function(p, on) return p.setActive(on and true or false) end,
    setInductor = function(p, on) return p.setInductorEngaged(on and true or false) end,
    setFlow = function(p, mb) return p.setFluidFlowRateMax(mb) end,
  },
}
