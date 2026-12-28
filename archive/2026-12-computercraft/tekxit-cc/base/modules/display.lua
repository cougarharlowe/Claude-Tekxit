-- Monitor wall: readings with bars, alerts, outputs and turtles.
local M = { name = "display" }

local function monitors(ctx)
  local list = {}
  if ctx.cfg.display.monitors then
    for _, n in ipairs(ctx.cfg.display.monitors) do local m = peripheral.wrap(n); if m then list[#list + 1] = m end end
  else
    for _, n in ipairs(peripheral.getNames()) do
      if peripheral.getType(n) == "monitor" then list[#list + 1] = peripheral.wrap(n) end
    end
  end
  return list
end

local function bar(m, x, y, w, pct, col)
  m.setCursorPos(x, y)
  local filled = math.floor(w * math.max(0, math.min(100, pct)) / 100 + 0.5)
  m.setBackgroundColor(col); m.write(string.rep(" ", filled))
  m.setBackgroundColor(colors.gray); m.write(string.rep(" ", w - filled))
  m.setBackgroundColor(colors.black)
end

local function line(m, y, text, col)
  m.setCursorPos(1, y); m.setTextColor(col or colors.white); m.write(text)
end

function M.draw(ctx, m)
  m.setBackgroundColor(colors.black); m.clear()
  pcall(m.setTextScale, ctx.cfg.display.scale or 0.5)
  local w, h = m.getSize()
  local y = 1
  line(m, y, string.format("Tekxit base  TPS %s", tostring(ctx.state.tps or "?")), colors.yellow); y = y + 2
  local names = {}
  for alias in pairs(ctx.state.readings) do names[#names + 1] = alias end
  table.sort(names)
  for _, alias in ipairs(names) do
    if y > h - 8 then break end
    local d = ctx.state.readings[alias].data or {}
    local pct = d.pct or d.fieldPct or d.fuelPct
    line(m, y, alias:sub(1, 16), colors.lightGray)
    if type(pct) == "number" then
      bar(m, 18, y, math.max(5, w - 26), pct, pct < 20 and colors.red or (pct < 50 and colors.orange or colors.lime))
      m.setCursorPos(w - 6, y); m.setTextColor(colors.white); m.write(string.format("%5.1f%%", pct))
    elseif d.rpm then m.setCursorPos(18, y); m.write(string.format("%d RPM", d.rpm))
    end
    y = y + 1
  end
  y = y + 1
  for _, a in ipairs(ctx.state.alerts) do
    if y > h - 4 then break end
    line(m, y, "! " .. a.msg, a.level == "error" and colors.red or colors.orange); y = y + 1
  end
  local turtles = 0
  for _, t in pairs(ctx.state.fleet) do
    if y > h then break end
    turtles = turtles + 1
    line(m, y, string.format("%s %s fuel %s %s", t.label or t.id, t.state or "?", tostring(t.fuel or "?"),
      t.progress and (math.floor((t.progress.pct or 0)) .. "%") or ""), colors.cyan)
    y = y + 1
  end
end

function M.run(ctx)
  while true do
    for _, m in ipairs(monitors(ctx)) do pcall(M.draw, ctx, m) end
    sleep(ctx.cfg.display.every or 5)
  end
end

return M
