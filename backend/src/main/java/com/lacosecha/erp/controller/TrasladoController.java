package com.lacosecha.erp.controller;

import com.lacosecha.erp.dto.inventario.CrearTrasladoRequest;
import com.lacosecha.erp.dto.inventario.RecibirTrasladoRequest;
import com.lacosecha.erp.dto.inventario.TrasladoResponse;
import com.lacosecha.erp.model.enums.EstadoTraslado;
import com.lacosecha.erp.security.CustomUserDetails;
import com.lacosecha.erp.service.TrasladoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/traslados")
public class TrasladoController {

    private final TrasladoService trasladoService;

    public TrasladoController(TrasladoService trasladoService) {
        this.trasladoService = trasladoService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('JEFE_SUCURSAL', 'JEFE_COMPRAS', 'GERENCIA')")
    public List<TrasladoResponse> listar(@AuthenticationPrincipal CustomUserDetails actor,
                                         @RequestParam(required = false) EstadoTraslado estado) {
        return trasladoService.listar(actor, estado);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('JEFE_SUCURSAL')")
    public TrasladoResponse solicitar(@Valid @RequestBody CrearTrasladoRequest request,
                                      @AuthenticationPrincipal CustomUserDetails actor) {
        return trasladoService.solicitar(request, actor);
    }

    @PostMapping("/{id}/autorizar")
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public TrasladoResponse autorizar(@PathVariable Long id,
                                      @AuthenticationPrincipal CustomUserDetails actor) {
        return trasladoService.autorizar(id, actor);
    }

    @PostMapping("/{id}/rechazar")
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public TrasladoResponse rechazar(@PathVariable Long id,
                                     @AuthenticationPrincipal CustomUserDetails actor) {
        return trasladoService.rechazar(id, actor);
    }

    @PostMapping("/{id}/despachar")
    @PreAuthorize("hasRole('JEFE_SUCURSAL')")
    public TrasladoResponse despachar(@PathVariable Long id,
                                      @AuthenticationPrincipal CustomUserDetails actor) {
        return trasladoService.despachar(id, actor);
    }

    @PostMapping("/{id}/recibir")
    @PreAuthorize("hasRole('JEFE_SUCURSAL')")
    public TrasladoResponse recibir(@PathVariable Long id,
                                    @Valid @RequestBody RecibirTrasladoRequest request,
                                    @AuthenticationPrincipal CustomUserDetails actor) {
        return trasladoService.recibir(id, request, actor);
    }
}
