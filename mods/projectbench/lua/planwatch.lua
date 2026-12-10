-- planwatch: alerts for your builds. Run it on a computer next to a Projection Bench, with a
-- wireless modem (and, if you like, a monitor, a speaker and a chat box).
--
-- It tells you when
--   * a shown plan is finished,
--   * a block goes missing (or gets swapped) in a plan that was finished,
--   * a turtle builder stops, waits for items, finishes, or goes quiet (may be stuck).
--
-- Alerts go to: this screen, an attached monitor, a speaker (a short sound), a chat box
-- (any peripheral with say() or sendMessage(), e.g. Computronics or Plethora), rednet protocol
-- "alerts" (so other computers or a pocket computer can show them) and planwatch.log.
--
-- usage: planwatch [seconds between checks, default 10]

local INTERVAL = tonumber(({ ... })[1]) or 10
local QUIET_MINUTES = 10          -- a turtle that says nothing for this long may be stuck
local STATE_FILE = "planwatch.state"
local LOG_FILE = "planwatch.log"

local pb = peripheral.find("projection_bench")
if not pb then error("No Projection Bench next to this computer", 0) end

local modem = peripheral.find("modem", function(_, m) return m.isWireless == nil or m.isWireless() end)
if modem then rednet.open(peripheral.getName(modem)) end
local monitor = peripheral.find("monitor")
local speaker = peripheral.find("speaker")
local chat = peripheral.find("chatBox") or peripheral.find("chat_box") or peripheral.find("chat")
if not chat then
  for _, name in ipairs(peripheral.getNames()) do
    local m = peripheral.wrap(name)
    if m and (m.say or m.sendMessage) and peripheral.getType(name) ~= "modem" then chat = m break end
  end
end

-- state survives a restart: which plans were finished, and when each turtle last spoke
local state = { finished = {}, missingSent = {}, turtles = {} }
if fs.exists(STATE_FILE) then
  local h = fs.open(STATE_FILE, "r")
  local ok = textutils.unserialize(h.readAll())
  h.close()
  if type(ok) == "table" then
    state.finished = ok.finished or {}
    state.missingSent = ok.missingSent or {}
    state.turtles = ok.turtles or {}
  end
end
local function saveState()
  local h = fs.open(STATE_FILE, "w")
  h.write(textutils.serialize(state))
  h.close()
end

