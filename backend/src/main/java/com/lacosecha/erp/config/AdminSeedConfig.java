package com.lacosecha.erp.config;

import com.lacosecha.erp.model.entity.Usuario;
import com.lacosecha.erp.model.enums.RolUsuario;
import com.lacosecha.erp.repository.UsuarioRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminSeedConfig {

    @Bean
    public ApplicationRunner seedInitialAdmin(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            if (usuarioRepository.count() == 0) {
                Usuario admin = new Usuario();
                admin.setNombre("Administrador General");
                admin.setNombreUsuario("admin");
                admin.setContrasenaHash(passwordEncoder.encode("admin123"));
                admin.setRol(RolUsuario.GERENCIA);
                admin.setSucursal(null);
                usuarioRepository.save(admin);
            }
        };
    }
}
