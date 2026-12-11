-- Turtle agent: takes jobs from the base computer, runs them, reports back.
-- States: idle -> working -> idle, or working -> problem (waits for resume/cancel).
package.path = "lib/?.lua;turtle/?.lua;" .. package.path

local store = require("store")
local log = require("log")
local proto = require("proto")
local nav = require("nav")
local inv = require("inv")
local safety = require("safety")
local worldmap = require("worldmap")
local lens = require("lens")

local cfg = store.loadConfig("turtle/config.default.lua", "config.lua")
log.setup("logs/turtle.log", 32 * 1024, cfg.echoLog)
inv.configure(cfg)
local blocks = store.readJSON("shared/blocks.json") or {}
local tileBlocks = store.readJSON("shared/tile_blocks.json") or {}
worldmap.configure(blocks, cfg.mapAll)

-- Give every turtle a name (turtle-control names its turtles too), so reports read
-- "Basalt-12 is stuck" instead of "turtle 12".
local NAMES = { "Basalt", "Quartz", "Flint", "Granite", "Diorite", "Andesite", "Obsidian", "Slate", "Marble", "Onyx",
  "Jasper", "Garnet", "Topaz", "Beryl", "Mica", "Gypsum", "Pyrite", "Galena", "Zircon", "Agate", "Opal", "Cobalt" }
