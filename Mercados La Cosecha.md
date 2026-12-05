**Mercados la Cosecha** 

**Eslogan**: "Frescura diaria, cerca de ti." 

**Propuesta de Valor:** Cadena regional de supermercados de proximidad y formato mediano que combina productos de canasta básica, frescos (frutas, verduras, cárnicos y panadería) y artículos de aseo/hogar, con atención ágil para compras cotidianas y de reposición semanal. 

 **Red de sucursales y perfiles operativos:**

| Sucursal | Perfil de zona | Fortalezas y dinámica | Punto crítico principal |
| :---- | :---- | :---- | :---- |
| **Sucursal Centro** | Alta circulación peatonal y comercial | Alto volumen de compras rápidas, snacks, bebidas y canasta diaria | Quiebres frecuentes en productos de alta rotación |
| **Sucursal Laureles** | Residencial consolidada y familiar | Ticket promedio más alto, fuerte demanda de frescos, panadería y hogar | Acumulación de referencias de nicho o baja rotación |
| **Sucursal Belén** | Residencial mixta y de alto movimiento | Ventas estables toda la semana con picos marcados los fines de semana | Retrasos de abastecimiento en horas o días pico |
| **Sucursal Envigado** | Residencial en crecimiento | Buen ritmo en abarrotes, cuidado personal y compras familiares | Desfase entre pronóstico de demanda y despacho de proveedores |

**PROBLEMÁTICAS:** 

**Agotamiento de productos de alta demanda**  
**Escenario**: Artículos básicos como leche entera, huevos, arroz, aceite, pan tajado o detergente líquido se agotan antes de lo previsto en **Sucursal Centro** y **Sucursal Belén**. 

**Causa raíz habitual:** Compras basadas en promedios generales sin considerar estacionalidad (quincenas, fines de semana o promociones) ni puntos de reorden dinámicos por sucursal.

**Exceso de inventario y productos de baja rotación** 

**Escenario:** Referencias de temporada, presentaciones grandes o líneas secundarias (por ejemplo, ciertas salsas importadas, utensilios o empaques especiales) permanecen semanas sin movimiento en Sucursal Laureles y Sucursal Envigado 

**Causa raíz habitual:** Pedidos por volumen para obtener descuentos de proveedor sin cruzar datos reales de salida por punto de venta ni fechas de caducidad/almacenamiento.

**Retrasos en el abastecimiento de las sucursales** 

**Escenario:** Las órdenes de compra a proveedores o los traslados internos llegan tarde, incompletos o sin trazabilidad clara del estado del despacho.

**Causa raíz habitual:** Falta de visibilidad sobre tiempos de entrega reales por proveedor (*lead time*), aprobaciones manuales tardías o mala priorización ante quiebres inminentes.

**ACTORES**

**Actores Operativos**

**Cajero / POS:** 

**Qué hace**  
Registra ventas al detal, aplica códigos de barras y asocia el cliente a la factura.   
**Qué ve**  
Catálogo consultable por código o nombre, precio vigente, disponibilidad básica, reportes de caja del día. 

**Jefe de Sucursal:** 

**Qué hace**  
Recibe y verifica la mercancía entrante contra la orden de compra, reportando retrasos, daños, etc.   
Solicita reposiciones o traslados de mercancía.

**Qué ve**  
Ventas diarias, cierre de caja, productos más vendidos, desempeño de cada caja.   
Inventario local, alertas de stock mínimo, productos de bajo movimiento.   
Órdenes de compra o traslados programados para llegar a su sucursal y estado de entregas pendientes o retrasadas. 

**Jefe de Compras y Abastecimiento** 

**Qué hace**  
Gestiona el catálogo maestro (crea productos nuevos y fija precios), negocia con proveedores, emite las órdenes de compra para todas las sedes y autoriza traslados de mercancía entre una sucursal y otra. 

**Qué ve**  
Listado de productos próximos a quiebre de stock o por debajo del punto de reorden en cada sucursal.  
Stock disponible en sucursales, mercancía en tránsito y fechas estimadas de entrega.   
Historial de cumplimiento, tiempos reales de entrega (*lead time*), entregas incompletas, precios y condiciones comerciales. 

**Gerencia General** 

**Qué hace**  
Filtra información por rango de fechas, sucursal, categoría de producto o proveedor.   
Revisa reportes periódicos y compara metas comerciales frente a resultados reales.  
Autoriza compras extraordinarias, campañas de liquidación para baja rotación o planes de mejora con proveedores críticos.

