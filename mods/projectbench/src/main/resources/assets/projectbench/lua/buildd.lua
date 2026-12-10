-- buildd: a turtle that waits for build orders. Put it on a mining turtle with a wireless modem,
-- an ender chest in slot 16 (the depot's supply colours) and the build program next to it:
--
--   buildd                    (GPS finds where it is)
--   buildd x y z facing       (where it stands now, if there is no GPS)
--   buildd install [...]      start by itself whenever the turtle starts
--
-- It says "idle" every 30 seconds. "build <plan>" from planlink (Claude) or planlink's computer
-- starts "build bench <plan>"; "halt" stops it between two moves (it saves its place, so a later
-- build of the same plan carries on). Afterwards it goes back home and waits again.
-- "task <file> [args]" from planlink runs tasks/<file>.lua: a program Claude writes into this
-- turtle's tasks/ folder, using tasklib.lua (safe digging, fuel, unloading, reports).

local args = { ... }
if args[1] == "install" then
  local rest = table.concat(args, " ", 2)
  local h = fs.open("startup.lua", "w")
  h.writeLine('shell.run("' .. shell.getRunningProgram() .. (rest ~= "" and (" " .. rest) or "") .. '")')
  h.close()
  print("buildd will start with this turtle. This is turtle " .. os.getComputerID() .. ".")
  return
end

local modem = peripheral.find("modem", function(_, m) return m.isWireless == nil or m.isWireless() end)
if not modem then error("buildd needs a wireless or ender modem", 0) end
rednet.open(peripheral.getName(modem))
local here = fs.getDir(shell.getRunningProgram())
local buildProg = fs.combine(here, "build")
local me = os.getComputerID()

local function forMe(m) return type(m) == "table" and (m.to == nil or m.to == me) end
-- where home is, for tasks (tasklib reads it)
if args[4] then
  local h = fs.open("home.txt", "w"); h.write(table.concat({ args[1], args[2], args[3], args[4] }, " ")); h.close()
end

-- run one task program; a broken program (it won't even load) is reported, not just printed
local function runTask(file, targs)
  local path = fs.combine("tasks", (file:gsub("%.lua$", "")) .. ".lua")
  if not fs.exists(path) then
    rednet.broadcast({ type = "stopped", job = "task:" .. file, reason = "no task file " .. path }, "build")
    return
  end
  local fn, err = loadfile(path, setmetatable({ shell = shell }, { __index = _G }))
  if not fn then
    rednet.broadcast({ type = "stopped", job = "task:" .. file, reason = "task won't load: " .. tostring(err) }, "build")
    print("task won't load: " .. tostring(err))
    return
  end
  local ok, e = pcall(fn, table.unpack(targs or {}))
  if not ok then
    rednet.broadcast({ type = "stopped", job = "task:" .. file, reason = "task error: " .. tostring(e) }, "build")
    print("task error: " .. tostring(e))
  end
end

local lastJob
local function idle()
  -- with how the last build ended, so the foreman hears it even if it missed the turtle's own report
  local m = { type = "idle", job = "waiting", fuel = turtle.getFuelLevel() }
  if lastJob and fs.exists(lastJob .. ".result") then
    local h = fs.open(lastJob .. ".result", "r"); local r = textutils.unserialize(h.readAll()); h.close()
    if type(r) == "table" then m.last = { job = r.job or lastJob, status = r.status, reason = r.reason, id = r.id, needsPerson = r.needsPerson } end
  end
  rednet.broadcast(m, "build")
end

print("buildd: turtle " .. me .. " waiting for build orders")
idle()
local beat = os.startTimer(30)
while true do
  local e, a, b, c = os.pullEvent()
  if e == "timer" and a == beat then
    idle()
    beat = os.startTimer(30)
  elseif e == "rednet_message" and c == "plan" and forMe(b) and b.to == me and b.type == "task" and type(b.file) == "string" then
    print("order: task " .. b.file)
    local halted = false
    parallel.waitForAny(function() runTask(b.file, b.args) end, function()
      while true do
        local _, m = rednet.receive("plan")
        if forMe(m) and m.type == "halt" then halted = true return end
      end
    end)
    if halted then
      print("halted")
      rednet.broadcast({ type = "stopped", job = "task:" .. b.file, reason = "halted by planlink (the turtle stays where it is)" }, "build")
    end
    idle()
    beat = os.startTimer(30)
  elseif e == "rednet_message" and c == "plan" and forMe(b) and b.type == "build" and type(b.name) == "string" then
    print("order: build " .. b.name)
    lastJob = b.name
    if fs.exists(b.name .. ".result") then fs.delete(b.name .. ".result") end
    local runArgs = { "bench", b.name }
    for i = 1, 4 do if args[i] then runArgs[#runArgs + 1] = args[i] end end
    local halted = false
    parallel.waitForAny(function()
      if not shell.run(buildProg, table.unpack(runArgs)) then
        -- the build program itself failed (a Lua error): say so, so the foreman knows
        rednet.broadcast({ type = "stopped", job = b.name, reason = "build program error (see the turtle's screen)", fuel = turtle.getFuelLevel() }, "build")
      end
    end, function()
      while true do
        local _, m = rednet.receive("plan")
        if forMe(m) and m.type == "halt" then halted = true return end
      end
    end)
    if halted then
      print("halted")
      rednet.broadcast({ type = "stopped", job = b.name, reason = "halted by planlink", fuel = turtle.getFuelLevel() }, "build")
    end
    idle()
    beat = os.startTimer(30)
  end
end
