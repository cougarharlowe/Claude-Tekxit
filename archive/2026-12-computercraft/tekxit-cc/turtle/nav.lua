-- Position tracking and safe movement. Facing f: 0 = north (-z), 1 = east (+x),
-- 2 = south (+z), 3 = west (-x). The pose is saved after every move so a turtle
-- that reboots (chunk unloaded and loaded again) knows where it is.
local store = require("store")
local M = {}
local DX = { [0] = 0, 1, 0, -1 }
local DZ = { [0] = -1, 0, 1, 0 }
M.DX, M.DZ = DX, DZ
local POSE = "state/pose.json"

local pose
local canDig = function() return true end
local onMove, onSee

local function save() store.writeJSON(POSE, pose) end

function M.init(opts)
  opts = opts or {}
  canDig = opts.canDig or canDig
  onMove = opts.onMove
  onSee = opts.onSee -- onSee(x, y, z, name): called for every block the turtle inspects
  pose = store.readJSON(POSE)
  if not pose and opts.pose then pose = { x = opts.pose.x, y = opts.pose.y, z = opts.pose.z, f = opts.pose.f or 0 } end
  if not pose and gps then
    local x, y, z = gps.locate(2)
    if x then pose = { x = x, y = y, z = z, f = opts.facing or 0 } end
  end
  if pose then save() end
  return pose ~= nil
end

function M.setRules(fn) canDig = fn end
function M.get() return { x = pose.x, y = pose.y, z = pose.z, f = pose.f } end
function M.set(p) pose = { x = p.x, y = p.y, z = p.z, f = p.f or 0 }; save() end

function M.turnLeft() turtle.turnLeft(); pose.f = (pose.f + 3) % 4; save() end
function M.turnRight() turtle.turnRight(); pose.f = (pose.f + 1) % 4; save() end
function M.face(f)
  local d = (f - pose.f) % 4
  if d == 1 then M.turnRight() elseif d == 2 then M.turnRight(); M.turnRight() elseif d == 3 then M.turnLeft() end
end

local SUFFIX = { fwd = "", up = "Up", down = "Down" }
local MOVES = { fwd = "forward", up = "up", down = "down" }
-- op("detect", "up") -> turtle.detectUp ; op("", "fwd") -> turtle.forward
local function op(name, dir)
  if name == "" then return turtle[MOVES[dir]] end
  return turtle[name .. SUFFIX[dir]]
end

function M.target(dir)
  if dir == "up" then return pose.x, pose.y + 1, pose.z end
  if dir == "down" then return pose.x, pose.y - 1, pose.z end
  return pose.x + DX[pose.f], pose.y, pose.z + DZ[pose.f]
end

-- Dig whatever is in direction `dir` if the rules allow it.
-- Returns true when the space is passable (air or liquid).
function M.clear(dir)
  for _ = 1, 30 do
    if not op("detect", dir)() then return true end
    local ok, data = op("inspect", dir)()
    if ok and data then
      local x, y, z = M.target(dir)
      if onSee then onSee(x, y, z, data.name) end
      local allowed, why = canDig(data.name, x, y, z)
      if not allowed then return false, why, data end
    end
    if not op("dig", dir)() then return false, "can't dig", data end
    sleep(0.05) -- let gravel or sand fall in before checking again
  end
  return false, "the block keeps coming back"
end

-- Move one block in `dir`, digging the way if needed.
function M.step(dir)
  for _ = 1, 25 do
    if op("", dir)() then
      if dir == "up" then pose.y = pose.y + 1
      elseif dir == "down" then pose.y = pose.y - 1
      else pose.x = pose.x + DX[pose.f]; pose.z = pose.z + DZ[pose.f] end
      save()
      if onMove then onMove(pose) end
      return true
    end
    if turtle.getFuelLevel() == 0 then return false, "out of fuel" end
    if op("detect", dir)() then
      local ok, why, data = M.clear(dir)
      if not ok then return false, why, data end
    else
      op("attack", dir)() -- a mob is in the way
      sleep(0.5)
    end
  end
  return false, "stuck"
end

-- Go to x, y, z one axis at a time in `order` (default "yxz": change height first).
function M.moveTo(x, y, z, order)
  order = order or "yxz"
  for axis in order:gmatch(".") do
    if axis == "y" then
      while pose.y < y do local ok, why, d = M.step("up"); if not ok then return false, why, d end end
      while pose.y > y do local ok, why, d = M.step("down"); if not ok then return false, why, d end end
    elseif axis == "x" then
      if pose.x ~= x then M.face(x > pose.x and 1 or 3) end
      while pose.x ~= x do local ok, why, d = M.step("fwd"); if not ok then return false, why, d end end
    elseif axis == "z" then
      if pose.z ~= z then M.face(z > pose.z and 2 or 0) end
      while pose.z ~= z do local ok, why, d = M.step("fwd"); if not ok then return false, why, d end end
    end
  end
  return true
end

function M.distanceTo(x, y, z)
  return math.abs(pose.x - x) + math.abs(pose.y - y) + math.abs(pose.z - z)
end

return M
