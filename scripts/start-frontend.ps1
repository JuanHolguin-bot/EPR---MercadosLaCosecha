# Levanta el frontend (Vite) en http://localhost:5173
$root = Split-Path -Parent $PSScriptRoot
Set-Location (Join-Path $root "frontend")
npm run dev
