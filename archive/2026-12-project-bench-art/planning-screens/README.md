# New planning screens for Project Bench (Dec 25 2026)

Review and ideas: https://claude.ai/artifact/PNpNoYGe738wWsTgqgqyGr

- planning-screens.patch: the whole change as one commit on top of 286976c (Project Bench 0.6.0).
  Apply with `git am planning-screens.patch`, or put it on top of the 0.7 to 0.13 code once that is
  on GitHub. Files: client/GuiPlanMap, client/SimulationRenderer (one line), sim/* and README.md.
  mod_version is not changed.
- planning-screen-tests.tgz: the test tools (unpack in /tmp). gh/build.sh and gh/shot.sh draw the
  screens as pictures, gh/play.sh clicks through them, simtest/run2.sh and run3.sh test the pipe
  routing, the chart layout and the flow rules. They need the repo at /home/user/Claude-Tekxit.
- The pictures: flow-chart-before/after, bottleneck-advice, moved-machine, parts-list.

Not built with Gradle and not tried in game yet.
