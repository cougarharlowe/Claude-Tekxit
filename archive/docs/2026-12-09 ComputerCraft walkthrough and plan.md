# ComputerCraft in your Tekxit base: walkthrough and plan

Dec 9, 2026 · Cougar  Harlowe

## The short version

ComputerCraft (CC: Tweaked 1.89.2, already in the pack) can be my eyes and hands in your base without adding any mod. In-game computers read your machines and save a status file to their own hard drive. That drive is a normal folder inside the server's world folder, so I can read it from your PC and tell you what is low, full, stalled or off.

- **Seeing:** reactors, Draconic gear, power, tanks, chests and AE2 storage can all be read today. The bridge for most of it is Energy Control's Info Panel, which is already in the pack and talks to ComputerCraft.
- **Managing:** computers flip redstone. That turns lava generators, pumps, the refinery and AE2 export buses on or off, and sets reactor control rods. I can leave orders in a small command file that the computer carries out.
- **Limits:** ComputerCraft on 1.12.2 cannot read an ordinary chest or tank by itself, and AE2 has no direct ComputerCraft support in this version. Energy Control cards fill most of that gap. The Plethora mod or a command computer fill the rest (both optional, see the build list).
- **Nothing leaves your PC.** No web server and no internet traffic is needed. I read the files from your PC, the same way I read your server logs.

Recommended first build: one Advanced Computer with a wired modem network and an Info Panel per system, a monitor wall in your base, and a status file I read on request.

## ComputerCraft basics

A ComputerCraft computer is a block that runs small Lua programs. It reads blocks next to it or on a cable network, flips redstone, and draws on monitors. Check HEI for exact recipes; the blocks you need are below.

| Block | What it does | Notes |
| --- | --- | --- |
| Advanced Computer | Runs programs, colour screen, mouse clicks | Use this one; the plain Computer has no colour |
| Advanced Monitor | Screen made of up to 8 x 6 blocks | Place them in a rectangle and they merge; clickable buttons |
| Wired Modem + Networking Cable | Connects the computer to machines far away | Right-click a modem on a machine to attach it; chat shows its name, e.g. `info_panel_0` |
| Wireless or Ender Modem | Computers talk to each other (rednet) | Ender Modem works across any distance and dimension |
| Disk Drive + Floppy | Copies programs between computers | Handy when building several stations |
| Turtle | A computer on legs that mines, builds and moves items | Optional; not needed for monitoring |

Your first ten minutes:

1. Place an Advanced Computer and right-click it. You get a shell prompt.
2. Type `label set Base` so the computer keeps its programs when you pick it up.
3. Type `id`. Remember the number; it names the computer's folder on the server (`world\computercraft\computer\<id>`).
4. Put an Advanced Monitor next to it and type `monitor right clock` (use the side the monitor is on) to see it work.
5. Put a lever on another side, then run `lua` and type `redstone.getInput("left")`. Type `exit` to leave.
6. Type `edit startup.lua`. Whatever you write there runs every time the computer starts, including after a server restart.

Two rules that matter for a base monitor:

- **Computers only run while their chunk is loaded.** If you fly away and the chunk unloads, the computer pauses. Put the computer inside your chunk-loaded area or next to a chunk loader.
- **Programs live on the server**, in the computer's folder. Nothing goes in your Technic game, and friends need nothing extra unless we add a mod.

## What in your pack talks to ComputerCraft

Five mods in your pack connect to ComputerCraft directly. I checked this in the mod jars on your PC on 2026-12-09. Everything else needs Energy Control cards, redstone, or an optional mod.

| Mod | Connects? | What a computer can do with it |
| --- | --- | --- |
| Energy Control 0.1.16 | Yes: Info Panel and Advanced Info Panel | Read whatever card is in the panel. Cards exist for RF/EU energy, any fluid tank, inventories, AE2 storage, BuildCraft engines, Extreme Reactors, Draconic reactor, Thermal Expansion and Galacticraft |
| Extreme Reactors 0.4.5 | Yes: Reactor and Turbine Computer Ports | Read power, fuel, heat; set control rods; turn the reactor on and off |
| Draconic Evolution 2.3.28 | Yes | Read and control the Draconic reactor and energy core |
| ProjectRed (compat) | Yes: bundled cable | 16 on/off signals on one cable from one computer side |
| OpenBlocks Reopened | Partly | A few blocks and turtle helpers |
| AE2 (UEL 0.56.7) | No | Read storage through Energy Control's AE2 cards; start crafting with redstone on an export bus with a crafting card |
| BuildCraft, Railcraft, Industrial Foregoing, Ender IO, Thermal, Ender Storage, IC2 Classic | No | Tanks, energy and inventories through Energy Control cards; on/off through redstone |

