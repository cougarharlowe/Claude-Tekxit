-- Runs requests that Claude (or the foreman) leaves in inbox/ and writes the
-- answers to outbox/. Kinds:
--   ping                       -> "pong"
--   action  { name, state = "on"|"off"|"pulse"|"clear", count }
--   shell   { command }        -> runs a shell command, returns its screen text
--   lua     { code }           -> runs Lua, returns its value and printed text
--   (plus kinds from other modules: status, reactor, craft, deliver, stock, job, fleet)
-- Only kinds set to true in config.remote.allow are accepted.
local mailbox = require("mailbox")
local capture = require("capture")
local M = { name = "remote" }

local function withCapture(timeout, fn)
  local cap = capture.new(51, 400)
  local old = term.redirect(cap)
  local results
  local ok, err = pcall(function()
    parallel.waitForAny(function() results = { pcall(fn) } end, function() sleep(timeout) end)
  end)
  term.redirect(old)
  if not ok then return false, err, cap.text() end
  if not results then return false, "timed out after " .. timeout .. " s", cap.text() end
  return results[1], results[2], cap.text()
end

local builtin = {
  ping = function() return true, "pong" end,

  action = function(ctx, a)
    if a.state == "pulse" then return ctx.actions:pulse(a.name, a.count) end
    if a.state == "clear" then return ctx.actions:clear(a.name) end
    if a.state == "on" or a.state == true then return ctx.actions:set(a.name, true, "manual") end
    if a.state == "off" or a.state == false then return ctx.actions:set(a.name, false, "manual") end
    if a.state == nil then return true, ctx.actions:list() end
    return false, "state must be on, off, pulse or clear"
  end,

  shell = function(ctx, a)
    if type(a.command) ~= "string" then return false, "command missing" end
    local okRun, res, out = withCapture(ctx.cfg.remote.timeout, function()
      return ctx.shell.run(a.command)
    end)
    return okRun and res ~= false, okRun and (res and "ok" or "command failed") or res, out
  end,

  lua = function(ctx, a)
    if type(a.code) ~= "string" then return false, "code missing" end
    local env = setmetatable({ ctx = ctx, json = ctx.json }, { __index = _G })
    local fn, err = ctx.store.compile(a.code, "=remote", env)
    if not fn then
      fn, err = ctx.store.compile("return " .. a.code, "=remote", env)
      if not fn then return false, "compile error: " .. tostring(err) end
    end
    local okRun, res, out = withCapture(ctx.cfg.remote.timeout, fn)
    if not okRun then return false, tostring(res), out end
    -- make sure the value survives JSON
    local okJson = pcall(ctx.json.encode, res)
    return true, okJson and res or tostring(res), out
  end,
}

function M.dispatch(ctx, req)
  local kind = req.kind
  if not ctx.cfg.remote.allow[kind] then return false, "kind '" .. tostring(kind) .. "' not allowed" end
  local fn = builtin[kind] or ctx.handlers[kind]
  if not fn then return false, "unknown kind '" .. tostring(kind) .. "'" end
  return fn(ctx, req.args or {}, req)
end

function M.run(ctx)
  local box = mailbox.new(ctx.cfg.remote)
  while true do
    mailbox.processAll(box, function(req) return M.dispatch(ctx, req) end)
    sleep(ctx.cfg.remote.poll or 1)
  end
end

M.builtin = builtin
return M
