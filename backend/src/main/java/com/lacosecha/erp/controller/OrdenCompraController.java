package com.lacosecha.erp.controller;

import com.lacosecha.erp.dto.abastecimiento.CrearOrdenCompraRequest;
import com.lacosecha.erp.dto.abastecimiento.OrdenCompraResponse;
import com.lacosecha.erp.dto.abastecimiento.OrdenCompraResumenResponse;
import com.lacosecha.erp.dto.abastecimiento.RecibirOrdenCompraRequest;
import com.lacosecha.erp.model.enums.EstadoOrdenCompra;
import com.lacosecha.erp.security.CustomUserDetails;
import com.lacosecha.erp.service.OrdenCompraService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ordenes-compra")
public class OrdenCompraController {

    private final OrdenCompraService ordenCompraService;

    public OrdenCompraController(OrdenCompraService ordenCompraService) {
        this.ordenCompraService = ordenCompraService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('JEFE_COMPRAS', 'JEFE_SUCURSAL', 'GERENCIA')")
    public List<OrdenCompraResumenResponse> listar(@AuthenticationPrincipal CustomUserDetails actor,
                                                   @RequestParam(required = false) EstadoOrdenCompra estado,
                                                   @RequestParam(required = false) Long sucursalId,
                                                   @RequestParam(required = false) Long proveedorId,
                                                   @RequestParam(required = false) String q) {
        return ordenCompraService.listar(actor, estado, sucursalId, proveedorId, q);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('JEFE_COMPRAS', 'JEFE_SUCURSAL', 'GERENCIA')")
    public OrdenCompraResponse obtener(@PathVariable Long id,
                                       @AuthenticationPrincipal CustomUserDetails actor) {
        return ordenCompraService.obtener(id, actor);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public OrdenCompraResponse crear(@Valid @RequestBody CrearOrdenCompraRequest request,
                                     @AuthenticationPrincipal CustomUserDetails actor) {
        return ordenCompraService.crear(request, actor);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public OrdenCompraResponse actualizar(@PathVariable Long id,
                                          @Valid @RequestBody CrearOrdenCompraRequest request,
                                          @AuthenticationPrincipal CustomUserDetails actor) {
        return ordenCompraService.actualizar(id, request, actor);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public void eliminar(@PathVariable Long id,
                         @AuthenticationPrincipal CustomUserDetails actor) {
        ordenCompraService.eliminar(id, actor);
    }

    @PostMapping("/{id}/enviar")
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public OrdenCompraResponse enviar(@PathVariable Long id,
                                      @AuthenticationPrincipal CustomUserDetails actor) {
        return ordenCompraService.enviar(id, actor);
    }

    @PostMapping("/{id}/cancelar")
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public OrdenCompraResponse cancelar(@PathVariable Long id,
                                        @AuthenticationPrincipal CustomUserDetails actor) {
        return ordenCompraService.cancelar(id, actor);
    }

    @PostMapping("/{id}/recibir")
    @PreAuthorize("hasRole('JEFE_SUCURSAL')")
    public OrdenCompraResponse recibir(@PathVariable Long id,
                                       @Valid @RequestBody RecibirOrdenCompraRequest request,
                                       @AuthenticationPrincipal CustomUserDetails actor) {
        return ordenCompraService.recibir(id, request, actor);
    }
}
