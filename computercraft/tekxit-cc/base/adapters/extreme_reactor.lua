-- Extreme Reactors 0.4.5 Reactor Computer Port.
local A = require("adapters.util")
return {
  name = "extreme_reactor",
  detect = function(ptype, m) return m.getFuelAmount and m.getControlRodLevel end,
  read = function(p)
    local d = {
      active = A.try(p, "getActive"),
      energy = A.try(p, "getEnergyStored"),
      capacity = A.try(p, "getEnergyCapacity") or 10000000,
      rfPerTick = A.try(p, "getEnergyProducedLastTick"),
      fuel = A.try(p, "getFuelAmount"),
      fuelMax = A.try(p, "getFuelAmountMax"),
      waste = A.try(p, "getWasteAmount"),
      fuelTemp = A.try(p, "getFuelTemperature"),
      casingTemp = A.try(p, "getCasingTemperature"),
      rods = A.try(p, "getNumberOfControlRods"),
      rodLevel = A.try(p, "getControlRodLevel", 0),
      activelyCooled = A.try(p, "isActivelyCooled"),
    }
    d.pct = A.pct(d.energy, d.capacity)
    d.fuelPct = A.pct(d.fuel, d.fuelMax)
    return d
  end,
  -- Control helpers used by rules/remote ("reactor" handler in the status module).
  control = {
    setActive = function(p, on) return p.setActive(on and true or false) end,
    setRods = function(p, level) return p.setAllControlRodLevels(math.max(0, math.min(100, level))) end,
  },
}
