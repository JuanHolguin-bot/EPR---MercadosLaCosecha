package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.InventarioSucursal;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface InventarioSucursalRepository extends JpaRepository<InventarioSucursal, Long> {
    Optional<InventarioSucursal> findBySucursalIdAndProductoId(Long sucursalId, Long productoId);

    @EntityGraph(attributePaths = {"sucursal", "producto", "producto.categoria"})
    List<InventarioSucursal> findAllByOrderBySucursalNombreAscProductoNombreAsc();

    @EntityGraph(attributePaths = {"sucursal", "producto", "producto.categoria"})
    List<InventarioSucursal> findBySucursalId(Long sucursalId);

    @EntityGraph(attributePaths = {"sucursal", "producto", "producto.categoria"})
    List<InventarioSucursal> findByProductoCategoriaId(Long categoriaId);

    @EntityGraph(attributePaths = {"sucursal", "producto", "producto.categoria"})
    List<InventarioSucursal> findBySucursalIdAndProductoCategoriaId(Long sucursalId, Long categoriaId);

    boolean existsByProductoId(Long productoId);

    /**
     * Bloquea la fila de inventario durante la venta para evitar sobreventa
     * cuando dos cajeros cobran el mismo producto al mismo tiempo.
     * Se usa SQL nativo porque Hibernate traduce PESSIMISTIC_WRITE a
     * "FOR NO KEY UPDATE", sintaxis no soportada por H2 en las pruebas.
     */
    @Query(value = "select * from inventario_sucursal "
            + "where sucursal_id = :sucursalId and producto_id = :productoId for update",
            nativeQuery = true)
    Optional<InventarioSucursal> findForUpdate(@Param("sucursalId") Long sucursalId,
                                               @Param("productoId") Long productoId);
}
