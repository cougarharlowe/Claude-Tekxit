-- Fleet protocol between the base computer and turtles (rednet over Ender Modems).
-- Every message is a table { v = 1, type = "...", from = <computer id>, t = <epoch ms>, data = {...} }.
local M = {}

M.PROTOCOL = "tekxit.fleet.v1"
M.VERSION = 1

-- turtle -> base
M.HELLO   = "hello"    -- data: { label, fuel, fuelLimit, pose, job }
M.STATUS  = "status"   -- data: { state, pose, fuel, job_id, progress, mined, free_slots }
M.DONE    = "done"     -- data: { job_id, result }
M.PROBLEM = "problem"  -- data: { job_id, kind, detail, pose, block }
M.MAP     = "map"      -- data: { blocks = { { x, y, z, "mod:block" }, ... } }  what the turtle saw
M.LENS_RESULT = "lens_result" -- data: { req, op, ok, result }
-- base -> turtle
M.ASSIGN  = "assign"   -- data: { job }
M.PAUSE   = "pause"
M.RESUME  = "resume"
M.RECALL  = "recall"   -- abandon job, go home
M.CANCEL  = "cancel"   -- abandon job, stay put
M.PING    = "ping"
M.LENS    = "lens"     -- data: { req, op = "pose"|"look"|"scan"|"sketch"|"photo", opts }  (Turtle Lens add-on)

function M.make(msgType, data)
  return { v = M.VERSION, type = msgType, from = os.getComputerID(),
    t = os.epoch and os.epoch("utc") or 0, data = data or {} }
end

function M.valid(msg)
  return type(msg) == "table" and msg.v == M.VERSION and type(msg.type) == "string"
end

-- Open every modem attached to this computer; returns how many were opened.
function M.openModems()
  local n = 0
  for _, side in ipairs(peripheral.getNames()) do
    if peripheral.getType(side) == "modem" then
      if not rednet.isOpen(side) then rednet.open(side) end
      n = n + 1
    end
  end
  return n
end

return M
