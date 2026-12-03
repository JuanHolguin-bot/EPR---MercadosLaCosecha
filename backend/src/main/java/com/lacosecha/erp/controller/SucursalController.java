package com.lacosecha.erp.controller;

import com.lacosecha.erp.dto.SucursalResponse;
import com.lacosecha.erp.repository.SucursalRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/sucursales")
public class SucursalController {

    private final SucursalRepository sucursalRepository;

    public SucursalController(SucursalRepository sucursalRepository) {
        this.sucursalRepository = sucursalRepository;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('GERENCIA', 'JEFE_COMPRAS', 'JEFE_SUCURSAL')")
    public List<SucursalResponse> listar() {
        return sucursalRepository.findAll().stream()
                .map(SucursalResponse::fromEntity)
                .toList();
    }
}
