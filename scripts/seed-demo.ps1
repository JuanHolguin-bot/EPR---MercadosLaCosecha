# Genera datos de demostración (seed) para el ERP Mercados La Cosecha.
#
# Uso:
#   .\scripts\seed-demo.ps1                       # solo si la BD no tiene ventas
#   .\scripts\seed-demo.ps1 -Reset                # borra datos transaccionales y regenera (pide confirmación)
#   .\scripts\seed-demo.ps1 -Reset -Confirmar     # sin confirmación interactiva
#   .\scripts\seed-demo.ps1 -Dias 365 -Ventas 14000 -Seed 20260401
#
# El seed NO crea ni modifica usuarios ni sucursales. Si faltan usuarios,
# ejecute primero: .\scripts\crear-usuarios-prueba.ps1

param(
    [switch]$Reset,
    [switch]$Confirmar,
    [int]$Dias = 365,
    [int]$Ventas = 14000,
    [int]$Productos = 140,
    [int]$Proveedores = 55,
    [int]$Clientes = 180,
    [long]$Seed = 20260401
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$envFile = Join-Path $root ".env"

if (-not (Test-Path $envFile)) {
    Write-Error "No se encontró $envFile. Cree el archivo .env con las credenciales de Supabase."
    exit 1
}

Get-Content $envFile | ForEach-Object {
    $line = $_.TrimStart([char]0xFEFF)
    if ($line -match '^\s*([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*)$') {
        $value = $matches[2].Trim()
        if ($value.Length -ge 2 -and (($value.StartsWith('"') -and $value.EndsWith('"')) -or ($value.StartsWith("'") -and $value.EndsWith("'")))) {
            $value = $value.Substring(1, $value.Length - 2)
        }
        [Environment]::SetEnvironmentVariable($matches[1], $value.Trim(), 'Process')
    }
}

if ($Reset -and -not $Confirmar) {
    Write-Host ""
    Write-Warning "El modo -Reset BORRA ventas, pagos, inventario, órdenes, traslados, productos, categorías, proveedores y clientes."
    Write-Warning "No borra usuarios ni sucursales. Esta acción no se puede deshacer."
    $respuesta = Read-Host "Escriba RESET para continuar"
    if ($respuesta -ne "RESET") {
        Write-Host "Operación cancelada."
        exit 0
    }
}

$env:APP_SEED_DEMO_ENABLED = "true"
$env:APP_SEED_DEMO_RESET = if ($Reset) { "true" } else { "false" }
$env:APP_SEED_DEMO_EXIT = "true"
$env:APP_SEED_DEMO_RANDOM_SEED = "$Seed"
$env:APP_SEED_DEMO_DIAS = "$Dias"
$env:APP_SEED_DEMO_VENTAS = "$Ventas"
$env:APP_SEED_DEMO_PRODUCTOS = "$Productos"
$env:APP_SEED_DEMO_PROVEEDORES = "$Proveedores"
$env:APP_SEED_DEMO_CLIENTES = "$Clientes"

Write-Host ""
Write-Host "Ejecutando seed de demostración..." -ForegroundColor Cyan
Write-Host "  días=$Dias ventas=$Ventas productos=$Productos proveedores=$Proveedores clientes=$Clientes seed=$Seed"
Write-Host "  reset=$($env:APP_SEED_DEMO_RESET)"
Write-Host ""

Set-Location (Join-Path $root "backend")
mvn -q -DskipTests spring-boot:run
$code = $LASTEXITCODE
Set-Location $root

if ($code -ne 0) {
    Write-Error "El seed terminó con código $code. Revise el log anterior."
    exit $code
}

Write-Host ""
Write-Host "Seed completado. Revise las líneas 'SEED DEMO OK' y 'SEED DEMO KPIs' del log." -ForegroundColor Green
