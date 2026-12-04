package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.OrdenCompra;
import com.lacosecha.erp.model.enums.EstadoOrdenCompra;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface OrdenCompraRepository extends JpaRepository<OrdenCompra, Long> {
    Optional<OrdenCompra> findByCodigoOrden(String codigoOrden);

    @EntityGraph(attributePaths = {
            "detalles",
            "detalles.producto",
            "proveedor",
            "sucursalDestino",
            "usuarioComprador"
    })
    Optional<OrdenCompra> findWithDetallesById(Long id);

    @EntityGraph(attributePaths = {
            "detalles",
            "detalles.producto",
            "proveedor",
            "sucursalDestino",
            "usuarioComprador"
    })
    List<OrdenCompra> findAllByOrderByFechaEmisionDesc();

    @EntityGraph(attributePaths = {
            "detalles",
            "detalles.producto",
            "proveedor",
            "sucursalDestino",
            "usuarioComprador"
    })
    List<OrdenCompra> findBySucursalDestinoIdOrderByFechaEmisionDesc(Long sucursalDestinoId);

    @EntityGraph(attributePaths = {
            "detalles",
            "detalles.producto",
            "proveedor",
            "sucursalDestino",
            "usuarioComprador"
    })
    List<OrdenCompra> findByEstadoOrderByFechaEmisionDesc(EstadoOrdenCompra estado);

    @EntityGraph(attributePaths = {
            "detalles",
            "detalles.producto",
            "proveedor",
            "sucursalDestino",
            "usuarioComprador"
    })
    List<OrdenCompra> findBySucursalDestinoIdAndEstadoOrderByFechaEmisionDesc(
            Long sucursalDestinoId, EstadoOrdenCompra estado);

    List<OrdenCompra> findByEstadoAndFechaEntregaEstimadaBefore(EstadoOrdenCompra estado, LocalDate fecha);

    boolean existsByProveedorId(Long proveedorId);
}
