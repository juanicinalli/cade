package com.snap.cade.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "precio_historial")
public class PrecioHistorial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "materia_prima_id")
    private Long materiaPrimaId;

    @Column(name = "precio_anterior")
    private BigDecimal precioAnterior;

    @Column(name = "precio_nuevo")
    private BigDecimal precioNuevo;

    @Column(name = "moneda")
    private String moneda;

    @Column(name = "origen")
    private String origen;

    @Column(name = "importacion_id")
    private Long importacionId;

    @Column(name = "usuario")
    private String usuario;

    @Column(name = "fecha")
    private LocalDateTime fecha = LocalDateTime.now();

    public PrecioHistorial() { }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getMateriaPrimaId() { return materiaPrimaId; }
    public void setMateriaPrimaId(Long materiaPrimaId) { this.materiaPrimaId = materiaPrimaId; }
    public BigDecimal getPrecioAnterior() { return precioAnterior; }
    public void setPrecioAnterior(BigDecimal precioAnterior) { this.precioAnterior = precioAnterior; }
    public BigDecimal getPrecioNuevo() { return precioNuevo; }
    public void setPrecioNuevo(BigDecimal precioNuevo) { this.precioNuevo = precioNuevo; }
    public String getMoneda() { return moneda; }
    public void setMoneda(String moneda) { this.moneda = moneda; }
    public String getOrigen() { return origen; }
    public void setOrigen(String origen) { this.origen = origen; }
    public Long getImportacionId() { return importacionId; }
    public void setImportacionId(Long importacionId) { this.importacionId = importacionId; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
}
