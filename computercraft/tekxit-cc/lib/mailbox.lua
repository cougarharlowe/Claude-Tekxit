-- File mailbox used by Claude (and the optional foreman) to talk to a computer.
-- Requests:  inbox/<name>.json   { id, from, kind, args, created }
-- Results:   outbox/<id>.json    { id, ok, result, output, error, started, finished }
-- A request file is deleted once its result is written. Results older than
-- `keepResults` are pruned so the folder stays small.
local store = require("store")
local log = require("log")
local M = {}

local function now() return os.epoch and os.epoch("utc") or 0 end

function M.new(opts)
  opts = opts or {}
  return {
    inbox = opts.inbox or "inbox",
    outbox = opts.outbox or "outbox",
    keepResults = opts.keepResults or 50,
  }
end

-- Collect pending requests, oldest file name first (names start with a time stamp).
function M.pending(box)
  if not fs.exists(box.inbox) then fs.makeDir(box.inbox); return {} end
  local names = {}
  for _, name in ipairs(fs.list(box.inbox)) do
    if name:match("%.json$") then names[#names + 1] = name end
  end
  table.sort(names)
  return names
end

function M.prune(box)
  if not fs.exists(box.outbox) then return end
  local names = fs.list(box.outbox)
  table.sort(names)
  local extra = #names - box.keepResults
  for i = 1, extra do fs.delete(fs.combine(box.outbox, names[i])) end
end

-- handler(request) -> ok, result, output
function M.processOne(box, name, handler)
  local path = fs.combine(box.inbox, name)
  local req, err = store.readJSON(path)
  fs.delete(path)
  local res = { id = (req and req.id) or name:gsub("%.json$", ""), started = now() }
  if not req then
    res.ok = false
    res.error = "unreadable request: " .. tostring(err)
  else
    local okCall, ok, result, output = pcall(handler, req)
    if not okCall then
      res.ok = false; res.error = tostring(ok)
    else
      res.ok = ok and true or false
      if ok then res.result = result else res.error = result end
      res.output = output
    end
  end
  res.finished = now()
  -- Time-stamped name so pruning keeps the newest results.
  local outName = string.format("%013d-%s.json", res.finished, tostring(res.id):gsub("[^%w%-_]", "_"))
  store.writeJSON(fs.combine(box.outbox, outName), res, true)
  log.info("mailbox %s %s -> %s", tostring(req and req.kind), tostring(res.id), res.ok and "ok" or tostring(res.error))
  M.prune(box)
  return res
end

function M.processAll(box, handler)
  local n = 0
  for _, name in ipairs(M.pending(box)) do
    M.processOne(box, name, handler)
    n = n + 1
  end
  return n
end

return M
