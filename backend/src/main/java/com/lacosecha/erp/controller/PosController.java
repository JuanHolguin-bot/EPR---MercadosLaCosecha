package com.lacosecha.erp.controller;

import com.lacosecha.erp.dto.ventas.ProductoPosResponse;
import com.lacosecha.erp.security.CustomUserDetails;
import com.lacosecha.erp.service.VentaService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/pos")
public class PosController {

    private final VentaService ventaService;

    public PosController(VentaService ventaService) {
        this.ventaService = ventaService;
    }

    @GetMapping("/productos")
    @PreAuthorize("hasRole('CAJERO')")
    public List<ProductoPosResponse> buscarProductos(@AuthenticationPrincipal CustomUserDetails actor,
                                                     @RequestParam(required = false) String q) {
        return ventaService.buscarProductosPos(actor, q);
    }
}
