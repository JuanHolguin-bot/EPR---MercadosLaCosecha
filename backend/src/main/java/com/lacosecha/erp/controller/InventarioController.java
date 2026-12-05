package com.lacosecha.erp.controller;

import com.lacosecha.erp.dto.inventario.AjusteInventarioRequest;
import com.lacosecha.erp.dto.inventario.AlertaInventarioResponse;
import com.lacosecha.erp.dto.inventario.InventarioSucursalRequest;
import com.lacosecha.erp.dto.inventario.InventarioSucursalResponse;
import com.lacosecha.erp.dto.inventario.MovimientoInventarioResponse;
import com.lacosecha.erp.security.CustomUserDetails;
import com.lacosecha.erp.service.InventarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventario")
public class InventarioController {

    private final InventarioService inventarioService;

    public InventarioController(InventarioService inventarioService) {
        this.inventarioService = inventarioService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('JEFE_SUCURSAL', 'JEFE_COMPRAS', 'GERENCIA')")
    public List<InventarioSucursalResponse> listar(@AuthenticationPrincipal CustomUserDetails actor,
                                                   @RequestParam(required = false) Long sucursalId,
                                                   @RequestParam(required = false) Long categoriaId) {
        return inventarioService.listar(actor, sucursalId, categoriaId);
    }

    @PutMapping("/parametros")
    @PreAuthorize("hasAnyRole('JEFE_SUCURSAL', 'JEFE_COMPRAS')")
    public InventarioSucursalResponse configurarParametros(@Valid @RequestBody InventarioSucursalRequest request,
                                                           @AuthenticationPrincipal CustomUserDetails actor) {
        return inventarioService.configurarParametros(request, actor);
    }

    @PostMapping("/ajustes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('JEFE_SUCURSAL')")
    public MovimientoInventarioResponse registrarAjuste(@Valid @RequestBody AjusteInventarioRequest request,
                                                        @AuthenticationPrincipal CustomUserDetails actor) {
        return inventarioService.registrarAjuste(request, actor);
    }

    @GetMapping("/movimientos")
    @PreAuthorize("hasAnyRole('JEFE_SUCURSAL', 'JEFE_COMPRAS', 'GERENCIA')")
    public List<MovimientoInventarioResponse> listarMovimientos(@AuthenticationPrincipal CustomUserDetails actor,
                                                                @RequestParam(required = false) Long sucursalId,
                                                                @RequestParam(required = false) Long inventarioSucursalId,
                                                                @RequestParam(required = false) String q,
                                                                @RequestParam(required = false) Integer limite) {
        return inventarioService.listarMovimientos(actor, sucursalId, inventarioSucursalId, q, limite);
    }

    @GetMapping("/alertas")
    @PreAuthorize("hasAnyRole('JEFE_SUCURSAL', 'JEFE_COMPRAS', 'GERENCIA')")
    public List<AlertaInventarioResponse> listarAlertas(@AuthenticationPrincipal CustomUserDetails actor,
                                                        @RequestParam(required = false) Long sucursalId,
                                                        @RequestParam(required = false) Long categoriaId,
                                                        @RequestParam(defaultValue = "30") int diasSinMovimiento) {
        return inventarioService.listarAlertas(actor, sucursalId, categoriaId, diasSinMovimiento);
    }
}
