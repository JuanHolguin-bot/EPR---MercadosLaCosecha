package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.ProductoProveedor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductoProveedorRepository extends JpaRepository<ProductoProveedor, Long> {
    Optional<ProductoProveedor> findByProveedorIdAndProductoId(Long proveedorId, Long productoId);
    List<ProductoProveedor> findByProveedorId(Long proveedorId);
    List<ProductoProveedor> findByProductoId(Long productoId);
}
