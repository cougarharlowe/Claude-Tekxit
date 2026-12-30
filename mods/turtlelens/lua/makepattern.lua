-- makepattern <recipe file> [dir | lens_link name] : makes AE2 patterns from a list of recipes.
--   makepattern recipes.lua            lens turtle facing a Pattern Terminal or AE2 Stuff Pattern Encoder
--   makepattern recipes.lua up         the same, machine above the turtle ("down" = below)
--   makepattern recipes.lua lens_link_0 [side]   a computer working through a Lens Link (blanks in the link)
-- The recipe file is a Lua table, one recipe per entry (false = empty square, rows left to right):
--   local i = { name = "minecraft:iron_ingot" }
--   return {
--     { label = "iron bars", mode = "crafting", inputs = { i, i, i,  i, i, i } },
--     { label = "iron dust", mode = "processing", inputs = {...}, outputs = {...} },
--   }
-- times = n makes the same pattern n times. Each pattern uses one blank; a recipe that fails uses none.
local args = { ... }
if not args[1] then print("makepattern <recipe file> [front|up|down | lens_link name [side]]") return end
local path = shell and shell.resolve(args[1]) or args[1]
if not fs.exists(path) then printError("No file " .. path) return end
local load, err = loadfile(path)
if not load then printError(err) return end
local ok, list = pcall(load)
if not ok or type(list) ~= "table" then printError("The recipe file must return a table: " .. tostring(list)) return end
if list.inputs then list = { list } end

local where, make = args[2] or "front", nil
if where == "front" or where == "up" or where == "down" then
  local lens = dofile(fs.exists("lens.lua") and "lens.lua" or "lib/lens.lua")
  if not lens.available() then printError("This turtle has no Lens Modem") return end
  make = function(spec) return lens.pattern(where, spec) end
else
  if peripheral.getType(where) ~= "lens_link" then printError("No Lens Link called " .. where) return end
  make = function(spec)
    local fine, a, b = pcall(peripheral.call, where, "pattern", args[3], spec)
    if not fine then return nil, a end
    return a, b
  end
end

local made, failed = 0, 0
for i, spec in ipairs(list) do
  local label = spec.label or ("recipe " .. i)
  for _ = 1, spec.times or 1 do
    local good, r = make(spec)
    if good then
      made = made + 1
      print(label .. ": " .. r.outputs[1].count .. " " .. r.outputs[1].label .. " -> slot " .. r.slot)
    else
      failed = failed + 1
      printError(label .. ": " .. tostring(r))
      break
    end
  end
end
print(made .. " patterns made, " .. failed .. " recipes failed")
