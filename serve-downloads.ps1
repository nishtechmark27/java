param(
    [int]$Port = 8090
)

$ErrorActionPreference = "Stop"
$distDir = Join-Path $PSScriptRoot "dist"
if (-not (Test-Path $distDir)) {
    Write-Error "dist folder not found at $distDir"
}

$ip = (Get-NetIPAddress -AddressFamily IPv4 |
    Where-Object { $_.InterfaceAlias -notmatch "Loopback|vEthernet" -and $_.IPAddress -notmatch "^169\.254" } |
    Select-Object -First 1 -ExpandProperty IPAddress)

Write-Host ""
Write-Host "DriveRent Local Download Portal running:" -ForegroundColor Cyan
Write-Host "  Laptop: http://localhost:$Port/"
if ($ip) {
    Write-Host "  Phone (same Wi-Fi): http://$ip`:$Port/" -ForegroundColor Green
}
Write-Host "Press Ctrl+C to stop."
Write-Host ""

Push-Location $distDir
python -m http.server $Port 2>$null
if ($LASTEXITCODE -ne 0) {
    npx -y serve -l $Port .
}
Pop-Location
