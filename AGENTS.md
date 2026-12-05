# AGENTS.md — Guía de Contexto y Estado del Proyecto

> [!IMPORTANT]
> **Regla de mantenimiento obligatorio:** Cada vez que se realice una modificación en el proyecto (código, migraciones, configuración, frontend, documentación o avance de hitos), **se debe actualizar este archivo (`AGENTS.md`)** reflejando el nuevo estado actual, lo que se hizo y lo que falta.

---

## 1. Contexto del Proyecto

**Nombre:** ERP Mercados La Cosecha  
**Propósito:** Sistema ERP para una cadena regional de 4 supermercados (**Sucursal Centro**, **Sucursal Laureles**, **Sucursal Belén** y **Sucursal Envigado**) orientado a resolver quiebres de stock, exceso de inventario/baja rotación, retrasos de abastecimiento, operación POS y analítica gerencial.

### Documentos de Referencia
- **Inicio rápido y usuarios de demostración:** [README.md](README.md)
- **Especificación funcional, actores, KPIs y requisitos:** [Mercados La Cosecha.md](Mercados%20La%20Cosecha.md)
- **Fuente de verdad del modelo de datos:** [Entidad_Relacion.puml](Entidad_Relacion.puml)

### Stack y Decisiones Confirmadas
- **Backend:** Spring Boot 3.4.2 + Java 21 (Maven) en `backend/`
- **Base de Datos:** Supabase (PostgreSQL) con Flyway y `spring.jpa.hibernate.ddl-auto: validate`
- **Autenticación:** Supabase Auth con fallback JWT local para desarrollo/pruebas, manteniendo la entidad `Usuario` del `.puml`.
- **Frontend:** React + Vite + TypeScript + Apache ECharts implementado en `frontend/`.
- **Chatbot empresarial:** n8n con webhook existente, integrado desde React a través de un proxy autenticado Spring Boot. URL configurada localmente por `APP_N8N_WEBHOOK_URL`; no guardar el endpoint de producción en el código.
- **Regla de modelado:** [Entidad_Relacion.puml](Entidad_Relacion.puml) es la fuente de verdad estricta para nombres de tablas, columnas, enums y relaciones (ej. `Venta.sesion_caja_id`, `cliente_id`, `usuario_cajero_id`, `TrasladoSucursal`).

### Notas del Entorno de Desarrollo
- `java` (OpenJDK 21) y `node` (v24.20.0) están disponibles.
- Para ejecutar pruebas Maven (`mvn test` en `backend/`), el binario global `mvn` requiere ejecutarse fuera del sandbox si se bloquea por ruta externa.
- **Backend local:** Spring Boot no lee `.env` automáticamente. Usar `scripts/start-backend.ps1` (carga `.env` y ejecuta `mvn spring-boot:run`); el frontend se levanta con `scripts/start-frontend.ps1`. El host directo `db.<ref>.supabase.co` es solo IPv6 y no conecta desde esta red; el `.env` usa el pooler `aws-0-us-west-2.pooler.supabase.com` con usuario `postgres.<ref>`.
- **Flyway:** `application.yml` tiene `baseline-on-migrate: true` con `baseline-version: 2` porque el esquema inicial de Supabase se creó antes de incorporar Flyway (17 tablas + 4 sucursales sin historial). En bases vacías las migraciones V1/V2 se aplican normal.
- **Usuarios de prueba:** `scripts/crear-usuarios-prueba.ps1` crea vía API los usuarios `gerencia`, `jefe_compras`, `jefe_sucursal` y `cajero` (contraseña `password123`) usando `admin` / `admin123`; el administrador inicial solo se crea cuando la tabla de usuarios está vacía. Son credenciales locales/de demostración, no de producción. [README.md](README.md) documenta el procedimiento.
- **Seed de demostración:** `scripts/seed-demo.ps1` carga `.env` y ejecuta el seed (`APP_SEED_DEMO_ENABLED=true`) con ~14.000 ventas en 365 días; requiere usuarios demo ya creados y aborta si hay ventas salvo que se use `-Reset` (pide confirmación `RESET`). No crea usuarios ni sucursales.
- **Chatbot n8n:** `scripts/start-backend.ps1` también carga `APP_N8N_WEBHOOK_URL` desde `.env`. No se guarda historial del chat en la base de datos ni en el navegador; configurar el webhook solo en el entorno local/de despliegue.

