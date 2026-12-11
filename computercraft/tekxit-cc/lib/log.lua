-- Rotating text log. One line per event: "<epoch ms> <LEVEL> <message>".
local M = { path = "logs/main.log", maxBytes = 64 * 1024, echo = false }

local function now()
  if os.epoch then return os.epoch("utc") end
  return math.floor(os.clock() * 1000)
end
M.now = now

function M.setup(path, maxBytes, echo)
  M.path = path or M.path
  M.maxBytes = maxBytes or M.maxBytes
  M.echo = echo or false
end

local function rotate()
  if fs.exists(M.path) and fs.getSize(M.path) > M.maxBytes then
    local old = M.path .. ".1"
    if fs.exists(old) then fs.delete(old) end
    fs.move(M.path, old)
  end
end

function M.write(level, fmt, ...)
  local ok, msg = pcall(string.format, fmt, ...)
  if not ok then msg = tostring(fmt) end
  local line = string.format("%d %s %s", now(), level, msg)
  pcall(function()
    rotate()
    local dir = fs.getDir(M.path)
    if dir ~= "" and not fs.exists(dir) then fs.makeDir(dir) end
    local f = fs.open(M.path, "a")
    if f then f.writeLine(line); f.close() end
  end)
  if M.echo then print(line) end
  return line
end

function M.info(...) return M.write("INFO", ...) end
function M.warn(...) return M.write("WARN", ...) end
function M.error(...) return M.write("ERROR", ...) end
function M.debug(...) if M.verbose then return M.write("DEBUG", ...) end end

return M
