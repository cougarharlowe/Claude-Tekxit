-- Wrapper for the Turtle Lens add-on (mods/turtlelens): a turtle upgrade that is an ender
-- modem with extra methods. Every function returns nil, "no lens" when it isn't fitted,
-- so programs work the same without the add-on.
--   pose()          true position and facing from the server: { x, y, z, f, dim }
--   look(range)     first block straight ahead: { distance, name, meta, tile }
--   scan(radius)    blocks around the turtle (radius <= 8): { { x, y, z, name, meta, tile }, ... }
--   sketch(opts)    picture drawn on the server from block colours (works with nobody online)
--   photo(opts, t)  real picture rendered by an opted-in game client; waits up to t seconds
-- Machine screens (Turtle Lens 0.2). dir is "front" (default), "up" or "down":
--   machine(dir)                        the machine's screen with no player: slots, bars, energy, tanks
--   move(dir, from, to, count)          slot to slot inside the screen
--   put(dir, turtleSlot, slot, count)   from the turtle into the machine
--   take(dir, slot, turtleSlot, count)  from the machine into the turtle (turtleSlot nil = any)
--   button(dir, id)                     a standard screen button
--   watch(dir, seconds, everyTicks)     keep the live feed updated; unwatch() stops it
-- Placing (Turtle Lens 0.3):
--   place(dir, slot, opts)   any block of the pack, facing opts.facing; falls back to turtle.place
--   rotate(dir, facing)      turn a block that is already there; facing(dir) reads which way it faces
-- AE2 patterns (Turtle Lens 0.5), facing a Pattern Terminal or an AE2 Stuff Pattern Encoder:
--   pattern(dir, spec)       uses one blank pattern, returns true, { outputs, inputs, mode, slot } or nil, reason
--                            spec = { mode = "crafting"|"processing", inputs = { 3x3 grid, false = empty },
--                            outputs = {...} (processing), substitute, blankSlot, intoSlot }
--   patternInfo(slot)        what an encoded pattern in the turtle does
local M = {}
local FACING = { north = 0, east = 1, south = 2, west = 3 }
M.FACING = FACING

function M.side()
  for _, name in ipairs(peripheral.getNames()) do
    local methods = peripheral.getMethods(name)
    for _, m in ipairs(methods or {}) do if m == "lensPose" then return name end end
  end
  return nil
end

local function call(method, ...)
  local side = M.side()
  if not side then return nil, "no lens" end
  local ok, a, b = pcall(peripheral.call, side, method, ...)
  if not ok then return nil, a end
  return a, b
end
M.call = call

function M.available() return M.side() ~= nil end
function M.pose() return call("lensPose") end
function M.look(range) return call("lensLook", range) end
function M.scan(radius) return call("lensScan", radius) end
function M.sketch(opts) return call("lensSketch", opts or {}) end

function M.machine(dir) return call("lensMachine", dir or "front") end
function M.move(dir, from, to, count) return call("lensMachineMove", dir or "front", from, to, count) end
function M.put(dir, tslot, slot, count) return call("lensMachinePut", dir or "front", tslot, slot, count) end
function M.take(dir, slot, tslot, count) return call("lensMachineTake", dir or "front", slot, tslot, count) end
function M.button(dir, id) return call("lensMachineButton", dir or "front", id) end
function M.watch(dir, seconds, every) return call("lensWatch", dir or "front", seconds, every) end
function M.unwatch() return call("lensUnwatch") end
function M.pattern(dir, spec) return call("lensPattern", dir or "front", spec) end
function M.patternInfo(slot) return call("lensPatternInfo", slot) end

-- Placing (Turtle Lens 0.3). dir: "front" | "up" | "down"; slot 1-16.
-- opts: facing = "north"|"south"|"east"|"west"|"up"|"down" (where the block's front should point),
--       top = true (upper half: slabs, stairs, trapdoors), against = side to stick it to,
--       face = side to click (parts onto a cable already there), sneak = true.
-- Without the lens (or with lensPlace turned off) it falls back to turtle.place / placeUp / placeDown,
-- which places the block but cannot choose its facing.
function M.place(dir, slot, opts)
  dir = dir or "front"
  local side = M.side()
  local has = false
  for _, m in ipairs(side and peripheral.getMethods(side) or {}) do if m == "lensPlace" then has = true end end
  if has then
    local r, err = call("lensPlace", dir, slot, opts or {})
    if r ~= nil or (err and not tostring(err):find("turned off")) then return r, err end
  end
  if not turtle then return nil, "no turtle and no lens" end
  local before = turtle.getSelectedSlot()
  turtle.select(slot)
  local ok, why = (dir == "up" and turtle.placeUp or dir == "down" and turtle.placeDown or turtle.place)()
  turtle.select(before)
  if not ok then return nil, why or "could not place" end
  return { placed = true, facingKnown = false, note = "placed without the lens: facing not chosen" }
end
function M.rotate(dir, facing) return call("lensRotate", dir or "front", facing) end
function M.facing(dir) return call("lensFacing", dir or "front") end

function M.photo(opts, timeout)
  local id, err = call("lensPhoto", opts or {})
  if not id then return nil, err end
  local timer = os.startTimer(timeout or 20)
  while true do
    local ev, a, b, c = os.pullEvent()
    if ev == "lens_photo" and a == id then
      if b then return c else return nil, c end
    elseif ev == "timer" and a == timer then
      return nil, "no picture came back"
    end
  end
end

-- Compare the turtle's saved pose with the truth (lens first, then GPS).
-- Returns the corrected pose and a note, or nil when nothing could be checked.
function M.check(saved)
  local p = M.pose()
  if p then
    local fixed = { x = p.x, y = p.y, z = p.z, f = p.f or saved.f }
    local same = saved.x == fixed.x and saved.y == fixed.y and saved.z == fixed.z and saved.f == fixed.f
    return fixed, same and "lens: position correct" or "lens: position corrected"
  end
  if gps then
    local x, y, z = gps.locate(2)
    if x then
      local fixed = { x = x, y = y, z = z, f = saved.f }
      local same = saved.x == x and saved.y == y and saved.z == z
      return fixed, same and "gps: position correct" or "gps: position corrected (facing kept)"
    end
  end
  return nil
end

return M
