-- Dig out a box (a room, a corridor, a shaft). The turtle works in slabs three
-- blocks high: it travels through the middle layer and digs up and down, so one
-- pass clears three layers. Each slab is a back-and-forth sweep, and each slab
-- starts where the last one ended, so there are no empty trips.
--
-- job = {
--   id = "brain-room-1", type = "dig_box",
--   box = { min = {x, y, z}, max = {x, y, z} },      -- inclusive corners
--   approach = { {x, y, z, order = "yxz"}, ... },    -- waypoints from home to the box (optional)
--   corridor = { { min = {...}, max = {...} } },     -- extra boxes the turtle may dig on the way
--   home = { x, y, z, f },                           -- where to go back to (else the turtle's home)
--   onForeign = "skip" | "stop",                     -- a non-natural block inside the box
-- }
local M = {}

function M.slabs(box)
  local minY = math.min(box.min[2], box.max[2])
  local maxY = math.max(box.min[2], box.max[2])
  local out = {}
  local top = maxY
  while top >= minY do
    local bottom = math.max(minY, top - 2)
    local y = (top - bottom == 2) and bottom + 1 or bottom
    out[#out + 1] = { top = top, bottom = bottom, y = y }
    top = bottom - 1
  end
  return out
end

-- Back-and-forth sweep of the x/z area. Odd slabs run forwards, even slabs run
-- the same path backwards, so a slab begins under the cell where the last ended.
function M.cells(box, slabIndex)
  local x1, x2 = math.min(box.min[1], box.max[1]), math.max(box.min[1], box.max[1])
  local z1, z2 = math.min(box.min[3], box.max[3]), math.max(box.min[3], box.max[3])
  local list = {}
  local row = 0
  for z = z1, z2 do
    row = row + 1
    if row % 2 == 1 then
      for x = x1, x2 do list[#list + 1] = { x, z } end
    else
      for x = x2, x1, -1 do list[#list + 1] = { x, z } end
    end
  end
  if slabIndex % 2 == 0 then
    local rev = {}
    for i = #list, 1, -1 do rev[#rev + 1] = list[i] end
    list = rev
  end
  return list
end

-- A point may be {x, y, z}, {x = .., y = .., z = ..} or (after a JSON round trip
-- of a mixed table) {["1"] = x, ["2"] = y, ["3"] = z}.
local function xyz(p)
  return p.x or p[1] or p["1"], p.y or p[2] or p["2"], p.z or p[3] or p["3"]
end
M.xyz = xyz

local function travel(api, points, reverse)
  if not points then return true end
  local from, to, stepv = 1, #points, 1
  if reverse then from, to, stepv = #points, 1, -1 end
  for i = from, to, stepv do
    local p = points[i]
    local x, y, z = xyz(p)
    local order = p.order or "yxz"
    -- going back, retrace the same L-shaped path: reverse the axis order
    if reverse then order = order:reverse() end
    local ok, why, data = api.nav.moveTo(x, y, z, order)
    if not ok then return false, why, data end
  end
  return true
end

function M.goHome(job, api)
  -- inside a dug box: climb to the top layer, then go to where we came in
  if job.box and job.progress and job.progress.started then
    local first = M.cells(job.box, 1)[1]
    local top = math.max(job.box.min[2] or job.box.min["2"], job.box.max[2] or job.box.max["2"])
    local okE, whyE, dataE = api.nav.moveTo(first[1], top, first[2], "yxz")
    if not okE then return false, whyE, dataE end
  end
  local ok, why, data = travel(api, job.approach, true)
  if not ok then return false, why, data end
  local h = job.home or api.home
  if h then
    local x, y, z = xyz(h)
    ok, why, data = api.nav.moveTo(x, y, z, job.homeOrder or "xzy")
    if not ok then return false, why, data end
    api.nav.face(h.f or 0)
  end
  return true
end

-- api = { nav, inv, report(progress), control() -> nil|"recall"|"cancel", notify(kind, detail, data), home, fuelReserve }
function M.run(job, api)
  local slabs = M.slabs(job.box)
  local perSlab = #M.cells(job.box, 1)
  local total = perSlab * #slabs
  local prog = job.progress or { slab = 1, cell = 1, done = 0 }
  job.progress = prog
  if not prog.started then
    local ok, why, data = travel(api, job.approach, false)
    if not ok then return "problem", why, data end
    prog.started = true
    api.report(prog)
  end
  for s = prog.slab, #slabs do
    local slab = slabs[s]
    local cells = M.cells(job.box, s)
    for i = (s == prog.slab) and prog.cell or 1, #cells do
      local stop = api.control()
      if stop then return stop end
      -- fuel: keep enough to get home plus a reserve
      local h = job.home or api.home
      local need = (api.fuelReserve or 200) + (h and api.nav.distanceTo(xyz(h)) or 0) * 2
      if api.inv.fuel() < need and not api.inv.refuel(need + 500) then
        return "problem", "low fuel", { fuel = api.inv.fuel(), need = need }
      end
      if api.inv.free() <= (job.unloadAt or 1) then
        local ok, why = api.inv.unload()
        if not ok then return "problem", why end
      end
      local c = cells[i]
      -- horizontal first: entering from the approach, and inside a slab, x/z come before y
      local ok, why, data = api.nav.moveTo(c[1], slab.y, c[2], job.order or "xzy")
      if not ok then return "problem", why, data end
      if slab.y + 1 <= slab.top then
        local okU, whyU, dataU = api.nav.clear("up")
        if not okU then
          prog.skipped = (prog.skipped or 0) + 1
          if job.onForeign == "stop" then return "problem", whyU, dataU end
          api.notify("skipped", whyU, dataU)
        end
      end
      if slab.y - 1 >= slab.bottom then
        local okD, whyD, dataD = api.nav.clear("down")
        if not okD then
          prog.skipped = (prog.skipped or 0) + 1
          if job.onForeign == "stop" then return "problem", whyD, dataD end
          api.notify("skipped", whyD, dataD)
        end
      end
      prog.slab, prog.cell = s, i + 1
      prog.done = (s - 1) * perSlab + i
      prog.pct = math.floor(prog.done / total * 1000) / 10
      api.report(prog)
    end
    prog.slab, prog.cell = s + 1, 1
  end
  local ok, why, data = M.goHome(job, api)
  if not ok then return "problem", "couldn't get home: " .. tostring(why), data end
  return "done"
end

return M
