-- board: the build board for the command deck. A monitor (any size, bigger is better) and a
-- wireless modem; it asks planserver for every shown plan and listens to the turtles and alerts.
--
--   board            refresh every 10 seconds
--   board 30         every 30 seconds
--
-- Shows, for each plan: a bar with % done, blocks still to place / wrong / to dig, and the three
-- items it needs most. Then each turtle: its job, where it is, what it is doing, fuel. Then the
-- newest alerts (from planwatch and from the server's drift watch).

local INTERVAL = tonumber(({ ... })[1]) or 10
local mon = peripheral.find("monitor")
local modem = peripheral.find("modem", function(_, m) return m.isWireless == nil or m.isWireless() end)
if not modem then error("board needs a wireless or ender modem", 0) end
rednet.open(peripheral.getName(modem))
local out = mon or term
if mon then mon.setTextScale(0.5) end
local C = colours or colors

local plans, turtles, alerts, lastStatus = {}, {}, {}, nil

local function now() return os.day() * 24000 + os.time() * 1000 end
local function clock() return textutils.formatTime(os.time(), true) end

local function addAlert(text, colour)
  table.insert(alerts, 1, { text = "[" .. clock() .. "] " .. text, colour = colour or C.white })
  while #alerts > 30 do table.remove(alerts) end
end

local function line(y, text, colour, bg)
  local w = out.getSize()
  out.setCursorPos(1, y)
  if bg then out.setBackgroundColour(bg) end
  out.setTextColour(colour or C.white)
  out.write((text .. string.rep(" ", w)):sub(1, w))
  out.setBackgroundColour(C.black)
end

local function bar(y, label, pct, colour)
  local w = out.getSize()
  local lw = math.min(18, math.floor(w / 3))
  local bw = w - lw - 6
  local fill = math.floor(bw * pct / 100 + 0.5)
  out.setCursorPos(1, y)
  out.setTextColour(C.white)
  out.write((label .. string.rep(" ", lw)):sub(1, lw))
  out.setBackgroundColour(colour)
  out.write(string.rep(" ", fill))
  out.setBackgroundColour(C.grey or C.gray)
  out.write(string.rep(" ", bw - fill))
  out.setBackgroundColour(C.black)
  out.write((" " .. pct .. "%   "):sub(1, 6))
end

local function draw()
  local w, h = out.getSize()
  out.setBackgroundColour(C.black)
  out.clear()
  local y = 1
  line(y, "BUILD BOARD  " .. clock() .. (lastStatus and "" or "  (no answer from planserver)"), C.yellow); y = y + 2
  if #plans == 0 then line(y, "No plans shown", C.lightGrey or C.lightGray); y = y + 1 end
  for _, p in ipairs(plans) do
    if y > h - 4 then break end
    local pr = p.progress or {}
    local total = pr.total or 0
    local pct = total > 0 and math.floor(100 * (pr.done or 0) / total) or 0
    local colour = pct >= 100 and C.lime or (pct >= 50 and C.yellow or C.orange)
    bar(y, p.name .. (p.watch and "*" or ""), pct, colour); y = y + 1
    local parts = {}
    if (pr.missing or 0) > 0 then parts[#parts + 1] = pr.missing .. " to place" end
    if (pr.wrong or 0) + (pr.wrongFacing or 0) > 0 then parts[#parts + 1] = (pr.wrong or 0) + (pr.wrongFacing or 0) .. " wrong" end
    if (pr.shouldBeEmpty or 0) > 0 then parts[#parts + 1] = pr.shouldBeEmpty .. " to dig" end
    if (pr.unverified or 0) > 0 then parts[#parts + 1] = pr.unverified .. " unverified" end
    if (pr.unloaded or 0) > 0 then parts[#parts + 1] = pr.unloaded .. " not loaded" end
    if #parts == 0 then parts[1] = "complete" end
    line(y, "  " .. table.concat(parts, ", ") .. (p.top and #p.top > 0 and ("  needs: " .. table.concat(p.top, ", ")) or ""),
      C.lightGrey or C.lightGray); y = y + 1
  end
  y = y + 1
  line(y, "TURTLES", C.yellow); y = y + 1
  local ids = {}
  for id in pairs(turtles) do ids[#ids + 1] = id end
  table.sort(ids)
  if #ids == 0 then line(y, "  none heard yet", C.lightGrey or C.lightGray); y = y + 1 end
  for _, id in ipairs(ids) do
    if y > h - 2 then break end
    local t = turtles[id]
    local colour = (t.state == "stopped" or t.state == "waiting") and C.red or (t.state == "finished" and C.lime or C.white)
    line(y, ("  #%d %-10s %-8s at %s %s %s  fuel %s%s"):format(id, tostring(t.job):sub(1, 10), t.state, tostring(t.x), tostring(t.y),
      tostring(t.z), tostring(t.fuel or "?"), t.note and ("  " .. t.note) or ""), colour); y = y + 1
  end
  y = y + 1
  if y <= h then line(y, "ALERTS", C.yellow); y = y + 1 end
  for _, a in ipairs(alerts) do
    if y > h then break end
    line(y, "  " .. a.text, a.colour); y = y + 1
  end
end

local function ask()
  rednet.broadcast({ type = "status" }, "plan")
end

local function onBuild(from, m)
  if m.type == "alert" then addAlert(tostring(m.text), C.red) return end
  local t = turtles[from] or { job = m.job, state = "?" }
  turtles[from] = t
  t.seen = now()
  t.job = m.job or t.job
  if m.x then t.x, t.y, t.z = m.x, m.y, m.z end
  if m.fuel then t.fuel = m.fuel end
  t.note = nil
  if m.type == "start" then t.state = "building"
  elseif m.type == "layer" then t.state = "building"; t.note = "layer y" .. tostring(m.layer)
  elseif m.type == "finished" then t.state = "finished"; addAlert("Turtle " .. from .. " finished " .. tostring(m.job), C.lime)
  elseif m.type == "stopped" then t.state = "stopped"; t.note = m.reason; addAlert("Turtle " .. from .. " stopped: " .. tostring(m.reason), C.red)
  elseif m.type == "partial" then t.state = "stopped"; t.note = m.reason; addAlert("Turtle " .. from .. " left blocks: " .. tostring(m.reason), C.orange)
  elseif m.type == "need" then t.state = "restock"
  elseif m.type == "waiting" then t.state = "waiting"; t.note = m.missing and table.concat(m.missing, ", ") or nil
  elseif m.type == "goto" then t.state = "going"; t.note = m.to
  elseif m.type == "order" then t.state = "ordering" end
end

ask()
draw()
local timer = os.startTimer(INTERVAL)
while true do
  local e, a, b, c = os.pullEvent()
  if e == "timer" and a == timer then
    ask()
    draw()
    timer = os.startTimer(INTERVAL)
  elseif e == "rednet_message" then
    if c == "plan" and type(b) == "table" and b.type == "status" then
      plans, lastStatus = b.plans or {}, now()
      draw()
    elseif c == "build" and type(b) == "table" then
      onBuild(a, b)
      draw()
    elseif c == "alerts" and type(b) == "table" then
      local k = b.kind or b.type
      addAlert(tostring(b.text), k == "done" and C.lime or (k == "info" and C.white or C.red))
      draw()
    end
  elseif e == "monitor_resize" or e == "term_resize" then
    draw()
  end
end
