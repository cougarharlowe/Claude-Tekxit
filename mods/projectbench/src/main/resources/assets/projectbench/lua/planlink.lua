-- planlink: lets Claude (or any program on the server's PC) drive the Projection Bench.
-- Computer folders on the server are world/computer/<id> (CC: Tweaked for 1.12).
-- Run it on the computer next to the bench, with a wireless or ender modem:
--
--   projectbench/planlink           (or "install" once, and it starts by itself with the computer)
--
-- How it works: commands are written as lines into the file "inbox" in this computer's own folder
-- on the server's disk (world/computer/<id>/inbox), one per line:
--     <number> <command> <arguments...>
-- planlink carries out every line with a number higher than the last one it did, and appends the
-- answer to "outbox":  <number> ok <JSON>   or   <number> error <message>
-- Every 30 seconds it also writes "state.json": the shown plans with their progress, the turtles it
-- has heard, and the newest alerts. It runs planserver alongside (turtles and the build board).
--
-- Commands: list | shown | status | info P | show P [x y z] | hide P | hideall | layer P all|single|below N
--   | progress P | next P [N] | items P | materials P | snapshot P | snapshots P | undo P [snapshot]
--   | watch P on|off | ghost P on|off | edit P on|off | takeedits P [save-as] | history P
--   | zone N x1 y1 z1 x2 y2 z2 | waypoint N x y z [colour] | label N x y z TEXT | unmark N | marks
--   | fromlayout P [layout] | layouts | order P | build P [turtle-id] | halt [turtle-id] | turtles
--   | say TEXT  (shows TEXT on this computer's screen, e.g. "showing the new stairs, have a look")
--   | task T FILE [args]  (turtle T runs tasks/FILE.lua, a task Claude wrote into its folder)
--   | foreman [on|off]  (what the foreman is doing; see foreman.log) | clearneeds  (empty the "needs a person" list)

local args = { ... }
local PB = peripheral.find("projection_bench")
if not PB then error("No Projection Bench next to this computer", 0) end
local modem = peripheral.find("modem", function(_, m) return m.isWireless == nil or m.isWireless() end)
local here = fs.getDir(shell.getRunningProgram())

if args[1] == "install" then
  local h = fs.open("startup.lua", "w")
  h.writeLine('shell.run("' .. fs.combine(here, "planlink") .. '")')
  h.close()
  print("planlink will start by itself with this computer (startup.lua). This is computer " .. os.getComputerID() .. ".")
  print("Tell Claude: the bench computer is " .. os.getComputerID())
  return
end

local INBOX, OUTBOX, STATEF, LINKF = "inbox", "outbox", "state.json", "planlink.state"
local last = 0
if fs.exists(LINKF) then
  local h = fs.open(LINKF, "r"); last = tonumber(h.readAll()) or 0; h.close()
end
local turtles, alerts = {}, {}

local function stamp() return ("day %d %s"):format(os.day(), textutils.formatTime(os.time(), true)) end
local function json(v)
  local ok, s = pcall(textutils.serializeJSON, v)
  if ok then return s end
  return textutils.serializeJSON(tostring(v))
end
local function answer(id, ok, v)
  local h = fs.open(OUTBOX, "a")
  h.writeLine(id .. (ok and " ok " or " error ") .. (ok and json(v) or tostring(v)))
  h.close()
end
local function note(text)
  table.insert(alerts, 1, stamp() .. " " .. text)
  while #alerts > 20 do table.remove(alerts) end
end

------------------------------------------------------------------ foreman
-- Watches every build turtle and fixes what it can by itself, day and night: a turtle that stopped
-- or left blocks undone is sent back to work after a pause (1, 2, then 4 minutes), with the missing
-- items ordered from AE2 again first. After 3 tries at the same job it gives up and puts the job on
-- the "needs a person" list (build board, state.json). Everything it does goes in foreman.log, which
-- Claude reads first. "foreman off" in the inbox stops it; "foreman" shows what it is doing.
local FOREMAN_ON, MAX_TRIES, SILENT_MS = true, 3, 20 * 60 * 1000
local jobs = {}       -- "<turtle>|<plan>" -> {tries=, nextAt=, turtle=, plan=, why=}
local needsPerson = {} -- list of text
local function now() return os.epoch("utc") end
local function flog(text)
  local h = fs.open("foreman.log", "a"); h.writeLine(stamp() .. " " .. text); h.close()
  print("foreman: " .. text)
end
local function needs(text)
  table.insert(needsPerson, 1, stamp() .. " " .. text)
  while #needsPerson > 20 do table.remove(needsPerson) end
end

local function onoff(s)
  if s == "on" or s == "true" or s == "yes" then return true end
  if s == "off" or s == "false" or s == "no" then return false end
  error("expected on or off", 0)
end
local function num(s, what)
  local n = tonumber(s)
  if not n then error("expected a number for " .. what, 0) end
  return n
end
local function call(f, ...)
  local r, err = f(...)
  if r == nil and err then error(err, 0) end
  return r
end

local function broadcast(m, proto)
  if not modem then error("no wireless modem on the bench computer", 0) end
  rednet.broadcast(m, proto)
end

local C = {}
C.list = function() return call(PB.list) end
C.shown = function() return call(PB.shown) end
C.status = function() return call(PB.status) end
C.info = function(a) return call(PB.info, a[1]) end
C.show = function(a)
  if a[4] then return call(PB.show, a[1], num(a[2], "x"), num(a[3], "y"), num(a[4], "z")) end
  return call(PB.show, a[1])
end
C.hide = function(a) return call(PB.hide, a[1]) end
C.hideall = function() return call(PB.hideAll) end
C.layer = function(a) return call(PB.layer, a[1], a[2], tonumber(a[3]) or 0) end
C.progress = function(a) return call(PB.progress, a[1]) end
C.next = function(a) return call(PB.next, a[1], tonumber(a[2]) or 16) end
C.items = function(a) return call(PB.items, a[1]) end
C.materials = function(a) return call(PB.materials, a[1]) end
C.snapshot = function(a) return call(PB.snapshot, a[1], a[2] or "claude") end
C.snapshots = function(a) return call(PB.snapshots, a[1]) end
C.undo = function(a) return call(PB.undo, a[1], a[2]) end
C.watch = function(a) return call(PB.watch, a[1], onoff(a[2])) end
C.ghost = function(a) return call(PB.ghost, a[1], onoff(a[2])) end
C.edit = function(a) return call(PB.edit, a[1], onoff(a[2])) end
C.takeedits = function(a) return call(PB.takeEdits, a[1], a[2]) end
C.history = function(a) return call(PB.history, a[1]) end
C.zone = function(a)
  return call(PB.addZone, a[1], num(a[2], "x1"), num(a[3], "y1"), num(a[4], "z1"), num(a[5], "x2"), num(a[6], "y2"), num(a[7], "z2"))
end
C.waypoint = function(a) return call(PB.addWaypoint, a[1], num(a[2], "x"), num(a[3], "y"), num(a[4], "z"), a[5]) end
C.label = function(a)
  return call(PB.addLabel, a[1], table.concat(a, " ", 5), num(a[2], "x"), num(a[3], "y"), num(a[4], "z"))
end
C.unmark = function(a) return call(PB.removeMark, a[1]) end
C.marks = function() return call(PB.marks) end
C.fromlayout = function(a) return call(PB.fromLayout, a[1], a[2]) end
C.layouts = function() return call(PB.layouts) end
C.order = function(a)
  local items = call(PB.items, a[1])
  local list, n = {}, 0
  for k, c in pairs(items) do
    local item, dmg = k:match("^(.-)@(%d+)$")
    list[#list + 1] = { name = item or k, damage = tonumber(dmg), count = c }
    n = n + c
  end
  broadcast({ type = "order", job = a[1], items = list }, "build")
  return { kinds = #list, items = n }
end
C.build = function(a)
  call(PB.export, a[1]) -- fails here, with the reason, if the plan isn't shown
  broadcast({ type = "build", name = a[1], to = tonumber(a[2]) }, "plan")
  return { sent = true, to = a[2] or "every waiting turtle" }
end
C.task = function(a)
  local id = num(a[1], "turtle id")
  assert(a[2], "usage: task <turtle> <file> [args]")
  local rest = {}
  for i = 3, #a do rest[#rest + 1] = a[i] end
  broadcast({ type = "task", file = a[2], args = rest, to = id }, "plan")
  return { sent = true, to = id, task = a[2] }
end
C.halt = function(a)
  broadcast({ type = "halt", to = tonumber(a[1]) }, "plan")
  return { sent = true }
end
C.turtles = function() return turtles end
C.foreman = function(a)
  if a[1] then FOREMAN_ON = onoff(a[1]); flog("switched " .. (FOREMAN_ON and "on" or "off") .. " by the inbox") end
  return { on = FOREMAN_ON, jobs = jobs, needsPerson = needsPerson }
end
C.clearneeds = function() needsPerson = {}; return true end
C.say = function(a)
  local text = table.concat(a, " ")
  print(">> " .. text)
  note("Claude: " .. text)
  return true
end

local function run(line)
  local id, verb, rest = line:match("^%s*(%d+)%s+(%S+)%s*(.*)$")
  if not id then return end
  id = tonumber(id)
  if id <= last then return end
  local a = {}
  for w in rest:gmatch("%S+") do a[#a + 1] = w end
  local f = C[verb:lower()]
  if not f then
    answer(id, false, "unknown command " .. verb)
  else
    local ok, r = pcall(f, a)
    answer(id, ok, r)
    print(("%s #%d %s %s: %s"):format(stamp(), id, verb, rest, ok and "ok" or ("error: " .. tostring(r))))
  end
  last = id
  local h = fs.open(LINKF, "w"); h.write(tostring(last)); h.close()
end

local function readInbox()
  if not fs.exists(INBOX) then return end
  local h = fs.open(INBOX, "r")
  local text = h.readAll() or ""
  h.close()
  for line in text:gmatch("[^\r\n]+") do run(line) end
end

local function writeState()
  local ok, status = pcall(PB.status)
  local h = fs.open(STATEF, "w")
  h.write(json({ time = stamp(), computer = os.getComputerID(), plans = ok and status or {}, turtles = turtles, alerts = alerts,
    foreman = { on = FOREMAN_ON, jobs = jobs, needsPerson = needsPerson } }))
  h.close()
end

local seenResult = {}
local startedAt = os.epoch("utc") -- results from before this computer started are old news
local function foremanHears(id, b)
  -- an idle turtle repeats how its last build ended: covers a report this computer missed
  if b.type == "idle" and type(b.last) == "table" and b.last.id and b.last.id > startedAt and not seenResult[b.last.id] then
    local l = b.last
    if l.status == "stopped" or l.status == "partial" or l.status == "finished" then
      return foremanHears(id, { type = l.status, job = l.job, reason = l.reason, needsPerson = l.needsPerson, resultId = l.id })
    end
  end
  if not b.job or b.job == "waiting" then return end
  -- tasks Claude wrote: never re-run by themselves (a mining task run twice digs twice); log for Claude
  if tostring(b.job):sub(1, 5) == "task:" then
    if b.type == "finished" then flog("turtle " .. id .. " finished " .. b.job .. ": " .. tostring(b.reason))
    elseif b.type == "stopped" then
      flog("turtle " .. id .. " STOPPED " .. b.job .. ": " .. tostring(b.reason))
      needs("turtle " .. id .. ", " .. b.job .. ": " .. tostring(b.reason))
      note("task stopped: turtle " .. id .. " " .. b.job)
    end
    return
  end
  if b.resultId then
    if seenResult[b.resultId] then return end
    seenResult[b.resultId] = true
  end
  local k = id .. "|" .. tostring(b.job)
  local j = jobs[k]
  if b.type == "finished" then
    if j then flog("turtle " .. id .. " finished " .. b.job .. " after " .. j.tries .. " retr" .. (j.tries == 1 and "y" or "ies")) end
    jobs[k] = nil
    -- done now: take it off the "needs a person" list
    local keep = {}
    for _, t in ipairs(needsPerson) do
      if not t:find("turtle " .. id .. ", plan " .. b.job .. ":", 1, true) then keep[#keep + 1] = t end
    end
    needsPerson = keep
    return
  end
  if b.type ~= "stopped" and b.type ~= "partial" then return end
  if b.reason == "halted by planlink" then jobs[k] = nil; flog("turtle " .. id .. " halted on purpose: leaving " .. b.job .. " alone"); return end
  if not FOREMAN_ON then return end
  j = j or { tries = 0, turtle = id, plan = b.job }
  jobs[k] = j
  j.why = tostring(b.reason)
  if j.tries >= MAX_TRIES or b.needsPerson then
    flog("GIVING UP on " .. b.job .. " (turtle " .. id .. ") after " .. j.tries .. " tries" .. (b.needsPerson and ", trying again can't fix it" or "") .. ": " .. j.why)
    needs("turtle " .. id .. ", plan " .. b.job .. ": " .. j.why)
    note("NEEDS A PERSON: turtle " .. id .. " " .. b.job .. ": " .. j.why)
    os.queueEvent("projectbench_alert", nil, "NEEDS A PERSON: turtle " .. id .. " " .. b.job)
    if modem then rednet.broadcast({ type = "alert", text = "Needs a person: turtle " .. id .. " " .. b.job .. " - " .. j.why }, "build") end
    j.nextAt = nil; j.gaveUp = true
    return
  end
  local wait = 60 * 2 ^ j.tries
  j.nextAt = now() + wait * 1000
  flog("turtle " .. id .. " " .. b.type .. " on " .. b.job .. " (" .. j.why .. "): trying again in " .. wait .. " s")
end

local function foremanTick()
  if not FOREMAN_ON then return end
  local t0 = now()
  for k, j in pairs(jobs) do
    if j.nextAt and t0 >= j.nextAt then
      j.tries = j.tries + 1; j.nextAt = nil
      pcall(C.order, { j.plan })
      broadcast({ type = "build", name = j.plan, to = j.turtle }, "plan")
      flog("try " .. j.tries .. "/" .. MAX_TRIES .. ": re-ordered items and sent turtle " .. j.turtle .. " back to " .. j.plan)
    end
  end
  for id, t in pairs(turtles) do
    local busy = t.state == "start" or t.state == "layer" or t.state == "waiting"
    if busy and t.heard and t0 - t.heard > SILENT_MS and not t.warned then
      t.warned = true
      flog("turtle " .. id .. " has said nothing for 20 minutes (last: " .. tostring(t.state) .. " at " .. tostring(t.x) .. "," .. tostring(t.y) .. "," .. tostring(t.z) .. ")")
      needs("turtle " .. id .. " silent for 20 minutes near " .. tostring(t.x) .. "," .. tostring(t.y) .. "," .. tostring(t.z) .. " (chunk unloaded, broken, or stuck)")
      note("turtle " .. id .. " silent for 20 minutes")
    end
  end
end

local function linkLoop()
  -- One timer, started again after every tick. Bench calls wait for the server and swallow other
  -- events (a second timer could be lost that way and never fire again); this one is always re-armed.
  local tick = os.startTimer(1)
  local nextState = os.clock() + 2
  while true do
    local e, a, b, c = os.pullEvent()
    if e == "timer" and a == tick then
      local ok, err = pcall(readInbox)
      if not ok then print("inbox: " .. tostring(err)) end
      if os.clock() >= nextState then
        pcall(foremanTick)
        pcall(writeState)
        nextState = os.clock() + 30
      end
      tick = os.startTimer(1)
    elseif e == "rednet_message" and c == "build" and type(b) == "table" then
      -- rednet_message: a = sender id, b = message, c = protocol
      local t = turtles[tostring(a)] or {}
      turtles[tostring(a)] = t
      t.id, t.job, t.last, t.state = a, b.job or t.job, stamp(), b.type
      if b.x then t.x, t.y, t.z = b.x, b.y, b.z end
      if b.fuel then t.fuel = b.fuel end
      if b.free then t.free = b.free end
      if b.facing then t.facing = b.facing end
      if b.reason then t.reason = b.reason end
      t.heard = now(); t.warned = nil
      if b.type == "stopped" then note("turtle " .. a .. " stopped: " .. tostring(b.reason)) end
      if b.type == "partial" then note("turtle " .. a .. " left blocks in " .. tostring(b.job) .. ": " .. tostring(b.reason)) end
      if b.type == "finished" then note("turtle " .. a .. " finished " .. tostring(b.job)) end
      foremanHears(a, b)
    elseif e == "projectbench_alert" then
      note(tostring(c))
    end
  end
end

if modem then rednet.open(peripheral.getName(modem)) end
print("planlink: computer " .. os.getComputerID() .. ", last command " .. last .. (modem and "" or " (no modem: no turtles, depot or board)"))
local server = fs.combine(here, "planserver")
if modem and (fs.exists(server) or fs.exists(server .. ".lua")) then
  parallel.waitForAny(linkLoop, function() shell.run(server) end)
else
  linkLoop()
end
