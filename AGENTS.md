# AGENTS.md — Guía de Contexto y Estado del Proyecto

> [!IMPORTANT]
> **Regla de mantenimiento obligatorio:** Cada vez que se realice una modificación en el proyecto (código, migraciones, configuración, frontend, documentación o avance de hitos), **se debe actualizar este archivo (`AGENTS.md`)** reflejando el nuevo estado actual, lo que se hizo y lo que falta.

---

## 1. Contexto del Proyecto

**Nombre:** ERP Mercados La Cosecha  
**Propósito:** Sistema ERP para una cadena regional de 4 supermercados (**Sucursal Centro**, **Sucursal Laureles**, **Sucursal Belén** y **Sucursal Envigado**) orientado a resolver quiebres de stock, exceso de inventario/baja rotación, retrasos de abastecimiento, operación POS y analítica gerencial.

### Documentos de Referencia
- **Especificación funcional, actores, KPIs y requisitos:** [Mercados La Cosecha.md](Mercados%20La%20Cosecha.md)
- **Fuente de verdad del modelo de datos:** [Entidad_Relacion.puml](Entidad_Relacion.puml)

### Stack y Decisiones Confirmadas
- **Backend:** Spring Boot 3.4.2 + Java 21 (Maven) en `backend/`
- **Base de Datos:** Supabase (PostgreSQL) con Flyway y `spring.jpa.hibernate.ddl-auto: validate`
- **Autenticación:** Supabase Auth (a integrar en Hito 2 manteniendo la entidad `Usuario` del `.puml`)
- **Frontend:** React + Vite + TypeScript + Apache ECharts (en `frontend/`, por inicializar en Hito 2)
- **Módulos IA / Chatbot:** *Pendientes de definición* (sin requisitos funcionales ni tecnología definida)
- **Regla de modelado:** [Entidad_Relacion.puml](Entidad_Relacion.puml) es la fuente de verdad estricta para nombres de tablas, columnas, enums y relaciones (ej. `Venta.sesion_caja_id`, `cliente_id`, `usuario_cajero_id`, `TrasladoSucursal`).

### Notas del Entorno de Desarrollo
- `java` (OpenJDK 21) y `node` (v24.20.0) están disponibles.
- Para ejecutar pruebas Maven (`mvn test` en `backend/`), el binario global `mvn` requiere ejecutarse fuera del sandbox si se bloquea por ruta externa.
- **Backend local:** Spring Boot no lee `.env` automáticamente. Usar `scripts/start-backend.ps1` (carga `.env` y ejecuta `mvn spring-boot:run`); el frontend se levanta con `scripts/start-frontend.ps1`. El host directo `db.<ref>.supabase.co` es solo IPv6 y no conecta desde esta red; el `.env` usa el pooler `aws-0-us-west-2.pooler.supabase.com` con usuario `postgres.<ref>`.
- **Flyway:** `application.yml` tiene `baseline-on-migrate: true` con `baseline-version: 2` porque el esquema inicial de Supabase se creó antes de incorporar Flyway (17 tablas + 4 sucursales sin historial). En bases vacías las migraciones V1/V2 se aplican normal.
- **Usuarios de prueba:** `scripts/crear-usuarios-prueba.ps1` crea vía API un usuario por rol (`gerencia`, `jefe_compras`, `jefe_sucursal`, `cajero`) con contraseña `password123` usando `admin` / `admin123`.

---

## 2. Estado Actual

- **Hito actual:** **Hito 4 completado** (Proveedores y Abastecimiento — RF-4.1 a RF-4.5).
- **Siguiente hito:** **Hito 5** (Ventas y POS — RF-3.1 a RF-3.4).
- **Estado de pruebas:**
  - Backend: `mvn test` pasa (`SchemaValidationTest` + `AuthAndUsuarioIntegrationTest` + `InventarioYTrasladosIntegrationTest` + `OrdenCompraCalculosTest` + `AbastecimientoIntegrationTest` — 15 tests, 0 fallos).
  - Frontend: `npm run build` (`tsc -b && vite build`) compila sin errores.

---

## 3. Qué se hizo

### Hito 1 — Base Backend y Modelo de Datos (Completado)
- **Proyecto Spring Boot (`backend/`):**
  - `backend/pom.xml`, `backend/src/main/java/com/lacosecha/erp/ErpApplication.java`
  - `backend/src/main/resources/application.yml` (configuración PostgreSQL/Supabase vía variables `SUPABASE_DB_URL`, `SUPABASE_DB_USER`, `SUPABASE_DB_PASSWORD`, Flyway habilitado, `ddl-auto: validate`)
  - `backend/src/test/resources/application-test.yml` (H2 en modo PostgreSQL para pruebas)
- **6 Enums** (`backend/src/main/java/com/lacosecha/erp/model/enums/`):
  - `RolUsuario`, `TipoMovimientoInventario`, `MetodoPago`, `EstadoPago`, `EstadoOrdenCompra`, `EstadoTraslado`
