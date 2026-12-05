package com.lacosecha.erp.repository;

import com.lacosecha.erp.model.entity.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    Optional<Cliente> findByTipoDocumentoAndNumeroDocumento(String tipoDocumento, String numeroDocumento);

    boolean existsByTipoDocumentoAndNumeroDocumento(String tipoDocumento, String numeroDocumento);

    List<Cliente> findByNumeroDocumentoContainingIgnoreCaseOrNombreContainingIgnoreCaseOrderByNombreAsc(
            String numeroDocumento, String nombre);
}