**Qué ve**  
Ventas totales, margen bruto y desempeño comparativo entre Sucursal Centro, Sucursal Laureles, Sucursal Belén y Sucursal Envigado.  
Índice de rotación por categoría, valor del inventario inmovilizado, productos de baja rotación y mermas/vencimientos.  
Mapa de sucursales con alto riesgo de agotamiento en productos de alta demanda y proveedores con retrasos recurrentes en entregas.  
Ticket promedio, recurrencia y comportamiento de compra por segmento o sucursal (sin depender de datos de contacto sensibles si no se requieren a nivel gerencial).

**Actores Externos** 

**Cliente**

**Qué hace**  
Realiza la compra en tienda y recibe su factura o comprobante.   
**Qué ve**  
No interactúa con el sistema 

**KPIs**

**KPI 1: Ventas totales por sucursal** 

Medir los ingresos brutos consolidados y comparar el desempeño comercial entre las 4 sedes (Centro, Laureles, Belén, Envigado) en un rango de fechas  
$VentasTotales=\sum\limits_{}^{}Venta.total$  
**Entidades y Campos (BD):** Venta.total, Venta.fecha\_hora, Venta.sucursal\_id, Sucursal.nombre  
**Filtros Aplicables:** Rango de fechas, Sucursal, Cajero.  
**Componente Visual en Dashboard:** Tarjeta numérica destacada con el gran total \+ Gráfico de Barras comparativo por sucursal

**KPI 2: Ticket Promedio por Venta**

Evaluar el monto medio consumido por transacción en cada sucursal para validar patrones de compra (ej. verificar si Laureles mantiene el ticket promedio más alto frente al volumen masivo de Centro)  
**$TicketPromedio=\frac{\sum\limits_{}^{}Venta.total}{CantidadTotaldeFacturas(Venta.id)}$**

**Entidades y Campos (BD):** Venta.total, Venta.id, Venta.sucursal\_id  
**Filtros Aplicables:** Rango de fechas, Sucursal.  
**Componente Visual en Dashboard:** Tarjeta numérica \+ Gráfico de Líneas para observar la tendencia diaria o semanal del consumo promedio

**KPI 3: Nivel de Agotamiento / Riesgo de Stockout**

Medir el porcentaje de productos cuyo stock\_actual ha caído a 0 o se encuentra por debajo del stock\_minimo parametrizado, previniendo quiebres de stock en productos de alta demanda

Nivel de Agotamiento (%) \= (Cantidad de Productos con stock\_actual ≤ stock\_minimo / Total de Productos Activos en Sucursal) × 100

**Entidades y Campos (BD):** InventarioSucursal.stock\_actual, InventarioSucursal.stock\_minimo, InventarioSucursal.sucursal\_id, Producto.nombre

**Filtros Aplicables:** Sucursal, Categoría de producto.  
**Componente Visual en Dashboard:** Tarjeta con alerta de color (Rojo/Amarillo) \+ Tabla Interactiva con el Top 10 de productos en riesgo crítico para reabastecimiento o traslado inmediato

**KPI 4:  Productos de Baja Rotación / Inventario Inmovilizado**

Identificar artículos que no registran salidas durante un periodo prolongado (ej. más de 30 días sin ventas), cuantificando el capital retenido en bodega para activar promociones o traslados inter-sucursal  
$CapitalInmovilizado=\sum\limits_{}^{}(InventarioSucursal.stock\_actual\times InventarioSucursal.costo\_promedio)$  
Filtrado por:   
$FechaActual-InventarioSucursal.fecha\_ultima\_venta>30días$*)* 

**Entidades y Campos (BD):** InventarioSucursal.fecha\_ultima\_venta, InventarioSucursal.stock\_actual, InventarioSucursal.costo\_promedio, Producto.nombre

**Filtros Aplicables:** Sucursal, Categoría, Días de inactividad (\>30, \>60 días).  
**Componente Visual en Dashboard:** Tarjeta con el monto total en dinero inmovilizado \+ Gráfico de barras horizontal por categoría de producto sin rotación en orden ascendente

**KPI 5: Margen Bruto Comercial (%)**

Determinar la rentabilidad porcentual de la operación descontando el costo promedio ponderado de los productos vendidos

Margen Bruto (%) \= ((Ventas Totales − Costo de Productos Vendidos) / Ventas Totales) × 100  
Donde  
Costo de Productos Vendidos \= ∑ (DetalleVenta.cantidad × InventarioSucursal.costo\_promedio)

**Entidades y Campos (BD):** DetalleVenta.subtotal, DetalleVenta.cantidad, InventarioSucursal.costo\_promedio, Venta.total  
**Filtros Aplicables:** Rango de fechas, Sucursal, Categoría.  
**Componente Visual en Dashboard:** Tarjeta porcentual \+ Gráfico de Barras Compuestas comparando Ventas vs. Costos por Categoría