---

## 2. Estado Actual

- **Hito actual:** **Hito 7 en implementación** (Chatbot empresarial — RF-6.1 a RF-6.5).
- **Estado del Hito 7:** cliente React, proxy Spring y herramientas ERP de solo lectura protegidas con token firmado implementados. Backend y frontend están desplegados en Railway; el backend está conectado a Supabase, el CORS permite el origen del frontend y las variables n8n ya están configuradas. Falta ajustar/activar el workflow y validar el flujo con n8n real.
- **Estado de pruebas:**
  - Backend: `mvn clean test` pasa (49 tests, 0 fallos), incluidas 8 pruebas de chatbot; el webhook externo se simula y no se invoca desde pruebas.
  - Frontend: `npm run build` (`tsc -b && vite build`) compila sin errores con el widget de chat.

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

### Hito 5 — Ventas y POS (Completado)
- **Configuración de IVA (`backend/`):**
  - `AppProperties.Ventas` + `app.ventas.iva-porcentaje` (`APP_IVA_PORCENTAJE`, default `19.00`).
  - Los precios de vitrina ya incluyen IVA; en cada línea se desglosa `base = total / (1 + pct/100)` con redondeo `HALF_UP` a 2 decimales y se persiste `DetalleVenta.porcentajeImpuesto`.
- **Sesiones de caja (`backend/`):**
  - `SesionCajaController` (`/api/sesiones-caja`, `/actual`, `/{id}`, `/{id}/cerrar`), `SesionCajaService`, DTOs `AbrirSesionCajaRequest`, `CerrarSesionCajaRequest`, `SesionCajaResponse`.
  - Una sesión abierta por cajero y una por `(sucursal, numeroCaja)`. Cierre calcula `efectivoSistema` (monto inicial + pagos `EFECTIVO`), `digitalSistema` (otros métodos), `efectivoDeclarado` y `diferencia`; solo el cajero dueño cierra.
- **POS y facturación (`backend/`):**
  - `PosController` (`/api/pos/productos?q=`), `VentaController` (`/api/ventas`, `/{id}`), `ClienteController` (`/api/clientes`), servicios `VentaService`, `ClienteService` y cálculos puros `VentaCalculos`.
  - Consecutivo `FAC-{sucursalId:02d}-{secuencial:06d}` por sucursal, con bloqueo nativo `SELECT ... FOR UPDATE` sobre `Sucursal` (compatible H2/PostgreSQL) y bloqueo de `InventarioSucursal` para evitar sobreventa.
  - Solo un pago por venta; `Pago.monto = Venta.total` y `EstadoPago.APROBADO` fijados por el servidor. `DetalleVenta.subtotal` = total con IVA; `Venta.subtotal`/`totalImpuestos`/`total` se agregan por línea.
  - La venta descuenta stock, actualiza `fechaUltimaVenta`, registra `MovimientoInventario` tipo `SALIDA_VENTA` y asigna `Cliente.fechaPrimerVenta` en la primera compra. Stock insuficiente rechaza toda la venta.
  - RBAC: `CAJERO` abre/cierra caja y vende; `JEFE_SUCURSAL` y `GERENCIA` consultan ventas y sesiones (jefe solo su sede, gerencia consolidado).
- **Pruebas:**
  - `VentaCalculosTest` (7 unitarias: IVA, consecutivo, cuadre) y `PosIntegrationTest` (7 de integración: caja, factura, consecutivos por sede, rechazos, cuadre, pago digital/cliente y RBAC).
- **Frontend (`frontend/`):**
  - `types/ventas.ts`, `services/ventasApi.ts`, `pages/PosPage.tsx`, `pages/VentasPage.tsx` y componentes `pos/AperturaCaja`, `pos/ProductoBuscador`, `pos/CarritoVenta`, `pos/ClienteSelector`, `pos/CierreCajaModal`, `pos/TicketVentaModal`, `ventas/VentasTab`, `ventas/SesionesTab`, `ventas/VentaDetalleModal`.
  - Rutas `/pos` (CAJERO) y `/ventas` (JEFE_SUCURSAL, GERENCIA); menú lateral actualizado con "Ventas y Caja".

