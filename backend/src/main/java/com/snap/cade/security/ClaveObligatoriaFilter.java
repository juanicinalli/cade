package com.snap.cade.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.lang.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;

/**
 * Clave temporal: mientras {@code debe_cambiar_clave} sea true, toda la API responde
 * 403 {@code {"motivo":"DEBE_CAMBIAR_CLAVE"}} salvo lo necesario para salir de ese estado:
 * el cambio de clave propio, la consulta de configuracion y las rutas publicas de acceso
 * (login, recuperar, restablecer). No es un bean (@Component): lo arma SecurityConfig y se
 * ejecuta justo despues de {@link JwtAuthFilter}, cuando ya hay usuario autenticado. El estado
 * se lee del usuario cargado en cada peticion, asi que cambiar la clave libera la sesion sin
 * esperar a un token nuevo.
 */
public class ClaveObligatoriaFilter extends OncePerRequestFilter {

    public static final String MOTIVO = "DEBE_CAMBIAR_CLAVE";

    private static final Set<String> RUTAS_PUBLICAS_DE_ACCESO = Set.of(
            "/api/auth/login", "/api/auth/recuperar", "/api/auth/restablecer", "/api/auth/config");

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain chain) throws ServletException, IOException {
        if (debeCambiarClave() && esApi(request) && !permitida(request)) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write("{\"motivo\":\"" + MOTIVO + "\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    private static boolean debeCambiarClave() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof UsuarioPrincipal p && p.isDebeCambiarClave();
    }

    private static boolean esApi(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/api/");
    }

    private static boolean permitida(HttpServletRequest request) {
        String metodo = request.getMethod();
        String ruta = request.getRequestURI();
        if (HttpMethod.OPTIONS.matches(metodo)) return true; // preflight CORS
        if (HttpMethod.PUT.matches(metodo) && "/api/auth/clave".equals(ruta)) return true;
        return RUTAS_PUBLICAS_DE_ACCESO.contains(ruta);
    }
}
