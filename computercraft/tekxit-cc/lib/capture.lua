-- A terminal that records what a program prints, so remote commands can send
-- their screen output back. Use with term.redirect(capture.new()).
local M = {}

function M.new(width, height)
  width, height = width or 51, height or 200
  local lines, x, y = {}, 1, 1
  local fg, bg, blink = 1, 32768, false
  local t = {}
  local function put(text)
    local line = lines[y] or ""
    if #line < x - 1 then line = line .. string.rep(" ", x - 1 - #line) end
    line = line:sub(1, x - 1) .. text .. line:sub(x + #text)
    lines[y] = line
    x = x + #text
  end
  function t.write(text) put(tostring(text)) end
  function t.blit(text) put(tostring(text)) end
  function t.clear() lines = {}; x, y = 1, 1 end
  function t.clearLine() lines[y] = "" end
  function t.getCursorPos() return x, y end
  function t.setCursorPos(nx, ny) x, y = math.floor(nx), math.floor(ny) end
  function t.setCursorBlink(b) blink = b end
  function t.getCursorBlink() return blink end
  function t.isColor() return true end
  t.isColour = t.isColor
  function t.getSize() return width, height end
  function t.scroll(n)
    local moved = {}
    for k, v in pairs(lines) do if k - n >= 1 then moved[k - n] = v end end
    lines = moved
  end
  function t.setTextColor(c) fg = c end
  t.setTextColour = t.setTextColor
  function t.setBackgroundColor(c) bg = c end
  t.setBackgroundColour = t.setBackgroundColor
  function t.getTextColor() return fg end
  t.getTextColour = t.getTextColor
  function t.getBackgroundColor() return bg end
  t.getBackgroundColour = t.getBackgroundColor
  function t.setPaletteColor() end
  t.setPaletteColour = t.setPaletteColor
  function t.getPaletteColor() return 0, 0, 0 end
  t.getPaletteColour = t.getPaletteColor
  function t.redirect() return t end
  -- Not part of the term API: read back what was printed.
  function t.text()
    local maxY = 0
    for k in pairs(lines) do if k > maxY then maxY = k end end
    local out = {}
    for i = 1, maxY do out[i] = (lines[i] or ""):gsub("%s+$", "") end
    return (table.concat(out, "\n"):gsub("\n+$", ""))
  end
  return t
end

return M
