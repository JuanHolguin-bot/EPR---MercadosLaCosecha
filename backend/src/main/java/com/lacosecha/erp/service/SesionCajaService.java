package com.lacosecha.erp.service;

import com.lacosecha.erp.dto.ventas.AbrirSesionCajaRequest;
import com.lacosecha.erp.dto.ventas.CerrarSesionCajaRequest;
import com.lacosecha.erp.dto.ventas.SesionCajaResponse;
import com.lacosecha.erp.exception.BusinessException;
import com.lacosecha.erp.exception.ResourceNotFoundException;
import com.lacosecha.erp.model.entity.Pago;
import com.lacosecha.erp.model.entity.SesionCaja;
import com.lacosecha.erp.model.entity.Sucursal;
import com.lacosecha.erp.model.entity.Usuario;
import com.lacosecha.erp.model.entity.Venta;
import com.lacosecha.erp.model.enums.EstadoPago;
import com.lacosecha.erp.model.enums.MetodoPago;
import com.lacosecha.erp.model.enums.RolUsuario;
import com.lacosecha.erp.repository.PagoRepository;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class SesionCajaService {

    private static final int LIMITE_HISTORIAL = 100;

    private final SesionCajaRepository sesionCajaRepository;
    private final SucursalRepository sucursalRepository;
    private final UsuarioRepository usuarioRepository;
    private final VentaRepository ventaRepository;
    private final PagoRepository pagoRepository;

    public SesionCajaService(SesionCajaRepository sesionCajaRepository,
                             SucursalRepository sucursalRepository,
                             UsuarioRepository usuarioRepository,
                             VentaRepository ventaRepository,
                             PagoRepository pagoRepository) {
        this.sesionCajaRepository = sesionCajaRepository;
        this.sucursalRepository = sucursalRepository;
        this.usuarioRepository = usuarioRepository;
        this.ventaRepository = ventaRepository;
        this.pagoRepository = pagoRepository;
    }

    public SesionCajaResponse abrir(AbrirSesionCajaRequest request, CustomUserDetails actor) {
        validarCajero(actor);
        String numeroCaja = request.numeroCaja().trim();

        if (sesionCajaRepository.findByUsuarioCajeroIdAndFechaCierreIsNull(actor.getId()).isPresent()) {
            throw new BusinessException("Ya tienes una sesión de caja abierta. Debes cerrarla antes de abrir otra.",
                    HttpStatus.CONFLICT);
        }

        if (sesionCajaRepository
                .findBySucursalIdAndNumeroCajaAndFechaCierreIsNull(actor.getSucursalId(), numeroCaja)
                .isPresent()) {
            throw new BusinessException("La caja " + numeroCaja + " ya está abierta en tu sucursal.",
                    HttpStatus.CONFLICT);
        }

        Sucursal sucursal = sucursalRepository.findById(actor.getSucursalId())
                .orElseThrow(() -> new ResourceNotFoundException("Sucursal no encontrada"));
        Usuario cajero = usuarioRepository.findById(actor.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));

        SesionCaja sesion = new SesionCaja();
        sesion.setSucursal(sucursal);
        sesion.setUsuarioCajero(cajero);
        sesion.setNumeroCaja(numeroCaja);
        sesion.setFechaApertura(LocalDateTime.now());
        sesion.setMontoInicial(VentaCalculos.redondear(request.montoInicial()));
        sesion.setEfectivoSistema(BigDecimal.ZERO.setScale(2));
        sesion.setDigitalSistema(BigDecimal.ZERO.setScale(2));

        return SesionCajaResponse.fromEntity(sesionCajaRepository.save(sesion), 0, BigDecimal.ZERO);
    }

    @Transactional(readOnly = true)
    public Optional<SesionCajaResponse> actual(CustomUserDetails actor) {
        validarCajero(actor);
        return sesionCajaRepository.findByUsuarioCajeroIdAndFechaCierreIsNull(actor.getId())
                .map(this::mapearConResumen);
    }

    @Transactional(readOnly = true)
    public List<SesionCajaResponse> listar(CustomUserDetails actor,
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

        return sesionCajaRepository.buscarHistorial(
                        sucursalEfectiva,
                        cajeroId,
                        inicio,
                        fin,
                        patronBusqueda(q),
                        PageRequest.of(0, LIMITE_HISTORIAL))
                .stream()
                .map(this::mapearConResumen)
                .toList();
    }

    @Transactional(readOnly = true)
    public SesionCajaResponse obtener(Long id, CustomUserDetails actor) {
        return mapearConResumen(obtenerConAlcance(id, actor));
    }

    public SesionCajaResponse cerrar(Long id, CerrarSesionCajaRequest request, CustomUserDetails actor) {
        SesionCaja sesion = sesionCajaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sesión de caja no encontrada"));

        if (!sesion.getUsuarioCajero().getId().equals(actor.getId())) {
            throw new BusinessException("Solo el cajero dueño de la sesión puede cerrarla", HttpStatus.FORBIDDEN);
        }
        if (sesion.getFechaCierre() != null) {
            throw new BusinessException("La sesión de caja ya está cerrada");
        }

        List<Pago> pagos = pagoRepository.findByVentaSesionCajaIdAndEstado(id, EstadoPago.APROBADO);
        BigDecimal efectivo = sumarPorMetodo(pagos, MetodoPago.EFECTIVO);
        BigDecimal digital = pagos.stream()
                .filter(pago -> pago.getMetodoPago() != MetodoPago.EFECTIVO)
                .map(Pago::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        VentaCalculos.Cuadre cuadre = VentaCalculos.calcularCuadre(
                sesion.getMontoInicial(), efectivo, digital, request.efectivoDeclarado());

        sesion.setEfectivoSistema(cuadre.efectivoSistema());
        sesion.setDigitalSistema(cuadre.digitalSistema());
        sesion.setEfectivoDeclarado(VentaCalculos.redondear(request.efectivoDeclarado()));
        sesion.setFechaCierre(LocalDateTime.now());

        return mapearConResumen(sesionCajaRepository.save(sesion));
    }

    private BigDecimal sumarPorMetodo(List<Pago> pagos, MetodoPago metodo) {
        return pagos.stream()
                .filter(pago -> pago.getMetodoPago() == metodo)
                .map(Pago::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private SesionCajaResponse mapearConResumen(SesionCaja sesion) {
        List<Venta> ventas = ventaRepository.findBySesionCajaId(sesion.getId());
        BigDecimal totalVentas = ventas.stream()
                .map(Venta::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return SesionCajaResponse.fromEntity(sesion, ventas.size(), VentaCalculos.redondear(totalVentas));
    }

    private SesionCaja obtenerConAlcance(Long id, CustomUserDetails actor) {
        SesionCaja sesion = sesionCajaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sesión de caja no encontrada"));

        if (actor.getRol() == RolUsuario.CAJERO
                && !sesion.getUsuarioCajero().getId().equals(actor.getId())) {
            throw new BusinessException("No puedes consultar sesiones de otro cajero", HttpStatus.FORBIDDEN);
        }
        if (actor.getRol() == RolUsuario.JEFE_SUCURSAL
                && !sesion.getSucursal().getId().equals(actor.getSucursalId())) {
            throw new BusinessException("No puedes consultar sesiones de otra sucursal", HttpStatus.FORBIDDEN);
        }
        return sesion;
    }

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
                throw new BusinessException("No puedes consultar sesiones de otra sucursal", HttpStatus.FORBIDDEN);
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
            throw new BusinessException("Solo un cajero puede operar la caja", HttpStatus.FORBIDDEN);
        }
        if (actor.getSucursalId() == null) {
            throw new BusinessException("El cajero no tiene una sucursal asignada", HttpStatus.FORBIDDEN);
        }
    }
}
