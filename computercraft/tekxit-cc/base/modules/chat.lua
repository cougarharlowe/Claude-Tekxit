-- In-game chat commands through Plethora's chat recorder (in a Manipulator or
-- worn Neural Interface). Messages starting with the prefix are hidden from
-- other players and handled here:
--   !base status                    short status line
--   !base give 64 minecraft:torch   deliver to your pouch (crafts if needed)
--   !base craft 16 <item>           craft into AE2
--   !base on lava_gens | off lava_gens | pulse craft_steel 8
--   !base dig <job file name>       queue a job from jobs/library/<name>.json
--   !claude <anything>              saved in asks/ for Claude to answer (lib/asks.lua)
local M = { name = "chat" }

local function recorder()
  for _, n in ipairs(peripheral.getNames()) do
    local ok, p = pcall(peripheral.wrap, n)
    if ok and p and p.capture and (p.tell or p.say) then return p end
  end
  return nil
end

local function reply(p, text)
  if not p then return end
  if p.tell then pcall(p.tell, text) else pcall(p.say, text) end
end

local function words(s)
  local out = {}
  for w in s:gmatch("%S+") do out[#out + 1] = w end
  return out
end

function M.command(ctx, text, player)
  local w = words(text)
  local cmd = w[2]
  local call = function(kind, args) return ctx.modules.remote.dispatch(ctx, { kind = kind, args = args, from = "chat:" .. player }) end
  if cmd == "status" or cmd == nil then
    local alerts = #ctx.state.alerts
    return true, string.format("TPS %s, %d alerts, %d deliveries waiting", tostring(ctx.state.tps or "?"), alerts, #(ctx.state.deliveries or {}))
  elseif cmd == "give" then
    return call("deliver", { item = w[4], count = tonumber(w[3]) or 1, to = w[5] or "pouch", by = player })
  elseif cmd == "craft" then
    return call("craft", { item = w[4], count = tonumber(w[3]) or 1 })
  elseif cmd == "on" or cmd == "off" then
    return call("action", { name = w[3], state = cmd })
  elseif cmd == "pulse" then
    return call("action", { name = w[3], state = "pulse", count = tonumber(w[4]) or 1 })
  elseif cmd == "dig" then
    local job = ctx.store.readJSON(fs.combine("jobs/library", tostring(w[3]) .. ".json"))
    if not job then return false, "no job named " .. tostring(w[3]) end
    return call("job", { job = job })
  end
  return false, "unknown command " .. tostring(cmd)
end

function M.run(ctx)
  local p = recorder()
  if not p then
    -- no chat recorder: check again every minute
    while not p do sleep(60); p = recorder() end
  end
  local cfg = ctx.cfg.chat
  pcall(p.capture, "^" .. cfg.prefix:gsub("%p", "%%%0"))
  pcall(p.capture, "^" .. cfg.askPrefix:gsub("%p", "%%%0"))
  local asks = require("asks").new(ctx.store, "")
  local waiting = {} -- ask id -> true: chat asks whose answer should be said in chat
  local timer = os.startTimer(10)
  while true do
    -- chat_capture event: message, pattern, player name, uuid (order checked in the test)
    local ev = { os.pullEvent() }
    if ev[1] == "timer" and ev[2] == timer then
      for id in pairs(waiting) do
        local a = asks.answer(id)
        if a then reply(p, "Claude: " .. tostring(a.text)); waiting[id] = nil end
      end
      timer = os.startTimer(10)
    end
    if ev[1] == "chat_capture" then
    local text, player = ev[2], ev[4]
    if type(player) ~= "string" then player = ev[3] end
    if type(text) ~= "string" then text = "" end
    if not cfg.players[player] then
      reply(p, "Sorry, " .. tostring(player) .. " can't give base orders.")
    elseif text:sub(1, #cfg.askPrefix) == cfg.askPrefix then
      local id = asks.ask(text:sub(#cfg.askPrefix + 2), player, "chat", { w = 51, h = 10 })
      waiting[id] = true
      reply(p, "Saved for Claude. The answer will be said here.")
    else
      local ok, res = M.command(ctx, text, player)
      reply(p, (ok and "OK: " or "Failed: ") .. (type(res) == "table" and ctx.json.encode(res) or tostring(res)))
    end
    end
  end
end

return M
