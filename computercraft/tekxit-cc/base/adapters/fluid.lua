-- Tanks through Plethora's getTanks(): each entry has name, amount, capacity.
local A = require("adapters.util")
return {
  name = "fluid",
  detect = function(ptype, m) return m.getTanks and not m.list end,
  read = function(p)
    local tanks = A.try(p, "getTanks") or {}
    local d = { tanks = {} }
    local amount, capacity = 0, 0
    for i, t in ipairs(tanks) do
      d.tanks[i] = { fluid = t.name or t.rawName, amount = t.amount or 0, capacity = t.capacity }
      amount = amount + (t.amount or 0)
      capacity = capacity + (t.capacity or 0)
      if i == 1 then d.fluid = t.name or t.rawName end
    end
    d.amount = amount; d.capacity = capacity; d.pct = A.pct(amount, capacity)
    return d
  end,
}
