-- Move to a point. job = { type = "go_to", target = {x, y, z, f}, order = "yxz", corridor = {...} }
local xyz = require("jobs.dig_box").xyz
local M = {}
function M.run(job, api)
  local t = job.target
  local x, y, z = xyz(t)
  local ok, why, data = api.nav.moveTo(x, y, z, job.order)
  if not ok then return "problem", why, data end
  local f = t.f or t[4] or t["4"]
  if f then api.nav.face(f) end
  return "done"
end
return M
