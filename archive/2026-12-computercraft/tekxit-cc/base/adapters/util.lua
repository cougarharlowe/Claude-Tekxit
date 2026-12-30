-- Shared helpers for adapters (kept separate so adapters don't require the list).
local M = {}
function M.try(p, method, ...)
  local f = p[method]
  if type(f) ~= "function" then return nil end
  local ok, a, b = pcall(f, ...)
  if ok then return a, b end
  return nil
end
function M.pct(amount, capacity)
  if type(amount) ~= "number" or type(capacity) ~= "number" or capacity <= 0 then return nil end
  return math.floor(amount / capacity * 1000 + 0.5) / 10
end
return M
