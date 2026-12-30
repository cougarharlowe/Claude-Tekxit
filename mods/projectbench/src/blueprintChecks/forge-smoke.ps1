# Optional test in a fresh dev world using the local Tekxit 3.14 Pi pack and Forge server.
# Run after Gradle build. The existing Project Bench dev run must already have EULA acceptance.
$ErrorActionPreference = 'Stop'
$mod = (Resolve-Path "$PSScriptRoot/../..").Path
$root = (Resolve-Path "$mod/../../../../..").Path
$java = (Resolve-Path "$root/homebrew/java/jdk8u504-b01/bin/java.exe").Path
$forge = (Resolve-Path "$root/staging-server/forge-1.12.2-14.23.5.2860.jar").Path
$pack = (Resolve-Path "$root/Tekxit-3.14-Pi-custom/mods").Path
$version = ((Select-String -Path "$mod/gradle.properties" -Pattern '^mod_version\s*=').Line -split '=')[1].Trim()
if (-not (Select-String -Path "$mod/run/eula.txt" -Pattern '^eula=true$' -Quiet)) {
    throw 'Project Bench dev run is not enabled'
}
$qa = Join-Path $mod ('run/qa-parts-' + (Get-Date -Format 'yyyyMMdd-HHmmss'))
Write-Output "Testing Project Bench $version in $qa"
New-Item -ItemType Directory -Path "$qa/mods","$qa/config/projectbench" | Out-Null
Copy-Item -LiteralPath "$mod/run/eula.txt" -Destination $qa
Set-Content -Encoding ascii -Path "$qa/server.properties" -Value @(
    'server-ip=127.0.0.1','server-port=0','online-mode=true','white-list=true','enable-query=false',
    'enable-rcon=false','level-type=FLAT','generate-structures=false','level-name=check','allow-nether=false',
    'spawn-animals=false','spawn-monsters=false','view-distance=3'
)
Set-Content -Encoding ascii -Path "$qa/config/projectbench/devtest-keeploaded.txt" -Value '0 0'
Copy-Item -LiteralPath "$mod/libs/cc-tweaked-1.12.2-1.89.2.jar","$mod/build/libs/projectbench-$version.jar" -Destination "$qa/mods"
foreach ($dep in @('buildcraft-all-8.0.0.jar','ae2-uel-v0.56.7-OJ9_PATCH.jar','endercore-1.12.2-0.5.78.jar',
                    'enderio-1.12.2-5.3.72.jar','!mixinbooter-10.7.jar','!configanytime-3.0.jar')) {
    Copy-Item -LiteralPath "$pack/$dep" -Destination "$qa/mods"
}

