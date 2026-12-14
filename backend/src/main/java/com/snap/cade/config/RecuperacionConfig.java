package com.snap.cade.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

import java.time.Clock;

/** Infraestructura de la recuperacion de clave: envio de mail asincrono y reloj inyectable. */
@Configuration
@EnableAsync
public class RecuperacionConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
