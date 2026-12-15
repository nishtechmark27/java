param(
    [int]$Port = 8095
)

$ErrorActionPreference = "Stop"
Push-Location $PSScriptRoot

if (-not (Test-Path "node_modules")) {
    Write-Host "Installing Next.js & Supabase dependencies..."
    npm install
}

if (-not (Test-Path ".next")) {
    Write-Host "Building Next.js production bundle..."
    npm run build
}

$ip = (Get-NetIPAddress -AddressFamily IPv4 |
    Where-Object { $_.InterfaceAlias -notmatch "Loopback|vEthernet" -and $_.IPAddress -notmatch "^169\.254" } |
    Select-Object -First 1 -ExpandProperty IPAddress)

Write-Host ""
Write-Host "DriveRent Next.js + Supabase Website running:" -ForegroundColor Cyan
Write-Host "  Laptop: http://localhost:$Port/"
if ($ip) {
    Write-Host "  Phone (same Wi-Fi): http://$ip`:$Port/" -ForegroundColor Green
}
Write-Host ""

npx next start -p $Port
Pop-Location
