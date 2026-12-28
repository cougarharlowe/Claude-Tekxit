-- ask: talk to Claude from any computer. Type a question and press Enter. The answer shows up
-- here when Claude (from Cougar's PC) or the foreman has written it. Mirrors to a monitor if
-- one is attached. Idea and layout from cc-ai (RareMojo, MIT); nothing here touches the network.
-- Commands: /new starts a new conversation, /history shows this one again, /quit leaves.
package.path = "/lib/?.lua;" .. package.path
local store = require("store")
local asks = require("asks").new(store, "")

local mon = peripheral.find and peripheral.find("monitor")
if mon then mon.setTextScale(0.5) end
local state = store.readJSON("state/ask.json") or {}
local conversation = state.conversation or tostring(os.epoch("utc"))
local me = state.name or "PlayerName"

local function both(fn) fn(term) if mon then fn(mon) end end

local function wrapWrite(t, text, color)
  local w = t.getSize()
  if t.isColor and t.isColor() and color then t.setTextColor(color) end
  for line in (text .. "\n"):gmatch("(.-)\n") do
    local x = 1
    for word in line:gmatch("%S+%s*") do
      if x + #word - 1 > w and x > 1 then
        local _, y = t.getCursorPos(); local _, h = t.getSize()
        if y >= h then t.scroll(1); t.setCursorPos(1, h) else t.setCursorPos(1, y + 1) end
        x = 1
      end
      t.write(word); x = x + #word
    end
    local _, y = t.getCursorPos(); local _, h = t.getSize()
    if y >= h then t.scroll(1); t.setCursorPos(1, h) else t.setCursorPos(1, y + 1) end
  end
  if t.isColor and t.isColor() then t.setTextColor(colors.white) end
end

local function say(text, color) both(function(t) wrapWrite(t, text, color) end) end

local function showAnswer(a) say("Claude: " .. tostring(a.text), colors.lightBlue) end

local function save() store.writeJSON("state/ask.json", { conversation = conversation, name = me }) end

local function waitFor(id)
  local dots = 0
  while true do
    local a = asks.answer(id)
    if a then showAnswer(a); return true end
    local ev, key = os.pullEvent()
    if ev == "key" and key == keys.backspace then
      say("(still waiting in the background; it will show under /history)", colors.gray)
      return false
    end
    if ev == "timer" or ev == "char" then dots = (dots + 1) % 4 end
    os.startTimer(2)
  end
end

both(function(t) t.clear(); t.setCursorPos(1, 1) end)
say("Ask Claude. Your question is saved on this computer; Claude answers it the next time "
  .. "you message the thread (or within a minute if the foreman is on). /new, /history, /quit", colors.yellow)
for _, h in ipairs(asks.history(conversation, 3)) do
  say(me .. ": " .. h.ask.text, colors.white)
  if h.answer then showAnswer(h.answer) end
end

while true do
  term.setTextColor(colors.orange); write("> "); term.setTextColor(colors.white)
  local line = read()
  if line == "/quit" then break
  elseif line == "/new" then conversation = tostring(os.epoch("utc")); save(); say("New conversation.", colors.gray)
  elseif line == "/history" then
    for _, h in ipairs(asks.history(conversation, 10)) do
      say(me .. ": " .. h.ask.text, colors.white)
      if h.answer then showAnswer(h.answer) else say("(no answer yet)", colors.gray) end
    end
  elseif line and line:match("%S") then
    if mon then wrapWrite(mon, me .. ": " .. line, colors.white) end
    local w, h = (mon or term).getSize()
    local id = asks.ask(line, me, conversation, { w = w, h = h })
    save()
    say("(saved; waiting for Claude, Backspace to stop waiting)", colors.gray)
    os.startTimer(2)
    waitFor(id)
  end
end
