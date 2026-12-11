-- Energy Control Info Panel / Advanced Info Panel (in the pack, talks to CC).
-- getCardData() returns the panel's text lines, e.g. "Energy: 1 234 567 RF".
-- We keep the raw lines and also pull "Label: number" pairs out of them.
local A = require("adapters.util")
return {
  name = "info_panel",
  detect = function(ptype, m)
    return ptype == "info_panel" or ptype == "info_panel_advanced" or (m.getCardData and m.getCardTitle)
  end,
  read = function(p)
    local lines = A.try(p, "getCardData") or {}
    if type(lines) ~= "table" then lines = { tostring(lines) } end
    local values = {}
    for i, line in ipairs(lines) do
      if type(line) == "table" then line = line.text or line.line or line[1] or "" ; lines[i] = line end
      local label, rest = tostring(line):match("^%s*([^:]+):%s*(.+)$")
      if label then
        local digits = rest:gsub("[%s,]", ""):match("^-?[%d%.]+")
        local num = digits and tonumber(digits)
        if num then values[label:lower():gsub("%s+", "_")] = num end
      end
    end
    local data = { title = A.try(p, "getCardTitle"), active = A.try(p, "isActive"), lines = lines, values = values }
    -- Common Energy Control labels -> amount / capacity / pct
    local amount = values.energy or values.amount or values.storage or values.stored
    local capacity = values.capacity or values.max_storage or values.maxstorage
    if amount and capacity then data.amount = amount; data.capacity = capacity; data.pct = A.pct(amount, capacity) end
    if values.percentage then data.pct = values.percentage end
    return data
  end,
}
