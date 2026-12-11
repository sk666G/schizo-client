# Auth probe for the ping-bypass sidecar.
# Usage: .\pingbypass-probe.ps1 -Directory <dir> [-HoldSeconds 0]
param(
    [Parameter(Mandatory = $true)][string]$Directory,
    [int]$HoldSeconds = 0
)
$ErrorActionPreference = "Stop"
$port = [int](Get-Content (Join-Path $Directory "pingbypass.port") -Raw).Trim()
$token = (Get-Content (Join-Path $Directory "pingbypass.token") -Raw).Trim()
$client = New-Object System.Net.Sockets.TcpClient
$client.ReceiveTimeout = 5000
$client.Connect("127.0.0.1", $port)
$stream = $client.GetStream()
$writer = New-Object System.IO.StreamWriter($stream)
$writer.AutoFlush = $true
$reader = New-Object System.IO.StreamReader($stream)
$auth = @{ type = "auth"; token = $token; protocol = 1 } | ConvertTo-Json -Compress
$writer.WriteLine($auth)
$reply = $reader.ReadLine()
if ($reply -notmatch '"type":"ready"') {
    Write-Output "PROBE_FAIL $reply"
    exit 1
}
Write-Output "PROBE_READY"
if ($HoldSeconds -gt 0) {
    Start-Sleep -Seconds $HoldSeconds
}
$client.Close()
