package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.MovimientoInventario;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Long> {
    @EntityGraph(attributePaths = {"inventarioSucursal", "inventarioSucursal.sucursal", "inventarioSucursal.producto", "usuario"})
    List<MovimientoInventario> findAllByOrderByFechaHoraDesc();

    @EntityGraph(attributePaths = {"inventarioSucursal", "inventarioSucursal.sucursal", "inventarioSucursal.producto", "usuario"})
    List<MovimientoInventario> findByInventarioSucursalSucursalIdOrderByFechaHoraDesc(Long sucursalId);

    @EntityGraph(attributePaths = {"inventarioSucursal", "inventarioSucursal.sucursal", "inventarioSucursal.producto", "usuario"})
    List<MovimientoInventario> findByInventarioSucursalIdOrderByFechaHoraDesc(Long inventarioSucursalId);

    /**
     * Historial de movimientos paginado en SQL. El patrón llega normalizado
     * (minúsculas y con comodines) y se compara contra producto, sucursal,
     * usuario, motivo y tipo de movimiento.
     */
    @EntityGraph(attributePaths = {"inventarioSucursal", "inventarioSucursal.sucursal", "inventarioSucursal.producto", "usuario"})
    @Query("""
            select m from MovimientoInventario m
            where (:sucursalId is null or m.inventarioSucursal.sucursal.id = :sucursalId)
              and (:inventarioSucursalId is null or m.inventarioSucursal.id = :inventarioSucursalId)
              and (
                    lower(m.inventarioSucursal.producto.nombre) like :patron
                 or lower(m.inventarioSucursal.sucursal.nombre) like :patron
                 or lower(m.usuario.nombre) like :patron
                 or lower(coalesce(m.motivo, '')) like :patron
                 or lower(cast(m.tipoMovimiento as string)) like :patron
              )
            order by m.fechaHora desc
            """)
    List<MovimientoInventario> buscarHistorial(@Param("sucursalId") Long sucursalId,
                                               @Param("inventarioSucursalId") Long inventarioSucursalId,
                                               @Param("patron") String patron,
                                               Pageable pageable);
}