if not os.getComputerLabel() then
  local id = os.getComputerID()
  os.setComputerLabel(NAMES[(id % #NAMES) + 1] .. "-" .. id)
end

local JOB_FILE = "state/job.json"
local S = { state = "idle", paused = false, stop = nil, baseId = cfg.baseId, job = store.readJSON(JOB_FILE) }
if S.job then S.state = "working" end

local function home()
  local h = cfg.home
  if h then return { x = h.x or h[1], y = h.y or h[2], z = h.z or h[3], f = h.f or h[4] or 0 } end
  return nil
end

local function onMove(p)
  if cfg.mapSurvey then worldmap.survey(nav) end
end

if not nav.init({ pose = home(), onMove = onMove, onSee = worldmap.record }) then
  print("I don't know where I am. Set home in /config.lua, e.g.")
  print("return { home = { x = 0, y = 64, z = 0, f = 0 } }")
  print("(f: 0 north, 1 east, 2 south, 3 west) or build a GPS.")
  return
end

-- Check the saved position against the truth: the Turtle Lens add-on knows it exactly,
-- otherwise GPS if one is built. A wrong pose is the most dangerous turtle bug (it digs
-- in the wrong place), so a correction is reported to the base.
local poseNote
do
  local fixed, note = lens.check(nav.get())
  if fixed then
    if note:find("corrected") then nav.set(fixed) end
    poseNote = note
  end
end

local function send(msgType, data)
  local msg = proto.make(msgType, data)
  if S.baseId then rednet.send(S.baseId, msg, proto.PROTOCOL) else rednet.broadcast(msg, proto.PROTOCOL) end
end

local function statusData()
  return { label = os.getComputerLabel(), state = S.state, pose = nav.get(), fuel = inv.fuel() == math.huge and "unlimited" or inv.fuel(),
    fuelLimit = turtle.getFuelLimit and turtle.getFuelLimit() or nil, job_id = S.job and S.job.id,
    progress = S.job and S.job.progress, free_slots = inv.free() }
end

local function saveJob()
  if S.job then store.writeJSON(JOB_FILE, S.job) elseif fs.exists(JOB_FILE) then fs.delete(JOB_FILE) end
end

-- Rules for this job: natural blocks only, inside the job's boxes, never in no-dig zones.
local function rulesFor(job)
  local allowed = {}
  if job and job.box then allowed[#allowed + 1] = job.box end
  for _, b in ipairs((job and job.corridor) or {}) do allowed[#allowed + 1] = b end
  local s = safety.new({ blocks = blocks, allowed = allowed, noDig = cfg.noDig, tileBlocks = tileBlocks })
  return s.canDig
end

local api = {
  nav = nav, inv = inv, home = home(), fuelReserve = cfg.fuelReserve,
  report = function(progress) saveJob() end,
  notify = function(kind, detail, data)
    log.warn("%s: %s", kind, tostring(detail))
    send(proto.PROBLEM, { job_id = S.job and S.job.id, kind = kind, detail = detail, block = data and data.name, pose = nav.get(), fatal = false })
  end,
  -- Called between steps: waits while paused, returns "recall"/"cancel" to stop.
  control = function()
    while S.paused and not S.stop do sleep(1) end
    return S.stop
  end,
}

local function finish(result)
  send(proto.DONE, { job_id = S.job and S.job.id, result = result })
  log.info("job %s finished: %s", tostring(S.job and S.job.id), result)
  S.job = nil; S.stop = nil; S.state = "idle"
  saveJob()
  nav.setRules(rulesFor(nil))
end

local function worker()
  while true do
    if S.state == "working" and S.job then
      local okType, jobType = pcall(require, "jobs." .. S.job.type)
      if not okType then
        send(proto.PROBLEM, { job_id = S.job.id, kind = "unknown_job_type", detail = S.job.type, fatal = true })
        finish("failed")
      else
        nav.setRules(rulesFor(S.job))
        local okRun, result, why, data = pcall(jobType.run, S.job, api)
        if not okRun then result, why = "problem", "crashed: " .. tostring(result) end
        if result == "done" then
          finish("done")
        elseif result == "recall" then
          S.stop = nil
          local dig = require("jobs.dig_box")
          dig.goHome(S.job, api)
          finish("recalled")
        elseif result == "cancel" then
          finish("cancelled")
        else
          S.state = "problem"
          saveJob()
          log.warn("problem: %s", tostring(why))
          send(proto.PROBLEM, { job_id = S.job.id, kind = "stopped", detail = why, block = data and data.name, pose = nav.get(), fatal = true })
        end
      end
    elseif S.state == "problem" and S.stop then
      local stop = S.stop
      S.stop = nil
      if stop == "recall" then require("jobs.dig_box").goHome(S.job or {}, api); finish("recalled") else finish("cancelled") end
    end
    sleep(0.5)
  end
end

local lensQueue = {}

-- Runs Turtle Lens requests from the base (pictures, scans) without holding up the radio.
local function lensWorker()
  while true do
    os.pullEvent("lens_request")
    while #lensQueue > 0 do
      local r = table.remove(lensQueue, 1)
      local result, err
      if r.op == "pose" then result, err = lens.pose()
      elseif r.op == "look" then result, err = lens.look(r.opts and r.opts.range)
      elseif r.op == "scan" then
        result, err = lens.scan(r.opts and r.opts.radius)
        if type(result) == "table" then
          for _, b in ipairs(result) do worldmap.record(b.x, b.y, b.z, b.name) end
        end
      elseif r.op == "sketch" then result, err = lens.sketch(r.opts)
      elseif r.op == "photo" then result, err = lens.photo(r.opts, 20)
      else err = "unknown lens op " .. tostring(r.op) end
      send(proto.LENS_RESULT, { req = r.req, op = r.op, ok = result ~= nil, result = result, error = err })
    end
  end
end

local function sendMap()
  if worldmap.size() > 0 then send(proto.MAP, { blocks = worldmap.take(300) }) end
end

local function comms()
  send(proto.HELLO, statusData())
  if poseNote then
    log.info(poseNote)
    if poseNote:find("corrected") then send(proto.PROBLEM, { kind = "pose_corrected", detail = poseNote, pose = nav.get(), fatal = false }) end
  end
  local last = 0
  while true do
    local id, msg = rednet.receive(proto.PROTOCOL, cfg.heartbeat)
    if id and proto.valid(msg) then
      if not S.baseId or id == S.baseId then
        S.baseId = S.baseId or id
        local t = msg.type
        if t == proto.ASSIGN and msg.data and msg.data.job then
          if S.state == "idle" then
            S.job = msg.data.job; S.state = "working"; saveJob()
            log.info("got job %s (%s)", tostring(S.job.id), tostring(S.job.type))
          end
        elseif t == proto.PAUSE then S.paused = true
        elseif t == proto.RESUME then S.paused = false; if S.state == "problem" then S.state = "working" end
        elseif t == proto.RECALL then S.stop = "recall"; S.paused = false
        elseif t == proto.CANCEL then S.stop = "cancel"; S.paused = false
        elseif t == proto.PING then send(proto.STATUS, statusData())
        elseif t == proto.LENS and msg.data then
          lensQueue[#lensQueue + 1] = msg.data
          os.queueEvent("lens_request")
        end
      end
    end
    local now = log.now()
    if now - last >= cfg.heartbeat * 1000 then send(proto.STATUS, statusData()); sendMap(); last = now
    elseif worldmap.size() >= 300 then sendMap() end
  end
end

if proto.openModems() == 0 then print("No modem! Equip an Ender Modem (craft it onto the turtle).") end
log.info("turtle %d (%s) up at %s", os.getComputerID(), tostring(os.getComputerLabel()), store and require("json").encode(nav.get()))
parallel.waitForAny(worker, comms, lensWorker)