local lines = {}
local function show()
  if not monitor then return end
  monitor.setTextScale(0.5)
  monitor.clear()
  local w, h = monitor.getSize()
  monitor.setCursorPos(1, 1)
  monitor.setTextColour(colours.lightBlue)
  monitor.write("Build alerts")
  for i = 1, math.min(#lines, h - 1) do
    local l = lines[#lines - i + 1]
    monitor.setCursorPos(1, i + 1)
    monitor.setTextColour(l.colour)
    monitor.write(l.text:sub(1, w))
  end
end

local function alert(kind, text, colour)
  local stamp = textutils.formatTime(os.time(), true)
  local line = ("[%s] %s"):format(stamp, text)
  print(line)
  local h = fs.open(LOG_FILE, "a")
  h.writeLine(("day %d %s %s"):format(os.day(), kind, line))
  h.close()
  table.insert(lines, { text = line, colour = colour or colours.white })
  while #lines > 50 do table.remove(lines, 1) end
  show()
  if speaker and speaker.playNote then
    pcall(speaker.playNote, "pling", 1, kind == "problem" and 6 or 18)
  end
  if chat then
    pcall(chat.say or chat.sendMessage, "[Base] " .. text)
  end
  if modem then rednet.broadcast({ type = kind, text = text, time = os.time(), day = os.day() }, "alerts") end
end

-- ---------------------------------------------------------------- plans
local function checkPlans()
  local shown = pb.shown() or {}
  for _, p in ipairs(shown) do
    -- plans the server watches itself ("/pbplan watch") come in as projectbench_alert events instead
    local r = not p.watch and pb.progress(p.name)
    if r and r.unloaded == 0 and r.total > 0 then
      local wrong = r.missing + r.wrong + r.shouldBeEmpty
      if wrong == 0 and not state.finished[p.name] then
        state.finished[p.name] = true
        state.missingSent[p.name] = nil
        alert("done", ("Plan %s is finished (%d blocks)"):format(p.name, r.total), colours.lime)
        saveState()
      elseif wrong > 0 and state.finished[p.name] and state.missingSent[p.name] ~= wrong then
        state.missingSent[p.name] = wrong
        local where = {}
        for _, j in ipairs(pb.next(p.name, 3) or {}) do
          table.insert(where, ("%s %d %d %d"):format(j.kind, j.x, j.y, j.z))
        end
        alert("problem", ("Plan %s: %d block(s) no longer match (%s)"):format(p.name, wrong, table.concat(where, "; ")), colours.red)
        saveState()
      elseif wrong == 0 and state.missingSent[p.name] then
        state.missingSent[p.name] = nil
        alert("done", ("Plan %s is whole again"):format(p.name), colours.lime)
        saveState()
      end
    end
  end
end

-- ---------------------------------------------------------------- turtles (build.lua reports on protocol "build")
local function now() return os.day() * 24000 + os.time() * 1000 end   -- in-game ticks-ish

local function onBuild(id, m)
  if type(m) ~= "table" or not m.type then return end
  local t = state.turtles[id] or {}
  t.job, t.last, t.quietSent = m.job, now(), false
  if m.x then t.x, t.y, t.z = m.x, m.y, m.z end
  state.turtles[id] = t
  local who = ("Turtle %d (%s)"):format(id, tostring(m.job))
  local at = m.x and (" at %d %d %d"):format(m.x, m.y, m.z) or ""
  if m.type == "start" then
    t.active = true
    alert("info", who .. " started" .. at, colours.lightBlue)
  elseif m.type == "finished" then
    t.active = false
    alert("done", ("%s finished: %d placed, %d dug"):format(who, m.placed or 0, m.dug or 0), colours.lime)
  elseif m.type == "stopped" then
    t.active = false
    alert("problem", who .. " stopped" .. at .. ": " .. tostring(m.reason), colours.red)
  elseif m.type == "waiting" then
    local miss = type(m.missing) == "table" and table.concat(m.missing, ", ") or "items"
    if t.waitingFor ~= miss then
      t.waitingFor = miss
      alert("problem", who .. " is waiting for " .. miss, colours.orange)
    end
  elseif m.type == "layer" then
    t.waitingFor = nil
  end
  saveState()
end

local function checkQuiet()
  local limit = QUIET_MINUTES * 1200      -- 1200 ticks a minute
  for id, t in pairs(state.turtles) do
    if t.active and not t.quietSent and t.last and now() - t.last > limit then
      t.quietSent = true
      alert("problem", ("Turtle %d (%s) has said nothing for %d minutes, last at %s %s %s: it may be stuck")
        :format(id, tostring(t.job), QUIET_MINUTES, tostring(t.x), tostring(t.y), tostring(t.z)), colours.orange)
      saveState()
    end
  end
end

-- ---------------------------------------------------------------- main loop
print(("planwatch: checking every %ds%s%s%s%s"):format(INTERVAL, modem and ", rednet" or "",
  monitor and ", monitor" or "", speaker and ", speaker" or "", chat and ", chat box" or ""))
show()
local timer = os.startTimer(0)
while true do
  local ev = { os.pullEvent() }
  if ev[1] == "timer" and ev[2] == timer then
    local ok, err = pcall(checkPlans)
    if not ok then print("check failed: " .. tostring(err)) end
    checkQuiet()
    timer = os.startTimer(INTERVAL)
  elseif ev[1] == "rednet_message" and ev[4] == "build" then
    onBuild(ev[2], ev[3])
  elseif ev[1] == "projectbench_alert" then
    -- from the server: kind = done, whole, drift (a watched build changed) or zone (a machine stopped at a no-dig zone)
    local kind, text = ev[2], tostring(ev[4])
    local good = kind == "done" or kind == "whole"
    alert(good and "done" or "problem", text, good and colours.lime or colours.red)
  end
end
