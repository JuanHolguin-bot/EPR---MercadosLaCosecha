package com.lacosecha.erp.controller;

import com.lacosecha.erp.dto.abastecimiento.ProductoProveedorRequest;
import com.lacosecha.erp.dto.abastecimiento.ProductoProveedorResponse;
import com.lacosecha.erp.dto.abastecimiento.ProveedorRequest;
import com.lacosecha.erp.dto.abastecimiento.ProveedorResponse;
import com.lacosecha.erp.service.ProveedorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/proveedores")
public class ProveedorController {

    private final ProveedorService proveedorService;

    public ProveedorController(ProveedorService proveedorService) {
        this.proveedorService = proveedorService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('JEFE_COMPRAS', 'JEFE_SUCURSAL', 'GERENCIA')")
    public List<ProveedorResponse> listar(@RequestParam(required = false) String q) {
        return proveedorService.listar(q);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('JEFE_COMPRAS', 'JEFE_SUCURSAL', 'GERENCIA')")
    public ProveedorResponse obtener(@PathVariable Long id) {
        return proveedorService.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public ProveedorResponse crear(@Valid @RequestBody ProveedorRequest request) {
        return proveedorService.crear(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public ProveedorResponse actualizar(@PathVariable Long id,
                                        @Valid @RequestBody ProveedorRequest request) {
        return proveedorService.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public void eliminar(@PathVariable Long id) {
        proveedorService.eliminar(id);
    }

    @GetMapping("/{id}/productos")
    @PreAuthorize("hasAnyRole('JEFE_COMPRAS', 'JEFE_SUCURSAL', 'GERENCIA')")
    public List<ProductoProveedorResponse> listarProductos(@PathVariable Long id) {
        return proveedorService.listarProductos(id);
    }

    @PostMapping("/{id}/productos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public ProductoProveedorResponse asociarProducto(@PathVariable Long id,
                                                     @Valid @RequestBody ProductoProveedorRequest request) {
        return proveedorService.asociarProducto(id, request);
    }

    @PutMapping("/{id}/productos/{productoId}")
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public ProductoProveedorResponse actualizarProducto(@PathVariable Long id,
                                                        @PathVariable Long productoId,
                                                        @Valid @RequestBody ProductoProveedorRequest request) {
        return proveedorService.actualizarProducto(id, productoId, request);
    }

    @DeleteMapping("/{id}/productos/{productoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public void eliminarProducto(@PathVariable Long id, @PathVariable Long productoId) {
        proveedorService.eliminarProducto(id, productoId);
    }
}
