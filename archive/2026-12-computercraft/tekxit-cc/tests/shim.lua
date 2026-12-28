-- Minimal ComputerCraft APIs for running the code with plain Lua 5.1 in tests.
-- fs is backed by a real temp folder; time is a fake clock that sleep() advances.
local root = os.getenv("CC_ROOT") or "/tmp/cc-test"
os.execute("rm -rf " .. root .. " && mkdir -p " .. root)
-- install the code the way it sits on a computer: lib/, base/, turtle/, shared/ at the root
os.execute("cp -r lib base turtle shared apps " .. root .. "/")

local function real(p)
  p = tostring(p):gsub("^/+", "")
  return root .. "/" .. p
end

fs = {}
function fs.exists(p) local f = io.open(real(p), "r"); if f then f:close(); return true end
  return os.execute("test -e '" .. real(p) .. "'") == 0 end
function fs.isDir(p) return os.execute("test -d '" .. real(p) .. "'") == 0 end
function fs.makeDir(p) os.execute("mkdir -p '" .. real(p) .. "'") end
function fs.delete(p) os.execute("rm -rf '" .. real(p) .. "'") end
function fs.move(a, b) os.execute("mv '" .. real(a) .. "' '" .. real(b) .. "'") end
function fs.getSize(p) local f = io.open(real(p), "rb"); if not f then return 0 end; local n = f:seek("end"); f:close(); return n end
function fs.getDir(p) local d = tostring(p):match("^(.*)/[^/]*$"); return d or "" end
function fs.combine(a, b) if a == "" then return b end; return a .. "/" .. b end
function fs.list(p)
  local out = {}
  local h = io.popen("ls -1 '" .. real(p) .. "' 2>/dev/null")
  for line in h:lines() do out[#out + 1] = line end
  h:close()
  return out
end
function fs.open(p, mode)
  local f = io.open(real(p), mode == "a" and "a" or (mode == "w" and "w" or "r"))
  if not f then return nil end
  return {
    readAll = function() return f:read("*a") end,
    write = function(s) f:write(s) end,
    writeLine = function(s) f:write(s, "\n") end,
    close = function() f:close() end,
  }
end

local clock = 1700000000000
os.epoch = function() return clock end
function sleep(s) clock = clock + math.floor((s or 0) * 1000) end
os.getComputerID = function() return 7 end
os.getComputerLabel = function() return "test" end
os.startTimer = function() return 1 end

colors = { white = 1, orange = 2, magenta = 4, lightBlue = 8, yellow = 16, lime = 32, pink = 64, gray = 128,
  lightGray = 256, cyan = 512, purple = 1024, blue = 2048, brown = 4096, green = 8192, red = 16384, black = 32768 }
colours = colors
function colors.combine(a, b) local r, bit = 0, 1; for _ = 1, 16 do if (a % (bit*2) >= bit) or (b % (bit*2) >= bit) then r = r + bit end; bit = bit * 2 end; return r end
function colors.subtract(a, b) local r, bit = 0, 1; for _ = 1, 16 do if (a % (bit*2) >= bit) and not (b % (bit*2) >= bit) then r = r + bit end; bit = bit * 2 end; return r end
function colors.test(a, b) return colors.subtract(b, a) == 0 end

redstone = { out = {}, bundled = {} }
function redstone.setOutput(side, v) redstone.out[side] = v end
function redstone.getOutput(side) return redstone.out[side] or false end
function redstone.setBundledOutput(side, v) redstone.bundled[side] = v end
function redstone.getBundledOutput(side) return redstone.bundled[side] or 0 end

peripheral = { devices = {} }
function peripheral.getNames() local n = {}; for k in pairs(peripheral.devices) do n[#n + 1] = k end; table.sort(n); return n end
function peripheral.getType(n) return peripheral.devices[n] and peripheral.devices[n].type end
function peripheral.wrap(n) return peripheral.devices[n] and peripheral.devices[n].obj end
function peripheral.call(n, method, ...)
  local d = peripheral.devices[n]
  if not d then error("no peripheral " .. tostring(n)) end
  return d.obj[method](...)
end
function peripheral.isPresent(n) return peripheral.devices[n] ~= nil end
function peripheral.getMethods(n)
  local m = {}
  for k, v in pairs(peripheral.devices[n].obj) do if type(v) == "function" then m[#m + 1] = k end end
  return m
end

term = { current = nil }
function term.redirect(t) local old = term.current; term.current = t; return old end
print_orig = print
function print(...) if term.current and term.current.write then
  local parts = {}; for i = 1, select("#", ...) do parts[#parts + 1] = tostring((select(i, ...))) end
  term.current.write(table.concat(parts, " ")); local x, y = term.current.getCursorPos(); term.current.setCursorPos(1, y + 1)
  else print_orig(...) end end

parallel = {}
function parallel.waitForAny(a) a() end
function parallel.waitForAll(...) for _, f in ipairs({ ... }) do f() end end

package.path = "lib/?.lua;base/?.lua;turtle/?.lua;tests/?.lua;" .. package.path
return { root = root }
