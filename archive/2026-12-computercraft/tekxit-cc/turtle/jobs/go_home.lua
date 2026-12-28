-- Go back to the turtle's home spot. job = { type = "go_home", approach = {...} }
local dig = require("jobs.dig_box")
local M = {}
function M.run(job, api)
  local ok, why, data = dig.goHome(job, api)
  if not ok then return "problem", why, data end
  return "done"
end
return M
