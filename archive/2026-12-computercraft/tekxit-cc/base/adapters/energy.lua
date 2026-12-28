-- Anything with getEnergyStored / getMaxEnergyStored (Draconic energy core pylon,
-- many RF blocks through Plethora). Plethora also exposes getMetadata().energy.
local A = require("adapters.util")
return {
  name = "energy",
  detect = function(ptype, m)
    return (m.getEnergyStored and (m.getMaxEnergyStored or m.getEnergyCapacity)) and true or false
  end,
  read = function(p)
    local amount = A.try(p, "getEnergyStored")
    local capacity = A.try(p, "getMaxEnergyStored") or A.try(p, "getEnergyCapacity")
    return { energy = amount, capacity = capacity, pct = A.pct(amount, capacity),
      transfer = A.try(p, "getTransferPerTick") }
  end,
}
