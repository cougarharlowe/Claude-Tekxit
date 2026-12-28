-- AE2 through Plethora: craft by name, deliver items into an inventory (an Ender
-- Chest that shares your Ender Pouch), and keep chosen items in stock.
-- Item names: "modid:item" or "modid:item@damage", e.g. "thermalfoundation:material@160".
-- NOTE: Plethora's AE2 methods are written for normal AE2; the test on the test
-- copy confirms whether they behave the same on AE2 Extended Life.
local M = { name = "ae2" }
local DELIVERIES = "state/deliveries.json"

local function parseItem(spec)
  local name, dmg = tostring(spec):match("^([^@]+)@(%d+)$")
  if name then return { name = name, damage = tonumber(dmg) } end
  return tostring(spec)
end

local function network(ctx)
  local name = ctx.cfg.ae2.peripheral
  if name then return peripheral.wrap(name), name end
  for _, n in ipairs(peripheral.getNames()) do
    local ok, p = pcall(peripheral.wrap, n)
    if ok and p and p.listAvailableItems and p.findItem then return p, n end
  end
  return nil
end

local function find(ae, spec)
  local ok, item = pcall(ae.findItem, parseItem(spec))
  if ok and item then return item end
  return nil
end

local function count(item)
  if not item then return 0 end
  local ok, meta = pcall(item.getMetadata)
  if ok and type(meta) == "table" then return meta.count or 0, meta end
  return 0
end
M.parseItem = parseItem

local function export(ctx, item, target, n)
  local moved = 0
  local guard = 0
  while moved < n and guard < 64 do
    guard = guard + 1
    local ok, got = pcall(item.export, target, n - moved)
    if not ok then return moved, tostring(got) end
    got = tonumber(got) or 0
    if got <= 0 then break end
    moved = moved + got
  end
  return moved
end

local function resolveTarget(ctx, to)
  to = to or "pouch"
  return ctx.cfg.ae2.targets[to] or to
end

local function saveDeliveries(ctx) ctx.store.writeJSON(DELIVERIES, ctx.state.deliveries or {}) end

function M.init(ctx)
  ctx.state.deliveries = ctx.store.readJSON(DELIVERIES) or {}
  ctx.state.crafting = {}
end

local function craft(ctx, ae, spec, n)
  local item = find(ae, spec)
  if not item then return false, "AE2 has no '" .. tostring(spec) .. "' and no pattern for it" end
  local ok, task = pcall(item.craft, n)
  if not ok then return false, "craft failed: " .. tostring(task) end
  ctx.state.crafting[tostring(spec)] = ctx.now()
  ctx.log.info("ae2 craft %d x %s", n, tostring(spec))
  local info
  if type(task) == "table" then
    info = {}
    for k, v in pairs(task) do if type(v) ~= "function" then info[k] = v end end
    if type(task.getStatus) == "function" then local okS, s = pcall(task.getStatus); if okS then info.status = s end end
  end
  return true, { requested = n, item = spec, task = info }
end

M.handlers = {
  craft = function(ctx, a)
    local ae = network(ctx)
    if not ae then return false, "no AE2 network on this computer (needs Plethora + a modem on an AE2 block)" end
    return craft(ctx, ae, a.item, math.max(1, tonumber(a.count) or 1))
  end,

  -- Deliver now if AE2 has enough; otherwise craft the rest and deliver when ready.
  deliver = function(ctx, a)
    local ae = network(ctx)
    if not ae then return false, "no AE2 network" end
    local n = math.max(1, tonumber(a.count) or 1)
    local target = resolveTarget(ctx, a.to)
    local item = find(ae, a.item)
    local have = count(item)
    if item and have >= n then
      local moved, err = export(ctx, item, target, n)
      return moved >= n, { delivered = moved, to = target, error = err }
    end
    if a.craft == false then return false, string.format("only %d of %d in AE2", have, n) end
    local ok, res = craft(ctx, ae, a.item, n - have)
    if not ok then return false, res end
    local d = { item = a.item, count = n, to = target, since = ctx.now(), by = a.by }
    table.insert(ctx.state.deliveries, d)
    saveDeliveries(ctx)
    return true, { queued = d, crafting = n - have }
  end,

  stock = function(ctx)
    local ae = network(ctx)
    if not ae then return false, "no AE2 network" end
    local out = {}
    for _, s in ipairs(ctx.cfg.ae2.stock or {}) do out[s.item] = { have = count(find(ae, s.item)), keep = s.keep } end
    return true, out
  end,
}

-- Finish queued deliveries and keep stock items topped up.
function M.run(ctx)
  local lastStock = 0
  while true do
    local ae = network(ctx)
    if ae then
      local keep = {}
      for _, d in ipairs(ctx.state.deliveries) do
        local item = find(ae, d.item)
        if count(item) >= d.count then
          local moved = export(ctx, item, d.to, d.count)
          ctx.log.info("ae2 delivered %d x %s to %s", moved, d.item, d.to)
          if moved < d.count then d.count = d.count - moved; keep[#keep + 1] = d end
        elseif ctx.now() - d.since > ctx.cfg.ae2.deliveryTimeoutMinutes * 60000 then
          ctx.log.warn("ae2 delivery of %s timed out", d.item)
          ctx.state.problems["delivery:" .. d.item] = { msg = "Delivery of " .. d.item .. " timed out", t = ctx.now() }
        else
          keep[#keep + 1] = d
        end
      end
      ctx.state.deliveries = keep
      saveDeliveries(ctx)

      if ctx.now() - lastStock >= (ctx.cfg.ae2.stockEvery or 60) * 1000 then
        lastStock = ctx.now()
        for _, s in ipairs(ctx.cfg.ae2.stock or {}) do
          local have = count(find(ae, s.item))
          local busySince = ctx.state.crafting[s.item]
          if have < s.keep and (not busySince or ctx.now() - busySince > 10 * 60000) then
            craft(ctx, ae, s.item, math.min(s.batch or 64, s.keep - have))
          end
        end
      end
      ctx.state.ae2 = { peripheral = select(2, network(ctx)), deliveries = #ctx.state.deliveries }
    end
    sleep(5)
  end
end

return M
