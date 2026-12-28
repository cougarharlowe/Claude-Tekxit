-- /startup.lua on each turtle: update program files from the base, then run.
if fs.exists("turtle/update.lua") then pcall(shell.run, "turtle/update.lua") end
shell.run("turtle/main.lua")