$commands = @(
    'fill 0 64 0 6 64 0 stone'
    'fill 0 65 0 6 65 0 air'
    'setblock 0 65 0 wool 1'
    'setblock 1 65 0 oak_stairs 0'
    'setblock 2 65 0 lever 5'
    'setblock 3 65 0 double_stone_slab 0'
    'pbplan save check 0 65 0 4 65 0'
    'pbplan show check 0 65 0'
    'pbplan progress check'
    'setblock 0 65 0 wool 5'
    'setblock 1 65 0 oak_stairs 1'
    'setblock 2 65 0 lever 13'
    'setblock 3 65 0 air'
    'setblock 4 65 0 dirt'
    'pbplan progress check'
    'pbplan items check'
    'pbplan next check'
    'pbplan preview check'
    'pbplan show check 10000 65 10000'
    'pbplan preview check'
    'setblock 5 65 0 buildcrafttransport:pipe_holder 0 replace {pipe:{def:"buildcrafttransport:stone_item"}}'
    'pbplan save pipe 5 65 0 5 65 0'
    'pbplan show pipe 5 65 0'
    'pbplan progress pipe'
    'setblock 5 65 0 air'
    'setblock 5 65 0 buildcrafttransport:pipe_holder 0 replace {pipe:{def:"buildcrafttransport:gold_item"}}'
    'pbplan progress pipe'
    'pbplan preview pipe'
    'pbplan next pipe'
    'setblock 6 65 0 appliedenergistics2:cable_bus 0 replace {"def:6":{id:"appliedenergistics2:part",Count:1b,Damage:1s},"def:2":{id:"appliedenergistics2:part",Count:1b,Damage:240s}}'
    'pbplan save cable 6 65 0 6 65 0'
    'pbplan show cable 6 65 0'
    'pbplan progress cable'
    'setblock 6 65 0 air'
    'pbplan preview cable'
    'setblock 6 65 0 appliedenergistics2:cable_bus 0 replace {"def:6":{id:"appliedenergistics2:part",Count:1b,Damage:1s}}'
    'pbplan progress cable'
    'pbplan preview cable'
    'setblock 7 65 0 air'
    'setblock 7 65 0 enderio:block_conduit_bundle 0 replace {conduits:{size:2,0:{UUID:"05cfdfcc-38f0-34be-95f1-d6e575fdb736"},1:{UUID:"a2589ef7-625b-3347-9737-120204aca044"}}}'
    'pbplan save bundle 7 65 0 7 65 0'
    'pbplan show bundle 7 65 0'
    'pbplan progress bundle'
    'setblock 7 65 0 air'
    'pbplan preview bundle'
    'setblock 7 65 0 enderio:block_conduit_bundle 0 replace {conduits:{size:1,0:{UUID:"05cfdfcc-38f0-34be-95f1-d6e575fdb736"}}}'
    'pbplan progress bundle'
    'pbplan preview bundle'
    'setblock 7 65 0 air'
    'setblock 7 65 0 enderio:block_conduit_bundle'
    'pbplan progress bundle'
    'pbplan preview bundle'
    'stop'
)
$psi = New-Object System.Diagnostics.ProcessStartInfo
$psi.FileName = $java
$psi.Arguments = '-Xms256m -Xmx1G -Djava.awt.headless=true -Djava.net.preferIPv4Stack=true -Dfml.disableVersionCheck=true -jar "' + $forge + '" nogui'
$psi.WorkingDirectory = $qa
$psi.UseShellExecute = $false
$psi.CreateNoWindow = $true
$psi.RedirectStandardInput = $true
$psi.RedirectStandardOutput = $true
$psi.RedirectStandardError = $true
$proc = [System.Diagnostics.Process]::Start($psi)
$out = $proc.StandardOutput.ReadToEndAsync()
$err = $proc.StandardError.ReadToEndAsync()
$timer = [Diagnostics.Stopwatch]::StartNew()
try {
    while (!$proc.HasExited -and $timer.Elapsed.TotalSeconds -lt 120) {
        Start-Sleep -Milliseconds 500
        if ((Test-Path "$qa/logs/latest.log") -and (Select-String -Path "$qa/logs/latest.log" -SimpleMatch 'Done (' -Quiet)) {
            foreach ($command in $commands) {
                if ($proc.HasExited) { break }
                $proc.StandardInput.WriteLine($command)
                $proc.StandardInput.Flush()
                Start-Sleep -Milliseconds 250
            }
            break
        }
    }
    if (!$proc.WaitForExit(20000)) { throw 'Dev server timed out' }
} finally {
    if (!$proc.HasExited) { $proc.Kill(); $proc.WaitForExit() }
    $result = $out.Result + $err.Result
    Set-Content -Path "$qa/check-output.log" -Value $result
}
$result -split '\r?\n' | Where-Object { $_ -match 'Project Bench|[0-9]/[0-9] right|confirmed,|ERROR|Stopping server' }
if ($proc.ExitCode -ne 0) { throw "Dev server exited with code $($proc.ExitCode)" }
foreach ($line in @(
    'check: 5/5 right','check: 1/5 right, 1 to place, 1 wrong, 1 facing wrong, 1 to dig',
    'check needs 3 confirmed, 0 unchecked','check needs 0 confirmed, 5 unchecked',
    'pipe: 1/1 right','pipe: 0/1 right, 0 to place, 1 wrong','buildcrafttransport:pipe_stone_item@0  1 confirmed',
    'cable: 1/1 right','cable needs 2 confirmed','cable needs 1 confirmed','appliedenergistics2:part@240  1 confirmed',
    'bundle: 1/1 right','bundle needs 2 confirmed','bundle needs 1 confirmed','bundle needs 0 confirmed, 2 unchecked'
)) {
    if (!$result.Contains($line)) { throw "Missing expected output '$line'. See $qa/check-output.log" }
}
Write-Output 'Forge smoke test passed'
