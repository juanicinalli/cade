package com.snap.cade.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "costo_historial")
public class CostoHistorial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "equipo_id")
    private Long equipoId;

    @Column(name = "costo_anterior")
    private BigDecimal costoAnterior;

    @Column(name = "costo_nuevo")
    private BigDecimal costoNuevo;

    @Column(name = "motivo")
    private String motivo;

    @Column(name = "fecha")
    private LocalDateTime fecha = LocalDateTime.now();

    public CostoHistorial() { }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEquipoId() { return equipoId; }
    public void setEquipoId(Long equipoId) { this.equipoId = equipoId; }
    public BigDecimal getCostoAnterior() { return costoAnterior; }
    public void setCostoAnterior(BigDecimal costoAnterior) { this.costoAnterior = costoAnterior; }
    public BigDecimal getCostoNuevo() { return costoNuevo; }
    public void setCostoNuevo(BigDecimal costoNuevo) { this.costoNuevo = costoNuevo; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
}
