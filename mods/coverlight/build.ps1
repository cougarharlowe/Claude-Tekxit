param([switch]$TestBuild)
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$jdk = '../java/jdk8u504-b01/bin'
$cp = '../patch-mod/build/srg-classes.jar;../../staging-server/mods/*;../../staging-server/forge-1.12.2-14.23.5.2860.jar'
function Build-CoverJar($folder, $name) {
    $out = "build/$folder"
    New-Item -ItemType Directory -Force $out | Out-Null
    $files = (Get-ChildItem "$folder/*.java").FullName
    & "$jdk/javac.exe" -proc:none -cp $cp -d $out $files
    if ($LASTEXITCODE) { throw 'Compilation failed' }
    if ($folder -eq 'src') { Copy-Item src/mixins.coverlight.json $out }
    & "$jdk/jar.exe" cf "build/$name.jar" -C $out .
    if ($LASTEXITCODE) { throw 'Packaging failed' }
}
Build-CoverJar src coverlight-1.0.0
if ($TestBuild) { Build-CoverJar test coverlight-probe }
