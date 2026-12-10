-- Automatic switching. Each rule watches one value and drives one action with a
-- gap (hysteresis) so it doesn't flicker:
--   { value = "power.pct", onBelow = 50, offAbove = 90, action = "lava_gens" }
--   { value = "oil_tank.pct", onAbove = 20, offBelow = 5, action = "refinery" }
-- A rule may also use `when = function(get) return true/false/nil end` for
-- anything more complex (nil = leave as is).
local M = { name = "rules" }

local function decide(rule, get)
  if type(rule.when) == "function" then
    local ok, v = pcall(rule.when, get)
    if ok then return v end
    return nil
  end
  local v = get(rule.value)
  if type(v) ~= "number" then return nil end
  if rule.onBelow and v < rule.onBelow then return true end
  if rule.offAbove and v > rule.offAbove then return false end
  if rule.onAbove and v > rule.onAbove then return true end
  if rule.offBelow and v < rule.offBelow then return false end
  return nil
end
M.decide = decide

function M.step(ctx)
  local results = {}
  for _, rule in ipairs(ctx.cfg.rules.list or {}) do
    local want = decide(rule, ctx.get)
    if want ~= nil then
      local cur = ctx.actions.state[rule.action]
      if not cur or cur.on ~= want then
        local ok, err = ctx.actions:set(rule.action, want, "rule")
        results[#results + 1] = { rule = rule.name, action = rule.action, on = want, ok = ok, err = (not ok) and err or nil }
      end
    end
  end
  return results
end

function M.run(ctx)
  sleep(2) -- let the first readings arrive
  while true do
    M.step(ctx)
    sleep(ctx.cfg.rules.interval or 5)
  end
end

return M
