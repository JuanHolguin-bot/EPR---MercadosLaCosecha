package com.lacosecha.erp.service;

import com.lacosecha.erp.dto.ventas.ClienteRequest;
import com.lacosecha.erp.dto.ventas.ClienteResponse;
import com.lacosecha.erp.exception.BusinessException;
import com.lacosecha.erp.exception.ResourceNotFoundException;
import com.lacosecha.erp.model.entity.Cliente;
import com.lacosecha.erp.repository.ClienteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ClienteService {

    private final ClienteRepository clienteRepository;

    public ClienteService(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    @Transactional(readOnly = true)
    public List<ClienteResponse> buscar(String q) {
        String texto = q != null ? q.trim() : "";
        if (texto.isEmpty()) {
            return List.of();
        }
        return clienteRepository
                .findByNumeroDocumentoContainingIgnoreCaseOrNombreContainingIgnoreCaseOrderByNombreAsc(texto, texto)
                .stream()
                .limit(20)
                .map(ClienteResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ClienteResponse obtener(Long id) {
        return ClienteResponse.fromEntity(obtenerEntidad(id));
    }

    public ClienteResponse crear(ClienteRequest request) {
        String tipo = request.tipoDocumento().trim();
        String numero = request.numeroDocumento().trim();

        if (clienteRepository.existsByTipoDocumentoAndNumeroDocumento(tipo, numero)) {
            throw new BusinessException("Ya existe un cliente con ese documento", HttpStatus.CONFLICT);
        }

        Cliente cliente = new Cliente();
        cliente.setTipoDocumento(tipo);
        cliente.setNumeroDocumento(numero);
        cliente.setNombre(request.nombre().trim());
        cliente.setTelefono(limpiar(request.telefono()));
        cliente.setEmail(limpiar(request.email()));

        return ClienteResponse.fromEntity(clienteRepository.save(cliente));
    }

    public Cliente obtenerEntidad(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado"));
    }

    private String limpiar(String valor) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        return limpio.isEmpty() ? null : limpio;
    }
}
