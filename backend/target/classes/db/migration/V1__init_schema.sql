-- V1: Esquema inicial ERP Mercados La Cosecha (Fuente de verdad: Entidad_Relacion.puml)

CREATE TABLE sucursal (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    direccion VARCHAR(200) NOT NULL
);

CREATE TABLE usuario (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(120) NOT NULL,
    nombre_usuario VARCHAR(60) NOT NULL UNIQUE,
    contrasena_hash VARCHAR(255) NOT NULL,
    rol VARCHAR(30) NOT NULL CHECK (rol IN ('CAJERO', 'JEFE_SUCURSAL', 'JEFE_COMPRAS', 'GERENCIA')),
    sucursal_id BIGINT REFERENCES sucursal(id)
);

CREATE TABLE cliente (
    id BIGSERIAL PRIMARY KEY,
    tipo_documento VARCHAR(20) NOT NULL,
    numero_documento VARCHAR(30) NOT NULL,
    nombre VARCHAR(150) NOT NULL,
    telefono VARCHAR(30),
    email VARCHAR(120),
    fecha_primer_venta DATE,
    CONSTRAINT uk_cliente_documento UNIQUE (tipo_documento, numero_documento)
);

CREATE TABLE categoria (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL UNIQUE,
    descripcion TEXT
);

CREATE TABLE producto (
    id BIGSERIAL PRIMARY KEY,
    nombre VARCHAR(150) NOT NULL,
    descripcion TEXT,
    categoria_id BIGINT NOT NULL REFERENCES categoria(id),
    unidad_medida VARCHAR(30) NOT NULL,
    precio_venta NUMERIC(12, 2) NOT NULL,
    perecedero BOOLEAN NOT NULL
);

CREATE TABLE inventario_sucursal (
    id BIGSERIAL PRIMARY KEY,
    sucursal_id BIGINT NOT NULL REFERENCES sucursal(id),
    producto_id BIGINT NOT NULL REFERENCES producto(id),
    stock_actual NUMERIC(12, 3) NOT NULL,
    stock_minimo NUMERIC(12, 3) NOT NULL,
    costo_promedio NUMERIC(12, 2) NOT NULL,
    stock_maximo NUMERIC(12, 3) NOT NULL,
    fecha_ultima_venta TIMESTAMP,
    CONSTRAINT uk_inventario_sucursal_producto UNIQUE (sucursal_id, producto_id)
);

CREATE TABLE movimiento_inventario (
    id BIGSERIAL PRIMARY KEY,
    inventario_sucursal_id BIGINT NOT NULL REFERENCES inventario_sucursal(id),
    usuario_id BIGINT NOT NULL REFERENCES usuario(id),
    tipo_movimiento VARCHAR(30) NOT NULL CHECK (tipo_movimiento IN (
        'ENTRADA_COMPRA', 'SALIDA_VENTA', 'MERMA', 'VENCIMIENTO',
        'AJUSTE_CONTEO', 'TRASLADO_ENTRADA', 'TRASLADO_SALIDA'
    )),
    cantidad NUMERIC(12, 3) NOT NULL,
    stock_anterior NUMERIC(12, 3) NOT NULL,
    stock_nuevo NUMERIC(12, 3) NOT NULL,
    motivo VARCHAR(255),
    fecha_hora TIMESTAMP NOT NULL
);

CREATE TABLE sesion_caja (
    id BIGSERIAL PRIMARY KEY,
    sucursal_id BIGINT NOT NULL REFERENCES sucursal(id),
    usuario_cajero_id BIGINT NOT NULL REFERENCES usuario(id),
    numero_caja VARCHAR(20) NOT NULL,
    fecha_apertura TIMESTAMP NOT NULL,
    fecha_cierre TIMESTAMP,
    monto_inicial NUMERIC(12, 2) NOT NULL,
    efectivo_sistema NUMERIC(12, 2) NOT NULL,
    efectivo_declarado NUMERIC(12, 2),
    digital_sistema NUMERIC(12, 2) NOT NULL
);

CREATE TABLE venta (
    id BIGSERIAL PRIMARY KEY,
    numero_factura VARCHAR(40) NOT NULL,
    sucursal_id BIGINT NOT NULL REFERENCES sucursal(id),
    sesion_caja_id BIGINT NOT NULL REFERENCES sesion_caja(id),
    cliente_id BIGINT REFERENCES cliente(id),
    usuario_cajero_id BIGINT NOT NULL REFERENCES usuario(id),
    fecha_hora TIMESTAMP NOT NULL,
    subtotal NUMERIC(12, 2) NOT NULL,
    total_impuestos NUMERIC(12, 2) NOT NULL,
    total NUMERIC(12, 2) NOT NULL,
    CONSTRAINT uk_venta_sucursal_factura UNIQUE (sucursal_id, numero_factura)
);

