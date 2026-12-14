package com.snap.cade.web;

import com.snap.cade.dto.CambiarClaveRequest;
import com.snap.cade.dto.ConfigAuthResponse;
import com.snap.cade.dto.LoginRequest;
import com.snap.cade.dto.LoginResponse;
import com.snap.cade.dto.MensajeResponse;
import com.snap.cade.dto.RecuperarRequest;
import com.snap.cade.dto.RegisterRequest;
import com.snap.cade.dto.RestablecerRequest;
import com.snap.cade.dto.UsuarioDTO;
import com.snap.cade.repo.UsuarioRepository;
import com.snap.cade.security.CustomUserDetailsService;
import com.snap.cade.security.IpCliente;
import com.snap.cade.security.JwtService;
import com.snap.cade.service.LoginIntentos;
import com.snap.cade.service.PasswordResetService;
import com.snap.cade.service.UsuarioService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authManager;
    private final JwtService jwtService;
    private final UsuarioService usuarioService;
    private final UsuarioRepository usuarioRepository;
    private final CustomUserDetailsService userDetailsService;
    private final PasswordResetService passwordResetService;
    private final LoginIntentos loginIntentos;

    /** Respuesta unica de /recuperar: igual exista o no el email, para no permitir enumerar usuarios. */
    static final MensajeResponse RESPUESTA_RECUPERAR = new MensajeResponse(
            "Si el email corresponde a un usuario activo, te enviamos un correo con las instrucciones para restablecer la clave.");

    public AuthController(AuthenticationManager authManager, JwtService jwtService,
                          UsuarioService usuarioService, UsuarioRepository usuarioRepository,
                          CustomUserDetailsService userDetailsService,
                          PasswordResetService passwordResetService,
                          LoginIntentos loginIntentos) {
        this.authManager = authManager;
        this.jwtService = jwtService;
        this.usuarioService = usuarioService;
        this.usuarioRepository = usuarioRepository;
        this.userDetailsService = userDetailsService;
        this.passwordResetService = passwordResetService;
        this.loginIntentos = loginIntentos;
    }

    /**
     * Login: valida credenciales y devuelve un token JWT. Acceso publico, con freno a la fuerza
     * bruta: superado el limite de fallos responde 429 sin evaluar la clave (ver {@link LoginIntentos}).
     */
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req, HttpServletRequest http) {
        String email = req.email().trim().toLowerCase();
        String ip = IpCliente.de(http);
        loginIntentos.verificarPermitido(email, ip);
        try {
            var auth = authManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, req.password()));
            loginIntentos.registrarExito(email, ip);
            return loginResponse((UserDetails) auth.getPrincipal());
        } catch (DisabledException e) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Usuario inactivo");
        } catch (BadCredentialsException e) {
            loginIntentos.registrarFallo(email, ip);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email o clave incorrectos");
        }
    }

    private LoginResponse loginResponse(UserDetails user) {
        Set<String> roles = user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .map(a -> a.startsWith("ROLE_") ? a.substring(5) : a)
                .collect(Collectors.toSet());

        var usuario = usuarioRepository.findByEmail(user.getUsername());
        String nombre = usuario.map(u -> u.getNombre()).orElse(user.getUsername());
        boolean debeCambiarClave = usuario.map(u -> u.isDebeCambiarClave()).orElse(false);

        String token = jwtService.generarToken(user);
        return new LoginResponse(token, jwtService.getExpirationMs(), user.getUsername(), nombre, roles,
                debeCambiarClave);
    }

    /** Recuperar clave por mail. Publico y SIEMPRE con la misma respuesta (ver {@link #RESPUESTA_RECUPERAR}). */
    @PostMapping("/recuperar")
    public MensajeResponse recuperar(@Valid @RequestBody RecuperarRequest req, HttpServletRequest http) {
        passwordResetService.solicitar(req.email(), IpCliente.de(http));
        return RESPUESTA_RECUPERAR;
    }

    /** Fija la clave nueva con el token recibido por mail. Publico. */
    @PostMapping("/restablecer")
    public MensajeResponse restablecer(@Valid @RequestBody RestablecerRequest req) {
        passwordResetService.restablecer(req.token(), req.password());
        return new MensajeResponse("Listo, tu clave fue actualizada. Ya podés ingresar con la clave nueva.");
    }

    /** Indica a la pantalla de login si la recuperacion por mail esta disponible. Publico. */
    @GetMapping("/config")
    public ConfigAuthResponse config() {
        return new ConfigAuthResponse(passwordResetService.recuperoPorMailHabilitado());
    }

    /**
     * Cambio de la propia clave (requiere estar autenticado). Devuelve una sesion NUEVA: el cambio
     * cierra todas las sesiones anteriores, incluida la actual, asi que se reemplaza el token en
     * lugar de mandar al usuario a loguearse de nuevo. Una clave actual incorrecta responde 400
     * (no 401) para que el frontend no lo confunda con una sesion vencida.
     */
    @PutMapping("/clave")
    public LoginResponse cambiarClave(@Valid @RequestBody CambiarClaveRequest req, Authentication auth) {
        usuarioService.cambiarClavePropia(auth.getName(), req.actual(), req.nueva());
        return loginResponse(userDetailsService.loadUserByUsername(auth.getName()));
    }

    /** Alta de usuarios. Restringido a ADMIN (ver SecurityConfig). */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDTO register(@Valid @RequestBody RegisterRequest req) {
        return UsuarioDTO.from(usuarioService.crear(req));
    }
}
