package com.lacosecha.erp.controller;

import com.lacosecha.erp.dto.ActualizarUsuarioRequest;
import com.lacosecha.erp.dto.CrearUsuarioRequest;
import com.lacosecha.erp.dto.UsuarioResponse;
import com.lacosecha.erp.security.CustomUserDetails;
import com.lacosecha.erp.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@PreAuthorize("hasAnyRole('GERENCIA', 'JEFE_SUCURSAL')")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public List<UsuarioResponse> listar(@AuthenticationPrincipal CustomUserDetails actor) {
        return usuarioService.listar(actor);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse crear(@Valid @RequestBody CrearUsuarioRequest request,
                                 @AuthenticationPrincipal CustomUserDetails actor) {
        return usuarioService.crear(request, actor);
    }

    @PutMapping("/{id}")
    public UsuarioResponse actualizar(@PathVariable Long id,
                                      @Valid @RequestBody ActualizarUsuarioRequest request,
                                      @AuthenticationPrincipal CustomUserDetails actor) {
        return usuarioService.actualizar(id, request, actor);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id,
                         @AuthenticationPrincipal CustomUserDetails actor) {
        usuarioService.eliminar(id, actor);
    }
}