**KPI 6: Cumplimiento y Puntualidad de Proveedores**

Evaluar el desempeño de los proveedores externos calculando el porcentaje de órdenes de compra entregadas a tiempo y con cantidades completas, resolviendo los cuellos de botella de abastecimiento

Cumplimiento (%) \= (Órdenes en RECIBIDA\_COMPLETA con fecha\_entrega\_real ≤ fecha\_entrega\_estimada / Total de Órdenes de Compra Recibidas) × 100  
**Entidades y Campos (BD):** OrdenCompra.estado, OrdenCompra.fecha\_entrega\_estimada, OrdenCompra.fecha\_entrega\_real, Proveedor.razon\_social  
**Filtros Aplicables:** Proveedor, Sucursal Destino, Rango de fechas.  
**Componente Visual en Dashboard:** Tarjeta de porcentaje global \+ Gráfico de Barras Horizontales clasificando proveedores por nivel de cumplimiento

**MODELO DE DATOS (Ver UML)**

**Usuario:** id, nombre, nombre\_usuario, contrasena\_hash, rol, sucursal\_id  
**Cliente:** id, tipo\_documento, numero\_documento, nombre, telefono, email, fecha\_primer\_venta.   
**Sucursal:** id, nombre, direccion

**Categoria:** id, nombre, descripción  
**Producto:** id, nombre, descripcion, categoria\_id, unidad\_medida, precio\_venta, perecedero (boolean).

**InventarioSucursal:** id, sucursal\_id, producto\_id, stock\_actual, stock\_minimo, costo\_promedio, stock\_maximo, fecha\_ultima\_venta.

**MovimientoInventario:** id, inventario\_sucursal\_id, usuario\_id, tipo\_movimiento, cantidad, stock\_anterior, stock\_nuevo, motivo, fecha\_hora.   
(Objeto que permite trazabilidad a Jefes de Sucursal, si un producto se vence, con este objeto lógico se realizan los ajustes)

**SesionCaja:** id, sucursal\_id, usuario\_cajero\_id, numero\_caja, fecha\_apertura, fecha\_cierre, monto\_inicial (monto en efectivo declarado por el cajero al abrir), efectivo\_sistema (efectivo final calculado por el sistema), efectivo\_declarado (efectivo de cierre declarado por el cajero),  digital\_sistema (transferencias, tarjetas). 

**Venta:** id, numero\_factura, sucursal\_id, turno\_caja\_id, cliete\_id, usuario\_caja\_id, fecha\_hora, detalles (Lista de DetalleVenta), subtotal, total\_impuestos, total. 

**DetalleVenta:** id, id\_venta, producto\_id, cantidad, precio\_unitario, porcentaje\_impuesto, subtotal.   
(Un detalle de venta por cada producto para que sea más fácil)

**Pago:** id, venta\_id, metodo\_pago, monto, referencia\_pasarela, estado

**Proveedor:** id, nit, razon\_social, contacto\_nombre, telefono, email.

**ProductoProveedor**:id, proveedor\_id, producto\_id, precio\_compra, tiempo\_entrega\_pactado\_dias.

**OrdenCompra**: id, codigo\_orden, proveedor\_id, sucursal\_destino\_id, usuario\_comprador\_id, fecha\_emision, fecha\_entrega\_estimada, fecha\_entrega\_real, estado, observaciones\_recepcion.

**DetalleOrdenCompra**: id, orden\_compra\_id, producto\_id, cantidad\_solicitada, cantidad\_recibida, costo\_unitario.   
(Comparar cantidad\_solicitada vs cantidad\_recibida y fecha\_entrega\_estimada vs fecha\_entrega\_real para métricas de retrasos y entregas incompletas)

**TrasladoSucursa:** id, sucursal\_origen\_id, sucursal\_destino\_id, usuario\_solicita\_id, usuario\_autoriza\_id, fecha\_solicitud, fecha\_recepcion, estado.

**DetalleTraslado**: id, traslado\_id, producto\_id, cantidad\_solicitada, cantidad\_recibida

**REQUISITOS**

**Módulo De Usuarios**

RF-1.1: El sistema debe autenticar a los usuarios mediante nombre\_usuario y contrasena\_hash, iniciando una sesión segura.

RF-1.2: El sistema debe permitir a los usuarios con rol de GERENCIA, crear, consultar, actualizar y eliminar cuentas de empleados, registrando nombre, nombre\_usuario, contraseña\_hash, rol y sucursal\_id asignada

