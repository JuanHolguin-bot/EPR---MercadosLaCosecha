package com.lacosecha.erp.service;

import com.lacosecha.erp.dto.inventario.CrearTrasladoRequest;
import com.lacosecha.erp.dto.inventario.RecibirTrasladoRequest;
import com.lacosecha.erp.dto.inventario.TrasladoResponse;
import com.lacosecha.erp.exception.BusinessException;
import com.lacosecha.erp.exception.ResourceNotFoundException;
import com.lacosecha.erp.model.entity.DetalleTraslado;
import com.lacosecha.erp.model.entity.InventarioSucursal;
import com.lacosecha.erp.model.entity.MovimientoInventario;
import com.lacosecha.erp.model.entity.Producto;
import com.lacosecha.erp.model.entity.Sucursal;
import com.lacosecha.erp.model.entity.TrasladoSucursal;
import com.lacosecha.erp.model.entity.Usuario;
import com.lacosecha.erp.model.enums.EstadoTraslado;
import com.lacosecha.erp.model.enums.RolUsuario;
import com.lacosecha.erp.model.enums.TipoMovimientoInventario;
import com.lacosecha.erp.repository.InventarioSucursalRepository;
import com.lacosecha.erp.repository.MovimientoInventarioRepository;
import com.lacosecha.erp.repository.ProductoRepository;
import com.lacosecha.erp.repository.SucursalRepository;
import com.lacosecha.erp.repository.TrasladoSucursalRepository;
import com.lacosecha.erp.repository.UsuarioRepository;
import com.lacosecha.erp.security.CustomUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class TrasladoService {

    private final TrasladoSucursalRepository trasladoRepository;
    private final SucursalRepository sucursalRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;
    private final InventarioSucursalRepository inventarioSucursalRepository;
    private final MovimientoInventarioRepository movimientoInventarioRepository;

    public TrasladoService(TrasladoSucursalRepository trasladoRepository,
                           SucursalRepository sucursalRepository,
                           ProductoRepository productoRepository,
                           UsuarioRepository usuarioRepository,
                           InventarioSucursalRepository inventarioSucursalRepository,
                           MovimientoInventarioRepository movimientoInventarioRepository) {
        this.trasladoRepository = trasladoRepository;
        this.sucursalRepository = sucursalRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
        this.inventarioSucursalRepository = inventarioSucursalRepository;
        this.movimientoInventarioRepository = movimientoInventarioRepository;
    }

    @Transactional(readOnly = true)
    public List<TrasladoResponse> listar(CustomUserDetails actor, EstadoTraslado estado) {
        List<TrasladoSucursal> traslados;
        if (actor.getRol() == RolUsuario.JEFE_SUCURSAL) {
            if (actor.getSucursalId() == null) {
                throw new BusinessException("Tu usuario no tiene una sucursal asignada", HttpStatus.FORBIDDEN);
            }
            traslados = trasladoRepository
                    .findBySucursalOrigenIdOrSucursalDestinoIdOrderByFechaSolicitudDesc(actor.getSucursalId(), actor.getSucursalId())
                    .stream()
                    .filter(t -> estado == null || t.getEstado() == estado)
                    .toList();
        } else {
            traslados = estado != null
                    ? trasladoRepository.findByEstadoOrderByFechaSolicitudDesc(estado)
                    : trasladoRepository.findAllByOrderByFechaSolicitudDesc();
        }
        return traslados.stream().map(TrasladoResponse::fromEntity).toList();
    }

    public TrasladoResponse solicitar(CrearTrasladoRequest request, CustomUserDetails actor) {
        if (actor.getRol() != RolUsuario.JEFE_SUCURSAL) {
            throw new BusinessException("Solo un Jefe de Sucursal puede solicitar traslados", HttpStatus.FORBIDDEN);
        }
        if (actor.getSucursalId() == null) {
            throw new BusinessException("Tu usuario no tiene una sucursal asignada", HttpStatus.FORBIDDEN);
        }

        Long sucursalDestinoId = actor.getSucursalId();
        if (request.sucursalDestinoId() != null && !request.sucursalDestinoId().equals(sucursalDestinoId)) {
            throw new BusinessException("Solo puedes solicitar traslados hacia tu propia sucursal", HttpStatus.FORBIDDEN);
        }
        if (request.sucursalOrigenId().equals(sucursalDestinoId)) {
            throw new BusinessException("La sucursal de origen y destino no pueden ser la misma");
        }

        Sucursal origen = sucursalRepository.findById(request.sucursalOrigenId())
                .orElseThrow(() -> new ResourceNotFoundException("Sucursal de origen no encontrada"));
        Sucursal destino = sucursalRepository.findById(sucursalDestinoId)
                .orElseThrow(() -> new ResourceNotFoundException("Sucursal de destino no encontrada"));
        Usuario solicita = usuarioRepository.findById(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado"));

        TrasladoSucursal traslado = new TrasladoSucursal();
        traslado.setSucursalOrigen(origen);
        traslado.setSucursalDestino(destino);
        traslado.setUsuarioSolicita(solicita);
        traslado.setFechaSolicitud(LocalDateTime.now());
        traslado.setEstado(EstadoTraslado.SOLICITADO);

        Set<Long> productosVistos = new HashSet<>();
        for (CrearTrasladoRequest.ItemTrasladoRequest item : request.detalles()) {
            if (!productosVistos.add(item.productoId())) {
                throw new BusinessException("No puedes repetir el mismo producto en el traslado");
            }
            Producto producto = productoRepository.findById(item.productoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado: " + item.productoId()));

            DetalleTraslado detalle = new DetalleTraslado();
            detalle.setTraslado(traslado);
            detalle.setProducto(producto);
            detalle.setCantidadSolicitada(item.cantidadSolicitada());
            detalle.setCantidadRecibida(BigDecimal.ZERO);
            traslado.getDetalles().add(detalle);
        }

        return TrasladoResponse.fromEntity(trasladoRepository.save(traslado));
    }

    public TrasladoResponse autorizar(Long id, CustomUserDetails actor) {
        TrasladoSucursal traslado = obtenerTrasladoConDetalles(id);
        validarEstado(traslado, EstadoTraslado.SOLICITADO, "Solo se pueden autorizar traslados en estado SOLICITADO");

        for (DetalleTraslado detalle : traslado.getDetalles()) {
            InventarioSucursal invOrigen = inventarioSucursalRepository
                    .findBySucursalIdAndProductoId(traslado.getSucursalOrigen().getId(), detalle.getProducto().getId())
                    .orElseThrow(() -> new BusinessException(
                            "La sucursal origen no tiene inventario registrado para " + detalle.getProducto().getNombre()));
            if (invOrigen.getStockActual().compareTo(detalle.getCantidadSolicitada()) < 0) {
                throw new BusinessException(
                        "Stock insuficiente en sucursal origen para " + detalle.getProducto().getNombre());
            }
        }

        Usuario autoriza = usuarioRepository.findById(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado"));

        traslado.setUsuarioAutoriza(autoriza);
        traslado.setEstado(EstadoTraslado.AUTORIZADO);

        return TrasladoResponse.fromEntity(trasladoRepository.save(traslado));
    }

    public TrasladoResponse rechazar(Long id, CustomUserDetails actor) {
        TrasladoSucursal traslado = obtenerTrasladoConDetalles(id);
        validarEstado(traslado, EstadoTraslado.SOLICITADO, "Solo se pueden rechazar traslados en estado SOLICITADO");

        Usuario autoriza = usuarioRepository.findById(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado"));

        traslado.setUsuarioAutoriza(autoriza);
        traslado.setEstado(EstadoTraslado.RECHAZADO);

        return TrasladoResponse.fromEntity(trasladoRepository.save(traslado));
    }

    public TrasladoResponse despachar(Long id, CustomUserDetails actor) {
        TrasladoSucursal traslado = obtenerTrasladoConDetalles(id);
        validarEstado(traslado, EstadoTraslado.AUTORIZADO, "Solo se pueden despachar traslados en estado AUTORIZADO");

        if (actor.getSucursalId() == null || !actor.getSucursalId().equals(traslado.getSucursalOrigen().getId())) {
            throw new BusinessException("Solo el Jefe de la sucursal origen puede despachar este traslado", HttpStatus.FORBIDDEN);
        }

        Usuario usuario = usuarioRepository.findById(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado"));
        LocalDateTime ahora = LocalDateTime.now();

        for (DetalleTraslado detalle : traslado.getDetalles()) {
            InventarioSucursal invOrigen = inventarioSucursalRepository
                    .findBySucursalIdAndProductoId(traslado.getSucursalOrigen().getId(), detalle.getProducto().getId())
                    .orElseThrow(() -> new BusinessException(
                            "La sucursal origen no tiene inventario para " + detalle.getProducto().getNombre()));

            BigDecimal stockAnterior = invOrigen.getStockActual();
            BigDecimal cantidad = detalle.getCantidadSolicitada();
            if (stockAnterior.compareTo(cantidad) < 0) {
                throw new BusinessException(
                        "Stock insuficiente en sucursal origen para despachar " + detalle.getProducto().getNombre());
            }

            BigDecimal stockNuevo = stockAnterior.subtract(cantidad);
            invOrigen.setStockActual(stockNuevo);
            inventarioSucursalRepository.save(invOrigen);

            registrarMovimiento(
                    invOrigen,
                    usuario,
                    TipoMovimientoInventario.TRASLADO_SALIDA,
                    cantidad,
                    stockAnterior,
                    stockNuevo,
                    "Salida por traslado #" + traslado.getId() + " hacia " + traslado.getSucursalDestino().getNombre(),
                    ahora
            );
        }

        traslado.setEstado(EstadoTraslado.EN_TRANSITO);
        return TrasladoResponse.fromEntity(trasladoRepository.save(traslado));
    }

    public TrasladoResponse recibir(Long id, RecibirTrasladoRequest request, CustomUserDetails actor) {
        TrasladoSucursal traslado = obtenerTrasladoConDetalles(id);
        validarEstado(traslado, EstadoTraslado.EN_TRANSITO, "Solo se pueden recibir traslados en estado EN_TRANSITO");

        if (actor.getSucursalId() == null || !actor.getSucursalId().equals(traslado.getSucursalDestino().getId())) {
            throw new BusinessException("Solo el Jefe de la sucursal destino puede confirmar la recepción", HttpStatus.FORBIDDEN);
        }

        Map<Long, RecibirTrasladoRequest.ItemRecibidoRequest> recibidosPorDetalle = request.detalles().stream()
                .collect(Collectors.toMap(
                        RecibirTrasladoRequest.ItemRecibidoRequest::detalleId,
                        Function.identity(),
                        (a, b) -> {
                            throw new BusinessException("Hay detalles duplicados en la recepción");
                        }
                ));

        Usuario usuario = usuarioRepository.findById(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado"));
        LocalDateTime ahora = LocalDateTime.now();

        for (DetalleTraslado detalle : traslado.getDetalles()) {
            RecibirTrasladoRequest.ItemRecibidoRequest item = recibidosPorDetalle.get(detalle.getId());
            if (item == null) {
                throw new BusinessException("Falta confirmar la cantidad recibida para " + detalle.getProducto().getNombre());
            }
            if (item.cantidadRecibida().compareTo(detalle.getCantidadSolicitada()) > 0) {
                throw new BusinessException(
                        "La cantidad recibida no puede superar la solicitada para " + detalle.getProducto().getNombre());
            }

            detalle.setCantidadRecibida(item.cantidadRecibida());

            if (item.cantidadRecibida().compareTo(BigDecimal.ZERO) > 0) {
                InventarioSucursal invDestino = inventarioSucursalRepository
                        .findBySucursalIdAndProductoId(traslado.getSucursalDestino().getId(), detalle.getProducto().getId())
                        .orElseGet(() -> crearInventarioDestinoInicial(traslado, detalle));

                BigDecimal stockAnterior = invDestino.getStockActual();
                BigDecimal stockNuevo = stockAnterior.add(item.cantidadRecibida());
                invDestino.setStockActual(stockNuevo);
                inventarioSucursalRepository.save(invDestino);

                registrarMovimiento(
                        invDestino,
                        usuario,
                        TipoMovimientoInventario.TRASLADO_ENTRADA,
                        item.cantidadRecibida(),
                        stockAnterior,
                        stockNuevo,
                        "Entrada por traslado #" + traslado.getId() + " desde " + traslado.getSucursalOrigen().getNombre(),
                        ahora
                );
            }
        }

        traslado.setFechaRecepcion(ahora);
        traslado.setEstado(EstadoTraslado.RECIBIDO);
        return TrasladoResponse.fromEntity(trasladoRepository.save(traslado));
    }

    private InventarioSucursal crearInventarioDestinoInicial(TrasladoSucursal traslado, DetalleTraslado detalle) {
        BigDecimal costoOrigen = inventarioSucursalRepository
                .findBySucursalIdAndProductoId(traslado.getSucursalOrigen().getId(), detalle.getProducto().getId())
                .map(InventarioSucursal::getCostoPromedio)
                .orElse(BigDecimal.ZERO);

        InventarioSucursal nuevo = new InventarioSucursal();
        nuevo.setSucursal(traslado.getSucursalDestino());
        nuevo.setProducto(detalle.getProducto());
        nuevo.setStockActual(BigDecimal.ZERO);
        nuevo.setStockMinimo(BigDecimal.ZERO);
        nuevo.setStockMaximo(BigDecimal.ZERO);
        nuevo.setCostoPromedio(costoOrigen);
        return nuevo;
    }

    private void registrarMovimiento(InventarioSucursal inv,
                                     Usuario usuario,
                                     TipoMovimientoInventario tipo,
                                     BigDecimal cantidad,
                                     BigDecimal stockAnterior,
                                     BigDecimal stockNuevo,
                                     String motivo,
                                     LocalDateTime fechaHora) {
        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setInventarioSucursal(inv);
        movimiento.setUsuario(usuario);
        movimiento.setTipoMovimiento(tipo);
        movimiento.setCantidad(cantidad);
        movimiento.setStockAnterior(stockAnterior);
        movimiento.setStockNuevo(stockNuevo);
        movimiento.setMotivo(motivo);
        movimiento.setFechaHora(fechaHora);
        movimientoInventarioRepository.save(movimiento);
    }

    private TrasladoSucursal obtenerTrasladoConDetalles(Long id) {
        return trasladoRepository.findWithDetallesById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Traslado no encontrado"));
    }

    private void validarEstado(TrasladoSucursal traslado, EstadoTraslado esperado, String mensaje) {
        if (traslado.getEstado() != esperado) {
            throw new BusinessException(mensaje);
        }
    }
}