- **17 Entidades JPA** (`backend/src/main/java/com/lacosecha/erp/model/entity/`):
  - `Sucursal`, `Usuario`, `Cliente`, `Categoria`, `Producto`, `InventarioSucursal`, `MovimientoInventario`, `SesionCaja`, `Venta`, `DetalleVenta`, `Pago`, `Proveedor`, `ProductoProveedor`, `OrdenCompra`, `DetalleOrdenCompra`, `TrasladoSucursal`, `DetalleTraslado`
- **17 Repositorios Spring Data JPA** (`backend/src/main/java/com/lacosecha/erp/repository/`).
- **Migraciones Flyway** (`backend/src/main/resources/db/migration/`):
  - `V1__init_schema.sql`: tablas, llaves foráneas, restricciones `UNIQUE`, `CHECK` de enums e índices para consultas/KPIs.
  - `V2__seed_sucursales.sql`: inserción inicial de `Sucursal Centro`, `Sucursal Laureles`, `Sucursal Belén` y `Sucursal Envigado`.
- **Test de validación:**
  - `backend/src/test/java/com/lacosecha/erp/SchemaValidationTest.java`.

### Hito 2 — Usuarios, Supabase Auth, RBAC y Base Frontend (Completado)
- **Seguridad y Supabase Auth (`backend/`):**
  - `AppProperties`, `SecurityConfig`, `CustomUserDetails`, `JwtService`, `JwtAuthenticationFilter`, `SupabaseAuthClient`, `AdminSeedConfig` (usuario inicial `admin` / `admin123` con rol `GERENCIA` si no hay usuarios).
  - Autenticación dual: usa Supabase Auth (`/auth/v1/token` y `/auth/v1/admin/users`) cuando `SUPABASE_URL` y las keys están configuradas, o JWT + `BCrypt` local en desarrollo/pruebas.
- **API de Auth, Usuarios y Sucursales (`backend/`):**
  - `AuthController` (`/api/auth/login`, `/api/auth/me`), `UsuarioController` (`/api/usuarios` con RBAC RF-1.2 y RF-1.3), `SucursalController` (`/api/sucursales`), `GlobalExceptionHandler`.
  - Test de integración: `backend/src/test/java/com/lacosecha/erp/AuthAndUsuarioIntegrationTest.java`.
- **Frontend React + Vite + TypeScript + Tailwind (`frontend/`):**
  - `AuthContext`, `ProtectedRoute`, `AppLayout` (menú adaptado por rol), `LoginPage`, `UsuariosPage` (CRUD adaptado a `GERENCIA` y `JEFE_SUCURSAL`) y vistas placeholder para Hitos 3–6.
- **Infraestructura Supabase y Entorno Local:**
  - Servidor MCP de Supabase conectado al proyecto `kqgfbfohsmhrapqsfrkm` (`https://kqgfbfohsmhrapqsfrkm.supabase.co`).
  - Migraciones `V1__init_schema.sql` (`v1_init_schema`) y `V2__seed_sucursales.sql` (`v2_seed_sucursales`) aplicadas en el schema `public` (17 tablas creadas y 4 sucursales sembradas).
  - Archivo `.env` local creado y completado en la raíz con las credenciales del proyecto (`SUPABASE_URL`, `SUPABASE_ANON_KEY`, `SUPABASE_SERVICE_ROLE_KEY`, `SUPABASE_JWT_SECRET`, `SUPABASE_DB_URL`, `SUPABASE_DB_PASSWORD`), protegido con `.gitignore`.

### Hito 3 — Productos, Inventario por Sucursal y Traslados (Completado)
- **Catálogo Maestro (`backend/`):**
  - `CategoriaController` (`/api/categorias`), `ProductoController` (`/api/productos`), `CatalogoService`, DTOs `CategoriaRequest/Response` y `ProductoRequest/Response` (CRUD para `JEFE_COMPRAS`, lectura para roles operativos).
- **Inventario, Ajustes Inmutables y Alertas (`backend/`):**
  - `InventarioController` (`/api/inventario`, `/parametros`, `/ajustes`, `/movimientos`, `/alertas`), `InventarioService`, DTOs `InventarioSucursalRequest/Response`, `AjusteInventarioRequest`, `MovimientoInventarioResponse`, `AlertaInventarioResponse`.
  - Ajustes físicos inmutables (`MERMA`, `VENCIMIENTO`, `AJUSTE_CONTEO`) restringidos a `JEFE_SUCURSAL` sobre su sede; alertas de `STOCK_MINIMO`, `SOBRESTOCK` y `BAJA_ROTACION`.
- **Traslados entre Sucursales (`backend/`):**
  - `TrasladoController` (`/api/traslados`, `/autorizar`, `/rechazar`, `/despachar`, `/recibir`), `TrasladoService`, DTOs `CrearTrasladoRequest`, `RecibirTrasladoRequest`, `TrasladoResponse`.
  - Flujo `SOLICITADO` → `AUTORIZADO`/`RECHAZADO` → `EN_TRANSITO` (`TRASLADO_SALIDA`) → `RECIBIDO` (`TRASLADO_ENTRADA`).
- **Pruebas de integración:**
  - `backend/src/test/java/com/lacosecha/erp/InventarioYTrasladosIntegrationTest.java`.
