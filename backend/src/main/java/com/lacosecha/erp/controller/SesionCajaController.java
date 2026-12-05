package com.lacosecha.erp.controller;

import com.lacosecha.erp.dto.ventas.AbrirSesionCajaRequest;
import com.lacosecha.erp.dto.ventas.CerrarSesionCajaRequest;
import com.lacosecha.erp.dto.ventas.SesionCajaResponse;
import com.lacosecha.erp.security.CustomUserDetails;
import com.lacosecha.erp.service.SesionCajaService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/sesiones-caja")
public class SesionCajaController {

    private final SesionCajaService sesionCajaService;

    public SesionCajaController(SesionCajaService sesionCajaService) {
        this.sesionCajaService = sesionCajaService;
    }

    @GetMapping("/actual")
    @PreAuthorize("hasRole('CAJERO')")
    public ResponseEntity<SesionCajaResponse> actual(@AuthenticationPrincipal CustomUserDetails actor) {
        return sesionCajaService.actual(actor)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CAJERO')")
    public SesionCajaResponse abrir(@Valid @RequestBody AbrirSesionCajaRequest request,
                                    @AuthenticationPrincipal CustomUserDetails actor) {
        return sesionCajaService.abrir(request, actor);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CAJERO', 'JEFE_SUCURSAL', 'GERENCIA')")
    public List<SesionCajaResponse> listar(
            @AuthenticationPrincipal CustomUserDetails actor,
            @RequestParam(required = false) Long sucursalId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) String q) {
        return sesionCajaService.listar(actor, sucursalId, desde, hasta, q);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CAJERO', 'JEFE_SUCURSAL', 'GERENCIA')")
    public SesionCajaResponse obtener(@PathVariable Long id,
                                      @AuthenticationPrincipal CustomUserDetails actor) {
        return sesionCajaService.obtener(id, actor);
    }

    @PostMapping("/{id}/cerrar")
    @PreAuthorize("hasRole('CAJERO')")
    public SesionCajaResponse cerrar(@PathVariable Long id,
                                     @Valid @RequestBody CerrarSesionCajaRequest request,
                                     @AuthenticationPrincipal CustomUserDetails actor) {
        return sesionCajaService.cerrar(id, request, actor);
    }
}
