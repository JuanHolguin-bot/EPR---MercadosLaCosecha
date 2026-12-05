package com.lacosecha.erp.service;

import com.lacosecha.erp.dto.chatbot.ChatbotToolContext;
import com.lacosecha.erp.exception.BusinessException;
import com.lacosecha.erp.model.entity.Usuario;
import com.lacosecha.erp.model.enums.RolUsuario;
import com.lacosecha.erp.repository.UsuarioRepository;
import com.lacosecha.erp.security.ChatbotToolTokenService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class ChatbotToolAccessService {

    private final ChatbotToolTokenService tokenService;
    private final UsuarioRepository usuarioRepository;

    public ChatbotToolAccessService(ChatbotToolTokenService tokenService, UsuarioRepository usuarioRepository) {
        this.tokenService = tokenService;
        this.usuarioRepository = usuarioRepository;
    }

    public ChatbotToolContext validar(String authorization) {
        ChatbotToolContext context = tokenService.validarBearer(authorization);
        Usuario usuario = usuarioRepository.findWithSucursalById(context.userId())
                .orElseThrow(() -> new BusinessException("Usuario no disponible", HttpStatus.UNAUTHORIZED));
        Long currentBranchId = usuario.getSucursal() == null ? null : usuario.getSucursal().getId();
        if (usuario.getRol() != context.role()
                || !Objects.equals(currentBranchId, context.branchId())
                || !rolPermitido(usuario.getRol())) {
            throw new BusinessException("El contexto de acceso del chatbot ya no es válido", HttpStatus.FORBIDDEN);
        }
        return new ChatbotToolContext(usuario.getId(), usuario.getRol(), currentBranchId);
    }

    public Long sucursalPermitida(ChatbotToolContext context, Long requestedBranchId) {
        if (context.role() != RolUsuario.JEFE_SUCURSAL) {
            return requestedBranchId;
        }
        if (requestedBranchId != null && !requestedBranchId.equals(context.branchId())) {
            throw new BusinessException("Solo puedes consultar información de tu sucursal", HttpStatus.FORBIDDEN);
        }
        return context.branchId();
    }

    private boolean rolPermitido(RolUsuario role) {
        return role == RolUsuario.JEFE_SUCURSAL
                || role == RolUsuario.JEFE_COMPRAS
                || role == RolUsuario.GERENCIA;
    }
}