- **Frontend (`frontend/`):**
  - `types/inventario.ts`, `services/inventarioApi.ts`, `pages/InventarioPage.tsx` y componentes `StockTab`, `AlertasTab`, `CatalogoTab`, `TrasladosTab` integrados en `App.tsx` y `AppLayout.tsx` (incluyendo acceso de lectura a `GERENCIA`).

### Hito 4 — Proveedores y Abastecimiento (Completado)
- **Proveedores y productos por proveedor (`backend/`):**
  - `ProveedorController` (`/api/proveedores`, `/{id}/productos`), `ProveedorService`, DTOs `ProveedorRequest/Response`, `ProductoProveedorRequest/Response`.
  - CRUD de `Proveedor` con NIT único y bloqueo de eliminación si tiene órdenes; asociación/edición/desasociación de `ProductoProveedor` con precio de compra y tiempo de entrega pactado.
- **Órdenes de compra y recepción (`backend/`):**
  - `OrdenCompraController` (`/api/ordenes-compra`, `/enviar`, `/cancelar`, `/recibir`), `OrdenCompraService`, `OrdenCompraCalculos` (funciones puras), DTOs `CrearOrdenCompraRequest`, `RecibirOrdenCompraRequest`, `OrdenCompraResponse`, `OrdenCompraResumenResponse`.
  - Flujo `BORRADOR` → `ENVIADA` → `RECIBIDA_PARCIAL`/`RECIBIDA_COMPLETA`; `RETRASADA` automática al listar/recibir órdenes `ENVIADA` vencidas; `CANCELADA` desde `BORRADOR`/`ENVIADA`/`RETRASADA`.
  - Código de orden `OC-%06d`; solo productos asociados al proveedor; recepciones parciales acumulativas con `cantidadEntrega` (delta) y `DetalleOrdenCompra.cantidadRecibida` (acumulado).
  - Recepción actualiza `InventarioSucursal`, registra `MovimientoInventario` tipo `ENTRADA_COMPRA` y recalcula `costo_promedio` ponderado (escala 2, `HALF_UP`).
  - RBAC: `JEFE_COMPRAS` gestiona, `JEFE_SUCURSAL` recibe solo en su sede, `GERENCIA` lectura global.
- **Pruebas:**
  - `backend/src/test/java/com/lacosecha/erp/OrdenCompraCalculosTest.java` (unitarias) y `AbastecimientoIntegrationTest.java` (integración, 4 tests).
- **Frontend (`frontend/`):**
  - `types/abastecimiento.ts`, `services/abastecimientoApi.ts`, `pages/AbastecimientoPage.tsx` y componentes `ProveedoresTab`, `ProductosProveedorModal`, `OrdenesCompraTab`, `OrdenCompraModal`, `RecibirOrdenModal`; ruta `/abastecimiento` habilitada para `JEFE_COMPRAS`, `JEFE_SUCURSAL` y `GERENCIA`.

---

## 4. Qué falta (Roadmap Pendiente)

- [x] **Hito 2 — Usuarios, Supabase Auth, RBAC y Base Frontend (RF-1.1 a RF-1.4)**
- [x] **Hito 3 — Productos, Inventario por Sucursal y Traslados (RF-2.1 a RF-2.5):**
  - Catálogo maestro (`Categoria`, `Producto`) para `JEFE_COMPRAS`.
  - Gestión de `InventarioSucursal` y ajustes inmutables en `MovimientoInventario` (`MERMA`, `VENCIMIENTO`, `AJUSTE_CONTEO`).
  - Flujo de `TrasladoSucursal` (`SOLICITADO` → `AUTORIZADO`/`RECHAZADO` → `EN_TRANSITO` → `RECIBIDO`).
  - Alertas de stock mínimo, sobrestock y baja rotación.
- [x] **Hito 4 — Proveedores y Abastecimiento (RF-4.1 a RF-4.5):**
  - CRUD de `Proveedor` y `ProductoProveedor`.
  - Ciclo de `OrdenCompra` (`BORRADOR`, `ENVIADA`, `RECIBIDA_PARCIAL`, `RECIBIDA_COMPLETA`, `RETRASADA`, `CANCELADA`).
  - Recepción en sucursal con actualización de stock, `ENTRADA_COMPRA` y recálculo de `costo_promedio` ponderado.
- [ ] **Hito 5 — Ventas y POS (RF-3.1 a RF-3.4):**
  - Apertura/cierre de `SesionCaja` con cuadre automático (`efectivo_sistema`, `digital_sistema`, `efectivo_declarado`).
  - Interfaz POS ágil en React, consecutivo `numero_factura` por sucursal, registro de `Pago`, descuento de stock y `SALIDA_VENTA`.
- [ ] **Hito 6 — Dashboard Analítico y 6 KPIs (RF-5.1 a RF-5.6):**
  - Endpoints analíticos con filtros (fechas, sucursal/consolidado, categoría).
  - Visualización en React + Apache ECharts y exportación de reportes.
- [ ] **Hito 7 — Chatbot Empresarial y Agentes de IA Integrados (No definido):**
  - Bloqueado hasta que se definan requisitos funcionales, comportamiento y proveedor de IA.
