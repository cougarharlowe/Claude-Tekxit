-- install: copy the Project Bench programs somewhere a computer or turtle can keep them.
--
-- On the computer next to the Projection Bench (it sees them in projectbench/):
--   projectbench/install            copy them onto this computer
--   projectbench/install disk       copy them onto the floppy in a disk drive next to it (for turtles)
-- On a turtle or another computer, with that floppy in a disk drive next to it:
--   disk/install                    copy them onto the turtle or computer

local FILES = { "build", "buildd", "tasklib", "goto", "board", "planwatch", "planserver", "planlink", "depot", "plans", "install" }
local here = fs.getDir(shell.getRunningProgram())
local target = ({ ... })[1]
local dest = ""
if target == "disk" then
  local drive = peripheral.find("drive", function(_, d) return d.isDiskPresent() and d.getMountPath() end)
  if not drive then error("put a floppy disk in a disk drive next to this computer", 0) end
  dest = drive.getMountPath()
elseif target then
  dest = target
end
local n = 0
for _, f in ipairs(FILES) do
  local from = fs.combine(here, f .. ".lua")
  if not fs.exists(from) then from = fs.combine(here, f) end
  if fs.exists(from) then
    local to = fs.combine(dest, f .. ".lua")
    if fs.exists(to) then fs.delete(to) end
    fs.copy(from, to)
    n = n + 1
  end
end
print(("copied %d programs to %s"):format(n, dest == "" and "this " .. (turtle and "turtle" or "computer") or dest))
if dest ~= "" and target == "disk" then
  print("On a turtle: put the disk in a drive next to it and run disk/install, then buildd install")
end
