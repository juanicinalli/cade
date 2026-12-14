package com.snap.cade.security;

import jakarta.servlet.http.HttpServletRequest;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.regex.Pattern;

/**
 * Resuelve la IP real del cliente. La cabecera X-Real-IP la fija el nginx del frontend, pero
 * cualquiera puede mandarla si llega directo al backend: por eso solo se confia en ella cuando
 * el par TCP inmediato es una direccion privada o loopback (el contenedor nginx). Un par publico
 * que falsifica la cabecera se ignora y se usa su propia direccion.
 */
public final class IpCliente {

    /** Solo literales IP (v4/v6): evita que InetAddress intente resolver nombres por DNS. */
    private static final Pattern LITERAL_IP = Pattern.compile("[0-9a-fA-F:.]+");

    private IpCliente() {
    }

    public static String de(HttpServletRequest http) {
        String peer = http.getRemoteAddr();
        String real = http.getHeader("X-Real-IP");
        if (real != null && !real.isBlank() && esPrivadaOLoopback(peer)) return real.trim();
        return peer;
    }

    static boolean esPrivadaOLoopback(String direccion) {
        if (direccion == null || !LITERAL_IP.matcher(direccion).matches()) return false;
        try {
            InetAddress a = InetAddress.getByName(direccion);
            if (a.isLoopbackAddress() || a.isSiteLocalAddress()) return true;
            // IPv6 de rango unico local (fc00::/7), que Java no reconoce como site-local.
            byte[] b = a.getAddress();
            return b.length == 16 && (b[0] & 0xFE) == 0xFC;
        } catch (UnknownHostException e) {
            return false;
        }
    }
}
