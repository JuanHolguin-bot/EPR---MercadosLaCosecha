package com.lacosecha.erp.controller;

import com.lacosecha.erp.dto.inventario.CategoriaRequest;
import com.lacosecha.erp.dto.inventario.CategoriaResponse;
import com.lacosecha.erp.service.CatalogoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categorias")
public class CategoriaController {

    private final CatalogoService catalogoService;

    public CategoriaController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('JEFE_COMPRAS', 'JEFE_SUCURSAL', 'GERENCIA', 'CAJERO')")
    public List<CategoriaResponse> listar() {
        return catalogoService.listarCategorias();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public CategoriaResponse crear(@Valid @RequestBody CategoriaRequest request) {
        return catalogoService.crearCategoria(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public CategoriaResponse actualizar(@PathVariable Long id,
                                        @Valid @RequestBody CategoriaRequest request) {
        return catalogoService.actualizarCategoria(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('JEFE_COMPRAS')")
    public void eliminar(@PathVariable Long id) {
        catalogoService.eliminarCategoria(id);
    }
}
