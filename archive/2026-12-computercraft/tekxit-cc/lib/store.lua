-- File helpers: atomic JSON writes, reads, appends, Lua-table config loading.
local json = require("json")
local M = {}

local function ensureDir(path)
  local dir = fs.getDir(path)
  if dir ~= "" and not fs.exists(dir) then fs.makeDir(dir) end
end
M.ensureDir = ensureDir

function M.readText(path)
  if not fs.exists(path) then return nil end
  local f = fs.open(path, "r")
  if not f then return nil end
  local s = f.readAll()
  f.close()
  return s
end

-- Write to a temp file, then swap it in, so readers never see half a file.
function M.writeText(path, text)
  ensureDir(path)
  local tmp = path .. ".tmp"
  local f = fs.open(tmp, "w")
  if not f then return false, "cannot open " .. tmp end
  f.write(text)
  f.close()
  if fs.exists(path) then fs.delete(path) end
  fs.move(tmp, path)
  return true
end

function M.writeJSON(path, value, pretty)
  return M.writeText(path, json.encode(value, pretty))
end

function M.readJSON(path)
  local s = M.readText(path)
  if not s or s == "" then return nil end
  local ok, v = pcall(json.decode, s)
  if ok then return v end
  return nil, v
end

function M.appendLine(path, line)
  ensureDir(path)
  local f = fs.open(path, "a")
  if not f then return false end
  f.writeLine(line)
  f.close()
  return true
end

-- Keep only the last `keep` lines of a file (used for history.csv).
function M.trimLines(path, keep)
  local s = M.readText(path)
  if not s then return end
  local lines = {}
  for line in s:gmatch("[^\n]+") do lines[#lines + 1] = line end
  if #lines <= keep then return end
  local out = {}
  for i = #lines - keep + 1, #lines do out[#out + 1] = lines[i] end
  M.writeText(path, table.concat(out, "\n") .. "\n")
end

-- Compile a chunk from a string with an environment, in CC (Lua 5.2-style load)
-- and in plain Lua 5.1 (loadstring + setfenv).
function M.compile(src, name, env)
  local ok, fn, err = pcall(load, src, name, "t", env)
  if ok and fn then return fn end
  if loadstring then
    fn, err = loadstring(src, name)
    if fn and env and setfenv then setfenv(fn, env) end
    return fn, err
  end
  return nil, err or fn
end

-- Config files are Lua that `return { ... }`.
function M.loadLua(path)
  local src = M.readText(path)
  if not src then return nil, "missing " .. path end
  local fn, err = M.compile(src, "@" .. path, {})
  if not fn then return nil, err end
  local ok, v = pcall(fn)
  if not ok then return nil, v end
  return v
end

function M.merge(base, over)
  if type(base) ~= "table" or type(over) ~= "table" then
    if over == nil then return base end
    return over
  end
  local out = {}
  for k, v in pairs(base) do out[k] = v end
  for k, v in pairs(over) do
    if type(v) == "table" and type(out[k]) == "table" and not v[1] and not out[k][1] then
      out[k] = M.merge(out[k], v)
    else
      out[k] = v
    end
  end
  return out
end

-- Load defaults, then the user's overrides from `localPath` if it exists.
function M.loadConfig(defaultPath, localPath)
  local base, err = M.loadLua(defaultPath)
  if not base then error("config: " .. tostring(err), 0) end
  if localPath and fs.exists(localPath) then
    local over, err2 = M.loadLua(localPath)
    if not over then error("config: " .. tostring(err2), 0) end
    base = M.merge(base, over)
  end
  return base
end

return M
