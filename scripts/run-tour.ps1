# Dev only: runs the client tour for one layer, e.g.  scripts\run-tour.ps1 neoforge-26.2
# The tour creates a fresh survival superflat world itself. This script clears the old one, writes options.txt with
# the toasts off, starts the client with the tour enabled, runs it on the hidden launcher desktop, waits for the tour to finish and
# closes the client. Frames land in <layer>\run\screenshots\barelysorts_<layer>_*.png. Never touches the cursor or keyboard.
param([Parameter(Mandatory = $true)][string]$Layer)

$root = Split-Path $PSScriptRoot -Parent
$dir = Join-Path $root $Layer
$mc = ($Layer -split '-', 2)[1]
$loader = ($Layer -split '-', 2)[0]
$run = Join-Path $dir 'run'
New-Item -ItemType Directory -Force (Join-Path $run 'saves') | Out-Null

foreach ($world in 'barelysorts_tour', 'barelysorts_tour_two') {
    $path = Join-Path $run "saves/$world"
    if (Test-Path $path) { Remove-Item -Recurse -Force $path }
}

# Keep any existing options, add the quiet ones.
$opts = Join-Path $run 'options.txt'
$lines = if (Test-Path $opts) { Get-Content $opts } else { @() }
foreach ($kv in 'tutorialStep:none', 'onboardAccessibility:false', 'skipMultiplayerWarning:true', 'joinedFirstServer:true', 'pauseOnLostFocus:false') {
    $key = $kv.Split(':')[0]
    $lines = @($lines | Where-Object { $_ -notlike "$key`:*" }) + $kv
}
Set-Content -Path $opts -Value $lines
Remove-Item -Force (Join-Path $run 'screenshots\barelysorts_*') -ErrorAction SilentlyContinue
Remove-Item -Force (Join-Path $run 'eula.txt') -ErrorAction SilentlyContinue
# The mod keeps its settings and locks in the config folder; start every tour from none.
# BS_KEEP_CONFIG=1 keeps them, to test the first-run migration of an old barelysorts.json placed there beforehand.
if (-not $env:BS_KEEP_CONFIG) { Remove-Item -Force (Join-Path $run 'config/barelysorts*') -ErrorAction SilentlyContinue }

# Loom's run tasks start the game with the JVM that runs Gradle, so give Gradle the JDK this Minecraft version needs.
$jdk = switch -Wildcard ($mc) {
    '1.20.*' { 'C:/Program Files/Eclipse Adoptium/jdk-17.0.5.8-hotspot' }
    '1.21.*' { "$env:USERPROFILE/tools/jdk-21" }
    default { 'C:/Program Files/Microsoft/jdk-25.0.4.7-hotspot' }
}
$env:JAVA_HOME = $jdk
# Tests are silent anyway: give OpenAL its dummy output, so a client never depends on (or crashes in) this PC's audio devices.
$env:ALSOFT_DRIVERS = 'null'
# Optional extra JVM flags for a flaky machine, e.g. $env:BS_TOUR_JVM = '-XX:TieredStopAtLevel=1' (C1 only, avoids JIT crashes).
if ($env:BS_TOUR_JVM) { $env:JAVA_TOOL_OPTIONS = $env:BS_TOUR_JVM }

# Start the client on the hidden desktop through the launcher (never on Casey's own desktop). The game's output,
# including the BS-TOUR lines, goes to the launcher's log. BS_TOUR_PART=extras runs only the tooltip-order and
# Shift-click-crafting checks.
$log = Join-Path $env:LOCALAPPDATA "launch-isolated\BSTour-$Layer.log"
$env:BARELYSORTS_TOUR = $Layer
# BS_TOUR_PART=void checks the void list. BS_TOUR_MODS=jei|rei|emi adds a viewer (NeoForge layers) and drags from it.
$extra = if ($env:BS_TOUR_MODS) { " -PdevMods=$($env:BS_TOUR_MODS)" } else { '' }
$started = Get-Date
& pwsh -NoProfile -File $env:USERPROFILE\.claude\tools\launch-isolated.ps1 -Desktop "BSTour-$Layer" -Run -WorkDir $dir -Command "`"C:\Program Files\Git\bin\bash.exe`" $($env:USERPROFILE -replace '\\','/')/.claude/tools/gradle-slot.sh ./gradlew runClient -Ptour$extra --no-daemon"
Remove-Item Env:\BARELYSORTS_TOUR
if ($LASTEXITCODE -ne 0) { throw "the launcher did not start the client (exit $LASTEXITCODE)" }

$deadline = (Get-Date).AddMinutes(8)
while ((Get-Date) -lt $deadline) {
    Start-Sleep -Seconds 1
    # A client that started writes to the log at once. Do not sit out the whole wait when it did not.
    if ((Get-Date) -gt $started.AddSeconds(30) -and (Get-Item $log -ErrorAction SilentlyContinue).LastWriteTime -lt $started) { throw "nothing was written to $log; the client did not start" }
    $text = Get-Content $log -Raw -ErrorAction SilentlyContinue
    if ($text -match 'BS-TOUR (DONE|FAILED)|BUILD FAILED') { break }
}
Get-Content $log -ErrorAction SilentlyContinue | Select-String 'BS-TOUR|Exception|ERROR' | Select-Object -Last 60
Start-Sleep -Seconds 2
& powershell -NoProfile -File $env:USERPROFILE\.claude\tools\launch-isolated.ps1 -Desktop "BSTour-$Layer" -Kill -WorkDir $dir
Get-ChildItem (Join-Path $run 'screenshots\barelysorts_*') -ErrorAction SilentlyContinue | ForEach-Object { $_.FullName }
