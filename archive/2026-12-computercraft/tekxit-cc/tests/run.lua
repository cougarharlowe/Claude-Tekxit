-- Run: lua5.1 tests/run.lua   (from the project root)
local shim = require("tests.shim")
local passed, failed = 0, 0
local function check(name, cond, info)
  if cond then passed = passed + 1 else failed = failed + 1; print_orig("FAIL " .. name .. (info and (": " .. tostring(info)) or "")) end
end
local function test(name, fn)
  local ok, err = pcall(fn)
  if not ok then failed = failed + 1; print_orig("ERROR in " .. name .. ": " .. tostring(err)) end
end

-- JSON --------------------------------------------------------------------
test("json", function()
  local json = require("json")
  local v = { a = 1, b = { 1, 2, 3 }, c = "x\"y\n", d = true, e = { f = 2.5 } }
  local back = json.decode(json.encode(v))
  check("json roundtrip a", back.a == 1)
  check("json roundtrip b", back.b[3] == 3)
  check("json roundtrip c", back.c == "x\"y\n")
  check("json roundtrip e", back.e.f == 2.5)
  check("json pretty", json.decode(json.encode(v, true)).d == true)
  check("json unicode", json.decode('"\\u00e9"') == "\195\169")
  check("json empty", json.encode({}) == "{}")
end)

