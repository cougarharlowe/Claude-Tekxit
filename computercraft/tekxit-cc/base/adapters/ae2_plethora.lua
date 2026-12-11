-- AE2 network through Plethora (wired modem on any AE2 block).
-- Summary only: full item lists are big, so the ae2 module reads watched items itself.
local A = require("adapters.util")
return {
  name = "ae2",
  detect = function(ptype, m) return m.listAvailableItems and m.findItem end,
  read = function(p)
    local d = {
      energy = A.try(p, "getNetworkEnergyStored"),
      energyUse = A.try(p, "getNetworkEnergyUsage"),
    }
    local cpus = A.try(p, "getCraftingCPUs")
    if type(cpus) == "table" then
      d.cpus = #cpus
      local busy = 0
      for _, c in ipairs(cpus) do if type(c) == "table" and c.busy then busy = busy + 1 end end
      d.cpusBusy = busy
    end
    return d
  end,
}
