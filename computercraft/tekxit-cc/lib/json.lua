-- Small JSON encoder/decoder (pure Lua 5.1, works in CC: Tweaked and plain Lua).
-- Used instead of textutils so the same code runs in tests outside Minecraft.
local M = {}

local escapes = { ['"'] = '\\"', ['\\'] = '\\\\', ['\b'] = '\\b', ['\f'] = '\\f',
  ['\n'] = '\\n', ['\r'] = '\\r', ['\t'] = '\\t' }

local function isArray(t)
  local n = 0
  for k in pairs(t) do
    if type(k) ~= "number" or k < 1 or k % 1 ~= 0 then return false end
    n = n + 1
  end
  for i = 1, n do if t[i] == nil then return false end end
  return true, n
end

local function encode(v, indent, depth, seen)
  local tv = type(v)
  if tv == "nil" then return "null"
  elseif tv == "boolean" then return v and "true" or "false"
  elseif tv == "number" then
    if v ~= v or v == math.huge or v == -math.huge then return "null" end
    if v % 1 == 0 and math.abs(v) < 1e15 then return string.format("%d", v) end
    return string.format("%.6g", v)
  elseif tv == "string" then
    return '"' .. v:gsub('[%c"\\]', function(c)
      return escapes[c] or string.format("\\u%04x", c:byte())
    end) .. '"'
  elseif tv == "table" then
    if seen[v] then error("json: cycle in table") end
    seen[v] = true
    local nl, pad, pad2 = "", "", ""
    if indent then
      nl = "\n"; pad = string.rep(indent, depth + 1); pad2 = string.rep(indent, depth)
    end
    local out = {}
    local arr, n = isArray(v)
    if arr and n > 0 then
      for i = 1, n do out[#out + 1] = pad .. encode(v[i], indent, depth + 1, seen) end
      seen[v] = nil
      return "[" .. nl .. table.concat(out, "," .. nl) .. nl .. pad2 .. "]"
    end
    local keys = {}
    for k in pairs(v) do keys[#keys + 1] = tostring(k) end
    if #keys == 0 then seen[v] = nil; return "{}" end
    table.sort(keys)
    for _, k in ipairs(keys) do
      local val = v[k]
      if val == nil then val = v[tonumber(k)] end
      out[#out + 1] = pad .. encode(k, nil, 0, seen) .. (indent and ": " or ":") ..
        encode(val, indent, depth + 1, seen)
    end
    seen[v] = nil
    return "{" .. nl .. table.concat(out, "," .. nl) .. nl .. pad2 .. "}"
  else
    return "null" -- functions, userdata: dropped
  end
end

function M.encode(v, pretty)
  return encode(v, pretty and "  " or nil, 0, {})
end

-- Decoder ---------------------------------------------------------------
local function decodeError(s, i, msg)
  error(string.format("json: %s at position %d", msg, i), 0)
end

local function skip(s, i)
  local _, e = s:find("^[ \n\r\t]*", i)
  return e + 1
end

local parseValue

local function parseString(s, i)
  local out, j = {}, i + 1
  while true do
    local c = s:sub(j, j)
    if c == "" then decodeError(s, j, "unterminated string") end
    if c == '"' then return table.concat(out), j + 1 end
    if c == "\\" then
      local e = s:sub(j + 1, j + 1)
      local map = { b = "\b", f = "\f", n = "\n", r = "\r", t = "\t", ['"'] = '"', ["\\"] = "\\", ["/"] = "/" }
      if map[e] then out[#out + 1] = map[e]; j = j + 2
      elseif e == "u" then
        local hex = s:sub(j + 2, j + 5)
        local code = tonumber(hex, 16) or decodeError(s, j, "bad \\u escape")
        if code < 128 then out[#out + 1] = string.char(code)
        elseif code < 2048 then
          out[#out + 1] = string.char(192 + math.floor(code / 64), 128 + code % 64)
        else
          out[#out + 1] = string.char(224 + math.floor(code / 4096),
            128 + math.floor(code / 64) % 64, 128 + code % 64)
        end
        j = j + 6
      else decodeError(s, j, "bad escape") end
    else
      out[#out + 1] = c; j = j + 1
    end
  end
end

function parseValue(s, i)
  i = skip(s, i)
  local c = s:sub(i, i)
  if c == "{" then
    local t = {}
    i = skip(s, i + 1)
    if s:sub(i, i) == "}" then return t, i + 1 end
    while true do
      i = skip(s, i)
      if s:sub(i, i) ~= '"' then decodeError(s, i, "expected key") end
      local k; k, i = parseString(s, i)
      i = skip(s, i)
      if s:sub(i, i) ~= ":" then decodeError(s, i, "expected ':'") end
      local v; v, i = parseValue(s, i + 1)
      t[k] = v
      i = skip(s, i)
      local d = s:sub(i, i)
      if d == "}" then return t, i + 1 end
      if d ~= "," then decodeError(s, i, "expected ',' or '}'") end
      i = i + 1
    end
  elseif c == "[" then
    local t, n = {}, 0
    i = skip(s, i + 1)
    if s:sub(i, i) == "]" then return t, i + 1 end
    while true do
      local v; v, i = parseValue(s, i)
      n = n + 1; t[n] = v
      i = skip(s, i)
      local d = s:sub(i, i)
      if d == "]" then return t, i + 1 end
      if d ~= "," then decodeError(s, i, "expected ',' or ']'") end
      i = i + 1
    end
  elseif c == '"' then return parseString(s, i)
  elseif s:sub(i, i + 3) == "true" then return true, i + 4
  elseif s:sub(i, i + 4) == "false" then return false, i + 5
  elseif s:sub(i, i + 3) == "null" then return nil, i + 4
  else
    local num = s:match("^-?%d+%.?%d*[eE]?[-+]?%d*", i)
    if not num or num == "" then decodeError(s, i, "unexpected character '" .. c .. "'") end
    return tonumber(num), i + #num
  end
end

function M.decode(s)
  if type(s) ~= "string" then error("json: expected string", 0) end
  local v, i = parseValue(s, 1)
  i = skip(s, i)
  if i <= #s then decodeError(s, i, "trailing data") end
  return v
end

return M
