package com.lacosecha.erp.controller;

import com.lacosecha.erp.dto.inventario.ProductoRequest;
import com.lacosecha.erp.dto.inventario.ProductoResponse;
import com.lacosecha.erp.service.CatalogoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/productos")
public class ProductoController {

    private final CatalogoService catalogoService;

    public ProductoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('JEFE_COMPRAS', 'JEFE_SUCURSAL', 'GERENCIA', 'CAJERO')")
    public List<ProductoResponse> listar(@RequestParam(required = false) Long categoriaId,
                                         @RequestParam(required = false) String q) {
        return catalogoService.listarProductos(categoriaId, q);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('JEFE_COMPRAS', 'JEFE_SUCURSAL', 'GERENCIA', 'CAJERO')")
    public ProductoResponse obtener(@PathVariable Long id) {
        return catalogoService.obtenerProducto(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public ProductoResponse crear(@Valid @RequestBody ProductoRequest request) {
        return catalogoService.crearProducto(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public ProductoResponse actualizar(@PathVariable Long id,
                                       @Valid @RequestBody ProductoRequest request) {
        return catalogoService.actualizarProducto(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public void eliminar(@PathVariable Long id) {
        catalogoService.eliminarProducto(id);
    }
}