### Hito 6 — Dashboard Analítico y KPIs + Seed de Demostración (Completado)
- **Índices analíticos (`backend/`):**
  - `V3__indices_analitica.sql` con índices para `detalle_venta`, `pago`, `producto(categoria_id)`, `orden_compra` y `detalle_orden_compra`.
- **Backend analítico (`backend/`):**
  - `AnaliticaController` (`GET /api/analitica/dashboard`) restringido a `GERENCIA` y `JEFE_COMPRAS`.
  - `AnaliticaService`, `AnaliticaCalculos` (cálculos puros) y `AnaliticaQueryRepository` (JDBC con SQL compatible PostgreSQL/H2).
  - DTOs en `dto/analitica/`: `AnaliticaFiltros`, `DashboardResponse`, `KpiVentasResponse`, `KpiTicketPromedioResponse`, `KpiAgotamientoResponse`, `KpiBajaRotacionResponse`, `KpiMargenResponse`, `KpiProveedoresResponse`.
  - Filtros globales: `desde`, `hasta`, `sucursalId`, `categoriaId`, `proveedorId`, `diasInactividad`; fechas inclusivas, rango máximo 730 días, por defecto mes actual.
  - **KPI 1:** ventas totales (base sin IVA) y facturas por sucursal. **KPI 2:** ticket promedio global y tendencia diaria. **KPI 3:** % de filas de inventario con `stock_actual <= stock_minimo`, alerta ROJO/AMARILLO/VERDE y Top 10. **KPI 4:** capital inmovilizado (`stock_actual * costo_promedio`) para productos sin venta en N días, por categoría. **KPI 5:** margen bruto sobre ventas sin IVA usando el `costo_promedio` actual. **KPI 6:** OTIF estricto (`RECIBIDA_COMPLETA` + `fecha_entrega_real <= fecha_entrega_estimada`) sobre completas y parciales recibidas.
- **Pruebas:**
  - `AnaliticaCalculosTest` (7 unitarias) y `AnaliticaIntegrationTest` (4 de integración: 6 KPIs, filtros sucursal/categoría, RBAC y rango inválido).
- **Seed de demostración (`backend/`, `scripts/`):**
  - `seed/DemoSeedProperties`, `DemoSeedGenerator` (determinista con semilla), `DemoSeedWriter` (inserciones por lotes), `DemoSeedService` (reset, guardas y reinicio de secuencias) y `DemoSeedRunner` condicionado a `app.seed.demo.enabled`.
  - Configuración en `application.yml` bajo `app.seed.demo.*` / variables `APP_SEED_DEMO_*`.
  - `scripts/seed-demo.ps1`: carga `.env`, pide confirmación para `-Reset`, ejecuta el seed y termina la app.
  - Volumen por defecto: 365 días, ~14.000 ventas, 140 productos, 55 proveedores, 180 clientes; configurable por variables/parámetros. El seed **no** crea ni modifica usuarios ni sucursales (requiere `scripts/crear-usuarios-prueba.ps1`).
  - Los costos del seed se calculan sobre la base sin IVA (`precio / 1.19 * (1 - margen)`), de modo que el KPI de margen bruto sea realista (~18%–34% según categoría).
- **Frontend (`frontend/`):**
  - Dependencia `echarts` y wrapper modular `components/dashboard/EChart.tsx`, `KpiCard.tsx`.
  - `types/analitica.ts`, `services/analiticaApi.ts` y `pages/DashboardPage.tsx` con presets Hoy/7 días/Mes actual/Rango personalizado, filtros de sucursal, categoría e inactividad, tarjetas KPI, gráficos ECharts (barras, línea, donut, barras agrupadas y horizontales) y exportación CSV (UTF-8 BOM, separador `;`).
  - Ruta `/dashboard` reemplaza el placeholder para `GERENCIA` y `JEFE_COMPRAS`.

