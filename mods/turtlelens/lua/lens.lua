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
-- scan(radius, opts): opts = { names = {"minecraft:water", "railcraft:*"}, tile = true, liquid = true,
--   count = true (returns { name = count }), unloaded = true (lists unloaded spots instead of skipping them) }
function M.scan(radius, opts) return call("lensScan", radius, opts) end
function M.sketch(opts) return call("lensSketch", opts or {}) end

-- machine(dir, opts): the short answer lists only filled slots (empty ones as screen.empty = "0-3,7");
-- opts = { full = true } gives every slot with its place on the screen, as in 0.5
function M.machine(dir, opts) return call("lensMachine", dir or "front", opts) end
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

-- Routes (Turtle Lens 0.6): planned on the server, through air in loaded chunks only; travel never digs.
--   route(x, y, z, opts, timeout)  -> { moves = "N3E2U", length, fuel, searched, ms } or nil, reason
--     opts = { liquids = true, reserve = false, maxLength = n }. The path is reserved for this turtle.
--   routeState()   -> { active, index, length, replan, why }; routeDone() releases the reservation
--   blocked(dir)   -> who is in the way: { turtle, id, name, yield, aside = "left"|"right"|"up"|"down"|"back" }
--   goTo(x, y, z, opts) walks there: plans, steps, and on a turtle in the way lets the lower number pass
--     (the higher one steps aside and plans again). Returns true or nil, reason, { fuelNeeded = n }.
function M.route(x, y, z, opts, timeout)
  local job, err = call("lensRoute", x, y, z, opts or {})
  if not job then return nil, err end
  local timer = os.startTimer(timeout or 30)
  local kept = {}
  while true do
    local ev = table.pack(os.pullEvent())
    if ev[1] == "lens_route" and ev[2] == job then
      for _, e in ipairs(kept) do os.queueEvent(table.unpack(e, 1, e.n)) end
      if ev[3] then return ev[4] end
      return nil, ev[4]
    elseif ev[1] == "timer" and ev[2] == timer then
      for _, e in ipairs(kept) do os.queueEvent(table.unpack(e, 1, e.n)) end
      return nil, "the server did not answer the route in time"
    elseif ev[1] ~= "lens_route" then
      kept[#kept + 1] = ev -- messages that arrive while waiting are put back, not lost
    end
  end
end
function M.routeState() return call("lensRouteState") end
function M.routeDone() return call("lensRouteDone") end
function M.blocked(dir) return call("lensBlocked", dir or "front") end
function M.aside() return call("lensAside") end
function M.cannotYield(id) return call("lensCannotYield", id) end

local DIR = { N = 0, E = 1, S = 2, W = 3 }
local OFF = { [0] = { 0, -1 }, { 1, 0 }, { 0, 1 }, { -1, 0 } }   -- facing -> dx, dz (north, east, south, west)
local function face(f, want)
  if not want then return f end
  local d = (want - f) % 4
  if d == 1 then turtle.turnRight() elseif d == 2 then turtle.turnRight() turtle.turnRight() elseif d == 3 then turtle.turnLeft() end
  return want
end

-- worldgen blocks a turtle may dig a waiting pocket into (never placed blocks, machines or torches)
local NATURAL = { ["minecraft:stone"] = true, ["minecraft:dirt"] = true, ["minecraft:gravel"] = true, ["minecraft:netherrack"] = true,
  ["minecraft:sand"] = true, ["minecraft:clay"] = true, ["minecraft:sandstone"] = true, ["railcraft:abyssal_stone"] = true }
local PLAIN = { ["quark:basalt"] = true, ["quark:slate"] = true, ["quark:jasper"] = true, ["quark:marble"] = true, ["quark:limestone"] = true }
local function natural(d)
  if not d or not d.name then return false end
  if NATURAL[d.name] then return true end
  if PLAIN[d.name] then return (d.metadata or 0) == 0 end
  return d.name:find("_ore", 1, true) or d.name:find(":ore", 1, true) or d.name:find("ore_", 1, true)
end
M.natural = natural
local function fluid(name) return name and (name:find("water") or name:find("lava") or name:find("oil") or name:find("fluid")) end

-- one step to a neighbouring cell (any direction); returns true when moved
local function stepTo(f, c, here)
  local dx, dy, dz = c[1] - here[1], c[2] - here[2], c[3] - here[3]
  if dy == 1 then return turtle.up(), f end
  if dy == -1 then return turtle.down(), f end
  for k = 0, 3 do if OFF[k][1] == dx and OFF[k][2] == dz then f = face(f, k) return turtle.forward(), f end end
  return false, f
end

local function stepAside(f, aside)
  if aside == "up" then return turtle.up(), f end
  if aside == "down" then return turtle.down(), f end
  if aside == "back" then return turtle.back(), f end
  if aside == "forward" then return turtle.forward(), f end
  if aside == "left" then f = face(f, (f + 3) % 4) return turtle.forward(), f end
  if aside == "right" then f = face(f, (f + 1) % 4) return turtle.forward(), f end
  return false, f
end

-- dig a one-block waiting pocket to the left or right, in natural rock only, below `below`; a pocket that opens
-- into a fluid is closed again with a natural block from the inventory
local function pocket(f, below, y)
  if y >= below then return false, f, "no pocket above y " .. below end
  for _, turn in ipairs({ 3, 1 }) do
    f = face(f, (f + turn) % 4)
    local has, d = turtle.inspect()
    if has and natural(d) and turtle.dig() then
      sleep(0.4)
      local h2, d2 = turtle.inspect()
      if h2 and fluid(d2.name) then
        for s = 1, 16 do
          local it = turtle.getItemDetail(s)
          if it and NATURAL[it.name] or (it and it.name == "minecraft:cobblestone") then turtle.select(s) turtle.place() break end
        end
        turtle.select(1)
      elseif turtle.forward() then
        return true, f
      end
    end
  end
  return false, f, "no natural rock beside me for a pocket"
end

-- I am the one to give way: aside into air, else back along my own way to a spot where it can pass, else a pocket
-- after stepping aside: wait until the other turtle has gone past the cell I left (at most a minute), then go on
local function waitPassed(id, cell, opts)
  sleep(1)
  local t, none = 0, 0
  while t < (opts.passWait or 60) do
    local ok, s = pcall(call, "lensStillToPass", id, cell[1], cell[2], cell[3])
    if not ok or s == "past" then break end
    -- no route: it may be between two plans; after 15 s of that it is not coming
    if s == "none" then none = none + 1 if none >= 15 then break end else none = 0 end
    sleep(1) t = t + 1
  end
  sleep(1)
end

local function yieldTo(b, f, trail, opts, say)
  local hp = M.pose()
  local here = hp and { hp.x, hp.y, hp.z } or { 0, 0, 0 }
  if b.aside then
    local ok; ok, f = stepAside(f, b.aside)
    if ok then say("stepped aside (" .. b.aside .. ") for turtle " .. tostring(b.id) .. " from " .. here[1] .. "," .. here[2] .. "," .. here[3]) waitPassed(b.id, here, opts) return true end
  end
  local tg = b.theirGoal
  local function theirGoalHere(p) return tg and p.x == tg.x and p.y == tg.y and p.z == tg.z end
  for k = #trail - 1, 1, -1 do
    local p = M.pose()
    -- going back would take me into a dead end at their goal: a pocket here (not on their goal) is better
    local nk = trail[k]
    if tg and nk[1] == tg.x and nk[2] == tg.y and nk[3] == tg.z and not theirGoalHere(p) then
      local ok; ok, f = pocket(f, opts.pocketBelow or 57, p.y)
      if ok then say("dug a waiting pocket for turtle " .. tostring(b.id) .. " (behind me is where it is going)") waitPassed(b.id, { p.x, p.y, p.z }, opts) return true end
    end
    local ok; ok, f = stepTo(f, trail[k], { p.x, p.y, p.z })
    if not ok then break end
    table.remove(trail)
    local a = M.aside()
    local p2 = M.pose()
    -- backing out: only a cell to the side (or up, down) lets it pass; back or forward is still the corridor
    if a and a.aside and a.aside ~= "back" and a.aside ~= "forward" then
      ok, f = stepAside(f, a.aside)
      if ok then say("backed out and stepped aside for turtle " .. tostring(b.id)) waitPassed(b.id, { p2.x, p2.y, p2.z }, opts) return true end
    end
  end
  if not b.myCellIsTheirGoal then
    local p = M.pose()
    local ok, _, why = pocket(f, opts.pocketBelow or 57, p.y)
    if ok then say("dug a waiting pocket for turtle " .. tostring(b.id)) waitPassed(b.id, { p.x, p.y, p.z }, opts) return true end
    -- nowhere for me: let the other one try to back out (it gives way the next time we meet, for a minute)
    pcall(call, "lensCannotYield", b.id)
    say("waiting: I cannot move aside (" .. tostring(why) .. "); asked turtle " .. tostring(b.id) .. " to give way instead")
  else
    -- a pocket here would leave me shut in beside its goal: it gives way to me instead
    pcall(call, "lensCannotYield", b.id)
    say("asked turtle " .. tostring(b.id) .. " to give way: my cell is where it is going and I cannot get out of its way")
  end
  sleep(3)
  return false
end

-- walk to x, y, z on server routes. Never digs on the way (only a waiting pocket in natural rock, when stuck nose
-- to nose with no other way). Keeps trying while a turtle is in the way; returns nil, reason only when there is no
-- route at all (or not enough fuel: nil, reason, { fuelNeeded = n }).
-- opts: liquids, waitSeconds (most to wait for reserved paths, default forever), tries (no-route retries, default 3),
--       pocketBelow (default 57), say = function(text) for the fleet file and log
function M.goTo(x, y, z, opts)
  opts = opts or {}
  local say = opts.say or print
  local avoid, noRoute, waited = {}, 0, 0
  local trail = {}
  while true do
    local p = M.pose()
    if not p then return nil, "no lens" end
    if p.x == x and p.y == y and p.z == z then M.routeDone() return true end
    local r, why = M.route(x, y, z, { liquids = opts.liquids, avoid = avoid })
    if not r and tostring(why):find("reserved by turtle", 1, true) then
      local a = M.aside()
      if a and a.inTheWay then
        if a.aside and stepAside(p.f, a.aside) then say("stepped off the way of a lower number")
        elseif pocket(p.f, opts.pocketBelow or 57, p.y) then say("dug a waiting pocket off the way of a lower number") end
      end
      waited = waited + 2
      if opts.waitSeconds and waited > opts.waitSeconds then return nil, why end
      say("waiting: " .. why)
      sleep(2)
    elseif not r then
      noRoute = noRoute + 1
      if noRoute >= (opts.tries or 3) then M.routeDone() return nil, why end
      avoid = {}  -- things may have moved: plan again on the real blocks
      say("no route yet (" .. why .. "); trying again")
      sleep(3)
    else
      noRoute, waited = 0, 0
      local fuel = turtle.getFuelLevel()
      if fuel ~= "unlimited" and fuel < r.fuel then
        M.routeDone()
        return nil, "not enough fuel: " .. r.fuel .. " needed, " .. fuel .. " in the tank", { fuelNeeded = r.fuel }
      end
      if r.startIn then say("leaving in " .. r.startIn .. " s: others are on the same way out") sleep(r.startIn) end
      local f = p.f
      local again, steps = false, 0
      -- the way I came is kept across re-plans, so I can still back out along it after a give-way that did not work
      local last = trail[#trail]
      if not (last and last[1] == p.x and last[2] == p.y and last[3] == p.z) then trail = { { p.x, p.y, p.z } } end
      for letter, count in r.moves:gmatch("(%a)(%d*)") do
        count = tonumber(count) or 1
        for _ = 1, count do
          local fn, dir
          if letter == "U" then fn, dir = turtle.up, "up"
          elseif letter == "D" then fn, dir = turtle.down, "down"
          else f = face(f, DIR[letter]) fn, dir = turtle.forward, "front" end
          local moved = fn()
          local n = 0
          while not moved do
            local b = M.blocked(dir)
            if b and b.turtle and b.cannotMove then
              local q = M.pose()
              local o = letter == "U" and { 0, 1, 0 } or letter == "D" and { 0, -1, 0 } or { OFF[f][1], 0, OFF[f][2] }
              avoid[#avoid + 1] = { q.x + o[1], q.y + o[2], q.z + o[3] }
              say("going round turtle " .. b.id .. ": " .. b.cannotMove)
              again = true break
            elseif b and b.turtle and b.yield then
              yieldTo(b, f, trail, opts, say)
              again = true break
            elseif b and b.turtle then
              n = n + 1
              if b.parked and n > (opts.parkedWait or 20) then
                -- it was asked to move and has not: it may run an old program, or none. Go round it.
                local q = M.pose()
                local o = letter == "U" and { 0, 1, 0 } or letter == "D" and { 0, -1, 0 } or { OFF[f][1], 0, OFF[f][2] }
                avoid[#avoid + 1] = { q.x + o[1], q.y + o[2], q.z + o[3] }
                say("turtle " .. b.id .. " does not move aside: planning round it")
                again = true break
              end
              if n % 10 == 1 then say("waiting for turtle " .. b.id .. " to make way") end
              sleep(1)
              moved = fn()
            else
              again = true -- something new stands on the path: plan again on the real blocks
              break
            end
          end
          if again then break end
          local q = M.pose()
          if q then trail[#trail + 1] = { q.x, q.y, q.z } end
          steps = steps + 1
          if steps % 3 == 0 then
            local st = M.routeState()
            if st and st.replan then again = true break end
            local a = M.aside()
            if a and a.asked and a.aside then f = select(2, stepAside(f, a.aside)) M.call("lensAnswered") again = true break end
          end
        end
        if again then break end
      end
      if not again then
        local q = M.pose()
        if q and q.x == x and q.y == y and q.z == z then M.routeDone() return true end
      end
      sleep(0.3)
    end
  end
end

-- while waiting, out of supplies or finished: move aside when another turtle asks for my cell.
-- Returns true if it moved. Call it every second or two from any waiting loop.
function M.makeWay()
  local a = M.aside()
  if not (a and a.asked) then return false end
  local p = M.pose()
  local moved = false
  if a.aside then moved = stepAside(p.f, a.aside) end
  -- no air beside me off the other's way (a one-wide tunnel): a waiting pocket in natural rock gets me out of it
  if not moved then moved = pocket(p.f, M.pocketBelow or 57, p.y) end
  if not moved then
    for _, d in ipairs({ "up", "down", "back", "left", "right" }) do
      if select(1, stepAside(p.f, d)) then moved = true break end
    end
  end
  M.call("lensAnswered")
  return moved
end

-- after a job: stay put, but make way when asked, until check() says there is new work (or forever)
function M.park(check, say)
  say = say or print
  while not (check and check()) do
    if M.makeWay() then say("made way for another turtle") end
    sleep(1)
  end
end

-- Fleet file (Turtle Lens 0.6): what the turtle is doing, for world/turtlelens/fleet.json.
-- status{ job = "dig 12x5x40", pct = 35, state = "working"|"waiting"|"stuck"|"done"|"idle", why = "out of torches" }
function M.status(t)
  local f = fs.open("fleet-status.txt", "w")
  if not f then return false end
  for _, k in ipairs({ "job", "pct", "state", "why", "prog" }) do
    if t[k] ~= nil then f.writeLine(k .. "=" .. tostring(t[k]):gsub("\n", " ")) end
  end
  f.writeLine("since=" .. tostring(os.epoch and os.epoch("utc") or 0))
  f.close()
  return true
end

return M
