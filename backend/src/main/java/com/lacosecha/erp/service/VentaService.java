package com.lacosecha.erp.service;

import com.lacosecha.erp.config.AppProperties;
import com.lacosecha.erp.dto.ventas.CrearVentaRequest;
import com.lacosecha.erp.dto.ventas.ItemVentaRequest;
import com.lacosecha.erp.dto.ventas.ProductoPosResponse;
import com.lacosecha.erp.dto.ventas.VentaResponse;
import com.lacosecha.erp.dto.ventas.VentaResumenResponse;
import com.lacosecha.erp.exception.BusinessException;
import com.lacosecha.erp.exception.ResourceNotFoundException;
import com.lacosecha.erp.model.entity.Cliente;
import com.lacosecha.erp.model.entity.DetalleVenta;
import com.lacosecha.erp.model.entity.InventarioSucursal;
import com.lacosecha.erp.model.entity.MovimientoInventario;
import com.lacosecha.erp.model.entity.Pago;
import com.lacosecha.erp.model.entity.Producto;
import com.lacosecha.erp.model.entity.SesionCaja;
import com.lacosecha.erp.model.entity.Sucursal;
import com.lacosecha.erp.model.entity.Usuario;
import com.lacosecha.erp.model.entity.Venta;
import com.lacosecha.erp.model.enums.EstadoPago;
import com.lacosecha.erp.model.enums.RolUsuario;
import com.lacosecha.erp.model.enums.TipoMovimientoInventario;
import com.lacosecha.erp.repository.ClienteRepository;
import com.lacosecha.erp.repository.InventarioSucursalRepository;
import com.lacosecha.erp.repository.MovimientoInventarioRepository;
import com.lacosecha.erp.repository.ProductoRepository;
import com.lacosecha.erp.repository.SesionCajaRepository;
import com.lacosecha.erp.repository.SucursalRepository;
import com.lacosecha.erp.repository.UsuarioRepository;
import com.lacosecha.erp.repository.VentaRepository;
import com.lacosecha.erp.security.CustomUserDetails;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class VentaService {

    private static final int LIMITE_HISTORIAL = 100;
    private static final int LIMITE_BUSQUEDA_POS = 40;

    private final VentaRepository ventaRepository;
    private final SesionCajaRepository sesionCajaRepository;
    private final SucursalRepository sucursalRepository;
    private final UsuarioRepository usuarioRepository;
    private final ProductoRepository productoRepository;
    private final InventarioSucursalRepository inventarioSucursalRepository;
    private final MovimientoInventarioRepository movimientoInventarioRepository;
    private final ClienteRepository clienteRepository;
    private final AppProperties appProperties;

    public VentaService(VentaRepository ventaRepository,
                        SesionCajaRepository sesionCajaRepository,
                        SucursalRepository sucursalRepository,
                        UsuarioRepository usuarioRepository,
                        ProductoRepository productoRepository,
                        InventarioSucursalRepository inventarioSucursalRepository,
                        MovimientoInventarioRepository movimientoInventarioRepository,
                        ClienteRepository clienteRepository,
                        AppProperties appProperties) {
        this.ventaRepository = ventaRepository;
        this.sesionCajaRepository = sesionCajaRepository;
        this.sucursalRepository = sucursalRepository;
        this.usuarioRepository = usuarioRepository;
        this.productoRepository = productoRepository;
        this.inventarioSucursalRepository = inventarioSucursalRepository;
        this.movimientoInventarioRepository = movimientoInventarioRepository;
        this.clienteRepository = clienteRepository;
        this.appProperties = appProperties;
    }

    // ------------------------------------------------------------------
    // Consultas
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<VentaResumenResponse> listar(CustomUserDetails actor,
                                             Long sucursalId,
                                             LocalDate desde,
                                             LocalDate hasta,
                                             String q) {
        Long cajeroId = actor.getRol() == RolUsuario.CAJERO ? actor.getId() : null;
        Long sucursalEfectiva = actor.getRol() == RolUsuario.CAJERO
                ? null
                : resolverSucursalLectura(actor, sucursalId);

        LocalDateTime inicio = desde != null ? desde.atStartOfDay() : LocalDateTime.of(1970, 1, 1, 0, 0);
        LocalDateTime fin = hasta != null ? hasta.atTime(23, 59, 59) : LocalDateTime.of(9999, 12, 31, 23, 59, 59);
        String patron = patronBusqueda(q);

        List<Venta> ventas = ventaRepository.buscarHistorial(
                sucursalEfectiva,
                cajeroId,
                inicio,
                fin,
                patron,
                PageRequest.of(0, LIMITE_HISTORIAL));

        return ventas.stream()
                .map(venta -> VentaResumenResponse.fromEntity(venta, metodoPagoPrincipal(venta)))
                .toList();
    }

    @Transactional(readOnly = true)
    public VentaResponse obtener(Long id, CustomUserDetails actor) {
        Venta venta = ventaRepository.findDetalleById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada"));

        if (actor.getRol() == RolUsuario.CAJERO
                && !venta.getUsuarioCajero().getId().equals(actor.getId())) {
            throw new BusinessException("No puedes consultar ventas de otro cajero", HttpStatus.FORBIDDEN);
        }
        if (actor.getRol() == RolUsuario.JEFE_SUCURSAL
                && !venta.getSucursal().getId().equals(actor.getSucursalId())) {
            throw new BusinessException("No puedes consultar ventas de otra sucursal", HttpStatus.FORBIDDEN);
        }
        return VentaResponse.fromEntity(venta);
    }

    @Transactional(readOnly = true)
    public List<ProductoPosResponse> buscarProductosPos(CustomUserDetails actor, String q) {
        validarCajero(actor);
        BigDecimal iva = appProperties.getVentas().getIvaPorcentaje();

        List<InventarioSucursal> inventarios = inventarioSucursalRepository.findBySucursalId(actor.getSucursalId());
        String texto = q != null ? q.trim().toLowerCase() : "";
        Long idBuscado = texto.matches("\\d+") ? Long.valueOf(texto) : null;

        return inventarios.stream()
                .filter(inv -> coincide(inv.getProducto(), texto, idBuscado))
                .sorted(Comparator.comparing(inv -> inv.getProducto().getNombre()))
                .limit(LIMITE_BUSQUEDA_POS)
                .map(inv -> new ProductoPosResponse(
                        inv.getProducto().getId(),
                        inv.getProducto().getNombre(),
                        inv.getProducto().getCategoria().getNombre(),
                        inv.getProducto().getUnidadMedida(),
                        inv.getProducto().getPrecioVenta(),
                        inv.getStockActual(),
                        iva,
                        inv.getStockActual().compareTo(BigDecimal.ZERO) > 0))
                .toList();
    }

    private boolean coincide(Producto producto, String texto, Long idBuscado) {
        if (texto.isEmpty()) {
            return true;
        }
        if (idBuscado != null && producto.getId().equals(idBuscado)) {
            return true;
        }
        return producto.getNombre().toLowerCase().contains(texto);
    }

    // ------------------------------------------------------------------
    // Registro de la venta
    // ------------------------------------------------------------------

    public VentaResponse crear(CrearVentaRequest request, CustomUserDetails actor) {
        validarCajero(actor);

        SesionCaja sesion = sesionCajaRepository
                .findByUsuarioCajeroIdAndFechaCierreIsNull(actor.getId())
                .orElseThrow(() -> new BusinessException("Debe abrir una sesión de caja antes de registrar ventas"));

        Usuario cajero = usuarioRepository.findById(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));

        Map<Long, BigDecimal> cantidades = fusionarItems(request.items());
        if (cantidades.isEmpty()) {
            throw new BusinessException("La venta debe incluir al menos un producto");
        }

        BigDecimal iva = appProperties.getVentas().getIvaPorcentaje();
        LocalDateTime ahora = LocalDateTime.now();
        Cliente cliente = request.clienteId() != null
                ? clienteRepository.findById(request.clienteId())
                        .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado"))
                : null;

        // Bloquea la sucursal para serializar la generación del consecutivo.
        Sucursal sucursal = sucursalRepository.findByIdForUpdate(actor.getSucursalId())
                .orElseThrow(() -> new ResourceNotFoundException("Sucursal no encontrada"));

        Venta venta = new Venta();
        venta.setSucursal(sucursal);
        venta.setSesionCaja(sesion);
        venta.setUsuarioCajero(cajero);
        venta.setCliente(cliente);
        venta.setFechaHora(ahora);

        List<DescuentoStock> descuentos = new ArrayList<>();
        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal totalImpuestos = BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;

        for (Map.Entry<Long, BigDecimal> entry : cantidades.entrySet()) {
            Producto producto = productoRepository.findById(entry.getKey())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Producto no encontrado con id " + entry.getKey()));

            BigDecimal cantidad = entry.getValue().setScale(3, RoundingMode.HALF_UP);
            InventarioSucursal inventario = inventarioSucursalRepository
                    .findForUpdate(sucursal.getId(), producto.getId())
                    .orElseThrow(() -> new BusinessException(
                            "El producto " + producto.getNombre() + " no tiene inventario en tu sucursal"));

            if (inventario.getStockActual().compareTo(cantidad) < 0) {
                throw new BusinessException("Stock insuficiente de " + producto.getNombre()
                        + ": disponible " + inventario.getStockActual().toPlainString()
                        + ", solicitado " + cantidad.toPlainString());
            }

            VentaCalculos.LineaCalculada linea = VentaCalculos.calcularLinea(
                    cantidad, producto.getPrecioVenta(), iva);

            DetalleVenta detalle = new DetalleVenta();
            detalle.setVenta(venta);
            detalle.setProducto(producto);
            detalle.setCantidad(cantidad);
            detalle.setPrecioUnitario(producto.getPrecioVenta());
            detalle.setPorcentajeImpuesto(iva);
            detalle.setSubtotal(linea.total());
            venta.getDetalles().add(detalle);

            subtotal = subtotal.add(linea.base());
            totalImpuestos = totalImpuestos.add(linea.impuesto());
            total = total.add(linea.total());

            descuentos.add(new DescuentoStock(inventario, cantidad));
        }

        venta.setSubtotal(VentaCalculos.redondear(subtotal));
        venta.setTotalImpuestos(VentaCalculos.redondear(totalImpuestos));
        venta.setTotal(VentaCalculos.redondear(total));

        Pago pago = new Pago();
        pago.setVenta(venta);
        pago.setMetodoPago(request.metodoPago());
        pago.setMonto(venta.getTotal());
        pago.setEstado(EstadoPago.APROBADO);
        pago.setReferenciaPasarela(limpiar(request.referenciaPasarela()));
        venta.getPagos().add(pago);

        venta.setNumeroFactura(siguienteNumeroFactura(sucursal.getId()));

        Venta guardada = ventaRepository.saveAndFlush(venta);

        aplicarDescuentosStock(descuentos, cajero, ahora, guardada.getNumeroFactura());
        actualizarFechaPrimerVenta(cliente, ahora);

        return VentaResponse.fromEntity(guardada);
    }

    private String siguienteNumeroFactura(Long sucursalId) {
        String ultimo = ventaRepository.findTopBySucursalIdOrderByIdDesc(sucursalId)
                .map(Venta::getNumeroFactura)
                .orElse(null);
        int secuencial = VentaCalculos.siguienteSecuencial(
                ultimo, ventaRepository.countBySucursalId(sucursalId));
        return VentaCalculos.formatearNumeroFactura(sucursalId, secuencial);
    }

    private void aplicarDescuentosStock(List<DescuentoStock> descuentos,
                                        Usuario cajero,
                                        LocalDateTime ahora,
                                        String numeroFactura) {
        for (DescuentoStock descuento : descuentos) {
            InventarioSucursal inventario = descuento.inventario();
            BigDecimal stockAnterior = inventario.getStockActual();
            BigDecimal stockNuevo = stockAnterior.subtract(descuento.cantidad());

            inventario.setStockActual(stockNuevo);
            inventario.setFechaUltimaVenta(ahora);
            inventarioSucursalRepository.save(inventario);

            MovimientoInventario movimiento = new MovimientoInventario();
            movimiento.setInventarioSucursal(inventario);
            movimiento.setUsuario(cajero);
            movimiento.setTipoMovimiento(TipoMovimientoInventario.SALIDA_VENTA);
            movimiento.setCantidad(descuento.cantidad());
            movimiento.setStockAnterior(stockAnterior);
            movimiento.setStockNuevo(stockNuevo);
            movimiento.setMotivo("Venta " + numeroFactura);
            movimiento.setFechaHora(ahora);
            movimientoInventarioRepository.save(movimiento);
        }
    }

    private void actualizarFechaPrimerVenta(Cliente cliente, LocalDateTime ahora) {
        if (cliente != null && cliente.getFechaPrimerVenta() == null) {
            cliente.setFechaPrimerVenta(ahora.toLocalDate());
            clienteRepository.save(cliente);
        }
    }

    private Map<Long, BigDecimal> fusionarItems(List<ItemVentaRequest> items) {
        Map<Long, BigDecimal> cantidades = new LinkedHashMap<>();
        for (ItemVentaRequest item : items) {
            if (item.cantidad() == null || item.cantidad().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException("La cantidad debe ser mayor a cero");
            }
            cantidades.merge(item.productoId(), item.cantidad(), BigDecimal::add);
        }
        return cantidades;
    }

    private String metodoPagoPrincipal(Venta venta) {
        return venta.getPagos().stream()
                .findFirst()
                .map(pago -> pago.getMetodoPago().name())
                .orElse(null);
    }

    // ------------------------------------------------------------------
    // Utilidades de alcance
    // ------------------------------------------------------------------

    private String patronBusqueda(String q) {
        if (q == null || q.trim().isEmpty()) {
            return "%";
        }
        return "%" + q.trim().toLowerCase() + "%";
    }

    private Long resolverSucursalLectura(CustomUserDetails actor, Long sucursalIdFiltro) {
        if (actor.getRol() == RolUsuario.JEFE_SUCURSAL) {
            if (actor.getSucursalId() == null) {
                throw new BusinessException("Tu usuario no tiene una sucursal asignada", HttpStatus.FORBIDDEN);
            }
            if (sucursalIdFiltro != null && !sucursalIdFiltro.equals(actor.getSucursalId())) {
                throw new BusinessException("No puedes consultar ventas de otra sucursal", HttpStatus.FORBIDDEN);
            }
            return actor.getSucursalId();
        }
        if (actor.getRol() == RolUsuario.CAJERO) {
            throw new BusinessException("Acceso denegado", HttpStatus.FORBIDDEN);
        }
        return sucursalIdFiltro;
    }

    private void validarCajero(CustomUserDetails actor) {
        if (actor.getRol() != RolUsuario.CAJERO) {
            throw new BusinessException("Solo un cajero puede operar el punto de venta", HttpStatus.FORBIDDEN);
        }
        if (actor.getSucursalId() == null) {
            throw new BusinessException("El cajero no tiene una sucursal asignada", HttpStatus.FORBIDDEN);
        }
    }

    private String limpiar(String valor) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        return limpio.isEmpty() ? null : limpio;
    }

    private record DescuentoStock(InventarioSucursal inventario, BigDecimal cantidad) {
    }
}
