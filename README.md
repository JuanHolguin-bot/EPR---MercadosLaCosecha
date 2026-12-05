# ERP Mercados La Cosecha

ERP para gestionar inventario, abastecimiento, ventas/POS y analítica de cuatro sucursales. El backend usa Spring Boot y PostgreSQL; el frontend usa React, Vite y TypeScript.

## Usuarios de prueba

Con el backend iniciado y conectado a una **base de desarrollo**, abre otra terminal en la raíz y ejecuta:

(`admin` / `admin123`)
(`gerencia` / `gerencia123`)
(`cajero` / `cajero123`)
Además, desde el rol de gerencia se pueden crear más usuarios

```powershell
.\scripts\crear-usuarios-prueba.ps1
```

El script inicia sesión como administrador (`admin` / `admin123`) y crea estos usuarios. En una base vacía, el backend crea ese administrador automáticamente; si ya existe un administrador con otras credenciales, pásalas con `-AdminUser` y `-AdminPassword`.


## Requisitos

- Java 21
- Maven
- Node.js y npm
- PostgreSQL local o una base de desarrollo en Supabase

## Configuración local

1. Crea un archivo `.env` en la raíz del proyecto. No lo compartas ni lo subas al repositorio.
2. Para una instalación local de PostgreSQL, configura como mínimo:

   ```dotenv
   SUPABASE_DB_URL=jdbc:postgresql://localhost:5432/postgres
   SUPABASE_DB_USER=postgres
   SUPABASE_DB_PASSWORD=CAMBIA_ESTA_CLAVE
   SUPABASE_JWT_SECRET=CAMBIA_POR_UN_SECRETO_LOCAL_DE_32_CARACTERES_O_MAS
   ```

   Cambia estos valores para que coincidan con tu base de datos. Para usar Supabase Auth, configura también `SUPABASE_URL`, `SUPABASE_ANON_KEY`, `SUPABASE_SERVICE_ROLE_KEY` y `SUPABASE_JWT_SECRET`. Nunca uses credenciales de producción para probar.

## Iniciar la aplicación

Abre dos terminales desde la raíz del repositorio:

```powershell
.\scripts\start-backend.ps1
```

```powershell
.\scripts\start-frontend.ps1
```

El backend queda en `http://localhost:8080` y el frontend en `http://localhost:5173`. Flyway aplica las migraciones al iniciar el backend.

| Usuario | Contraseña | Rol | Sucursal |
|---|---|---|---|
| `gerencia` | `password123` | `GERENCIA` | Todas |
| `jefe_compras` | `password123` | `JEFE_COMPRAS` | No aplica |
| `jefe_sucursal` | `password123` | `JEFE_SUCURSAL` | Sucursal Centro |
| `cajero` | `password123` | `CAJERO` | Sucursal Centro |

El script asume que las migraciones ya sembraron las sucursales y asigna los dos usuarios operativos a Sucursal Centro. Si un usuario ya existe, informa que no lo creó. Estas credenciales son únicamente para demostración local; cámbialas y no las uses en producción.

Opcionalmente, carga datos de demostración con `.\scripts\seed-demo.ps1`. Requiere usuarios creados previamente. Su opción `-Reset` borra datos transaccionales y no debe usarse en una base con información que se quiera conservar.

## Pruebas y compilación

```powershell
Set-Location backend
mvn clean test
Set-Location ..\frontend
npm ci
npm run build
```
