param(
    [string]$BaseUrl = "http://localhost:8080",
    [string]$AdminUser = "admin",
    [string]$AdminPassword = "admin123",
    [string]$Password = "password123"
)

$ErrorActionPreference = "Stop"

function Invoke-Api {
    param(
        [string]$Method,
        [string]$Path,
        $Body,
        [string]$Token
    )

    $headers = @{}
    if ($Token) { $headers["Authorization"] = "Bearer $Token" }

    $params = @{
        Method      = $Method
        Uri         = "$BaseUrl$Path"
        Headers     = $headers
        ContentType = "application/json"
    }
    if ($null -ne $Body) {
        $params["Body"] = ($Body | ConvertTo-Json -Depth 5)
    }

    Invoke-RestMethod @params
}

$login = Invoke-Api -Method POST -Path "/api/auth/login" -Body @{
    nombreUsuario = $AdminUser
    password      = $AdminPassword
}
$token = $login.token
Write-Host "Autenticado como '$AdminUser'." -ForegroundColor Green

$usuarios = @(
    @{ nombre = "Gerencia General";        nombreUsuario = "gerencia";      password = $Password; rol = "GERENCIA";      sucursalId = $null },
    @{ nombre = "Jefe de Compras";         nombreUsuario = "jefe_compras";  password = $Password; rol = "JEFE_COMPRAS";  sucursalId = $null },
    @{ nombre = "Jefe Sucursal Centro";    nombreUsuario = "jefe_sucursal"; password = $Password; rol = "JEFE_SUCURSAL"; sucursalId = 1 },
    @{ nombre = "Cajero Sucursal Centro";  nombreUsuario = "cajero";        password = $Password; rol = "CAJERO";        sucursalId = 1 }
)

foreach ($u in $usuarios) {
    try {
        $created = Invoke-Api -Method POST -Path "/api/usuarios" -Body $u -Token $token
        Write-Host ("Creado: {0,-15} rol={1,-14} sucursal={2}" -f $created.nombreUsuario, $created.rol, $created.sucursalNombre) -ForegroundColor Green
    }
    catch {
        $status = $null
        if ($_.Exception.Response) { $status = [int]$_.Exception.Response.StatusCode }
        if ($status -eq 409) {
            Write-Host ("Ya existe: {0}" -f $u.nombreUsuario) -ForegroundColor Yellow
        }
        else {
            Write-Warning ("Error creando {0}: {1}" -f $u.nombreUsuario, $_.Exception.Message)
        }
    }
}

Write-Host ""
Write-Host "Credenciales de prueba (contraseña: $Password):" -ForegroundColor Cyan
$usuarios | ForEach-Object { Write-Host ("  {0,-15} -> {1}" -f $_.nombreUsuario, $_.rol) }
