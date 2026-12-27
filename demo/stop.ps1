# Stops only what start.ps1 started.
if (Test-Path "$PSScriptRoot\pids.txt") {
    foreach ($id in Get-Content "$PSScriptRoot\pids.txt") {
        $p = Get-Process -Id $id -ErrorAction SilentlyContinue
        if ($p -and $p.ProcessName -eq 'java') { Stop-Process -Id $id -Force }
    }
    Remove-Item "$PSScriptRoot\pids.txt"
}
foreach ($c in 'travelbook-demo-mysql','travelbook-demo-rabbit') {
    if (docker ps -q --filter "name=$c") { docker stop $c | Out-Null }
}
Remove-Item "$PSScriptRoot\seed.json" -ErrorAction SilentlyContinue
Write-Host 'Stopped.'
