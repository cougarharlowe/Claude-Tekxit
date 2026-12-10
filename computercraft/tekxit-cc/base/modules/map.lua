-- Block map: what the turtles (and the Turtle Lens scan) have seen, so Claude can look at
-- the dug-out rooms and at what turtles ran into without copying the world.
-- Idea from turtle-control (PrintedScript / ottomated, MIT), which keeps a block map from turtle reports.
--
-- Stored compactly because a ComputerCraft computer only has 1 MB of disk by default:
--   map/r.<rx>.<rz>.json = { palette = { "minecraft:stone", ... }, cells = { ["<packed>"] = <palette index> } }
-- One region is 64 x 64 columns; packed = lx + 64 * (lz + 64 * y).
local M = { name = "map" }
local REGION = 64

local function rkey(x, z) return math.floor(x / REGION) .. "." .. math.floor(z / REGION) end
local function pack(x, y, z) return (x % REGION) + REGION * ((z % REGION) + REGION * y) end
local function unpack(rk, p)
  local rx, rz = rk:match("^(-?%d+)%.(-?%d+)$")
  local lx = p % REGION; p = (p - lx) / REGION
  local lz = p % REGION; local y = (p - lz) / REGION
  return tonumber(rx) * REGION + lx, y, tonumber(rz) * REGION + lz
end
M._pack, M._unpack, M._rkey = pack, unpack, rkey

local function dir(ctx) return (ctx.cfg.map and ctx.cfg.map.dir) or "map" end
local function path(ctx, rk) return fs.combine(dir(ctx), "r." .. rk .. ".json") end

local function region(ctx, rk)
  local m = ctx.state.map
  local r = m.regions[rk]
  if not r then
    r = ctx.store.readJSON(path(ctx, rk)) or {}
    r.palette = r.palette or {}
    r.cells = r.cells or {}
    r.index = {}
    for i, name in ipairs(r.palette) do r.index[name] = i end
    m.regions[rk] = r
  end
  m.used[rk] = ctx.now()
  return r
end

function M.init(ctx)
  ctx.state.map = { regions = {}, dirty = {}, used = {}, added = 0 }
end

-- blocks: { { x, y, z, "mod:block" }, ... }; source: who saw them (turtle id, "lens")
function M.add(ctx, blocks, source)
  local m = ctx.state.map
  if not m then return 0 end
  local n = 0
  for _, b in ipairs(blocks or {}) do
    local x, y, z, name = tonumber(b[1]), tonumber(b[2]), tonumber(b[3]), b[4]
    if x and y and z and y >= 0 and y < 256 and type(name) == "string" then
      local rk = rkey(x, z)
      local r = region(ctx, rk)
      local i = r.index[name]
      if not i then r.palette[#r.palette + 1] = name; i = #r.palette; r.index[name] = i end
      r.cells[tostring(pack(x, y, z))] = i
      m.dirty[rk] = true
      n = n + 1
    end
  end
  m.added = m.added + n
  return n
end

function M.flush(ctx)
  local m = ctx.state.map
  for rk in pairs(m.dirty) do
    local r = m.regions[rk]
    if r then ctx.store.writeJSON(path(ctx, rk), { palette = r.palette, cells = r.cells }) end
  end
  m.dirty = {}
  -- keep at most 6 regions in memory
  local keys = {}
  for rk in pairs(m.regions) do keys[#keys + 1] = rk end
  table.sort(keys, function(a, b) return (m.used[a] or 0) > (m.used[b] or 0) end)
  for i = 7, #keys do m.regions[keys[i]] = nil; m.used[keys[i]] = nil end
end

-- Blocks inside a box, at most `limit` of them: { { x, y, z, name }, ... }
function M.box(ctx, min, max, limit)
  limit = limit or 5000
  local out = {}
  for rx = math.floor(min[1] / REGION), math.floor(max[1] / REGION) do
    for rz = math.floor(min[3] / REGION), math.floor(max[3] / REGION) do
      local rk = rx .. "." .. rz
      if ctx.state.map.regions[rk] or fs.exists(path(ctx, rk)) then
        local r = region(ctx, rk)
        for p, i in pairs(r.cells) do
          local x, y, z = unpack(rk, tonumber(p))
          if x >= min[1] and x <= max[1] and y >= min[2] and y <= max[2] and z >= min[3] and z <= max[3] then
            out[#out + 1] = { x, y, z, r.palette[i] }
            if #out >= limit then return out, true end
          end
        end
      end
    end
  end
  return out, false
end

function M.run(ctx)
  while true do
    sleep((ctx.cfg.map and ctx.cfg.map.flushEvery) or 30)
    M.flush(ctx)
  end
end

M.handlers = {
  -- { kind = "map", args = { op = "box", min = {x,y,z}, max = {x,y,z}, limit } } or { op = "stats" } or { op = "flush" }
  map = function(ctx, a)
    if a.op == "flush" then M.flush(ctx); return true, { flushed = true } end
    if a.op == "box" then
      if type(a.min) ~= "table" or type(a.max) ~= "table" then return false, "box needs min and max" end
      local list, cut = M.box(ctx, a.min, a.max, a.limit)
      return true, { blocks = list, truncated = cut }
    end
    local files = fs.exists(dir(ctx)) and fs.list(dir(ctx)) or {}
    local bytes = 0
    for _, f in ipairs(files) do bytes = bytes + fs.getSize(fs.combine(dir(ctx), f)) end
    return true, { regions = #files, bytes = bytes, added_since_start = ctx.state.map.added }
  end,
}

return M