RF-1.3: El sistema debe permitire que los usuarios con rol JEFE\_SUCURSAL puedan crear, consultar, actualizar y eliminar cuentas únicamente de usuarios con rol CAJERO dentro de su misma sucursal.

RF-1.4: El sistema debe restringir el acceso a vistas, acciones y APIs según el perfil operativo. 

- CAJERO: Limitado a apertura/cierre de su sesión de caja y registro de ventas POS en su sucursal.  
- JEFE\_SUCURSAL: Acceso a inventario local, recepción de mercancía, solicitudes de traslado y reportes de sucursal.   
- JEFE\_COMPRAS: Acceso global para gestionar el catálogo maestro de productos, catálogo de proveedores, órdenes de compra y autorización de traslados inter-sucursal.  
- GERENCIA: Acceso global de lectura y supervisión analítica a dashboard, KPIs y reportes consolidados. 

**Módulo Productos e Inventario**

RF-2.1 El sistema debe mantener el control individual del stock por cada sede (InventarioSucursal), administrando sus campos, stock\_actual, stock\_minimo, stock\_maximo, costo\_promedio y fecha\_ultima\_venta.

RF-2.2 El sistema debe permitir al JEFE\_COMPRAS crear, consultar, actualizar y clasificar productos, registrando nombre, descripcion, categoria\_id, unidad\_medida, precio\_venta y la marca de producto perecedero.

RF-2.3: El sistema debe permitir que el JEFE\_SUCURSAL pueda realizar un ajuste o alteración del stock físico registrandolo de manera inmutable en MovimientoInventario.

RF-2.4: El sistema debe gestionar transferencias de mercancía mediante TrasladoSucursal y DetalleTraslado siguiendo el flujo de estados: SOLICITADO (por JEFE\_SUCURSAL), AUTORIZADO o RECHAZADO (por JEFE\_COMPRAS), EN\_TRANSITO (despacho en sede origen) y RECIBIDO (confirmación de cantidad\_recibida en sede destino con sus respectivos movimientos de salida y entrada)

RF-2.5: El sistema debe identificar y alertar al JEFE\_SUCURSAL, JEFE\_COMPRAS y GERENCIA cuando un producto alcance stock\_actual \<= stock\_minimo (riesgo de agotamiento) o supere un umbral de días sin movimiento según fecha\_ultima\_venta / stock\_actual \> stock\_maximo (baja rotación o sobrestock).

**Módulo Ventas y POS**

RF-3.1: El sistema debe permitir al CAJERO abrir una SesionCaja registrando el monto\_inicial en efectivo asignado. Al finalizar el turno, el cajero debe ingresar el efectivo\_declarado para que el sistema calcule el cuadre automático frente al efectivo\_sistema y digital\_sistema acumulados.

RF-3.2: El sistema debe proveer una interfaz agilizada de venta para que el cajero busque productos por id o nombre, agregue ítems al carrito (DetalleVenta), modifique cantidades y aplique impuestos y subtotales automáticamente.

RF-3.3: Al confirmar y cobrar la venta, el sistema debe descontar automáticamente el stock\_actual en InventarioSucursal y generar de forma inmutable un registro en MovimientoInventario con tipo\_movimiento \= SALIDA\_VENTA.

RF-3.4: El sistema debe generar un numero\_factura consecutivo único por sucursal, asociar el id del cajero, sesion\_caja\_id activa, sucursal\_id y opcionalmente el cliente\_id

**Módulo Proveedores y Abastecimiento**

RF4.1 El sistema debe permitir al JEFE\_COMPRAS registrar y actualizar proveedores capturando nit, razon\_social, datos de contacto, y asociar los productos suministrados en ProductoProveedor especificando precio\_compra y tiempo\_entrega\_pactado\_dias

RF4.2 El sistema debe permitir al JEFE\_COMPRAS generar órdenes de compra dirigidas a un proveedor con destino a una sucursal específica, registrando fecha\_emision, fecha\_entrega\_estimada y el detalle de ítems (cantidad\_solicitada y costo\_unitario).

RF4.3 El sistema debe auditar el estado de cada orden de compra mediante el enum EstadoOrdenCompra, soportando los estados: BORRADOR, ENVIADA, RECIBIDA\_PARCIAL, RECIBIDA\_COMPLETA, RETRASADA y CANCELADA.

RF4.4 El sistema debe permitir al JEFE\_SUCURSAL registrar el ingreso de la mercancía en tienda, capturando la fecha\_entrega\_real, comparando cantidad\_solicitada vs. cantidad\_recibida por producto e ingresando observaciones\_recepcion.

