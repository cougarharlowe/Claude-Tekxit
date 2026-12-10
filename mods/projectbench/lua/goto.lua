-- goto: send a turtle to a waypoint (set with /pbmark waypoint or pb.addWaypoint).
--   goto <waypoint>            needs GPS and planserver (it looks the waypoint up)
--   goto <waypoint> x y z facing   if there is no GPS
-- It flies over things: up to the cruise height (8 above the higher of start and goal, or "goto
-- <waypoint> ... cruise 120"), across, then down. It only moves through air: it never digs, so
-- nothing in your base is touched. If something blocks it, it stops and says where.

local args = { ... }
local target = assert(args[1], "usage: goto <waypoint> [x y z facing]")
local cruiseArg
for i, a in ipairs(args) do if a == "cruise" then cruiseArg = tonumber(args[i + 1]) end end

local modem = peripheral.find("modem", function(_, m) return m.isWireless == nil or m.isWireless() end)
if not modem then error("goto needs a wireless or ender modem", 0) end
rednet.open(peripheral.getName(modem))

local function report(kind, extra)
  local m = extra or {}
  m.type, m.job = kind, "goto " .. target
  rednet.broadcast(m, "build")
end

-- where is the waypoint?
local goal
for _ = 1, 3 do
  rednet.broadcast({ type = "marks" }, "plan")
  local _, r = rednet.receive("plan", 5)
  if type(r) == "table" and r.type == "marks" then
    for _, m in ipairs(r.marks or {}) do
      if m.kind == "waypoint" and m.name:lower() == target:lower() then goal = { x = m.x, y = m.y, z = m.z } end
    end
    break
  end
end
if not goal then error("no waypoint called " .. target .. " (or no answer from planserver)", 0) end

-- where am I, which way do I face?
local P = {}
local DIRS = { south = 0, west = 1, north = 2, east = 3 }
local DX = { [0] = 0, -1, 0, 1 }
local DZ = { [0] = 1, 0, -1, 0 }
if args[5] and DIRS[args[5]] then
  P = { x = tonumber(args[2]), y = tonumber(args[3]), z = tonumber(args[4]), d = DIRS[args[5]] }
else
  local x, y, z = gps.locate(5)
  if not x then error("no GPS: give the position, e.g. goto " .. target .. " 224 62 270 north", 0) end
  P = { x = x, y = y, z = z }
  for _ = 1, 4 do
    if not turtle.detect() and turtle.forward() then
      local x2, _, z2 = gps.locate(5)
      turtle.back()
      if x2 then P.d = (x2 > x and 3) or (x2 < x and 1) or (z2 > z and 0) or 2 end
      break
    end
    turtle.turnRight()
  end
  if not P.d then error("could not work out which way I face: give it, e.g. goto " .. target .. " " .. x .. " " .. y .. " " .. z .. " north", 0) end
end

local function face(d) while P.d ~= d do turtle.turnRight(); P.d = (P.d + 1) % 4 end end
local function fail(why)
  report("stopped", { reason = why, x = P.x, y = P.y, z = P.z, fuel = turtle.getFuelLevel() })
  error(why .. " - I am at " .. P.x .. " " .. P.y .. " " .. P.z, 0)
end
local function tryMove(fn)
  for _ = 1, 5 do if fn() then return true end sleep(0.5) end
  return false
end
local function up()
  if not tryMove(turtle.up) then fail("something above me at " .. P.x .. " " .. (P.y + 1) .. " " .. P.z) end
  P.y = P.y + 1
end
local function down()
  if not tryMove(turtle.down) then fail("something below me at " .. P.x .. " " .. (P.y - 1) .. " " .. P.z) end
  P.y = P.y - 1
end
local function forward()
  if not tryMove(turtle.forward) then fail("something in front of me at " .. (P.x + DX[P.d]) .. " " .. P.y .. " " .. (P.z + DZ[P.d])) end
  P.x, P.z = P.x + DX[P.d], P.z + DZ[P.d]
end

local need = math.abs(goal.x - P.x) + math.abs(goal.z - P.z) + 2 * 255
if turtle.getFuelLevel() ~= "unlimited" and turtle.getFuelLevel() < need then
  for s = 1, 16 do turtle.select(s); turtle.refuel() end
  turtle.select(1)
end

local cruise = math.min(250, cruiseArg or math.max(P.y, goal.y) + 8)
report("goto", { to = target, x = P.x, y = P.y, z = P.z, fuel = turtle.getFuelLevel() })
print(("going to %s at %d %d %d (cruise y%d)"):format(target, goal.x, goal.y, goal.z, cruise))
while P.y < cruise do up() end
if goal.x ~= P.x then face(goal.x > P.x and 3 or 1); while P.x ~= goal.x do forward() end end
if goal.z ~= P.z then face(goal.z > P.z and 0 or 2); while P.z ~= goal.z do forward() end end
while P.y > goal.y do down() end
while P.y < goal.y do up() end
report("finished", { x = P.x, y = P.y, z = P.z, fuel = turtle.getFuelLevel() })
print("arrived at " .. target)
