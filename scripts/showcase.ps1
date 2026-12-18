# Launches a fresh Slab Anything showcase world on DISPLAY6 with Casey's settings.
$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
$runDir = Join-Path $root 'versions\neoforge-26_3\run'
python "$env:USERPROFILE\.claude\tools\showcase-options.py" $runDir

$env:SLABANYTHING_SHOWCASE = '1'
$slot = ($env:USERPROFILE -replace '\\', '/') + '/.claude/tools/gradle-slot.sh'

$placeJob = Start-Job -ScriptBlock {
    powershell -NoProfile -File "$env:USERPROFILE\.claude\tools\place-window.ps1" -Session "SlabShowcase" -Wait 120
}

Push-Location $root
try {
    & "$env:ProgramFiles\Git\bin\bash.exe" $slot ./gradlew :versions:neoforge-26_3:runClient --no-daemon
} finally {
    Pop-Location
    Remove-Item Env:SLABANYTHING_SHOWCASE -ErrorAction SilentlyContinue
    Wait-Job $placeJob -Timeout 5 | Out-Null
    Receive-Job $placeJob -ErrorAction SilentlyContinue
    Remove-Job $placeJob -Force -ErrorAction SilentlyContinue
}
