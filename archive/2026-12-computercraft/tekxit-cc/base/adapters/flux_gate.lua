-- Draconic Evolution Flux Gate.
local A = require("adapters.util")
return {
  name = "flux_gate",
  detect = function(ptype, m) return ptype == "flux_gate" or (m.setFlowOverride and m.getFlow) end,
  read = function(p)
    return {
      flow = A.try(p, "getFlow"),
      override = A.try(p, "getOverrideEnabled"),
      low = A.try(p, "getSignalLowFlow"),
      high = A.try(p, "getSignalHighFlow"),
    }
  end,
  control = {
    setFlow = function(p, rft) p.setOverrideEnabled(true); return p.setFlowOverride(rft) end,
    release = function(p) return p.setOverrideEnabled(false) end,
  },
}
