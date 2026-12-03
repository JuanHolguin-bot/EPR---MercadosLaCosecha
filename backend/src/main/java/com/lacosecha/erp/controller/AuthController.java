package com.lacosecha.erp.controller;

import com.lacosecha.erp.dto.LoginRequest;
import com.lacosecha.erp.dto.LoginResponse;
import com.lacosecha.erp.dto.UsuarioResponse;
import com.lacosecha.erp.security.CustomUserDetails;
import com.lacosecha.erp.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public UsuarioResponse me(@AuthenticationPrincipal CustomUserDetails user) {
        return new UsuarioResponse(
                user.getId(),
                user.getNombre(),
                user.getUsername(),
                user.getRol(),
                user.getSucursalId(),
                user.getSucursalNombre()
        );
    }
}
