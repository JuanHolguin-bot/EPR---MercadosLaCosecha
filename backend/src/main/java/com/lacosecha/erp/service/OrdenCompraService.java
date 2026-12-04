package com.lacosecha.erp.service;

import com.lacosecha.erp.dto.abastecimiento.CrearOrdenCompraRequest;
import com.lacosecha.erp.dto.abastecimiento.OrdenCompraResponse;
import com.lacosecha.erp.dto.abastecimiento.OrdenCompraResumenResponse;
import com.lacosecha.erp.dto.abastecimiento.RecibirOrdenCompraRequest;
import com.lacosecha.erp.exception.BusinessException;
import com.lacosecha.erp.exception.ResourceNotFoundException;
import com.lacosecha.erp.model.entity.DetalleOrdenCompra;
import com.lacosecha.erp.model.entity.InventarioSucursal;
import com.lacosecha.erp.model.entity.MovimientoInventario;
import com.lacosecha.erp.model.entity.OrdenCompra;
import com.lacosecha.erp.model.entity.Producto;
import com.lacosecha.erp.model.entity.ProductoProveedor;
import com.lacosecha.erp.model.entity.Proveedor;
import com.lacosecha.erp.model.entity.Sucursal;
import com.lacosecha.erp.model.entity.Usuario;
import com.lacosecha.erp.model.enums.EstadoOrdenCompra;
import com.lacosecha.erp.model.enums.RolUsuario;
import com.lacosecha.erp.model.enums.TipoMovimientoInventario;
import com.lacosecha.erp.repository.InventarioSucursalRepository;
import com.lacosecha.erp.repository.MovimientoInventarioRepository;
import com.lacosecha.erp.repository.OrdenCompraRepository;
import com.lacosecha.erp.repository.ProductoProveedorRepository;
import com.lacosecha.erp.repository.ProductoRepository;
import com.lacosecha.erp.repository.ProveedorRepository;
import com.lacosecha.erp.repository.SucursalRepository;
import com.lacosecha.erp.repository.UsuarioRepository;
import com.lacosecha.erp.security.CustomUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class OrdenCompraService {

    private final OrdenCompraRepository ordenCompraRepository;
    private final ProveedorRepository proveedorRepository;
    private final SucursalRepository sucursalRepository;
    private final ProductoRepository productoRepository;
    private final ProductoProveedorRepository productoProveedorRepository;
    private final UsuarioRepository usuarioRepository;
    private final InventarioSucursalRepository inventarioSucursalRepository;
    private final MovimientoInventarioRepository movimientoInventarioRepository;

    public OrdenCompraService(OrdenCompraRepository ordenCompraRepository,
                              ProveedorRepository proveedorRepository,
                              SucursalRepository sucursalRepository,
                              ProductoRepository productoRepository,
                              ProductoProveedorRepository productoProveedorRepository,
                              UsuarioRepository usuarioRepository,
                              InventarioSucursalRepository inventarioSucursalRepository,
                              MovimientoInventarioRepository movimientoInventarioRepository) {
        this.ordenCompraRepository = ordenCompraRepository;
        this.proveedorRepository = proveedorRepository;
        this.sucursalRepository = sucursalRepository;
        this.productoRepository = productoRepository;
        this.productoProveedorRepository = productoProveedorRepository;
        this.usuarioRepository = usuarioRepository;
        this.inventarioSucursalRepository = inventarioSucursalRepository;
        this.movimientoInventarioRepository = movimientoInventarioRepository;
    }

    public List<OrdenCompraResumenResponse> listar(CustomUserDetails actor,
                                                   EstadoOrdenCompra estado,
                                                   Long sucursalIdFiltro,
                                                   Long proveedorId,
                                                   String busqueda) {
        marcarRetrasadas();

        Long sucursalEfectiva = resolverSucursalFiltro(actor, sucursalIdFiltro);

        List<OrdenCompra> ordenes;
        if (sucursalEfectiva != null && estado != null) {
            ordenes = ordenCompraRepository.findBySucursalDestinoIdAndEstadoOrderByFechaEmisionDesc(
                    sucursalEfectiva, estado);
        } else if (sucursalEfectiva != null) {
            ordenes = ordenCompraRepository.findBySucursalDestinoIdOrderByFechaEmisionDesc(sucursalEfectiva);
        } else if (estado != null) {
            ordenes = ordenCompraRepository.findByEstadoOrderByFechaEmisionDesc(estado);
        } else {
            ordenes = ordenCompraRepository.findAllByOrderByFechaEmisionDesc();
        }

        String q = busqueda != null ? busqueda.trim().toLowerCase() : "";
        return ordenes.stream()
                .filter(orden -> proveedorId == null || orden.getProveedor().getId().equals(proveedorId))
                .filter(orden -> q.isEmpty()
                        || orden.getCodigoOrden().toLowerCase().contains(q)
                        || orden.getProveedor().getRazonSocial().toLowerCase().contains(q))
                .map(OrdenCompraResumenResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrdenCompraResponse obtener(Long id, CustomUserDetails actor) {
        OrdenCompra orden = obtenerConDetalles(id);
        validarAlcanceLectura(actor, orden);
        return OrdenCompraResponse.fromEntity(orden);
    }

    public OrdenCompraResponse crear(CrearOrdenCompraRequest request, CustomUserDetails actor) {
        validarRolCompras(actor);

        Proveedor proveedor = obtenerProveedor(request.proveedorId());
        Sucursal sucursalDestino = obtenerSucursal(request.sucursalDestinoId());
        Usuario comprador = obtenerUsuario(actor.getId());

        OrdenCompra orden = new OrdenCompra();
        orden.setCodigoOrden("TMP-" + UUID.randomUUID());
        orden.setProveedor(proveedor);
        orden.setSucursalDestino(sucursalDestino);
        orden.setUsuarioComprador(comprador);
        orden.setFechaEmision(LocalDateTime.now());
        orden.setFechaEntregaEstimada(request.fechaEntregaEstimada());
        orden.setEstado(EstadoOrdenCompra.BORRADOR);
        construirDetalles(orden, proveedor, request.detalles());

        OrdenCompra guardada = ordenCompraRepository.saveAndFlush(orden);
        guardada.setCodigoOrden(String.format("OC-%06d", guardada.getId()));
        return OrdenCompraResponse.fromEntity(ordenCompraRepository.save(guardada));
    }

    public OrdenCompraResponse actualizar(Long id, CrearOrdenCompraRequest request, CustomUserDetails actor) {
        validarRolCompras(actor);
        OrdenCompra orden = obtenerConDetalles(id);
        validarEstado(orden, EstadoOrdenCompra.BORRADOR, "Solo se pueden editar órdenes en estado BORRADOR");

        Proveedor proveedor = obtenerProveedor(request.proveedorId());
        Sucursal sucursalDestino = obtenerSucursal(request.sucursalDestinoId());

        orden.setProveedor(proveedor);
        orden.setSucursalDestino(sucursalDestino);
        orden.setFechaEntregaEstimada(request.fechaEntregaEstimada());

        orden.getDetalles().clear();
        construirDetalles(orden, proveedor, request.detalles());

        return OrdenCompraResponse.fromEntity(ordenCompraRepository.save(orden));
    }

    public void eliminar(Long id, CustomUserDetails actor) {
        validarRolCompras(actor);
        OrdenCompra orden = obtenerConDetalles(id);
        validarEstado(orden, EstadoOrdenCompra.BORRADOR, "Solo se pueden eliminar órdenes en estado BORRADOR");
        ordenCompraRepository.delete(orden);
    }

    public OrdenCompraResponse enviar(Long id, CustomUserDetails actor) {
        validarRolCompras(actor);
        OrdenCompra orden = obtenerConDetalles(id);
        validarEstado(orden, EstadoOrdenCompra.BORRADOR, "Solo se pueden enviar órdenes en estado BORRADOR");

        if (orden.getDetalles().isEmpty()) {
            throw new BusinessException("La orden no tiene productos para enviar");
        }

        orden.setEstado(EstadoOrdenCompra.ENVIADA);
        return OrdenCompraResponse.fromEntity(ordenCompraRepository.save(orden));
    }

    public OrdenCompraResponse cancelar(Long id, CustomUserDetails actor) {
        validarRolCompras(actor);
        OrdenCompra orden = obtenerConDetalles(id);

        if (orden.getEstado() != EstadoOrdenCompra.BORRADOR
                && orden.getEstado() != EstadoOrdenCompra.ENVIADA
                && orden.getEstado() != EstadoOrdenCompra.RETRASADA) {
            throw new BusinessException(
                    "Solo se pueden cancelar órdenes en estado BORRADOR, ENVIADA o RETRASADA");
        }

        orden.setEstado(EstadoOrdenCompra.CANCELADA);
        return OrdenCompraResponse.fromEntity(ordenCompraRepository.save(orden));
    }

    public OrdenCompraResponse recibir(Long id, RecibirOrdenCompraRequest request, CustomUserDetails actor) {
        OrdenCompra orden = obtenerConDetalles(id);

        if (actor.getRol() != RolUsuario.JEFE_SUCURSAL) {
            throw new BusinessException("Solo un Jefe de Sucursal puede recibir mercancía", HttpStatus.FORBIDDEN);
        }
        if (actor.getSucursalId() == null
                || !actor.getSucursalId().equals(orden.getSucursalDestino().getId())) {
            throw new BusinessException(
                    "Solo el Jefe de la sucursal destino puede confirmar la recepción",
                    HttpStatus.FORBIDDEN);
        }

        if (orden.getEstado() == EstadoOrdenCompra.ENVIADA
                && orden.getFechaEntregaEstimada().isBefore(LocalDate.now())) {
            orden.setEstado(EstadoOrdenCompra.RETRASADA);
        }

        if (orden.getEstado() != EstadoOrdenCompra.ENVIADA
                && orden.getEstado() != EstadoOrdenCompra.RETRASADA
                && orden.getEstado() != EstadoOrdenCompra.RECIBIDA_PARCIAL) {
            throw new BusinessException(
                    "Solo se pueden recibir órdenes en estado ENVIADA, RETRASADA o RECIBIDA_PARCIAL");
        }

        Map<Long, RecibirOrdenCompraRequest.ItemRecepcionRequest> recibidosPorDetalle =
                request.detalles().stream().collect(Collectors.toMap(
                        RecibirOrdenCompraRequest.ItemRecepcionRequest::detalleId,
                        Function.identity(),
                        (a, b) -> {
                            throw new BusinessException("Hay detalles duplicados en la recepción");
                        }
                ));

        Set<Long> detallesDeLaOrden = orden.getDetalles().stream()
                .map(DetalleOrdenCompra::getId)
                .collect(Collectors.toSet());

        recibidosPorDetalle.keySet().stream()
                .filter(detalleId -> !detallesDeLaOrden.contains(detalleId))
                .findFirst()
                .ifPresent(detalleId -> {
                    throw new BusinessException("El detalle " + detalleId + " no pertenece a la orden");
                });

        Usuario usuario = obtenerUsuario(actor.getId());
        LocalDateTime ahora = LocalDateTime.now();
        boolean algoRecibido = false;

        for (DetalleOrdenCompra detalle : orden.getDetalles()) {
            RecibirOrdenCompraRequest.ItemRecepcionRequest item = recibidosPorDetalle.get(detalle.getId());
            if (item == null) {
                throw new BusinessException(
                        "Falta confirmar la cantidad recibida para " + detalle.getProducto().getNombre());
            }

            BigDecimal cantidad = item.cantidadEntrega();
            if (cantidad.compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException(
                        "La cantidad recibida no puede ser negativa para " + detalle.getProducto().getNombre());
            }

            BigDecimal pendiente = detalle.getCantidadSolicitada().subtract(detalle.getCantidadRecibida());
            if (cantidad.compareTo(pendiente) > 0) {
                throw new BusinessException(
                        "La cantidad recibida supera lo pendiente para " + detalle.getProducto().getNombre());
            }

            if (cantidad.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }

            algoRecibido = true;
            InventarioSucursal inventario = inventarioSucursalRepository
                    .findBySucursalIdAndProductoId(orden.getSucursalDestino().getId(), detalle.getProducto().getId())
                    .orElseGet(() -> crearInventarioInicial(orden, detalle));

            BigDecimal stockAnterior = inventario.getStockActual();
            BigDecimal costoAnterior = inventario.getCostoPromedio();
            BigDecimal stockNuevo = stockAnterior.add(cantidad);
            BigDecimal costoNuevo = OrdenCompraCalculos.costoPromedioPonderado(
                    stockAnterior, costoAnterior, cantidad, detalle.getCostoUnitario());

            inventario.setStockActual(stockNuevo);
            inventario.setCostoPromedio(costoNuevo);
            inventarioSucursalRepository.save(inventario);

            registrarMovimiento(
                    inventario,
                    usuario,
                    cantidad,
                    stockAnterior,
                    stockNuevo,
                    "Recepción de orden " + orden.getCodigoOrden(),
                    ahora
            );

            detalle.setCantidadRecibida(detalle.getCantidadRecibida().add(cantidad));
        }

        if (!algoRecibido) {
            throw new BusinessException("Debe registrar al menos una cantidad recibida mayor a cero");
        }

        orden.setFechaEntregaReal(ahora);
        orden.setEstado(OrdenCompraCalculos.estadoTrasRecepcion(orden.getDetalles()));
        orden.setObservacionesRecepcion(
                agregarObservacion(orden.getObservacionesRecepcion(), request.observacionesRecepcion(), ahora));

        return OrdenCompraResponse.fromEntity(ordenCompraRepository.save(orden));
    }

    private void construirDetalles(OrdenCompra orden,
                                   Proveedor proveedor,
                                   List<CrearOrdenCompraRequest.ItemOrdenCompraRequest> items) {
        Set<Long> productosVistos = new HashSet<>();

        for (CrearOrdenCompraRequest.ItemOrdenCompraRequest item : items) {
            if (!productosVistos.add(item.productoId())) {
                throw new BusinessException("No puedes repetir el mismo producto en la orden");
            }

            Producto producto = productoRepository.findById(item.productoId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Producto no encontrado: " + item.productoId()));

            ProductoProveedor asociacion = productoProveedorRepository
                    .findByProveedorIdAndProductoId(proveedor.getId(), producto.getId())
                    .orElseThrow(() -> new BusinessException(
                            "El producto " + producto.getNombre() + " no está asociado al proveedor "
                                    + proveedor.getRazonSocial()));

            BigDecimal costoUnitario = item.costoUnitario() != null
                    ? item.costoUnitario()
                    : asociacion.getPrecioCompra();

            DetalleOrdenCompra detalle = new DetalleOrdenCompra();
            detalle.setOrdenCompra(orden);
            detalle.setProducto(producto);
            detalle.setCantidadSolicitada(item.cantidadSolicitada());
            detalle.setCantidadRecibida(BigDecimal.ZERO);
            detalle.setCostoUnitario(costoUnitario);
            orden.getDetalles().add(detalle);
        }
    }

    private void marcarRetrasadas() {
        List<OrdenCompra> vencidas = ordenCompraRepository
                .findByEstadoAndFechaEntregaEstimadaBefore(EstadoOrdenCompra.ENVIADA, LocalDate.now());

        if (!vencidas.isEmpty()) {
            vencidas.forEach(orden -> orden.setEstado(EstadoOrdenCompra.RETRASADA));
            ordenCompraRepository.saveAll(vencidas);
        }
    }

    private Long resolverSucursalFiltro(CustomUserDetails actor, Long sucursalIdFiltro) {
        if (actor.getRol() == RolUsuario.JEFE_SUCURSAL) {
            if (actor.getSucursalId() == null) {
                throw new BusinessException("Tu usuario no tiene una sucursal asignada", HttpStatus.FORBIDDEN);
            }
            return actor.getSucursalId();
        }
        return sucursalIdFiltro;
    }

    private void validarAlcanceLectura(CustomUserDetails actor, OrdenCompra orden) {
        if (actor.getRol() == RolUsuario.JEFE_SUCURSAL) {
            if (actor.getSucursalId() == null
                    || !actor.getSucursalId().equals(orden.getSucursalDestino().getId())) {
                throw new BusinessException("No puedes consultar órdenes de otra sucursal", HttpStatus.FORBIDDEN);
            }
        }
    }

    private void validarRolCompras(CustomUserDetails actor) {
        if (actor.getRol() != RolUsuario.JEFE_COMPRAS) {
            throw new BusinessException("Solo un Jefe de Compras puede gestionar órdenes de compra",
                    HttpStatus.FORBIDDEN);
        }
    }

    private void validarEstado(OrdenCompra orden, EstadoOrdenCompra esperado, String mensaje) {
        if (orden.getEstado() != esperado) {
            throw new BusinessException(mensaje);
        }
    }

    private OrdenCompra obtenerConDetalles(Long id) {
        return ordenCompraRepository.findWithDetallesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Orden de compra no encontrada"));
    }

    private Proveedor obtenerProveedor(Long id) {
        return proveedorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado"));
    }

    private Sucursal obtenerSucursal(Long id) {
        return sucursalRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sucursal no encontrada"));
    }

    private Usuario obtenerUsuario(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado"));
    }

    private InventarioSucursal crearInventarioInicial(OrdenCompra orden, DetalleOrdenCompra detalle) {
        InventarioSucursal nuevo = new InventarioSucursal();
        nuevo.setSucursal(orden.getSucursalDestino());
        nuevo.setProducto(detalle.getProducto());
        nuevo.setStockActual(BigDecimal.ZERO);
        nuevo.setStockMinimo(BigDecimal.ZERO);
        nuevo.setStockMaximo(BigDecimal.ZERO);
        nuevo.setCostoPromedio(BigDecimal.ZERO);
        return nuevo;
    }

    private void registrarMovimiento(InventarioSucursal inventario,
                                     Usuario usuario,
                                     BigDecimal cantidad,
                                     BigDecimal stockAnterior,
                                     BigDecimal stockNuevo,
                                     String motivo,
                                     LocalDateTime fechaHora) {
        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setInventarioSucursal(inventario);
        movimiento.setUsuario(usuario);
        movimiento.setTipoMovimiento(TipoMovimientoInventario.ENTRADA_COMPRA);
        movimiento.setCantidad(cantidad);
        movimiento.setStockAnterior(stockAnterior);
        movimiento.setStockNuevo(stockNuevo);
        movimiento.setMotivo(motivo);
        movimiento.setFechaHora(fechaHora);
        movimientoInventarioRepository.save(movimiento);
    }

    private String agregarObservacion(String actual, String nueva, LocalDateTime ahora) {
        if (nueva == null || nueva.isBlank()) {
            return actual;
        }
        String texto = "[" + ahora.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + "] " + nueva.trim();
        return actual == null || actual.isBlank() ? texto : actual + "\n" + texto;
    }
}
