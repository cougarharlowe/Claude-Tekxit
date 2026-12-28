-- A tiny voxel world and turtle for testing turtle programs outside Minecraft.
local S = {}
local world = {}
local function key(x, y, z) return x .. "," .. y .. "," .. z end
S.world = world
function S.get(x, y, z) return world[key(x, y, z)] end
function S.set(x, y, z, name) world[key(x, y, z)] = name end
local LIQUID = { ["minecraft:water"] = true, ["minecraft:lava"] = true }
local FALLS = { ["minecraft:gravel"] = true, ["minecraft:sand"] = true }
local UNBREAKABLE = { ["minecraft:bedrock"] = true }
S.sink = {}       -- everything put into any ender chest
S.moves = 0
S.digs = 0

local DX = { [0] = 0, 1, 0, -1 }
local DZ = { [0] = -1, 0, 1, 0 }

function S.newTurtle(x, y, z, f, fuel)
  local t = { x = x, y = y, z = z, f = f or 0, fuel = fuel or 100000, slots = {}, sel = 1 }
  for i = 1, 16 do t.slots[i] = nil end
  S.t = t
  local function front(dir)
    if dir == "Up" then return t.x, t.y + 1, t.z end
    if dir == "Down" then return t.x, t.y - 1, t.z end
    return t.x + DX[t.f], t.y, t.z + DZ[t.f]
  end
  local function solid(x, y, z) local b = S.get(x, y, z); return b ~= nil and not LIQUID[b] end
  local function settle(x, y, z) -- gravel/sand above (x,y,z) falls down
    local yy = y + 1
    while FALLS[S.get(x, yy, z) or ""] do
      local b = S.get(x, yy, z)
      S.set(x, yy, z, nil)
      local ty = yy
      while ty - 1 >= -64 and not solid(x, ty - 1, z) and not (x == t.x and ty - 1 == t.y and z == t.z) do ty = ty - 1 end
      S.set(x, ty, z, b)
      yy = yy + 1
    end
  end
  local function addItem(name)
    for i = 1, 16 do local s = t.slots[i]; if s and s.name == name and s.count < 64 then s.count = s.count + 1; return true end end
    if not t.slots[t.sel] then t.slots[t.sel] = { name = name, count = 1 }; return true end
    for i = 1, 16 do if not t.slots[i] then t.slots[i] = { name = name, count = 1 }; return true end end
    return false
  end
  local function move(dir)
    if t.fuel <= 0 then return false end
    local x, y, z = front(dir)
    if solid(x, y, z) then return false end
    t.x, t.y, t.z = x, y, z
    t.fuel = t.fuel - 1
    S.moves = S.moves + 1
    return true
  end
  local api = {}
  api.forward = function() return move("") end
  api.up = function() return move("Up") end
  api.down = function() return move("Down") end
  api.turnLeft = function() t.f = (t.f + 3) % 4; return true end
  api.turnRight = function() t.f = (t.f + 1) % 4; return true end
  for _, dir in ipairs({ "", "Up", "Down" }) do
    api["detect" .. dir] = function() return solid(front(dir)) end
    api["inspect" .. dir] = function()
      local b = S.get(front(dir))
      if not b then return false, "No block to inspect" end
      return true, { name = b, metadata = 0, state = {} }
    end
    api["dig" .. dir] = function()
      local x, y, z = front(dir)
      local b = S.get(x, y, z)
      if not b or LIQUID[b] or UNBREAKABLE[b] then return false end
      if b:find("^enderstorage:") then S.set(x, y, z, nil); return addItem(b) end
      S.set(x, y, z, nil)
      S.digs = S.digs + 1
      addItem(b == "minecraft:stone" and "minecraft:cobblestone" or b)
      settle(x, y, z)
      return true
    end
    api["place" .. dir] = function()
      local s = t.slots[t.sel]
      local x, y, z = front(dir)
      if not s or solid(x, y, z) then return false end
      S.set(x, y, z, s.name)
      s.count = s.count - 1
      if s.count == 0 then t.slots[t.sel] = nil end
      return true
    end
    api["drop" .. dir] = function(n)
      local s = t.slots[t.sel]
      if not s then return false end
      local b = S.get(front(dir))
      if not b or not b:find("^enderstorage:") then return false end
      S.sink[s.name] = (S.sink[s.name] or 0) + s.count
      t.slots[t.sel] = nil
      return true
    end
    api["attack" .. dir] = function() return false end
  end
  api.select = function(i) t.sel = i; return true end
  api.getSelectedSlot = function() return t.sel end
  api.getItemCount = function(i) local s = t.slots[i or t.sel]; return s and s.count or 0 end
  api.getItemDetail = function(i) local s = t.slots[i or t.sel]; if not s then return nil end; return { name = s.name, count = s.count, damage = 0 } end
  api.getFuelLevel = function() return t.fuel end
  api.getFuelLimit = function() return 100000 end
  api.refuel = function(n)
    local s = t.slots[t.sel]
    if not s or (s.name ~= "minecraft:coal" and s.name ~= "minecraft:coal_block") then return false end
    n = n or s.count
    local use = math.min(n, s.count)
    t.fuel = t.fuel + use * 80
    s.count = s.count - use
    if s.count == 0 then t.slots[t.sel] = nil end
    return true
  end
  turtle = api
  return t
end

function S.fill(x1, y1, z1, x2, y2, z2, name)
  for x = x1, x2 do for y = y1, y2 do for z = z1, z2 do S.set(x, y, z, name) end end end
end

function S.clearWorld() for k in pairs(world) do world[k] = nil end; for k in pairs(S.sink) do S.sink[k] = nil end; S.moves = 0; S.digs = 0 end

return S
