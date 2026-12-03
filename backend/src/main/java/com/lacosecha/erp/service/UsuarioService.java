package com.lacosecha.erp.service;

import com.lacosecha.erp.dto.ActualizarUsuarioRequest;
import com.lacosecha.erp.dto.CrearUsuarioRequest;
import com.lacosecha.erp.dto.UsuarioResponse;
import com.lacosecha.erp.exception.BusinessException;
import com.lacosecha.erp.exception.ResourceNotFoundException;
import com.lacosecha.erp.model.entity.Sucursal;
import com.lacosecha.erp.model.entity.Usuario;
import com.lacosecha.erp.model.enums.RolUsuario;
import com.lacosecha.erp.repository.SucursalRepository;
import com.lacosecha.erp.repository.UsuarioRepository;
import com.lacosecha.erp.security.CustomUserDetails;
import com.lacosecha.erp.security.SupabaseAuthClient;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final SucursalRepository sucursalRepository;
    private final PasswordEncoder passwordEncoder;
    private final SupabaseAuthClient supabaseAuthClient;

    public UsuarioService(UsuarioRepository usuarioRepository,
                          SucursalRepository sucursalRepository,
                          PasswordEncoder passwordEncoder,
                          SupabaseAuthClient supabaseAuthClient) {
        this.usuarioRepository = usuarioRepository;
        this.sucursalRepository = sucursalRepository;
        this.passwordEncoder = passwordEncoder;
        this.supabaseAuthClient = supabaseAuthClient;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar(CustomUserDetails actor) {
        if (actor.getRol() == RolUsuario.GERENCIA) {
            return usuarioRepository.findAllByOrderByIdAsc().stream()
                    .map(UsuarioResponse::fromEntity)
                    .toList();
        }
        if (actor.getRol() == RolUsuario.JEFE_SUCURSAL) {
            if (actor.getSucursalId() == null) {
                throw new BusinessException("El jefe de sucursal no tiene sucursal asignada");
            }
            return usuarioRepository.findBySucursalIdAndRol(actor.getSucursalId(), RolUsuario.CAJERO).stream()
                    .map(UsuarioResponse::fromEntity)
                    .toList();
        }
        throw new AccessDeniedException("Acceso denegado");
    }

    @Transactional
    public UsuarioResponse crear(CrearUsuarioRequest request, CustomUserDetails actor) {
        String username = request.nombreUsuario().trim();
        if (usuarioRepository.existsByNombreUsuario(username)) {
            throw new BusinessException("El nombre de usuario ya existe", HttpStatus.CONFLICT);
        }

        Long targetSucursalId = resolveAndValidateScopeForWrite(actor, request.rol(), request.sucursalId());
        Sucursal sucursal = loadSucursalIfPresent(targetSucursalId);

        Usuario usuario = new Usuario();
        usuario.setNombre(request.nombre().trim());
        usuario.setNombreUsuario(username);
        usuario.setContrasenaHash(passwordEncoder.encode(request.password()));
        usuario.setRol(request.rol());
        usuario.setSucursal(sucursal);

        Usuario saved = usuarioRepository.save(usuario);
        supabaseAuthClient.syncCreateUser(saved, request.password());
        return UsuarioResponse.fromEntity(saved);
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, ActualizarUsuarioRequest request, CustomUserDetails actor) {
        Usuario target = usuarioRepository.findWithSucursalById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));

        if (actor.getRol() == RolUsuario.JEFE_SUCURSAL) {
            validateJefeSucursalTarget(actor, target);
        } else if (actor.getRol() == RolUsuario.GERENCIA) {
            if (Objects.equals(actor.getId(), target.getId()) && request.rol() != RolUsuario.GERENCIA) {
                throw new BusinessException("No puedes cambiar tu propio rol de GERENCIA");
            }
        } else {
            throw new AccessDeniedException("Acceso denegado");
        }

        Long targetSucursalId = resolveAndValidateScopeForWrite(actor, request.rol(), request.sucursalId());
        Sucursal sucursal = loadSucursalIfPresent(targetSucursalId);

        target.setNombre(request.nombre().trim());
        target.setRol(request.rol());
        target.setSucursal(sucursal);
        if (request.password() != null && !request.password().isBlank()) {
            target.setContrasenaHash(passwordEncoder.encode(request.password()));
        }

        return UsuarioResponse.fromEntity(usuarioRepository.save(target));
    }

    @Transactional
    public void eliminar(Long id, CustomUserDetails actor) {
        if (Objects.equals(actor.getId(), id)) {
            throw new BusinessException("No puedes eliminar tu propia cuenta");
        }

        Usuario target = usuarioRepository.findWithSucursalById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado"));

        if (actor.getRol() == RolUsuario.JEFE_SUCURSAL) {
            validateJefeSucursalTarget(actor, target);
        } else if (actor.getRol() != RolUsuario.GERENCIA) {
            throw new AccessDeniedException("Acceso denegado");
        }

        usuarioRepository.delete(target);
    }

    private Long resolveAndValidateScopeForWrite(CustomUserDetails actor, RolUsuario targetRol, Long requestedSucursalId) {
        if (actor.getRol() == RolUsuario.JEFE_SUCURSAL) {
            if (actor.getSucursalId() == null) {
                throw new BusinessException("El jefe de sucursal no tiene sucursal asignada");
            }
            if (targetRol != RolUsuario.CAJERO) {
                throw new AccessDeniedException("Un jefe de sucursal solo puede gestionar cuentas con rol CAJERO");
            }
            if (requestedSucursalId != null && !Objects.equals(requestedSucursalId, actor.getSucursalId())) {
                throw new AccessDeniedException("Solo puedes gestionar cajeros de tu misma sucursal");
            }
            return actor.getSucursalId();
        }

        if (actor.getRol() == RolUsuario.GERENCIA) {
            if ((targetRol == RolUsuario.CAJERO || targetRol == RolUsuario.JEFE_SUCURSAL) && requestedSucursalId == null) {
                throw new BusinessException("La sucursal es obligatoria para los roles CAJERO y JEFE_SUCURSAL");
            }
            return requestedSucursalId;
        }

        throw new AccessDeniedException("Acceso denegado");
    }

    private void validateJefeSucursalTarget(CustomUserDetails actor, Usuario target) {
        Long targetSucursalId = target.getSucursal() != null ? target.getSucursal().getId() : null;
        if (target.getRol() != RolUsuario.CAJERO || !Objects.equals(targetSucursalId, actor.getSucursalId())) {
            throw new AccessDeniedException("Solo puedes gestionar cajeros de tu misma sucursal");
        }
    }

    private Sucursal loadSucursalIfPresent(Long sucursalId) {
        if (sucursalId == null) {
            return null;
        }
        return sucursalRepository.findById(sucursalId)
                .orElseThrow(() -> new ResourceNotFoundException("Sucursal no encontrada"));
    }
}
