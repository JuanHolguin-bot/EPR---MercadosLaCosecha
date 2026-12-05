package com.lacosecha.erp.service;

import com.lacosecha.erp.dto.inventario.AjusteInventarioRequest;
import com.lacosecha.erp.dto.inventario.AlertaInventarioResponse;
import com.lacosecha.erp.dto.inventario.InventarioSucursalRequest;
import com.lacosecha.erp.dto.inventario.InventarioSucursalResponse;
import com.lacosecha.erp.dto.inventario.MovimientoInventarioResponse;
import com.lacosecha.erp.exception.BusinessException;
import com.lacosecha.erp.exception.ResourceNotFoundException;
import com.lacosecha.erp.model.entity.InventarioSucursal;
import com.lacosecha.erp.model.entity.MovimientoInventario;
import com.lacosecha.erp.model.entity.Producto;
import com.lacosecha.erp.model.entity.Sucursal;
import com.lacosecha.erp.model.entity.Usuario;
import com.lacosecha.erp.model.enums.RolUsuario;
import com.lacosecha.erp.model.enums.TipoMovimientoInventario;
import com.lacosecha.erp.repository.InventarioSucursalRepository;
import com.lacosecha.erp.repository.MovimientoInventarioRepository;
import com.lacosecha.erp.repository.ProductoRepository;
import com.lacosecha.erp.repository.SucursalRepository;
import com.lacosecha.erp.repository.UsuarioRepository;
import com.lacosecha.erp.security.CustomUserDetails;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class InventarioService {

    private static final int LIMITE_MOVIMIENTOS_DEFAULT = 500;
    private static final int LIMITE_MOVIMIENTOS_MAX = 1000;

    private final InventarioSucursalRepository inventarioSucursalRepository;
    private final MovimientoInventarioRepository movimientoInventarioRepository;
    private final SucursalRepository sucursalRepository;
    private final ProductoRepository productoRepository;
    private final UsuarioRepository usuarioRepository;

    public InventarioService(InventarioSucursalRepository inventarioSucursalRepository,
                             MovimientoInventarioRepository movimientoInventarioRepository,
                             SucursalRepository sucursalRepository,
                             ProductoRepository productoRepository,
                             UsuarioRepository usuarioRepository) {
        this.inventarioSucursalRepository = inventarioSucursalRepository;
        this.movimientoInventarioRepository = movimientoInventarioRepository;
        this.sucursalRepository = sucursalRepository;
        this.productoRepository = productoRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<InventarioSucursalResponse> listar(CustomUserDetails actor, Long sucursalIdFiltro, Long categoriaIdFiltro) {
        Long sucursalEfectiva = resolverSucursalFiltro(actor, sucursalIdFiltro);
        return buscarInventarios(sucursalEfectiva, categoriaIdFiltro).stream()
                .map(InventarioSucursalResponse::fromEntity)
                .toList();
    }

    public InventarioSucursalResponse configurarParametros(InventarioSucursalRequest request, CustomUserDetails actor) {
        Long sucursalId = resolverSucursalParaEscritura(actor, request.sucursalId());
        if (request.stockMaximo().compareTo(request.stockMinimo()) < 0) {
            throw new BusinessException("El stock máximo no puede ser menor que el stock mínimo");
        }

        Sucursal sucursal = sucursalRepository.findById(sucursalId)
                .orElseThrow(() -> new ResourceNotFoundException("Sucursal no encontrada"));
        Producto producto = productoRepository.findById(request.productoId())
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));

        InventarioSucursal inventario = inventarioSucursalRepository
                .findBySucursalIdAndProductoId(sucursalId, request.productoId())
                .orElseGet(() -> {
                    InventarioSucursal nuevo = new InventarioSucursal();
                    nuevo.setSucursal(sucursal);
                    nuevo.setProducto(producto);
                    nuevo.setStockActual(request.stockActual() != null ? request.stockActual() : BigDecimal.ZERO);
                    nuevo.setCostoPromedio(request.costoPromedio() != null ? request.costoPromedio() : BigDecimal.ZERO);
                    return nuevo;
                });

        inventario.setStockMinimo(request.stockMinimo());
        inventario.setStockMaximo(request.stockMaximo());
        if (request.costoPromedio() != null) {
            inventario.setCostoPromedio(request.costoPromedio());
        }

        return InventarioSucursalResponse.fromEntity(inventarioSucursalRepository.save(inventario));
    }

    public MovimientoInventarioResponse registrarAjuste(AjusteInventarioRequest request, CustomUserDetails actor) {
        InventarioSucursal inventario = inventarioSucursalRepository.findById(request.inventarioSucursalId())
                .orElseThrow(() -> new ResourceNotFoundException("Inventario de sucursal no encontrado"));

        if (actor.getRol() != RolUsuario.JEFE_SUCURSAL) {
            throw new BusinessException("Solo un Jefe de Sucursal puede realizar ajustes físicos de inventario", HttpStatus.FORBIDDEN);
        }
        if (actor.getSucursalId() == null || !actor.getSucursalId().equals(inventario.getSucursal().getId())) {
            throw new BusinessException("No puedes ajustar el inventario de otra sucursal", HttpStatus.FORBIDDEN);
        }

        TipoMovimientoInventario tipo = request.tipoMovimiento();
        if (tipo != TipoMovimientoInventario.MERMA
                && tipo != TipoMovimientoInventario.VENCIMIENTO
                && tipo != TipoMovimientoInventario.AJUSTE_CONTEO) {
            throw new BusinessException("Tipo de movimiento inválido para ajuste manual (use MERMA, VENCIMIENTO o AJUSTE_CONTEO)");
        }

        BigDecimal stockAnterior = inventario.getStockActual();
        BigDecimal stockNuevo;
        BigDecimal cantidadMovimiento;

        if (tipo == TipoMovimientoInventario.AJUSTE_CONTEO) {
            stockNuevo = request.cantidad();
            cantidadMovimiento = stockNuevo.subtract(stockAnterior).abs();
        } else {
            if (request.cantidad().compareTo(BigDecimal.ZERO) <= 0) {
                throw new BusinessException("La cantidad a descontar debe ser mayor a cero");
            }
            stockNuevo = stockAnterior.subtract(request.cantidad());
            if (stockNuevo.compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException("El ajuste dejaría el stock en negativo");
            }
            cantidadMovimiento = request.cantidad();
        }

        Usuario usuario = usuarioRepository.findById(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario autenticado no encontrado"));

        inventario.setStockActual(stockNuevo);
        inventarioSucursalRepository.save(inventario);

        MovimientoInventario movimiento = new MovimientoInventario();
        movimiento.setInventarioSucursal(inventario);
        movimiento.setUsuario(usuario);
        movimiento.setTipoMovimiento(tipo);
        movimiento.setCantidad(cantidadMovimiento);
        movimiento.setStockAnterior(stockAnterior);
        movimiento.setStockNuevo(stockNuevo);
        movimiento.setMotivo(request.motivo().trim());
        movimiento.setFechaHora(LocalDateTime.now());

        return MovimientoInventarioResponse.fromEntity(movimientoInventarioRepository.save(movimiento));
    }

    @Transactional(readOnly = true)
    public List<MovimientoInventarioResponse> listarMovimientos(CustomUserDetails actor, Long sucursalIdFiltro,
                                                                Long inventarioSucursalId, String q, Integer limite) {
        Long sucursalEfectiva = null;
        if (inventarioSucursalId != null) {
            InventarioSucursal inv = inventarioSucursalRepository.findById(inventarioSucursalId)
                    .orElseThrow(() -> new ResourceNotFoundException("Inventario de sucursal no encontrado"));
            if (actor.getRol() == RolUsuario.JEFE_SUCURSAL && !inv.getSucursal().getId().equals(actor.getSucursalId())) {
                throw new BusinessException("No puedes consultar movimientos de otra sucursal", HttpStatus.FORBIDDEN);
            }
        } else {
            sucursalEfectiva = resolverSucursalFiltro(actor, sucursalIdFiltro);
        }

        return movimientoInventarioRepository.buscarHistorial(
                        sucursalEfectiva,
                        inventarioSucursalId,
                        patronBusqueda(q),
                        PageRequest.of(0, normalizarLimite(limite)))
                .stream()
                .map(MovimientoInventarioResponse::fromEntity)
                .toList();
    }

    private int normalizarLimite(Integer limite) {
        if (limite == null || limite <= 0) {
            return LIMITE_MOVIMIENTOS_DEFAULT;
        }
        return Math.min(limite, LIMITE_MOVIMIENTOS_MAX);
    }

    private String patronBusqueda(String q) {
        if (q == null || q.trim().isEmpty()) {
            return "%";
        }
        return "%" + q.trim().toLowerCase() + "%";
    }

    @Transactional(readOnly = true)
    public List<AlertaInventarioResponse> listarAlertas(CustomUserDetails actor, Long sucursalIdFiltro, Long categoriaIdFiltro, int diasSinMovimiento) {
        int umbralDias = Math.max(1, diasSinMovimiento);
        Long sucursalEfectiva = resolverSucursalFiltro(actor, sucursalIdFiltro);
        LocalDateTime ahora = LocalDateTime.now();
        LocalDateTime fechaLimite = ahora.minusDays(umbralDias);

        List<InventarioSucursal> inventarios = buscarInventarios(sucursalEfectiva, categoriaIdFiltro);
        List<AlertaInventarioResponse> alertas = new ArrayList<>();

        for (InventarioSucursal inv : inventarios) {
            if (inv.getStockActual().compareTo(inv.getStockMinimo()) <= 0) {
                alertas.add(construirAlerta(inv, "STOCK_MINIMO", ahora));
            }
            if (inv.getStockMaximo().compareTo(BigDecimal.ZERO) > 0
                    && inv.getStockActual().compareTo(inv.getStockMaximo()) > 0) {
                alertas.add(construirAlerta(inv, "SOBRESTOCK", ahora));
            }
            if (inv.getStockActual().compareTo(BigDecimal.ZERO) > 0
                    && inv.getFechaUltimaVenta() != null
                    && inv.getFechaUltimaVenta().isBefore(fechaLimite)) {
                alertas.add(construirAlerta(inv, "BAJA_ROTACION", ahora));
            }
        }
        return alertas;
    }

    private AlertaInventarioResponse construirAlerta(InventarioSucursal inv, String tipoAlerta, LocalDateTime ahora) {
        BigDecimal valorInmovilizado = inv.getStockActual()
                .multiply(inv.getCostoPromedio())
                .setScale(2, RoundingMode.HALF_UP);
        Long dias = inv.getFechaUltimaVenta() != null
                ? Duration.between(inv.getFechaUltimaVenta(), ahora).toDays()
                : null;

        return new AlertaInventarioResponse(
                inv.getId(),
                inv.getSucursal().getId(),
                inv.getSucursal().getNombre(),
                inv.getProducto().getId(),
                inv.getProducto().getNombre(),
                inv.getProducto().getCategoria().getNombre(),
                inv.getProducto().getUnidadMedida(),
                tipoAlerta,
                inv.getStockActual(),
                inv.getStockMinimo(),
                inv.getStockMaximo(),
                inv.getCostoPromedio(),
                valorInmovilizado,
                inv.getFechaUltimaVenta(),
                dias
        );
    }

    private List<InventarioSucursal> buscarInventarios(Long sucursalId, Long categoriaId) {
        if (sucursalId != null && categoriaId != null) {
            return inventarioSucursalRepository.findBySucursalIdAndProductoCategoriaId(sucursalId, categoriaId);
        }
        if (sucursalId != null) {
            return inventarioSucursalRepository.findBySucursalId(sucursalId);
        }
        if (categoriaId != null) {
            return inventarioSucursalRepository.findByProductoCategoriaId(categoriaId);
        }
        return inventarioSucursalRepository.findAllByOrderBySucursalNombreAscProductoNombreAsc();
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

    private Long resolverSucursalParaEscritura(CustomUserDetails actor, Long sucursalIdRequest) {
        if (actor.getRol() == RolUsuario.JEFE_SUCURSAL) {
            if (actor.getSucursalId() == null) {
                throw new BusinessException("Tu usuario no tiene una sucursal asignada", HttpStatus.FORBIDDEN);
            }
            if (sucursalIdRequest != null && !sucursalIdRequest.equals(actor.getSucursalId())) {
                throw new BusinessException("No puedes configurar inventario de otra sucursal", HttpStatus.FORBIDDEN);
            }
            return actor.getSucursalId();
        }
        if (sucursalIdRequest == null) {
            throw new BusinessException("La sucursal es obligatoria");
        }
        return sucursalIdRequest;
    }
}
