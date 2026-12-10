-- Turtle fleet coordinator. Turtles talk to this computer over rednet
-- (Ender Modems, protocol in lib/proto.lua). Jobs are JSON files:
--   jobs/queue/<id>.json  waiting       jobs/active/<id>.json  given to a turtle
--   jobs/done/<id>.json   finished      jobs/failed/<id>.json  cancelled or failed
-- Claude (or the room planner) adds jobs with the mailbox kind "job" or by
-- dropping files into jobs/queue. Turtles also download their program files
-- from fleetcode/ on this computer, so updating the fleet = updating one folder.
local proto = require("proto")
local M = { name = "fleet" }
local CODE_PROTOCOL = "tekxit.code.v1"

local function dirs(ctx)
  local root = ctx.cfg.fleet.jobs
  return { queue = fs.combine(root, "queue"), active = fs.combine(root, "active"),
    done = fs.combine(root, "done"), failed = fs.combine(root, "failed") }
end

local function listJobs(dir)
  if not fs.exists(dir) then fs.makeDir(dir); return {} end
  local names = fs.list(dir)
  table.sort(names)
  return names
end

local function moveJob(ctx, from, to, id, patch)
  local d = dirs(ctx)
  local src = fs.combine(d[from], id .. ".json")
  local job = ctx.store.readJSON(src)
  if not job then return nil end
  for k, v in pairs(patch or {}) do job[k] = v end
  ctx.store.writeJSON(fs.combine(d[to], id .. ".json"), job, true)
  fs.delete(src)
  return job
end

-- Simple checksum so turtles only download files that changed.
local function checksum(s)
  local a, b = 1, 0
  for i = 1, #s do a = (a + s:byte(i)) % 65521; b = (b + a) % 65521 end
  return b * 65536 + a
end

