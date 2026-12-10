-- Chests, barrels, machine inventories through Plethora (list/size/pushItems).
-- Also reports tanks and energy on the same block when it has them.
local A = require("adapters.util")
return {
  name = "inventory",
  detect = function(ptype, m) return m.list and m.size end,
  read = function(p)
    local items = A.try(p, "list") or {}
    local size = A.try(p, "size") or 0
    local used, total, byItem = 0, 0, {}
    for _, it in pairs(items) do
      used = used + 1
      total = total + (it.count or 0)
      local key = it.name .. ((it.damage and it.damage ~= 0) and ("@" .. it.damage) or "")
      byItem[key] = (byItem[key] or 0) + (it.count or 0)
    end
    local d = { slots = size, used = used, free = size - used, items = total, byItem = byItem,
      pct = A.pct(used, size) }
    if p.getTanks then
      local tanks = A.try(p, "getTanks") or {}
      d.tanks = tanks
    end
    return d
  end,
}