Your real server's ComputerCraft settings, read without changes:

- The http API is on and may reach any internet site, but your own PC and home network are blocked. Your Hamachi range is not blocked. Nothing in this plan needs http.
- Command computers need you opped and in creative mode. They also need command blocks enabled in `server.properties`.
- Computers share one thread and get at most 10 ms of each tick, so a monitoring program cannot lag the server much.

## How I see into the base

A status program on the base computer writes `status.json` every 30 seconds, and I read that file from your PC.

1. Each machine you care about gets a wired modem: either directly (reactors, Draconic) or through an Info Panel with the right Energy Control card.
2. The base computer finds every attached panel and port, reads it, and writes one file with the time, each reading, and a warning list.
3. The file lands in `Tekxit-3.14-Pi-custom\world\computercraft\computer\<id>\status.json` on your PC.
4. When you ask ("how's the base?") I read that one folder, read-only, and answer: what is low, full, idle or off, and what changed since last time. A history file (`history.csv`, one line every 5 minutes, trimmed to a week) lets me spot slow trends like a tank draining.
5. The monitor wall in your base shows the same readings, so you see them in game too.

The heart of the program is short. A first version looks like this; I write and test the full one.

```lua
local function readAll()
  local out = {time = os.epoch("utc"), panels = {}, reactors = {}}
  for _, name in ipairs(peripheral.getNames()) do
    local t = peripheral.getType(name)
    local p = peripheral.wrap(name)
    if t == "info_panel" or t == "info_panel_advanced" then
      out.panels[name] = {title = p.getCardTitle(), lines = p.getCardData()}
    elseif p.getFuelAmount then -- Extreme Reactors port
      out.reactors[name] = {on = p.getActive(), rf = p.getEnergyStored(),
        fuel = p.getFuelAmount(), heat = p.getCasingTemperature()}
    end
  end
  return out
end

while true do
  local f = fs.open("status.tmp", "w")
  f.write(textutils.serializeJSON(readAll()))
  f.close()
  if fs.exists("status.json") then fs.delete("status.json") end
  fs.move("status.tmp", "status.json")
  sleep(30)
end
```

What this does not give: a live feed while I am not looking. I check when you ask, or on a schedule if you want one (for example a morning summary).

## How I manage things

Managing works two ways: rules that run in game all the time, and orders I leave for the computer when you ask.

