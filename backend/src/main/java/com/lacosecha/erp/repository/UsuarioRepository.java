package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.Usuario;
import com.lacosecha.erp.model.enums.RolUsuario;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    @EntityGraph(attributePaths = "sucursal")
    Optional<Usuario> findByNombreUsuario(String nombreUsuario);

    @EntityGraph(attributePaths = "sucursal")
    Optional<Usuario> findWithSucursalById(Long id);

    @EntityGraph(attributePaths = "sucursal")
    List<Usuario> findAllByOrderByIdAsc();

    @EntityGraph(attributePaths = "sucursal")
    List<Usuario> findBySucursalId(Long sucursalId);

    @EntityGraph(attributePaths = "sucursal")
    List<Usuario> findBySucursalIdAndRol(Long sucursalId, RolUsuario rol);

    boolean existsByNombreUsuario(String nombreUsuario);
}
