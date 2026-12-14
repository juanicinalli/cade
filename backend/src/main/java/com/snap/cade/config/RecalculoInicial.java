package com.snap.cade.config;

import com.snap.cade.repo.EquipoRepository;
import com.snap.cade.service.CostoService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Al arrancar, calcula los equipos que nunca se calcularon (por ejemplo, los cargados por migracion). */
@Component
public class RecalculoInicial implements ApplicationRunner {

    private final EquipoRepository equipos;
    private final CostoService costos;

    public RecalculoInicial(EquipoRepository equipos, CostoService costos) {
        this.equipos = equipos;
        this.costos = costos;
    }

    @Override
    public void run(ApplicationArguments args) {
        boolean pendientes = equipos.findAll().stream().anyMatch(e -> e.getRecalculadoEn() == null);
        if (pendientes) costos.recalcularTodos("Calculo inicial");
    }
}
