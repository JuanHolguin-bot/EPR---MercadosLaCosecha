package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.Sucursal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SucursalRepository extends JpaRepository<Sucursal, Long> {
    Optional<Sucursal> findByNombre(String nombre);

    /**
     * Bloquea la fila de la sucursal para serializar la generación del consecutivo
     * de factura (evita dos ventas simultáneas con el mismo número).
     * Se usa SQL nativo porque Hibernate traduce PESSIMISTIC_WRITE a
     * "FOR NO KEY UPDATE", sintaxis no soportada por H2 en las pruebas.
     */
    @Query(value = "select * from sucursal where id = :id for update", nativeQuery = true)
    Optional<Sucursal> findByIdForUpdate(@Param("id") Long id);
}