local function codeManifest(ctx)
  local root = ctx.cfg.fleet.codeDir
  local files = {}
  local function walk(dir)
    for _, n in ipairs(fs.list(dir)) do
      local p = fs.combine(dir, n)
      if fs.isDir(p) then walk(p) else
        local s = ctx.store.readText(p) or ""
        files[p:sub(#root + 2)] = checksum(s)
      end
    end
  end
  if fs.exists(root) then walk(root) end
  return files
end
M.checksum = checksum

local function turtleName(t) return t.label or ("turtle " .. tostring(t.id)) end

local function onMessage(ctx, id, msg)
  local f = ctx.state.fleet
  local t = f[tostring(id)] or { id = id }
  f[tostring(id)] = t
  t.lastSeen = ctx.now()
  local d = msg.data or {}
  if msg.type == proto.HELLO or msg.type == proto.STATUS then
    for _, k in ipairs({ "label", "state", "pose", "fuel", "fuelLimit", "job_id", "progress", "mined", "free_slots" }) do
      if d[k] ~= nil then t[k] = d[k] end
    end
    if msg.type == proto.HELLO then t.job_id = d.job_id; ctx.log.info("fleet: %s says hello (%s)", turtleName(t), tostring(t.state)) end
  elseif msg.type == proto.DONE then
    moveJob(ctx, "active", d.result == "done" and "done" or "failed", d.job_id, { finished = ctx.now(), result = d.result, turtle = id })
    ctx.state.problems["turtle:" .. id] = nil
    t.state = "idle"; t.job_id = nil
    ctx.log.info("fleet: %s finished %s (%s)", turtleName(t), tostring(d.job_id), tostring(d.result))
  elseif msg.type == proto.MAP then
    local map = ctx.modules.map
    if map and type(d.blocks) == "table" then t.mapped = (t.mapped or 0) + map.add(ctx, d.blocks, id) end
  elseif msg.type == proto.LENS_RESULT then
    -- Answers to lens requests land in lens/<turtle>-<req>.json for Claude to read.
    d.turtle = id; d.label = t.label; d.t = ctx.now()
    ctx.store.writeJSON(fs.combine("lens", tostring(id) .. "-" .. tostring(d.req) .. ".json"), d, true)
    ctx.log.info("fleet: lens %s from %s: %s", tostring(d.op), turtleName(t), d.ok and "ok" or tostring(d.error))
  elseif msg.type == proto.PROBLEM and d.fatal == false then
    ctx.log.warn("fleet: %s note %s %s", turtleName(t), tostring(d.kind), tostring(d.detail))
  elseif msg.type == proto.PROBLEM then
    t.state = "problem"
    t.problem = d
    ctx.state.problems["turtle:" .. id] = { msg = string.format("%s: %s %s", turtleName(t), tostring(d.kind), tostring(d.detail or "")), t = ctx.now(), data = d }
    ctx.log.warn("fleet: %s problem %s %s", turtleName(t), tostring(d.kind), tostring(d.detail))
  end
end

local function serveCode(ctx, id, msg)
  if msg.type == "manifest" then
    rednet.send(id, { type = "manifest", files = codeManifest(ctx) }, CODE_PROTOCOL)
  elseif msg.type == "get" and type(msg.path) == "string" and not msg.path:find("%.%.") then
    local p = fs.combine(ctx.cfg.fleet.codeDir, msg.path)
    rednet.send(id, { type = "file", path = msg.path, content = ctx.store.readText(p) }, CODE_PROTOCOL)
  end
end

local function assign(ctx)
  local d = dirs(ctx)
  local stale = (ctx.cfg.fleet.staleSeconds or 90) * 1000
  -- re-send active jobs to turtles that report idle without them
  for _, name in ipairs(listJobs(d.active)) do
    local job = ctx.store.readJSON(fs.combine(d.active, name))
    local t = job and ctx.state.fleet[tostring(job.assigned)]
    if t and t.state == "idle" and ctx.now() - (t.lastSeen or 0) < stale and ctx.now() - (job.sentAt or 0) > 20000 then
      job.sentAt = ctx.now()
      ctx.store.writeJSON(fs.combine(d.active, name), job, true)
      rednet.send(t.id, proto.make(proto.ASSIGN, { job = job }), proto.PROTOCOL)
    end
  end
  for _, name in ipairs(listJobs(d.queue)) do
    local job = ctx.store.readJSON(fs.combine(d.queue, name))
    if job then
      for key, t in pairs(ctx.state.fleet) do
        local wants = job.turtle == nil or tostring(job.turtle) == key or job.turtle == t.label
        if wants and t.state == "idle" and ctx.now() - (t.lastSeen or 0) < stale then
          local id = name:gsub("%.json$", "")
          job = moveJob(ctx, "queue", "active", id, { assigned = t.id, sentAt = ctx.now() })
          rednet.send(t.id, proto.make(proto.ASSIGN, { job = job }), proto.PROTOCOL)
          t.state = "assigned"; t.job_id = job.id
          ctx.log.info("fleet: job %s -> %s", job.id, turtleName(t))
          break
        end
      end
    end
  end
  -- mark silent turtles offline
  for _, t in pairs(ctx.state.fleet) do
    if ctx.now() - (t.lastSeen or 0) > stale and t.state ~= "offline" then t.state = "offline" end
  end
  ctx.store.writeJSON("fleet.json", ctx.state.fleet, true)
end

function M.init(ctx)
  local n = proto.openModems()
  if n == 0 then ctx.log.warn("fleet: no modem attached; turtles can't reach this computer") end
  ctx.state.fleet = ctx.store.readJSON("fleet.json") or {}
  for _, t in pairs(ctx.state.fleet) do t.state = "offline" end
end

function M.run(ctx)
  local lastAssign = 0
  while true do
    local id, msg, protocol = rednet.receive(nil, ctx.cfg.fleet.assignEvery or 5)
    if id and protocol == proto.PROTOCOL and proto.valid(msg) then
      onMessage(ctx, id, msg)
    elseif id and protocol == CODE_PROTOCOL and type(msg) == "table" then
      serveCode(ctx, id, msg)
    end
    if ctx.now() - lastAssign >= (ctx.cfg.fleet.assignEvery or 5) * 1000 then
      lastAssign = ctx.now()
      assign(ctx)
    end
  end
end

local function send(ctx, who, msgType, data)
  local sent = {}
  for key, t in pairs(ctx.state.fleet) do
    if who == "all" or tostring(who) == key or who == t.label then
      rednet.send(t.id, proto.make(msgType, data), proto.PROTOCOL)
      sent[#sent + 1] = turtleName(t)
    end
  end
  return sent
end

M.handlers = {
  -- { kind = "job", args = { job = { id, type = "dig_box", box = ..., ... } } }
  job = function(ctx, a)
    local job = a.job
    if type(job) ~= "table" or type(job.type) ~= "string" then return false, "job needs at least a type" end
    job.id = job.id or ("job-" .. ctx.now())
    job.queued = ctx.now()
    ctx.store.writeJSON(fs.combine(dirs(ctx).queue, job.id .. ".json"), job, true)
    return true, { queued = job.id }
  end,
  -- { kind = "fleet", args = { cmd = "pause"|"resume"|"recall"|"cancel"|"ping"|"list", turtle = "all" | id | label } }
  fleet = function(ctx, a)
    if a.cmd == "list" or a.cmd == nil then return true, ctx.state.fleet end
    local map = { pause = proto.PAUSE, resume = proto.RESUME, recall = proto.RECALL, cancel = proto.CANCEL, ping = proto.PING }
    local t = map[a.cmd]
    if not t then return false, "unknown fleet command" end
    if a.cmd == "resume" or a.cmd == "cancel" or a.cmd == "recall" then
      for key, tt in pairs(ctx.state.fleet) do
        if a.turtle == "all" or tostring(a.turtle) == key or a.turtle == tt.label then ctx.state.problems["turtle:" .. key] = nil end
      end
    end
    return true, { sent = send(ctx, a.turtle or "all", t) }
  end,
  -- { kind = "lens", args = { turtle = id | label, op = "pose"|"look"|"scan"|"sketch"|"photo", opts = {...} } }
  -- Needs the Turtle Lens add-on on that turtle. The answer arrives later in lens/<turtle>-<req>.json.
  lens = function(ctx, a)
    if not a.turtle or a.turtle == "all" then return false, "name one turtle" end
    local ops = { pose = true, look = true, scan = true, sketch = true, photo = true }
    if not ops[a.op] then return false, "op must be pose, look, scan, sketch or photo" end
    local req = tostring(ctx.now())
    local sent = send(ctx, a.turtle, proto.LENS, { req = req, op = a.op, opts = a.opts })
    if #sent == 0 then return false, "no such turtle" end
    return true, { sent = sent, req = req, answer_file = "lens/<turtle id>-" .. req .. ".json" }
  end,
}

M._assign, M._onMessage = assign, onMessage
return M
