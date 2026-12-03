package com.lacosecha.erp.security;

import com.lacosecha.erp.model.entity.Usuario;
import com.lacosecha.erp.model.enums.RolUsuario;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class CustomUserDetails implements UserDetails {

    private final Long id;
    private final String nombre;
    private final String nombreUsuario;
    private final String password;
    private final RolUsuario rol;
    private final Long sucursalId;
    private final String sucursalNombre;

    public CustomUserDetails(Usuario usuario) {
        this.id = usuario.getId();
        this.nombre = usuario.getNombre();
        this.nombreUsuario = usuario.getNombreUsuario();
        this.password = usuario.getContrasenaHash();
        this.rol = usuario.getRol();
        this.sucursalId = usuario.getSucursal() != null ? usuario.getSucursal().getId() : null;
        this.sucursalNombre = usuario.getSucursal() != null ? usuario.getSucursal().getNombre() : null;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public RolUsuario getRol() {
        return rol;
    }

    public Long getSucursalId() {
        return sucursalId;
    }

    public String getSucursalNombre() {
        return sucursalNombre;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + rol.name()));
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return nombreUsuario;
    }
}
