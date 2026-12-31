# Thermal Cover Light 1.0.0

Put only build/coverlight-1.0.0.jar in the server and each client mods folder before startup. Keep Thermal Dynamics and MixinBooter installed. Tested with Forge 14.23.5.2860, Thermal Dynamics 2.5.6.1 (Forge reports 2.5.6) and MixinBooter 10.7 on Minecraft 1.12.2.

The duct emits the maximum of its own light and the six cover states. The cover contribution is recalculated on cover edits, tile load and tile packets. Covers have no independent tile data or ticking logic, so lamps requiring power or machine data may behave differently from working machines.

Run ./build.ps1 with the local Tekxit workspace dependencies to rebuild. The separate smoke.ps1 uses the isolated run folder and a test-only probe that changes blocks above spawn. Never install the probe in a playable world. Run twice to check persistence.
