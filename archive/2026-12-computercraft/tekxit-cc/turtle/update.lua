-- Download changed program files from the base computer's fleetcode/ folder.
-- Runs at start-up; if the base can't be reached the turtle uses what it has.
package.path = "lib/?.lua;" .. package.path
local PROTOCOL = "tekxit.code.v1"

local function checksum(s)
  local a, b = 1, 0
  for i = 1, #s do a = (a + s:byte(i)) % 65521; b = (b + a) % 65521 end
  return b * 65536 + a
end

local function readText(p)
  if not fs.exists(p) then return nil end
  local f = fs.open(p, "r"); local s = f.readAll(); f.close(); return s
end

for _, side in ipairs(peripheral.getNames()) do
  if peripheral.getType(side) == "modem" and not rednet.isOpen(side) then rednet.open(side) end
end

rednet.broadcast({ type = "manifest" }, PROTOCOL)
local baseId, msg = rednet.receive(PROTOCOL, 5)
if not baseId or type(msg) ~= "table" or msg.type ~= "manifest" then
  print("update: base not reachable, using local files")
  return
end
local changed = 0
for path, sum in pairs(msg.files or {}) do
  local cur = readText(path)
  if not cur or checksum(cur) ~= sum then
    rednet.send(baseId, { type = "get", path = path }, PROTOCOL)
    local id, f = rednet.receive(PROTOCOL, 5)
    if id == baseId and type(f) == "table" and f.path == path and f.content then
      local dir = fs.getDir(path)
      if dir ~= "" and not fs.exists(dir) then fs.makeDir(dir) end
      local h = fs.open(path, "w"); h.write(f.content); h.close()
      changed = changed + 1
    end
  end
end
print("update: " .. changed .. " file(s) updated from base " .. baseId)
