# G2 proof: the sidecar daemon survives repeated kill -9 of the client process.
# Usage: .\g2-kill-reattach.ps1 -Directory <daemon-state-dir> [-Cycles 10]
param(
    [Parameter(Mandatory = $true)][string]$Directory,
    [int]$Cycles = 10
)
$ErrorActionPreference = "Stop"
$probe = Join-Path $PSScriptRoot "pingbypass-probe.ps1"
$results = @()
for ($i = 1; $i -le $Cycles; $i++) {
    $client = Start-Process powershell -ArgumentList "-NoProfile", "-File", $probe, "-Directory", $Directory, "-HoldSeconds", "60" -PassThru -WindowStyle Hidden
    Start-Sleep -Milliseconds 800
    Stop-Process -Id $client.Id -Force
    Start-Sleep -Milliseconds 200
    $reattach = & powershell -NoProfile -File $probe -Directory $Directory
    $results += [pscustomobject]@{ Cycle = $i; KilledPid = $client.Id; Reattach = $reattach }
    Write-Output ("cycle {0}: killed pid {1}; reattach {2}" -f $i, $client.Id, $reattach)
}
$failures = @($results | Where-Object { $_.Reattach -ne "PROBE_READY" }).Count
Write-Output ("G2 cycles={0} failures={1}" -f $Cycles, $failures)
if ($failures -gt 0) { exit 1 }
