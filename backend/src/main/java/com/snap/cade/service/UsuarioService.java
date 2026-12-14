package com.snap.cade.service;

import com.snap.cade.domain.Rol;
import com.snap.cade.domain.Usuario;
import com.snap.cade.dto.RegisterRequest;
import com.snap.cade.repo.PasswordResetTokenRepository;
import com.snap.cade.repo.RolRepository;
import com.snap.cade.repo.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetTokenRepository resetTokens;
    private final Clock clock;

    public UsuarioService(UsuarioRepository usuarios, RolRepository roles, PasswordEncoder passwordEncoder,
                          PasswordResetTokenRepository resetTokens, Clock clock) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
        this.resetTokens = resetTokens;
        this.clock = clock;
    }

    public List<Usuario> listar() {
        return usuarios.findAllByOrderByNombreAsc();
    }

    public Usuario obtener(Long id) {
        return usuarios.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe el usuario"));
    }

    @Transactional
    public Usuario crear(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        PasswordPolicy.validar(req.password());
        if (usuarios.existsByEmail(email))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un usuario con ese email");

        Usuario u = new Usuario();
        u.setEmail(email);
        u.setNombre(req.nombre().trim());
        u.setPasswordHash(passwordEncoder.encode(req.password()));
        u.setActivo(true);
        // La clave la define el ADMIN que da el alta: es temporal y se cambia en el primer ingreso.
        u.setDebeCambiarClave(true);
        u.setRoles(resolverRoles(req.roles()));
        return usuarios.save(u);
    }

    /**
     * Fija una clave nueva: valida la politica, guarda el hash BCrypt, estampa
     * {@code claveActualizadaEn} (cierra las sesiones JWT anteriores) e invalida los
     * enlaces de recuperacion pendientes. Unico punto de cambio de clave.
     */
    @Transactional
    public Usuario establecerClave(Usuario u, String nueva) {
        return establecerClave(u, nueva, false);
    }

    /**
     * @param temporal true cuando la clave la define un tercero (reseteo por un ADMIN): el
     *        usuario queda obligado a cambiarla en su proximo ingreso. El cambio propio y la
     *        recuperacion por mail pasan false y limpian la marca.
     */
    @Transactional
    public Usuario establecerClave(Usuario u, String nueva, boolean temporal) {
        PasswordPolicy.validar(nueva);
        LocalDateTime ahora = LocalDateTime.now(clock);
        u.setPasswordHash(passwordEncoder.encode(nueva));
        u.setClaveActualizadaEn(ahora);
        u.setDebeCambiarClave(temporal);
        Usuario guardado = usuarios.save(u);
        resetTokens.invalidarPendientes(u.getId(), ahora);
        return guardado;
    }

    /** Cambio de clave del propio usuario: exige la clave actual y que la nueva sea distinta. */
    @Transactional
    public Usuario cambiarClavePropia(String email, String actual, String nueva) {
        Usuario u = usuarios.findByEmail(email).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe el usuario"));
        if (actual == null || !passwordEncoder.matches(actual, u.getPasswordHash()))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La clave actual no es correcta");
        if (actual.equals(nueva))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La clave nueva debe ser distinta de la actual");
        return establecerClave(u, nueva);
    }

    /** Reseteo por un ADMIN. No se permite sobre uno mismo: para eso esta "cambiar mi clave". */
    @Transactional
    public Usuario restablecerClaveComoAdmin(Long id, String nueva, String emailSolicitante) {
        Usuario u = obtener(id);
        if (u.getEmail().equalsIgnoreCase(emailSolicitante))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Para cambiar tu propia clave usá la opción \"Cambiar mi clave\"");
        return establecerClave(u, nueva, true);
    }

    @Transactional
    public Usuario cambiarEstado(Long id, boolean activo) {
        Usuario u = obtener(id);
        u.setActivo(activo);
        return usuarios.save(u);
    }

    @Transactional
    public Usuario actualizarRoles(Long id, Set<String> nombresRoles) {
        Usuario u = obtener(id);
        u.setRoles(resolverRoles(nombresRoles));
        return usuarios.save(u);
    }

    @Transactional
    public void eliminar(Long id) {
        if (!usuarios.existsById(id))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe el usuario");
        usuarios.deleteById(id);
    }

    /** Resuelve los nombres de rol a entidades; si no se indica ninguno, asigna CONSULTA. */
    private Set<Rol> resolverRoles(Set<String> nombres) {
        Set<String> objetivo = (nombres == null || nombres.isEmpty()) ? Set.of("CONSULTA") : nombres;
        Set<Rol> resultado = new HashSet<>();
        for (String nombre : objetivo) {
            Rol rol = roles.findByNombre(nombre.trim().toUpperCase()).orElseThrow(
                    () -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rol inexistente: " + nombre));
            resultado.add(rol);
        }
        return resultado;
    }
}
