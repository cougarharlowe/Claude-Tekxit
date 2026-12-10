-- plans: show Project Bench plans in the world from a computer next to a Projection Bench.
--   plans                     list every plan, and which are shown
--   plans show NAME [x y z]   ghost blocks at the plan's own corner (or at x y z)
--   plans hide NAME|all
--   plans layer NAME all|single|below [N]
--   plans progress NAME       how much of it is built
--   plans next NAME [N]       the next N cells to work on
local pb = peripheral.find("projection_bench")
if not pb then error("No Projection Bench next to this computer", 0) end
local args = { ... }
local cmd, name = args[1], args[2]

local function check(ok, err)
  if ok == nil then error(err, 0) end
  return ok
end

if cmd == nil or cmd == "list" then
  local shown = {}
  for _, p in ipairs(pb.shown()) do shown[p.name] = p end
  for _, n in ipairs(pb.list()) do
    local p = shown[n]
    if p then
      print(("%-24s shown at %d %d %d, layers %s"):format(n, p.x, p.y, p.z, p.layers == "all" and "all" or p.layers .. " " .. p.layer))
    else
      print(n)
    end
  end
elseif cmd == "show" then
  local p
  if args[5] then
    p = check(pb.show(name, tonumber(args[3]), tonumber(args[4]), tonumber(args[5])))
  else
    p = check(pb.show(name))
  end
  print(("Showing %s at %d %d %d"):format(p.name, p.x, p.y, p.z))
elseif cmd == "hide" then
  if name == "all" then print("Hid " .. pb.hideAll() .. " plans") else print(check(pb.hide(name)) and "Hidden" or "It was not shown") end
elseif cmd == "layer" then
  local p = check(pb.layer(name, args[3] or "all", tonumber(args[4]) or 0))
  print(("%s: layers %s %d (y %d)"):format(p.name, p.layers, p.layer, p.y + p.layer))
elseif cmd == "progress" then
  local r = check(pb.progress(name))
  print(("%d of %d right (%d%%)"):format(r.done, r.total, math.floor(100 * r.done / math.max(1, r.total))))
  print(("to place %d, wrong %d, facing wrong %d, to dig %d, not loaded %d"):format(r.missing, r.wrong, r.wrongFacing, r.shouldBeEmpty, r.unloaded))
elseif cmd == "next" then
  for _, j in ipairs(check(pb.next(name, tonumber(args[3]) or 10))) do
    print(("%-7s %d %d %d %s:%d"):format(j.kind, j.x, j.y, j.z, j.block, j.meta))
  end
else
  print("plans [list] | show NAME [x y z] | hide NAME|all | layer NAME all|single|below [N] | progress NAME | next NAME [N]")
end
