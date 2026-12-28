-- What a turtle has seen on its way: the blocks it inspected, so the base computer can keep a
-- block map (base/modules/map.lua) and Claude can see what the turtles ran into.
-- Idea from turtle-control (PrintedScript, fork of ottomated's turtle-gambit, MIT), which
-- builds a 3D block map from what turtles inspect after every move.
--
-- By default only "notable" blocks are kept: anything that is not plain natural stone/dirt
-- (ores, liquids, machines, other people's blocks). mapAll = true keeps everything.
local M = {}
local pending, order = {}, {}
local natural, keepAll = {}, false

local function key(x, y, z) return x .. "," .. y .. "," .. z end

-- blocks: shared/blocks.json; all: keep every block, not only notable ones
function M.configure(blocks, all)
  natural = (blocks and blocks.natural) or {}
  keepAll = all and true or false
end

function M.notable(name)
  if keepAll then return true end
  if not name or name == "air" then return false end
  if name:find("ore") then return true end
  for _, pat in ipairs(natural) do if name:find(pat) then return false end end
  return true
end

function M.record(x, y, z, name)
  name = name or "air"
  if not M.notable(name) then return end
  local k = key(x, y, z)
  if pending[k] == nil then order[#order + 1] = k end
  pending[k] = { x, y, z, name }
end

function M.size() return #order end

-- Take up to `max` entries to send; the rest stay queued.
function M.take(max)
  max = max or 200
  local out, rest = {}, {}
  for _, k in ipairs(order) do
    if #out < max then out[#out + 1] = pending[k]; pending[k] = nil else rest[#rest + 1] = k end
  end
  order = rest
  return out
end

-- Look up, down and ahead and record what is there. Three turtle commands (about 0.15 s);
-- turtle-control does this after every move. Off unless config mapSurvey = true.
function M.survey(nav)
  for _, dir in ipairs({ "up", "down", "fwd" }) do
    local fn = (dir == "up" and turtle.inspectUp) or (dir == "down" and turtle.inspectDown) or turtle.inspect
    local ok, data = fn()
    if ok and data then
      local x, y, z = nav.target(dir)
      M.record(x, y, z, data.name)
    end
  end
end

return M
