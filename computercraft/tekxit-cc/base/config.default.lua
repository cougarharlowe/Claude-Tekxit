-- Default settings for the base computer. Don't edit this file: put your own
-- values in /config.lua (same shape, only the keys you change). Example:
--   return { labels = { info_panel_0 = "power" }, rules = { ... } }
return {
  -- Modules run in this order. Remove one to turn it off.
  modules = { "status", "rules", "remote", "ae2", "map", "fleet", "chat", "display", "screens", "plans" },

  echoLog = false,
  verboseLog = false,

  -- Friendly names for peripherals: readings, rules and alerts use these.
  labels = {
    -- info_panel_0 = "power",
    -- info_panel_1 = "oil_tank",
    -- BigReactors-Reactor_0 = "reactor",
  },

  status = {
    interval = 30,          -- seconds between readings
    ignore = { },           -- peripheral names to skip
    file = "status.json",
    tpsEvery = 60,          -- measure server TPS every N seconds (0 = off)
  },

  history = {
    interval = 300,         -- one line every 5 minutes
    keep = 2016,            -- 7 days of lines
    file = "history.csv",
    metrics = {             -- values written to history.csv
      -- "power.pct", "oil_tank.pct", "tps",
    },
  },

  -- Alerts shown on the monitor and in status.json.
  alerts = {
    -- { value = "oil_tank.pct", below = 10, msg = "Oil tank under 10%" },
    -- { value = "tps", below = 15, msg = "Server lagging" },
  },

  -- Named outputs (see base/actions.lua).
  actions = {
    -- lava_gens = { type = "bundled", side = "back", color = "orange", note = "lava generators" },
    -- refinery  = { type = "redstone", side = "left", invert = true },
    -- craft_steel = { type = "pulse", side = "back", color = "white", maxPulses = 64 },
  },
  manualHoldMinutes = 60,   -- rules leave a manually switched output alone this long

  -- Rules switch actions from readings, with a gap so they don't flicker:
  --   on when value < onBelow, off when value > offAbove   (or onAbove/offBelow).
  rules = {
    interval = 5,
    list = {
      -- { name = "lava gens follow power", value = "power.pct", onBelow = 50, offAbove = 90, action = "lava_gens" },
      -- { name = "stop refinery when fuel full", value = "fuel_tank.pct", offAbove = 95, onBelow = 85, action = "refinery" },
    },
  },

  -- File mailbox for Claude / the foreman (see lib/mailbox.lua).
  remote = {
    poll = 1,
    inbox = "inbox", outbox = "outbox", keepResults = 50,
    allow = { ping = true, status = true, action = true, shell = true, lua = true,
      craft = true, deliver = true, stock = true, job = true, fleet = true, reactor = true,
      map = true, lens = true, screen = true, plan = true },
    timeout = 60,           -- seconds a shell/lua command may run
  },

  -- Machine screens through Lens Links / Plethora (Turtle Lens 0.2, see lib/screens.lua).
  screens = {
    every = 30,             -- seconds between looks
    watch = {               -- machines to keep an eye on, e.g. "lens_link_0:north"
    },
  },

  -- World plans on a Projection Bench (Project Bench 0.7, see base/modules/plans.lua).
  plans = {
    every = 60,             -- seconds between progress checks of the shown plans
    peripheral = nil,       -- name of the bench; nil = first "projection_bench" found
    watch = {               -- plans to check even while hidden, e.g. "turtle-dock"
    },
  },

  ae2 = {
    peripheral = nil,       -- name of the AE2 peripheral; nil = first one found
    targets = {             -- delivery targets: name -> peripheral name of an inventory
      -- pouch = "ender_storage_0",
    },
    deliveryTimeoutMinutes = 30,
    stock = {               -- keep these topped up (crafted when below `keep`)
      -- { item = "minecraft:planks", keep = 256, batch = 64 },
    },
    stockEvery = 60,
  },

  fleet = {
    assignEvery = 5,
    staleSeconds = 90,      -- turtle counts as offline after this long without news
    jobs = "jobs",          -- jobs/queue, jobs/active, jobs/done, jobs/failed
    codeDir = "fleetcode",  -- files turtles download on start (see fleet module)
  },

  map = {
    dir = "map",            -- region files (see base/modules/map.lua)
    flushEvery = 30,        -- seconds between saves
  },

  chat = {
    prefix = "!base",
    askPrefix = "!claude",
    players = { }, -- who may give orders in chat, e.g. { Steve = true }
  },

  display = {
    monitors = nil,         -- nil = every monitor attached
    scale = 0.5,
    every = 5,
  },
}
