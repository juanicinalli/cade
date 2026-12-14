package com.snap.cade.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Envia el correo de recuperacion. Si no hay SMTP configurado (MAIL_HOST vacio) Spring no
 * crea el JavaMailSender y {@link #habilitado()} devuelve false. El envio es asincrono y
 * nunca propaga errores: un SMTP caido no debe romper el pedido ni delatar si el email existe.
 */
@Component
public class PasswordResetMailer {

    private static final Logger log = LoggerFactory.getLogger(PasswordResetMailer.class);

    private final ObjectProvider<JavaMailSender> sender;
    private final String remitente;
    private final boolean hostConfigurado;

    public PasswordResetMailer(ObjectProvider<JavaMailSender> sender,
                               @Value("${app.mail.from:}") String from,
                               @Value("${spring.mail.username:}") String usuarioSmtp,
                               @Value("${spring.mail.host:}") String hostSmtp) {
        this.sender = sender;
        this.hostConfigurado = hostSmtp != null && !hostSmtp.isBlank();
        this.remitente = (from != null && !from.isBlank()) ? from : usuarioSmtp;
    }

    public boolean habilitado() {
        return hostConfigurado && sender.getIfAvailable() != null;
    }

    @Async
    public void enviar(String email, String nombre, String link) {
        JavaMailSender s = sender.getIfAvailable();
        if (s == null) return;
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            if (remitente != null && !remitente.isBlank()) msg.setFrom(remitente);
            msg.setTo(email);
            msg.setSubject("Recuperar tu clave - CADE");
            msg.setText("Hola " + nombre + ",\n\n"
                    + "Recibimos un pedido para restablecer tu clave. Para elegir una nueva, abrí este enlace:\n\n"
                    + link + "\n\n"
                    + "El enlace es válido por 30 minutos y se puede usar una sola vez.\n"
                    + "Si no lo pediste vos, ignorá este mensaje: tu clave actual sigue funcionando.\n");
            s.send(msg);
        } catch (Exception e) {
            // Sin el link ni el token en el log: quien lea los logs no debe poder usarlo.
            log.error("No se pudo enviar el correo de recuperacion de clave: {}", e.getMessage());
        }
    }
}
