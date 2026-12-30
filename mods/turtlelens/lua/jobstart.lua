-- jobstart.lua (Turtle Lens job 0.6.1): lets a dock turtle run the shared `job` program without changing how it
-- starts otherwise. Put it on the turtle's disk next to startup.lua and add ONE line to startup.lua, just before
-- the line that starts buildd:
--   if fs.exists("jobstart.lua") then local ok, e = pcall(shell.run, "jobstart.lua") if not ok then print("jobstart: " .. tostring(e)) end end
-- It does NOTHING (no rednet, no files, no waiting) unless this turtle has an unfinished job of the shared program:
-- jobs/current names a jobs/<name>.job that has no jobs/<name>.finished. It never touches tasks/ (the old programs).
-- With such a job it opens rednet (so stop / resume messages arrive), carries on with the job, stays with `job`
-- (parked, making way) between jobs, and goes back to the rest of startup.lua only when told to leave: the file
-- jobs/leave, or a rednet message { type = "leave" }. It uses job.lua from the turtle's disk, else the mod's.
local function current()
  if not fs.exists("jobs/current") then return nil end
  local h = fs.open("jobs/current", "r") local n = h.readAll():gsub("%s", "") h.close()
  if n == "" or not fs.exists("jobs/" .. n .. ".job") or fs.exists("jobs/" .. n .. ".finished") then return nil end
  return n
end
if fs.exists("jobs/leave") then fs.delete("jobs/leave") end
if not current() then return end
for _, side in ipairs(peripheral.getNames()) do
  if peripheral.getType(side) == "modem" and not rednet.isOpen(side) then pcall(rednet.open, side) end
end
local PROG = fs.exists("job.lua") and "job.lua" or "/rom/programs/turtlelens/job.lua"
while fs.exists("jobs/current") do
  print("jobstart: " .. PROG)
  local ok = shell.run(PROG)
  if fs.exists("jobs/leave") then fs.delete("jobs/leave") print("jobstart: back to the rest of startup") return end
  if not ok then print("jobstart: job broke; again in 10 s") sleep(10) end
end