### Hito 7 — Chatbot Empresarial con n8n (En implementación)
- **Backend (`backend/`):**
  - `POST /api/chatbot/mensajes` requiere autenticación y restringe acceso a `JEFE_SUCURSAL`, `JEFE_COMPRAS` y `GERENCIA`.
  - `ChatbotService` reenvía `message`, sesión aislada por usuario, rol y sucursal al webhook configurado en `APP_N8N_WEBHOOK_URL`; aplica timeouts y transforma fallos/respuestas inesperadas en errores explícitos.
  - El contrato de respuesta acepta texto JSON directo o los campos `output`, `response` y `message`.
  - Herramientas HTTP GET de solo lectura en `/api/chatbot/tools/`: productos más vendidos, riesgo de stock, ventas por sucursal y órdenes pendientes. Validan un token HMAC de alcance `chatbot:read`, con expiración de 5 minutos; el backend aplica el alcance de sucursal del usuario.
- **Frontend (`frontend/`):**
  - Widget conversacional visible solo a los roles permitidos; usa el token ERP y mantiene mensajes únicamente en memoria mientras la página está abierta.
  - Se puede iniciar una conversación nueva para cambiar la clave de memoria del agente.
  - `apiRequest` utiliza `VITE_API_BASE_URL` cuando está configurada; en local mantiene las rutas relativas que pasan por el proxy de Vite.
- **Límites y pendientes:**
  - El chat está diseñado para consultas y no añade acciones de escritura al ERP.
  - El export n8n más reciente muestra el AI Agent conectado a las cuatro herramientas HTTP, pero los nodos no configuran la cabecera `Authorization`. El Webhook tampoco declara `responseMode: responseNode`, por lo que responde el acuse `Workflow was started`; además, `sessionKey` y `responseBody` usan `=={{` en vez de `={{`. Falta corregir estos campos y validar las consultas de solo lectura de extremo a extremo.
  - El export compartido incluía el path/ID del Webhook; debe rotarse en n8n y actualizarse `APP_N8N_WEBHOOK_URL` en Railway antes de continuar las pruebas.
  - Railway tiene los servicios `backend` (`https://backend-production-15d44cc8.up.railway.app`) y `frontend` (`https://frontend-production-54a3dc43.up.railway.app`) en el proyecto `backend`. La aplicación inicia, Flyway confirma que el esquema Supabase está actualizado en v3, `APP_PUBLIC_BASE_URL` está configurada y `CORS_ALLOWED_ORIGINS` permite el dominio del frontend.
  - `APP_N8N_WEBHOOK_URL` y `APP_N8N_TOOL_SIGNING_SECRET` están presentes en Railway; el secreto se generó localmente y no se copió desde `.env`. Aún falta rotar y actualizar la URL del Webhook, configurar sus respuestas y la memoria, añadir `Authorization` a las cuatro herramientas conectadas, activar el workflow y validar el flujo end-to-end.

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
- [x] **Hito 5 — Ventas y POS (RF-3.1 a RF-3.4):**
  - Apertura/cierre de `SesionCaja` con cuadre automático (`efectivo_sistema`, `digital_sistema`, `efectivo_declarado`).
  - Interfaz POS ágil en React, consecutivo `numero_factura` por sucursal, registro de `Pago`, descuento de stock y `SALIDA_VENTA`.
- [x] **Hito 6 — Dashboard Analítico y 6 KPIs (RF-5.1 a RF-5.6):**
  - Endpoints analíticos con filtros (fechas, sucursal/consolidado, categoría).
  - Visualización en React + Apache ECharts y exportación de reportes (CSV en frontend).
  - Seed determinista de demostración (`scripts/seed-demo.ps1`) para poblar KPIs.
- [ ] **Hito 7 — Chatbot Empresarial y Agentes de IA Integrados (RF-6.1 a RF-6.5):**
  - Integración del widget y proxy autenticado implementados; pendientes validar con el webhook real y agregar el workflow n8n exportado sin credenciales.
  - El workflow debe mantener memoria por sesión, responder solo con datos disponibles y limitar sus herramientas a consultas autorizadas por rol/sucursal.
