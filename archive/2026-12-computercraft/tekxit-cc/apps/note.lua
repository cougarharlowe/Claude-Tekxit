-- note: leave a note for Claude about a place, e.g. "dig a 9x9 room here" or "these pipes leak".
-- Idea from ClaudeCraft (BigPixelLab, MIT): mark an area with a quill and write a note that the
-- agent picks up. Here you mark corners by coordinates (F3 screen) or by GPS if one is built.
--   note pos1 [x y z]      first corner (no numbers: GPS)
--   note pos2 [x y z]      second corner (optional)
--   note add <text>        save a note for the marked area (or for pos1 alone)
--   note list              show notes; note clear <n> removes one
-- Notes are kept in notes/notes.json on this computer; Claude reads them from the PC.
package.path = "/lib/?.lua;" .. package.path
local store = require("store")
local FILE = "notes/notes.json"
local SEL = "state/note-selection.json"
local args = { ... }

local function here()
  if gps then local x, y, z = gps.locate(2); if x then return { math.floor(x), math.floor(y), math.floor(z) } end end
  return nil
end

local function pos(i)
  if args[i] and args[i + 2] then
    local x, y, z = tonumber(args[i]), tonumber(args[i + 1]), tonumber(args[i + 2])
    if x and y and z then return { x, y, z } end
  end
  return here()
end

local notes = store.readJSON(FILE) or {}
local sel = store.readJSON(SEL) or {}
local cmd = args[1]

if cmd == "pos1" or cmd == "pos2" then
  local p = pos(2)
  if not p then print("No GPS here. Type the numbers from your F3 screen: note " .. cmd .. " 233 64 312"); return end
  sel[cmd] = p
  store.writeJSON(SEL, sel)
  print(cmd .. " = " .. table.concat(p, ", "))
elseif cmd == "add" then
  local text = table.concat(args, " ", 2)
  if text == "" then print("note add <what Claude should know>"); return end
  local a, b = sel.pos1 or here(), sel.pos2
  local box
  if a and b then
    box = { min = { math.min(a[1], b[1]), math.min(a[2], b[2]), math.min(a[3], b[3]) },
            max = { math.max(a[1], b[1]), math.max(a[2], b[2]), math.max(a[3], b[3]) } }
  elseif a then box = { min = a, max = a } end
  notes[#notes + 1] = { text = text, box = box, t = os.epoch("utc"), from = os.getComputerLabel() or ("computer " .. os.getComputerID()), taken = false }
  store.writeJSON(FILE, notes, true)
  store.writeJSON(SEL, {})
  print("Saved note " .. #notes .. (box and (" at " .. table.concat(box.min, ",") .. (b and (" to " .. table.concat(box.max, ",")) or "")) or " (no place)"))
elseif cmd == "clear" and tonumber(args[2]) then
  table.remove(notes, tonumber(args[2]))
  store.writeJSON(FILE, notes, true)
  print("Removed.")
else
  if #notes == 0 then print("No notes. note pos1 / note pos2 / note add <text>") end
  for i, n in ipairs(notes) do
    print(i .. ". " .. (n.taken and "[seen] " or "") .. n.text .. (n.box and ("  @" .. table.concat(n.box.min, ",")) or ""))
  end
end
