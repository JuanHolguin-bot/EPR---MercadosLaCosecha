package com.lacosecha.erp.service;

import com.lacosecha.erp.dto.LoginRequest;
import com.lacosecha.erp.dto.LoginResponse;
import com.lacosecha.erp.dto.UsuarioResponse;
import com.lacosecha.erp.model.entity.Usuario;
import com.lacosecha.erp.repository.UsuarioRepository;
import com.lacosecha.erp.security.JwtService;
import com.lacosecha.erp.security.SupabaseAuthClient;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final SupabaseAuthClient supabaseAuthClient;

    public AuthService(UsuarioRepository usuarioRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       SupabaseAuthClient supabaseAuthClient) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.supabaseAuthClient = supabaseAuthClient;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        Usuario usuario = usuarioRepository.findByNombreUsuario(request.nombreUsuario().trim())
                .orElseThrow(() -> new BadCredentialsException("Credenciales inválidas"));

        String token;
        Optional<String> supabaseToken = trySupabaseSignIn(usuario.getNombreUsuario(), request.password());
        if (supabaseToken.isPresent()) {
            token = supabaseToken.get();
        } else {
            if (!passwordEncoder.matches(request.password(), usuario.getContrasenaHash())) {
                throw new BadCredentialsException("Credenciales inválidas");
            }
            token = jwtService.generateToken(usuario);
        }

        return new LoginResponse(token, UsuarioResponse.fromEntity(usuario));
    }

    private Optional<String> trySupabaseSignIn(String nombreUsuario, String password) {
        try {
            return supabaseAuthClient.signInWithPassword(nombreUsuario, password);
        } catch (Exception ex) {
            return Optional.empty();
        }
    }
}