-- Store + config merge -------------------------------------------------------
test("store", function()
  local store = require("store")
  store.writeJSON("state/x.json", { n = 5 })
  check("store read", store.readJSON("state/x.json").n == 5)
  store.writeText("cfg_default.lua", "return { a = 1, sub = { b = 2, c = 3 }, list = { 1, 2 } }")
  store.writeText("cfg_local.lua", "return { sub = { c = 9 }, list = { 7 } }")
  local c = store.loadConfig("cfg_default.lua", "cfg_local.lua")
  check("merge keeps", c.a == 1 and c.sub.b == 2)
  check("merge overrides", c.sub.c == 9)
  check("merge replaces lists", #c.list == 1 and c.list[1] == 7)
  for i = 1, 10 do store.appendLine("h.csv", "line" .. i) end
  store.trimLines("h.csv", 3)
  check("trim", store.readText("h.csv") == "line8\nline9\nline10\n")
end)

-- Capture ------------------------------------------------------------------
test("capture", function()
  local capture = require("capture")
  local c = capture.new()
  local old = term.redirect(c)
  print("hello"); print("world")
  term.redirect(old)
  check("capture text", c.text() == "hello\nworld", c.text())
end)

-- Base: actions, rules, remote, status -----------------------------------------
test("base", function()
  local store = require("store")
  local log = require("log")
  local Actions = require("actions")
  local cfg = store.loadLua("base/config.default.lua")
  cfg.actions = { lava = { type = "bundled", side = "back", color = "orange" }, refinery = { type = "redstone", side = "left", invert = true } }
  cfg.rules.list = { { name = "lava follows power", value = "power.pct", onBelow = 50, offAbove = 90, action = "lava" } }
  cfg.labels = { info_panel_0 = "power" }
  local ctx = { cfg = cfg, log = log, store = store, json = require("json"),
    state = { readings = {}, alerts = {}, fleet = {}, problems = {} }, handlers = {}, modules = {} }
  ctx.now = log.now
  function ctx.get(path)
    local parts = {}
    for p in path:gmatch("[^%.]+") do parts[#parts + 1] = p end
    local r = ctx.state.readings[parts[1]]
    local node = r and r.data or ctx.state[parts[1]]
    for i = 2, #parts do if type(node) ~= "table" then return nil end; node = node[parts[i]] end
    return node
  end
  ctx.actions = Actions.new(cfg)

  -- a fake Energy Control panel
  local energy = 30
  peripheral.devices.info_panel_0 = { type = "info_panel", obj = {
    getCardTitle = function() return "Power" end, isActive = function() return true end,
    getCardData = function() return { "Energy: " .. (energy * 10000) .. " RF", "Capacity: 1 000 000 RF" } end } }
  local status = require("modules.status")
  status._refresh(ctx)
  check("panel read", ctx.get("power.pct") == 30, ctx.get("power.pct"))

  local rules = require("modules.rules")
  rules.step(ctx)
  check("rule turns lava on", colors.test(redstone.getBundledOutput("back"), colors.orange))
  energy = 70; status._refresh(ctx); rules.step(ctx)
  check("hysteresis keeps on", colors.test(redstone.getBundledOutput("back"), colors.orange))
  energy = 95; status._refresh(ctx); rules.step(ctx)
  check("rule turns lava off", not colors.test(redstone.getBundledOutput("back"), colors.orange))

  -- manual order holds against rules
  local remote = require("modules.remote")
  local ok = remote.dispatch(ctx, { kind = "action", args = { name = "lava", state = "on" } })
  check("manual on", ok and colors.test(redstone.getBundledOutput("back"), colors.orange))
  rules.step(ctx)
  check("manual hold beats rule", colors.test(redstone.getBundledOutput("back"), colors.orange))
  remote.dispatch(ctx, { kind = "action", args = { name = "lava", state = "clear" } })
  rules.step(ctx)
  check("rule resumes after clear", not colors.test(redstone.getBundledOutput("back"), colors.orange))

  -- inverted redstone: "on" means no signal
  remote.dispatch(ctx, { kind = "action", args = { name = "refinery", state = "on" } })
  check("invert", redstone.getOutput("left") == false)

  -- lua and not-allowed kinds through the mailbox
  local mailbox = require("mailbox")
  store.writeJSON("inbox/0001-a.json", { id = "a", kind = "lua", args = { code = "print('hi') return 2 + 3" } })
  store.writeJSON("inbox/0002-b.json", { id = "b", kind = "format_disk" })
  local box = mailbox.new(cfg.remote)
  mailbox.processAll(box, function(req) return remote.dispatch(ctx, req) end)
  local results = {}
  for _, n in ipairs(fs.list("outbox")) do local r = store.readJSON("outbox/" .. n); results[r.id] = r end
  check("lua result", results.a and results.a.ok and results.a.result == 5, results.a and (results.a.error or results.a.result))
  check("lua output", results.a and results.a.output == "hi", results.a and results.a.output)
  check("unknown kind refused", results.b and results.b.ok == false)
  check("inbox emptied", #fs.list("inbox") == 0)

  status._checkAlerts(ctx)
  status._writeStatus(ctx)
  check("status.json written", store.readJSON("status.json").readings.power ~= nil)
end)

-- Fleet assignment ------------------------------------------------------------
test("fleet", function()
  local store = require("store")
  local log = require("log")
  local sent = {}
  rednet = { send = function(id, msg, proto) sent[#sent + 1] = { id = id, msg = msg } end, isOpen = function() return true end, open = function() end }
  local cfg = store.loadLua("base/config.default.lua")
  local ctx = { cfg = cfg, log = log, store = store, state = { fleet = {}, problems = {} }, now = log.now }
  local fleet = require("modules.fleet")
  local proto = require("proto")
  fleet.handlers.job(ctx, { job = { id = "room-1", type = "dig_box" } })
  fleet._onMessage(ctx, 12, proto.make(proto.HELLO, { label = "digger1", state = "idle" }))
  fleet._assign(ctx)
  check("job assigned", sent[1] and sent[1].id == 12 and sent[1].msg.data.job.id == "room-1")
  check("job active", fs.exists("jobs/active/room-1.json"))
  fleet._onMessage(ctx, 12, proto.make(proto.DONE, { job_id = "room-1", result = "done" }))
  check("job done", fs.exists("jobs/done/room-1.json"))
end)

-- Turtle: dig a room in the simulator, with gravel, a chest and a reboot ----------
test("turtle dig_box", function()
  local sim = require("tests.sim")
  sim.clearWorld()
  sim.fill(-2, 55, -2, 14, 72, 14, "minecraft:stone")
  sim.fill(0, 66, 0, 0, 66, 0, nil)                -- home pocket
  sim.set(5, 63, 4, "minecraft:iron_ore")
  sim.set(6, 62, 5, "thermalfoundation:ore")
  for y = 67, 70 do sim.set(4, y, 3, "minecraft:gravel") end   -- gravel column above the room
  sim.set(3, 60, 3, "minecraft:chest")             -- someone's chest inside the box
  local t = sim.newTurtle(0, 66, 0, 2, 2000)
  t.slots[16] = { name = "enderstorage:ender_storage", count = 1 }
  t.slots[15] = { name = "minecraft:coal", count = 64 }

  fs.delete("state")
  local store = require("store")
  local nav = require("nav")
  local inv = require("inv")
  local safety = require("safety")
  local dig = require("jobs.dig_box")
  inv.configure({})
  local blocks = store.readJSON("shared/blocks.json") or require("json").decode(io.open("shared/blocks.json"):read("*a"))
  local job = { id = "test-room", type = "dig_box",
    box = { min = { 1, 58, 1 }, max = { 8, 66, 7 } },
    approach = { { 0, 66, 1, order = "zxy" } },
    corridor = { { min = { 0, 66, 0 }, max = { 0, 66, 1 } } },
    home = { x = 0, y = 66, z = 0, f = 2 }, unloadAt = 12 }
  local rules = safety.new({ blocks = blocks, allowed = { job.box, job.corridor[1] }, noDig = {} })
  nav.init({ pose = { x = 0, y = 66, z = 0, f = 2 }, canDig = rules.canDig })
  local notes, reports = {}, 0
  local crashAt = 150
  local api = { nav = nav, inv = inv, home = job.home, fuelReserve = 50,
    report = function() reports = reports + 1; store.writeJSON("state/job.json", job); if reports == crashAt then error("simulated reboot") end end,
    notify = function(kind, detail, data) notes[#notes + 1] = { kind, detail, data and data.name } end,
    control = function() return nil end }
  local ok, err = pcall(dig.run, job, api)
  check("reboot simulated", not ok and tostring(err):find("simulated reboot"), err)
  -- "reboot": reload job and pose from disk, keep the sim turtle where it is
  package.loaded["nav"] = nil
  nav = require("nav")
  local saved = store.readJSON("state/job.json")
  nav.init({ canDig = rules.canDig })
  check("pose survives", nav.get().x == t.x and nav.get().y == t.y and nav.get().z == t.z and nav.get().f == t.f,
    require("json").encode(nav.get()) .. " vs " .. t.x .. "," .. t.y .. "," .. t.z .. "," .. t.f)
  api.nav = nav
  local result, why = dig.run(saved, api)
  check("job done", result == "done", tostring(why))
  local left = {}
  for x = 1, 8 do for y = 58, 66 do for z = 1, 7 do
    local b = sim.get(x, y, z)
    if b then left[#left + 1] = x .. "," .. y .. "," .. z .. "=" .. b end
  end end end
  check("room empty except the chest", #left == 1 and left[1] == "3,60,3=minecraft:chest", table.concat(left, " "))
  check("chest reported", notes[1] and notes[1][3] == "minecraft:chest")
  check("turtle home", t.x == 0 and t.y == 66 and t.z == 0 and t.f == 2, t.x .. "," .. t.y .. "," .. t.z)
  check("ores went to the pouch", (sim.sink["minecraft:iron_ore"] or 0) == 1 and (sim.sink["thermalfoundation:ore"] or 0) == 1)
  check("gravel handled", (sim.sink["minecraft:gravel"] or 0) >= 1)
  check("outside untouched", sim.get(9, 62, 4) == "minecraft:stone" and sim.get(4, 57, 4) == "minecraft:stone")
  check("chest kept", t.slots[16] and t.slots[16].name:find("enderstorage"))
  print_orig(string.format("  dig_box: %d blocks dug, %d moves, fuel left %d, cobble to AE2 %d",
    sim.digs, sim.moves, t.fuel, sim.sink["minecraft:cobblestone"] or 0))
end)

test("turtle refuses base blocks", function()
  local sim = require("tests.sim")
  local store = require("store")
  sim.clearWorld()
  sim.fill(0, 60, 0, 5, 62, 8, "minecraft:stone")
  sim.set(2, 61, 0, "appliedenergistics2:controller")
  local t = sim.newTurtle(0, 61, 0, 1, 1000)
  t.slots[16] = { name = "enderstorage:ender_storage", count = 1 }
  sim.set(0, 61, 0, nil)
  fs.delete("state")
  package.loaded["nav"] = nil
  local nav = require("nav")
  local safety = require("safety")
  local blocks = require("json").decode(io.open("shared/blocks.json"):read("*a"))
  local rules = safety.new({ blocks = blocks, allowed = { { min = { 0, 60, 0 }, max = { 5, 62, 5 } } } })
  nav.init({ pose = { x = 0, y = 61, z = 0, f = 1 }, canDig = rules.canDig })
  local ok, why = nav.moveTo(4, 61, 0, "x")
  check("stopped at AE2 controller", not ok and tostring(why):find("protected"), why)
  check("controller intact", sim.get(2, 61, 0) == "appliedenergistics2:controller")
  local ok2, why2 = nav.moveTo(1, 61, 3, "zx")
  check("allowed move", ok2, why2)
  local ok3, why3 = nav.moveTo(1, 61, 7, "z")
  check("outside area refused", not ok3 and (tostring(why3):find("outside") or tostring(why3):find("natural")), why3)
end)


-- Block map (turtle-control idea): turtle records, base stores compactly ---------------
test("block map", function()
  local store = require("store")
  local log = require("log")
  local worldmap = require("worldmap")
  local blocks = require("json").decode(io.open("shared/blocks.json"):read("*a"))
  worldmap.configure(blocks, false)
  worldmap.record(1, 60, 1, "minecraft:stone")
  worldmap.record(2, 60, 1, "minecraft:iron_ore")
  worldmap.record(3, 60, 1, "minecraft:lava")
  worldmap.record(3, 60, 1, "minecraft:lava") -- same spot twice counts once
  worldmap.record(4, 60, 1, "appliedenergistics2:controller")
  check("map keeps only notable", worldmap.size() == 3, worldmap.size())
  local list = worldmap.take(2)
  check("map take", #list == 2 and worldmap.size() == 1)
  for _, b in ipairs(worldmap.take()) do list[#list + 1] = b end

  local map = require("modules.map")
  for _, c in ipairs({ { 0, 0, 0 }, { 63, 255, 63 }, { -1, 64, -65 }, { 233, 63, 312 } }) do
    local rk = map._rkey(c[1], c[3])
    local x, y, z = map._unpack(rk, map._pack(c[1], c[2], c[3]))
    check("pack roundtrip " .. table.concat(c, ","), x == c[1] and y == c[2] and z == c[3], x .. "," .. y .. "," .. z)
  end
  local cfg = store.loadLua("base/config.default.lua")
  local ctx = { cfg = cfg, log = log, store = store, state = {}, now = log.now }
  map.init(ctx)
  check("map add", map.add(ctx, list, 12) == 3)
  map.add(ctx, { { -70, 20, 5, "minecraft:water" }, { "bad" } }, 12)
  map.flush(ctx)
  check("map files", fs.exists("map/r.0.0.json") and fs.exists("map/r.-2.0.json"))
  map.init(ctx) -- forget memory, read back from disk
  local ok, res = map.handlers.map(ctx, { op = "box", min = { 0, 50, 0 }, max = { 10, 70, 10 } })
  check("map box", ok and #res.blocks == 3, ok and #res.blocks)
  local okS, st = map.handlers.map(ctx, { op = "stats" })
  check("map stats", okS and st.regions == 2 and st.bytes > 0)
end)

-- Fleet: map reports and lens requests ------------------------------------------------
test("fleet map + lens", function()
  local store = require("store")
  local log = require("log")
  local sent = {}
  rednet = { send = function(id, msg) sent[#sent + 1] = { id = id, msg = msg } end, isOpen = function() return true end, open = function() end }
  local cfg = store.loadLua("base/config.default.lua")
  local ctx = { cfg = cfg, log = log, store = store, state = { fleet = {}, problems = {} }, now = log.now, modules = {} }
  local map = require("modules.map"); map.init(ctx); ctx.modules.map = map
  local fleet = require("modules.fleet")
  local proto = require("proto")
  fleet._onMessage(ctx, 14, proto.make(proto.HELLO, { label = "Basalt-14", state = "idle" }))
  fleet._onMessage(ctx, 14, proto.make(proto.MAP, { blocks = { { 5, 30, 5, "minecraft:diamond_ore" } } }))
  check("fleet stores map", ctx.state.fleet["14"].mapped == 1)
  local ok, res = fleet.handlers.lens(ctx, { turtle = "Basalt-14", op = "sketch", opts = { width = 64 } })
  check("lens request sent", ok and sent[#sent].id == 14 and sent[#sent].msg.type == proto.LENS and sent[#sent].msg.data.op == "sketch")
  check("lens bad op", not fleet.handlers.lens(ctx, { turtle = 14, op = "fly" }))
  fleet._onMessage(ctx, 14, proto.make(proto.LENS_RESULT, { req = res.req, op = "sketch", ok = true, result = { file = "x.png" } }))
  check("lens answer saved", fs.exists("lens/14-" .. res.req .. ".json"))
  fleet._onMessage(ctx, 14, proto.make(proto.PROBLEM, { kind = "pose_corrected", detail = "lens", fatal = false }))
  check("non-fatal note keeps turtle working", ctx.state.fleet["14"].state ~= "problem")
end)

test("tile blocks from the registry dump are never dug", function()
  local safety = require("safety")
  local blocks = { natural = { "^minecraft:stone$", "^mymod:" }, protected = {} }
  local s = safety.new({ blocks = blocks, tileBlocks = { "mymod:crusher" } })
  check("tile block refused", not s.canDig("mymod:crusher"))
  check("plain block of same mod allowed", s.canDig("mymod:rock"))
end)

-- Lens wrapper with a fake Turtle Lens peripheral ---------------------------------------
test("lens", function()
  local lens = require("lens")
  check("no lens", lens.pose() == nil and not lens.available())
  peripheral.devices.right = { type = "modem", obj = {
    lensPose = function() return { x = 10, y = 64, z = -3, f = 2, dim = 0 } end,
    lensScan = function(r) return { { x = 1, y = 2, z = 3, name = "minecraft:coal_ore" } } end,
    open = function() end } }
  check("lens found", lens.side() == "right")
  local fixed, note = lens.check({ x = 10, y = 64, z = -3, f = 2 })
  check("lens pose same", fixed and note == "lens: position correct", note)
  fixed, note = lens.check({ x = 11, y = 64, z = -3, f = 0 })
  check("lens pose corrected", fixed.x == 10 and fixed.f == 2 and note:find("corrected"), note)
  check("lens scan", lens.scan(4)[1].name == "minecraft:coal_ore")
  peripheral.devices.right = nil
end)

-- Asks (cc-ai idea) and notes (ClaudeCraft idea) -----------------------------------------
test("asks + notes", function()
  local store = require("store")
  local asks = require("asks").new(store, "")
  local id = asks.ask("how much power do I have?", "PlayerName", "c1", { w = 39, h = 13 })
  check("ask pending", #asks.pending() == 1 and asks.pending()[1].text:find("power"))
  store.writeJSON("answers/" .. id .. ".json", { id = id, text = "4.2 M RF, 80%" })
  check("answered", asks.answer(id).text:find("80") and #asks.pending() == 0)
  check("history", #asks.history("c1", 5) == 1)
  gps = { locate = function() return 233.4, 64, 312.9 end }
  local function run(...) local f = assert(loadfile("apps/note.lua")); setfenv(f, setmetatable({}, { __index = _G })); f(...) end
  -- loadfile reads relative to the test's own folder, so run the copy in CC_ROOT
  local root = os.getenv("CC_ROOT") or "/tmp/cc-test"
  local function runNote(...) local f = assert(loadfile(root .. "/apps/note.lua")); f(...) end
  runNote("pos1")
  runNote("pos2", "240", "70", "300")
  runNote("add", "dig", "the", "brain", "room", "here")
  local notes = store.readJSON("notes/notes.json")
  check("note saved", notes and notes[1].text == "dig the brain room here")
  check("note box", notes[1].box.min[1] == 233 and notes[1].box.max[3] == 312 and notes[1].box.min[3] == 300)
  gps = nil
end)

-- Machine screens (Turtle Lens 0.2): Lens Link + Plethora, and the base "screen" order --------
test("screens", function()
  local screens = require("screens")
  local calls = {}
  local furnace = { name = "Furnace", block = "minecraft:furnace", x = 230, y = 63, z = 312,
    screen = { open = true, progress = 40, slots = { { slot = 0, item = "minecraft:iron_ore", label = "Iron Ore", count = 12 } } } }
  peripheral.devices.lens_link_0 = { type = "lens_link", obj = {
    sides = function() return { north = { machine = true, block = "minecraft:furnace", name = "Furnace" }, up = { machine = false } } end,
    view = function(side) calls[#calls + 1] = "view " .. side; return furnace end,
    move = function(side, a, b, n) calls[#calls + 1] = "move " .. side .. " " .. a .. ">" .. b .. " " .. tostring(n); return true end,
    put = function(side, b, s, n) calls[#calls + 1] = "put " .. side; return 8 end,
    take = function(side, s, b, n) return nil, "slot 3 is empty" end,
    button = function(side, id) return true end,
    watch = function(side, sec, every) return "link-1-2-3" end } }
  peripheral.devices.ic2_macerator_0 = { type = "ic2:macerator", obj = {
    getScreen = function() return { name = "Macerator", x = 1, y = 2, z = 3, screen = { open = true, slots = {} }, energy = { stored = 400 } } end,
    screenMove = function(a, b, n) return 1 end,
    screenButton = function(id) return true end,
    screenWatch = function(s, e) return "plethora-1-2-3" end } }
  peripheral.devices.chest_0 = { type = "minecraft:chest", obj = { size = function() return 27 end } }

  local list = screens.list()
  check("screens list link side", list["lens_link_0:north"] and list["lens_link_0:north"].via == "link")
  check("screens list skips empty side", list["lens_link_0:up"] == nil)
  check("screens list plethora", list.ic2_macerator_0 and list.ic2_macerator_0.via == "plethora")
  check("screens list skips plain chest", list.chest_0 == nil)
  check("screens view link", screens.view("lens_link_0:north") == furnace and calls[1] == "view north", calls[1])
  check("screens move link", screens.move("lens_link_0:north", 1, 3, 5) == true and calls[2] == "move north 1>3 5", calls[2])
  check("screens put link", screens.put("lens_link_0:north", 1, 1, 8) == 8)
  local r, err = screens.take("lens_link_0:north", 3, 1, 1)
  check("screens take reason", r == nil and err == "slot 3 is empty", err)
  check("screens plethora view", screens.view("ic2_macerator_0").name == "Macerator")
  check("screens plethora move", screens.move("ic2_macerator_0", 1, 2, 64) == 1)
  r, err = screens.put("ic2_macerator_0", 1, 1, 1)
  check("screens plethora put refused", r == nil and err:find("Lens Link"), err)
  r, err = screens.view("nothing_here")
  check("screens missing machine", r == nil and err:find("no machine"), err)
  check("screens watch", screens.watch("ic2_macerator_0", 60, 20) == "plethora-1-2-3")
  local line = screens.summary(furnace)
  check("screens summary", line:find("Furnace @ 230,63,312") and line:find("40%%") and line:find("Iron Ore x12"), line)

  local mod = require("modules.screens")
  local ctx = { state = {}, cfg = { screens = { every = 30, watch = { "lens_link_0:north", "gone:north" } } } }
  mod.init(ctx)
  local ok, res = mod.handlers.screen(ctx, { op = "list" })
  check("screen order list", ok and res["lens_link_0:north"] ~= nil)
  ok, res = mod.handlers.screen(ctx, { op = "view" })
  check("screen order needs name", ok == false and res:find("name"), res)
  ok, res = mod.handlers.screen(ctx, { op = "take", name = "lens_link_0:north", slot = 3, bufferSlot = 1 })
  check("screen order passes reason", ok == false and res == "slot 3 is empty", res)
  ok, res = mod.handlers.screen(ctx, { op = "button", name = "ic2_macerator_0", id = 0 })
  check("screen order button", ok == true)
  ok, res = mod.handlers.screen(ctx, { op = "explode", name = "x" })
  check("screen order unknown op", ok == false)
  -- one pass of the watch loop (sleep ends it through a throwaway error)
  local realSleep = sleep
  sleep = function() error("stop") end
  pcall(mod.run, ctx)
  sleep = realSleep
  check("screen watch summary", tostring(ctx.state.screens["lens_link_0:north"]):find("Furnace"), ctx.state.screens["lens_link_0:north"])
  check("screen watch error kept", tostring(ctx.state.screens["gone:north"]):find("^error"), ctx.state.screens["gone:north"])

  -- turtle helpers call the lens upgrade's methods
  local lens = require("lens")
  local got = {}
  peripheral.devices.left = { type = "modem", obj = {
    lensPose = function() return { x = 0, y = 0, z = 0, f = 0 } end, open = function() end,
    lensMachine = function(d) got[#got + 1] = "machine " .. d; return furnace end,
    lensMachineMove = function(d, a, b, n) got[#got + 1] = "move " .. d; return true end,
    lensWatch = function(d, s, e) return "turtle-7" end,
    lensUnwatch = function() return true end } }
  check("lens machine", lens.machine() == furnace and got[1] == "machine front", got[1])
  check("lens move up", lens.move("up", 1, 2, 1) == true and got[2] == "move up", got[2])
  check("lens watch", lens.watch("front", 30, 20) == "turtle-7")
  peripheral.devices.left = nil
  peripheral.devices.lens_link_0, peripheral.devices.ic2_macerator_0, peripheral.devices.chest_0 = nil, nil, nil
end)

-- Placing (Turtle Lens 0.3) ----------------------------------------------------------
test("lens place", function()
  local lens = require("lens")
  local placed = {}
  turtle = { sel = 1, getSelectedSlot = function() return turtle.sel end, select = function(n) turtle.sel = n end,
    place = function() placed[#placed + 1] = "front " .. turtle.sel; return true end,
    placeUp = function() return false, "Cannot place block here" end, placeDown = function() return true end }
  -- no lens: plain turtle.place, facing not chosen
  local r = lens.place("front", 3, { facing = "north" })
  check("place without lens", r and r.facingKnown == false and placed[1] == "front 3" and turtle.sel == 1, placed[1])
  local r2, why = lens.place("up", 2)
  check("place up refused", r2 == nil and why == "Cannot place block here", why)
  -- a 0.2 lens (no lensPlace): still falls back
  peripheral.devices.right = { type = "modem", obj = { lensPose = function() return {} end, open = function() end } }
  check("old lens falls back", lens.place("front", 4) ~= nil and placed[2] == "front 4", placed[2])
  -- a 0.3 lens: lensPlace with the options, refusals come back as nil, reason
  local got
  peripheral.devices.right = { type = "modem", obj = { lensPose = function() return {} end, open = function() end,
    lensPlace = function(d, slot, o) got = { d, slot, o }
      if o.facing == "up" then return nil, "Something is in the way: minecraft:stone" end
      return { name = "minecraft:furnace", facing = o.facing, facingOk = true, rotated = 1 } end,
    lensRotate = function(d, f) return { facing = f, facingOk = true } end,
    lensFacing = function(d) return { name = "minecraft:furnace", facing = "east" } end } }
  local p1 = lens.place("down", 5, { facing = "north" })
  check("lens place", p1 and p1.facing == "north" and got[1] == "down" and got[2] == 5, got and got[1])
  local p2, err = lens.place("front", 5, { facing = "up" })
  check("lens place refusal", p2 == nil and err:find("in the way"), err)
  check("no fallback after a refusal", #placed == 2)
  check("lens rotate", lens.rotate("front", "west").facing == "west")
  check("lens facing", lens.facing().facing == "east")
  peripheral.devices.right = nil
  turtle = nil
end)

-- World plans (Project Bench 0.7): the "plan" order and progress in status ----------------
test("plans", function()
  local mod = require("modules.plans")
  local ctx = { state = {}, cfg = { plans = { every = 60, watch = { "silo-top" } } } }
  mod.init(ctx)
  local ok, res = mod.handlers.plan(ctx, { op = "list" })
  check("plan list without bench", ok == false and res:find("no Projection Bench"), res)
  local plans = {
    dock = { name = "dock", x = 245, y = 75, z = 324, x2 = 252, y2 = 79, z2 = 332, shown = true, layers = "all", layerY = 75 },
    ["silo-top"] = { name = "silo-top", x = 212, y = 40, z = 247, x2 = 236, y2 = 62, z2 = 271, shown = false, layers = "all", layerY = 40 },
    hidden = { name = "hidden", x = 0, y = 64, z = 0, x2 = 1, y2 = 64, z2 = 1, shown = false, layers = "all", layerY = 64 },
  }
  local calls = {}
  local function get(n) local p = plans[n]; if not p then error("No world plan called " .. tostring(n), 0) end; return p end
  peripheral.devices.projection_bench_0 = { type = "projection_bench", obj = {
    plans = function() return { plans.dock, plans["silo-top"], plans.hidden } end,
    info = function(n) return get(n) end,
    show = function(n, y) local p = get(n); p.shown = true; if y then p.layers = "single"; p.layerY = y end; calls[#calls + 1] = "show " .. n .. " " .. tostring(y); return p end,
    hide = function(n) local p = get(n); p.shown = false; return p end,
    layers = function(n, m, y) local p = get(n); p.layers = m; p.layerY = y or p.layerY; return p end,
    progress = function(n, y) get(n); calls[#calls + 1] = "progress " .. n; return { done = 30, total = 40, percent = 75, missing = 8, wrong = 2, facing = 0, extra = 0, unloaded = 0 } end,
    todo = function(n, limit, y, kinds) calls[#calls + 1] = "todo " .. n .. " " .. limit .. " " .. tostring(y) .. " " .. tostring(kinds)
      return { done = 30, total = 40, todo = { { x = 1, y = 2, z = 3, kind = "missing", block = "minecraft:stone" } } } end,
    project = function(n) get(n); return true end,
    reload = function() return { plans = 3 } end } }
  ok, res = mod.handlers.plan(ctx, { op = "list" })
  check("plan list", ok and #res == 3 and res[1].name == "dock", res and #res)
  ok, res = mod.handlers.plan(ctx, { op = "show" })
  check("plan show needs name", ok == false and res:find("name"), res)
  ok, res = mod.handlers.plan(ctx, { op = "show", name = "hidden", y = 64 })
  check("plan show", ok and res.shown and res.layers == "single" and calls[1] == "show hidden 64", calls[1])
  check("plan show in state", ctx.state.plans.hidden and ctx.state.plans.hidden.shown == true)
  ok, res = mod.handlers.plan(ctx, { op = "hide", name = "nope" })
  check("plan error passed on", ok == false and res == "No world plan called nope", res)
  ok, res = mod.handlers.plan(ctx, { op = "layers", name = "dock" })
  check("plan layers needs mode", ok == false and res:find("mode"), res)
  ok, res = mod.handlers.plan(ctx, { op = "todo", name = "dock", kinds = "missing" })
  check("plan todo list", ok and #res.todo == 1 and calls[2] == "todo dock 64 nil missing", calls[2])
  ok, res = mod.handlers.plan(ctx, { op = "project", name = "dock" })
  check("plan project", ok and res == true)
  ok, res = mod.handlers.plan(ctx, { op = "explode", name = "dock" })
  check("plan unknown op", ok == false)
  plans.hidden.shown = false
  -- progress pass: shown plans and watched plans get checked, others only listed
  calls = {}
  mod.refresh(ctx)
  check("plans progress shown", ctx.state.plans.dock.percent == 75 and ctx.state.plans.dock.missing == 8)
  check("plans progress watched", ctx.state.plans["silo-top"].percent == 75)
  check("plans hidden not checked", ctx.state.plans.hidden.percent == nil and #calls == 2, #calls)
  -- a named bench that isn't there
  ctx.cfg.plans.peripheral = "projection_bench_9"
  mod.refresh(ctx)
  check("plans missing named bench", tostring(ctx.state.plans.error):find("projection_bench_9"), ctx.state.plans.error)
  peripheral.devices.projection_bench_0 = nil
end)

print_orig(string.format("%d passed, %d failed", passed, failed))
os.exit(failed == 0 and 0 or 1)