**Rules in game (run 24/7, even when I'm not around).** The computer checks its readings every few seconds and flips redstone itself. Examples for your base:

- Lava generators off when power storage is above 90 %, back on below 50 %.
- Reactor control rods follow the power buffer, so fuel isn't burned for nothing.
- Refinery pumps stop when the fuel tank is full or the oil tank runs dry.
- An AE2 export bus with a crafting card and a redstone card keeps a stock item topped up while the computer holds its signal on.
- An alarm on the monitor (and an Energy Control howler, if you want sound) when a tank or power falls below a line you pick.

**Orders from me (when you ask).** You tell me in the thread, for example "turn off the lava generators" or "set the reactor rods to 40 %". I write a one-line `orders.txt` into the computer's folder. The computer picks it up within a few seconds, carries it out, writes the result to `done.txt`, and deletes the order. I read `done.txt` and tell you it worked.

Safety built in:

- The computer accepts only a fixed list of named actions (`lava_gens on`, `refinery off`, `rods 40`). Anything else is refused and logged.
- A lever next to each system overrides the computer, so you always have the last word in game.
- Orders use a normal computer, never a command computer, so a written order cannot run server commands.
- Writing `orders.txt` is a write inside your real server's folder. I only do it with your typed OK, which you can give once for that one folder.

## Build list for your base

Each system needs one Info Panel (or computer port) on the modem network, plus a redstone line where you want control.

| System | To read it | To control it | Check first |
| --- | --- | --- | --- |
| Power storage | Info Panel + Energy card on the cell or battery | none needed |  |
| Lava generators | Energy card on one generator or on storage | Redstone line to the generators (or a bundled cable for several groups) | Which generator mod you use; most stop on a redstone signal |
| BuildCraft refinery | Liquid card on the oil tank and the fuel tank | Redstone to the pumps and the refinery |  |
| Railcraft tanks | Liquid card on a tank valve | none needed | Whether the card reads the whole tank through a valve |
| Ender tanks | Liquid card on the ender tank | none needed | Whether the card sees the shared tank contents |
| Industrial Foregoing | Energy and Liquid cards on its machines | Redstone (most IF machines have a redstone mode) |  |
| AE2 | AE2 card on the network for storage used and free | Redstone on an export bus with crafting and redstone cards | What the AE2 card lists in game |
| Extreme Reactors (if you build one) | Reactor Computer Port | Same port: control rods and on/off |  |

Optional extras, only if the basic setup leaves gaps:

- **Plethora Peripherals** (a mod for ComputerCraft): reads any chest, tank and energy block directly, no cards, and adds an in-game overlay. It is a new mod, so you, the server and friends all need the jar; it needs a download OK and a test on the staging server first.
- **Command Computer**: an op-only computer that reads the full saved data of any block in loaded chunks. Powerful for reading, but it can also run server commands, and it needs command blocks turned on in your real server's settings. I suggest skipping it unless something can't be read any other way.

## Rollout and what needs your OK

You build the hardware in game, I write and install the programs, and nothing touches your server's settings.

1. **You build (normal play, no OK needed):** an Advanced Computer inside your chunk-loaded area, wired modems and cable to each system, an Advanced Monitor wall (4 x 3 is a good start), and an Info Panel with the right card per system. Label the computer (`label set Base`) and tell me its `id`.
2. **Tell me your lines:** the power, tank and stock levels where rules should switch things, and which systems you want me able to turn on and off.
3. **I write the programs:** status file, monitor screens, in-game rules, and the order reader. I can test them first on the test copy of your world (`localhost:25566`) if you want to see them before your real base.
4. **Install (needs your typed OK):** the programs go into the computer's folder in your real server, which is a write to the live server folder. Type: "yes, install the base programs on computer \<id> and let Claude leave orders there". That one OK covers installing, later updates of these programs, and `orders.txt`, in that one folder only.
5. **Reading:** your PC will ask once to let me read the `world\computercraft` folder. It is read-only.

Not part of this plan unless you ask: changing ComputerCraft's http settings, turning on command blocks, adding Plethora, or anything reachable from outside your PC.

## Asking AE2 to craft from a computer

Your AE2 (Extended Life 0.56.7) has no ComputerCraft support, so a plain computer can't say "craft 64 of X". I checked the jar on 2026-12-09. There are two ways around it.

| Way | How it works | Good for | Needs |
| --- | --- | --- | --- |
| Craft buttons (no new mod) | One export bus per item, with a crafting card and a redstone card set to pulse. Each pulse the computer sends makes AE2 craft and push out one batch, which an interface feeds back into storage. Bundled cable gives 16 buttons per cable. | A fixed list of 10 to 50 items you craft often | Only blocks you already have |
| Stock keeper (no new mod) | An ME Interface with a crafting card asks AE2 to craft whatever its slots are set to whenever it runs low. A toggle bus in front lets the computer switch it on and off. | Always having 64 processors, plates or cells | Only blocks you already have |
| Plethora Peripherals (new mod) | The computer sees the whole AE2 network: lists every item and starts a craft of any item by name and amount. It also watches the crafting CPUs. | "Craft anything I tell you", from here or in game | Download OK, a test on the test copy to confirm it works with your AE2, and the jar for you and friends |

With Plethora, a craft request from here looks like this: you write "make me 16 Wyvern cores", I check AE2 has the patterns and materials, then I send the order. The computer starts the craft and I tell you when it finishes or what's missing. Without Plethora, I can only press the craft buttons you've built.

## Late-game automation ideas

The best value comes from programs that run in game on their own. I plan them, write them, read their reports and change them when you ask. Draconic and Extreme Reactors work with ComputerCraft directly. The rest uses Energy Control cards, comparators read by the computer, and redstone.

| Idea | What it does | Needs |
| --- | --- | --- |
| Draconic reactor guardian | Holds temperature near 8,000, keeps the containment field up by adjusting the flux gates, and shuts the reactor down before it can explode. Logs every minute for me to review. | Draconic reactor, 2 flux gates, computer (no new mod) |
| Reactor and turbine tuning | Moves Extreme Reactors control rods to match demand. Keeps turbines at 1,800 RPM and switches coils on and off. | Computer ports (no new mod) |
| Power priorities | When the energy core drops below set levels, it turns off machines in order: mob farms, then ore processing, then the refinery. Everything comes back on when power recovers. | Energy card or core reading, bundled cable |
| Lag guard | Measures server TPS from in-game time. If it drops below 15, it pauses the heaviest farms and tells me which one it paused. | Computer only |
| Tank farm forecast | Tracks oil, fuel, hydrogen and oxygen, shows hours until empty or full, and says which refinery product is backing up. | Liquid cards |
| Craft plan for a goal | You name a goal ("Chaotic core", "Tekxit Star"). I work out the full recipe tree, check what AE2 already has, list what's missing, and queue the crafts in order. | Plethora for live AE2 stock; without it, from your list |
| Stuck-craft watchdog | Spots a crafting CPU stuck on the same job, like the BC tank job earlier today, and says why. | Plethora |
| Storage fill alerts | Warns when drives are near full or there are too many item types, and suggests which cells to add. | AE2 card |
| Stock keeper list | A file I edit for you ("always 256 steel, 64 processors"). The computer keeps those topped up without starving other crafts. | Interfaces or Plethora |
| Quest helper | Reads your quest book progress and AE2 stock, then lists quests you can finish now and pre-crafts what the next one needs. | Read access to quest files; Plethora for crafting |
| Deep Mob Learning and Avaritia tracking | Counts pristine matter, polymer clay and neutronium. Gives an estimate of when the next Infinity ingot is ready. | Inventory cards or Plethora |
| Chemistry plant manager | Starts and stops the Modular Machinery plants and the Chemical Power Plant from gas and fuel levels. | Liquid cards, redstone |
| Mana and anything with a comparator | A comparator into the computer gives a 0 to 15 level. That covers mana pools, chests and many machines with no card. | Comparator only |
| Turtle builders | I turn a build plan (wall, platform, reactor shell) into turtle steps. Turtles build it from a supply chest. | Turtles, fuel |
| Base alarm board | One monitor screen: red for anything off, empty or overheating, plus a speaker or Energy Control howler. A list of alerts waits for me when you ask. | Monitors, speaker |
| Ask Claude from in game | Type a request on a pocket computer. It waits in a file until you next message me or a scheduled check runs, then I act and write the answer back to the computer. | Pocket computer, Ender Modem |

Limits to keep in mind:

- **I act when you message me or on a schedule you set.** Fast reactions, like reactor safety or lag guard, always run in Lua in game and never wait for me.
- **Draconic reactor control gets tested first.** I'd test it in creative on the test copy before it touches your real reactor, because a bad loop there can explode it.
- **Plethora is the one addition that turns "craft buttons" into "craft anything".** Everything else in this table works with mods you already have.

## Cheaper helpers for the turtles

No ready-made connector fits a 1.12.2 server, so the plan is a small bridge of our own with a cheap model as foreman. I searched on 2026-12-09:

| Project | What it is | Use for us |
| --- | --- | --- |
| [ClaudeCraft MCP](https://www.curseforge.com/minecraft/mc-mods/claudecraft-mcp) | Lets Claude run commands and control helpers inside a Fabric game | No: Fabric 1.20 and single-player only |
| [craftos-mcp](https://skills-hub.ai/mcp-servers/io-github-akkiruk-craftos-mcp) | A ComputerCraft emulator Claude can run, screenshot and test | Yes: I can test turtle programs before they touch your world |
| [turtle-control](https://github.com/PrintedScript/turtle-control) | Web control panel for turtles over websocket | Idea only; needs local network access opened up and has no AI |
| [cc-ai](https://github.com/RareMojo/cc-ai) | Chat with an AI from a ComputerCraft screen, through a small server on the PC | Shows the safe pattern: the API key stays on the PC, never on the in-game computer |

Three layers, each doing what it is cheapest at:

1. **Turtles run Lua.** Digging a room you approved is plain instructions: no AI and no cost while they work.
2. **A foreman on your PC handles hiccups in seconds.** A small program on your PC, using Claude Haiku 5.5 ($0.10 per million input tokens, $0.50 per million output), reads turtle reports. When a turtle is stuck, low on fuel or hits something unexpected, the foreman pauses it, recalls it, or gives it the next strip. It can only pick from a fixed list of actions, can't write new code, and leaves anything bigger for me. A check of a few thousand tokens costs well under a tenth of a cent.
3. **I design and plan.** Rooms, dig plans, new programs, and the review of what the foreman did.

How the pieces talk: through the same file mailbox in the base computer's folder that I use, so nothing new is opened on your network. The Claude API is billed separately from your claude.ai plan and needs a Claude Console account. The key stays on your PC, not on any in-game computer.