CREATE TABLE detalle_venta (
    id BIGSERIAL PRIMARY KEY,
    venta_id BIGINT NOT NULL REFERENCES venta(id),
    producto_id BIGINT NOT NULL REFERENCES producto(id),
    cantidad NUMERIC(12, 3) NOT NULL,
    precio_unitario NUMERIC(12, 2) NOT NULL,
    porcentaje_impuesto NUMERIC(5, 2) NOT NULL,
    subtotal NUMERIC(12, 2) NOT NULL
);

CREATE TABLE pago (
    id BIGSERIAL PRIMARY KEY,
    venta_id BIGINT NOT NULL REFERENCES venta(id),
    metodo_pago VARCHAR(30) NOT NULL CHECK (metodo_pago IN ('EFECTIVO', 'TARJETA', 'TRANSFERENCIA', 'QR')),
    monto NUMERIC(12, 2) NOT NULL,
    referencia_pasarela VARCHAR(100),
    estado VARCHAR(20) NOT NULL CHECK (estado IN ('APROBADO', 'RECHAZADO', 'PENDIENTE'))
);

CREATE TABLE proveedor (
    id BIGSERIAL PRIMARY KEY,
    nit VARCHAR(30) NOT NULL UNIQUE,
    razon_social VARCHAR(150) NOT NULL,
    contacto_nombre VARCHAR(120),
    telefono VARCHAR(30),
    email VARCHAR(120)
);

CREATE TABLE producto_proveedor (
    id BIGSERIAL PRIMARY KEY,
    proveedor_id BIGINT NOT NULL REFERENCES proveedor(id),
    producto_id BIGINT NOT NULL REFERENCES producto(id),
    precio_compra NUMERIC(12, 2) NOT NULL,
    tiempo_entrega_pactado_dias INT NOT NULL,
    CONSTRAINT uk_producto_proveedor UNIQUE (proveedor_id, producto_id)
);

CREATE TABLE orden_compra (
    id BIGSERIAL PRIMARY KEY,
    codigo_orden VARCHAR(40) NOT NULL UNIQUE,
    proveedor_id BIGINT NOT NULL REFERENCES proveedor(id),
    sucursal_destino_id BIGINT NOT NULL REFERENCES sucursal(id),
    usuario_comprador_id BIGINT NOT NULL REFERENCES usuario(id),
    fecha_emision TIMESTAMP NOT NULL,
    fecha_entrega_estimada DATE NOT NULL,
    fecha_entrega_real TIMESTAMP,
    estado VARCHAR(30) NOT NULL CHECK (estado IN (
        'BORRADOR', 'ENVIADA', 'RECIBIDA_PARCIAL', 'RECIBIDA_COMPLETA', 'RETRASADA', 'CANCELADA'
    )),
    observaciones_recepcion TEXT
);

CREATE TABLE detalle_orden_compra (
    id BIGSERIAL PRIMARY KEY,
    orden_compra_id BIGINT NOT NULL REFERENCES orden_compra(id),
    producto_id BIGINT NOT NULL REFERENCES producto(id),
    cantidad_solicitada NUMERIC(12, 3) NOT NULL,
    cantidad_recibida NUMERIC(12, 3) NOT NULL,
    costo_unitario NUMERIC(12, 2) NOT NULL
);

CREATE TABLE traslado_sucursal (
    id BIGSERIAL PRIMARY KEY,
    sucursal_origen_id BIGINT NOT NULL REFERENCES sucursal(id),
    sucursal_destino_id BIGINT NOT NULL REFERENCES sucursal(id),
    usuario_solicita_id BIGINT NOT NULL REFERENCES usuario(id),
    usuario_autoriza_id BIGINT REFERENCES usuario(id),
    fecha_solicitud TIMESTAMP NOT NULL,
    fecha_recepcion TIMESTAMP,
    estado VARCHAR(30) NOT NULL CHECK (estado IN (
        'SOLICITADO', 'AUTORIZADO', 'EN_TRANSITO', 'RECIBIDO', 'RECHAZADO'
    ))
);

CREATE TABLE detalle_traslado (
    id BIGSERIAL PRIMARY KEY,
    traslado_id BIGINT NOT NULL REFERENCES traslado_sucursal(id),
    producto_id BIGINT NOT NULL REFERENCES producto(id),
    cantidad_solicitada NUMERIC(12, 3) NOT NULL,
    cantidad_recibida NUMERIC(12, 3) NOT NULL
);

-- Índices para consultas frecuentes y KPIs
CREATE INDEX idx_venta_fecha_hora ON venta(fecha_hora);
CREATE INDEX idx_venta_sucursal_fecha ON venta(sucursal_id, fecha_hora);
CREATE INDEX idx_inventario_sucursal ON inventario_sucursal(sucursal_id);
CREATE INDEX idx_inventario_ultima_venta ON inventario_sucursal(fecha_ultima_venta);
CREATE INDEX idx_movimiento_fecha ON movimiento_inventario(fecha_hora);
CREATE INDEX idx_orden_compra_estado ON orden_compra(estado);
CREATE INDEX idx_traslado_estado ON traslado_sucursal(estado);
