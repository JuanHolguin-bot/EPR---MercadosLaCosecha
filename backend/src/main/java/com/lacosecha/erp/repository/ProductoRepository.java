package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.Producto;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductoRepository extends JpaRepository<Producto, Long> {
    @EntityGraph(attributePaths = "categoria")
    List<Producto> findAllByOrderByNombreAsc();

    @EntityGraph(attributePaths = "categoria")
    List<Producto> findByCategoriaId(Long categoriaId);

    @EntityGraph(attributePaths = "categoria")
    List<Producto> findByNombreContainingIgnoreCase(String nombre);

    @EntityGraph(attributePaths = "categoria")
    List<Producto> findByCategoriaIdAndNombreContainingIgnoreCase(Long categoriaId, String nombre);

    boolean existsByCategoriaId(Long categoriaId);
}
