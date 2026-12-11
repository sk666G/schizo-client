# A2-style soak: client stays attached, engine detached, keepalives must keep
# flowing and no PANIC/FAILED frame may appear.
# Usage: .\a2-detach-soak.ps1 -Directory <dir> [-Minutes 30]
param(
    [Parameter(Mandatory = $true)][string]$Directory,
    [int]$Minutes = 30
)
$ErrorActionPreference = "Stop"
$port = [int](Get-Content (Join-Path $Directory "pingbypass.port") -Raw).Trim()
$token = (Get-Content (Join-Path $Directory "pingbypass.token") -Raw).Trim()
$client = New-Object System.Net.Sockets.TcpClient
$client.ReceiveTimeout = 90000
$client.Connect("127.0.0.1", $port)
$stream = $client.GetStream()
$writer = New-Object System.IO.StreamWriter($stream)
$writer.AutoFlush = $true
$reader = New-Object System.IO.StreamReader($stream)
$writer.WriteLine((@{ type = "auth"; token = $token; protocol = 1 } | ConvertTo-Json -Compress))
$ready = $reader.ReadLine()
Write-Output "auth: $ready"
$writer.WriteLine((@{ type = "detach"; ceilingMs = 10800000; afkProof = "1x1 hole, no hostiles, no fluid" } | ConvertTo-Json -Compress))
$detached = $reader.ReadLine()
Write-Output "detach: $detached"
$deadline = (Get-Date).AddMinutes($Minutes)
$keepalives = 0
$bad = 0
while ((Get-Date) -lt $deadline) {
    try {
        $line = $reader.ReadLine()
    } catch {
        Write-Output "read timeout: $($_.Exception.Message)"
        $bad++
        continue
    }
    if ($null -eq $line) { Write-Output "socket closed"; $bad++; break }
    if ($line -match '"state":"KEEPALIVE"') { $keepalives++ }
    if ($line -match '"state":"PANIC"' -or $line -match '"type":"failed"') {
        Write-Output "BAD FRAME $line"
        $bad++
        break
    }
}
$writer.WriteLine((@{ type = "reattach" } | ConvertTo-Json -Compress))
$reattach = $reader.ReadLine()
Write-Output "reattach: $reattach"
for ($i = 0; $i -lt 100; $i++) {
    $writer.WriteLine((@{ type = "position"; x = 0.0; y = 64.0; z = 0.0; yaw = 0.0; pitch = 0.0 } | ConvertTo-Json -Compress))
}
$confirmed = $reader.ReadLine()
Write-Output "confirm: $confirmed"
$client.Close()
Write-Output ("A2 minutes={0} keepalives={1} badFrames={2}" -f $Minutes, $keepalives, $bad)
if ($bad -gt 0 -or $confirmed -notmatch '"type":"ready"') { exit 1 }
