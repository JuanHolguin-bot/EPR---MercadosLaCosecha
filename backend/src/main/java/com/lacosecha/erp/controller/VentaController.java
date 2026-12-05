package com.lacosecha.erp.controller;

import com.lacosecha.erp.dto.ventas.CrearVentaRequest;
import com.lacosecha.erp.dto.ventas.VentaResponse;
import com.lacosecha.erp.dto.ventas.VentaResumenResponse;
import com.lacosecha.erp.security.CustomUserDetails;
import com.lacosecha.erp.service.VentaService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/ventas")
public class VentaController {

    private final VentaService ventaService;

    public VentaController(VentaService ventaService) {
        this.ventaService = ventaService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CAJERO', 'JEFE_SUCURSAL', 'GERENCIA')")
    public List<VentaResumenResponse> listar(
            @AuthenticationPrincipal CustomUserDetails actor,
            @RequestParam(required = false) Long sucursalId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) String q) {
        return ventaService.listar(actor, sucursalId, desde, hasta, q);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CAJERO', 'JEFE_SUCURSAL', 'GERENCIA')")
    public VentaResponse obtener(@PathVariable Long id,
                                 @AuthenticationPrincipal CustomUserDetails actor) {
        return ventaService.obtener(id, actor);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CAJERO')")
    public VentaResponse crear(@Valid @RequestBody CrearVentaRequest request,
                               @AuthenticationPrincipal CustomUserDetails actor) {
        return ventaService.crear(request, actor);
    }
}
