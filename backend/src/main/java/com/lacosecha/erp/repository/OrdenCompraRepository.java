package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.OrdenCompra;
import com.lacosecha.erp.model.enums.EstadoOrdenCompra;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrdenCompraRepository extends JpaRepository<OrdenCompra, Long> {
    Optional<OrdenCompra> findByCodigoOrden(String codigoOrden);
    List<OrdenCompra> findBySucursalDestinoId(Long sucursalDestinoId);
    List<OrdenCompra> findByEstado(EstadoOrdenCompra estado);
}