RF4.5 Al confirmar la recepción de una orden de compra, el sistema debe crear automáticamente registros en MovimientoInventario con tipo\_movimiento \= ENTRADA\_COMPRA, sumar las unidades al stock\_actual de la sucursal y recalcular el costo\_promedio ponderado del producto.

**Módulo DashBoard y KPIs**

RF 5.1 El sistema debe proveer un panel analítico web restringido a los roles GERENCIA y JEFE\_COMPRAS que presente de forma organizada los 6 KPIs principales mediante tarjetas cuantitativas (KPI cards), gráficos dinámicos y tablas de detalle.

RF 5.2: El dashboard debe permitir filtrar y recalcular automáticamente todas las métricas y gráficos aplicando tres criterios fundamentales:

- Filtro Temporal: Hoy, Últimos 7 días, Mes actual, Rango personalizado.  
- Filtro de Ubicación: Sucursal específica (Centro, Laureles, Belén, Envigado) o Consolidado Global de la cadena.  
- Filtro Comercial: Categoría de producto.

RF 5.3: Visualización Financiera

- Ventas Totales: Tarjeta destacada con el monto global en dinero (\$) y un gráfico de barras comparativo entre sucursales.  
- Ticket Promedio: Tarjeta con el valor medio gastado por factura (\$) y un gráfico de líneas de tendencia a lo largo del tiempo.  
- Margen Bruto Comercial (%): Tarjeta con el porcentaje de rentabilidad acumulada e indicador de tendencia, respaldada por un gráfico de barras compuestas (Ventas vs. Costo de Productos Vendidos por Categoría).

RF 5.4: Visualización de Salud de Inventario

- Nivel de Agotamiento / Riesgo de Stockout: Tarjeta porcentual con alerta visual de color (Rojo si supera el 10%) y una tabla interactiva con el Top 10 de productos cuya existencia sea igual o inferior a su stock\_minimo (priorizando sucursales Centro y Belén).  
- Capital Inmovilizado / Baja Rotación: Tarjeta con la suma del costo del inventario retenido y un gráfico de anillo (torta) que clasifique la mercancía sin ventas en los últimos 30 días por categoría (priorizando sucursales Laureles y Envigado).

RF 5.5: Visualización de Cumplimiento de Abastecimiento 

- Tarjeta con el porcentaje global de cumplimiento a tiempo y completo (On-Time In-Full) y un gráfico de barras horizontales ordenando a los proveedores según su tasa de efectividad en las entregas.

RF 5.6: El dashboard debe consultar directamente las entidades del modelo de datos en tiempo real (o con caché de actualización corta) y permitir la exportación rápida de la información para la generación de reportes gerenciales. 

**Módulo Chatbot empresarial** 

Módulo Chatbot empresarial 

RF-6.1 Interfaz Conversacional Integrada: El frontend en React debe incluir una ventana de chat accesible para los usuarios autenticados (JEFE_SUCURSAL, JEFE_COMPRAS, GERENCIA), enviando los mensajes vía POST al Webhook de producción de n8n

RF-6.2 Procesamiento en Lenguaje Natural con Memoria de Contexto: El workflow de n8n debe procesar el mensaje entrante ($json.body.message) mediante un nodo AI Agent respaldado por Google Gemini Chat Model y un nodo de memoria (Simple Memory), conservando el contexto de preguntas previas en la misma sesión

RF-6.3 Consulta de Datos Reales del Negocio (Tool Calling): El agente del chatbot debe contar con herramientas conectadas a la base de datos o al backend para responder preguntas operativas en tiempo real, tales como:
Productos con mayor volumen de ventas.
Productos con riesgo de agotamiento (stock_actual <= stock_minimo) por sucursal
Comparativa de ventas entre sucursales (Centro, Laureles, Belén, Envigado)
Proveedores con órdenes de compra pendientes o retrasadas

RF-6.4 Manejo de Incertidumbre y Transparencia: Cuando el usuario realice una pregunta para la cual no existan datos suficientes en el sistema o esté fuera del alcance del ERP, el chatbot debe indicarlo explícitamente sin inventar cifras

RF-6.5 Trazabilidad y Exportación del Flujo: El equipo debe exportar el flujo de trabajo de n8n en un archivo .json e incluirlo en el repositorio para garantizar su reproducibilidad


**Módulo Agentes de IA integrados**

**STACK TECNOLÓGICO**

Frontend: React  
Backend: Spring Boot  
Base de Datos: SupaBase  
Visualización Dashboards: Apache ECharts  
Chatbot / IA: n8n

