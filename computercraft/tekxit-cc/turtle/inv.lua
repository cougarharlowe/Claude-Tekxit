-- Inventory: slot 16 holds an Ender Chest (same colours as your dump pouch, so
-- everything mined goes into AE2), slot 15 holds fuel. Slots 1-14 fill with
-- what the turtle digs; when they're nearly full it unloads into the chest.
local M = { CHEST = 16, FUEL = 15, LAST = 14 }

function M.configure(cfg)
  M.CHEST = cfg.chestSlot or M.CHEST
  M.FUEL = cfg.fuelSlot or M.FUEL
  M.LAST = math.min(M.CHEST, M.FUEL) - 1
  M.burnable = cfg.burnable or { "^minecraft:coal$", "^minecraft:coal_block$" }
  M.chestPattern = cfg.chestPattern or "^enderstorage:"
end

function M.free()
  local n = 0
  for s = 1, M.LAST do if turtle.getItemCount(s) == 0 then n = n + 1 end end
  return n
end

function M.fuel()
  local f = turtle.getFuelLevel()
  if f == "unlimited" then return math.huge end
  return f
end

function M.hasChest()
  local d = turtle.getItemDetail(M.CHEST)
  return d ~= nil and d.name:find(M.chestPattern) ~= nil
end

local function isBurnable(d)
  if not d then return false end
  for _, p in ipairs(M.burnable) do if d.name:find(p) then return true end end
  return false
end

-- Burn fuel until the level reaches `want`: the fuel slot first, then mined coal.
function M.refuel(want)
  if M.fuel() >= want then return true end
  local slots = { M.FUEL }
  for s = 1, M.LAST do slots[#slots + 1] = s end
  for _, s in ipairs(slots) do
    local d = turtle.getItemDetail(s)
    if d and (s == M.FUEL or isBurnable(d)) then
      turtle.select(s)
      while M.fuel() < want and turtle.getItemCount(s) > 0 do
        if not turtle.refuel(1) then break end
      end
    end
    if M.fuel() >= want then break end
  end
  turtle.select(1)
  return M.fuel() >= want
end

-- Place the Ender Chest where there's room, empty slots 1-14 into it, pick it up.
function M.unload()
  if not M.hasChest() then return false, "no ender chest in slot " .. M.CHEST end
  local placed
  for _, side in ipairs({ "Up", "Down", "" }) do
    if not turtle["detect" .. side]() then
      turtle.select(M.CHEST)
      if turtle["place" .. side]() then placed = side; break end
    end
  end
  if not placed then turtle.select(1); return false, "no room to place the ender chest" end
  local full = false
  for s = 1, M.LAST do
    if turtle.getItemCount(s) > 0 and not isBurnable(turtle.getItemDetail(s)) then
      turtle.select(s)
      if not turtle["drop" .. placed]() then full = true end
    end
  end
  turtle.select(M.CHEST)
  local back = turtle["dig" .. placed]()
  turtle.select(1)
  if not back or not M.hasChest() then return false, "couldn't pick the ender chest back up" end
  if full then return false, "ender chest is full (is AE2 importing from it?)" end
  return true
end

return M
