package com.snap.cade.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "configuracion")
public class Configuracion {

    @Id
    private Long id;

    @Column(name = "cotizacion_dolar")
    private BigDecimal cotizacionDolar;

    @Column(name = "fuente_cotizacion")
    private String fuenteCotizacion;

    @Column(name = "valor_hora_mo")
    private BigDecimal valorHoraMo;

    @Column(name = "gg_defecto_pct")
    private BigDecimal ggDefectoPct;

    @Column(name = "margen_minimo_pct")
    private BigDecimal margenMinimoPct;

    @Column(name = "iva_pct")
    private BigDecimal ivaPct;

    @Column(name = "punto_venta")
    private String puntoVenta;

    @Column(name = "proximo_numero")
    private Integer proximoNumero;

    @Column(name = "validez_dias")
    private Integer validezDias;

    @Column(name = "terminos", columnDefinition = "text")
    private String terminos;

    @Column(name = "actualizado_en")
    private LocalDateTime actualizadoEn;

    public Configuracion() { }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public BigDecimal getCotizacionDolar() { return cotizacionDolar; }
    public void setCotizacionDolar(BigDecimal cotizacionDolar) { this.cotizacionDolar = cotizacionDolar; }
    public String getFuenteCotizacion() { return fuenteCotizacion; }
    public void setFuenteCotizacion(String fuenteCotizacion) { this.fuenteCotizacion = fuenteCotizacion; }
    public BigDecimal getValorHoraMo() { return valorHoraMo; }
    public void setValorHoraMo(BigDecimal valorHoraMo) { this.valorHoraMo = valorHoraMo; }
    public BigDecimal getGgDefectoPct() { return ggDefectoPct; }
    public void setGgDefectoPct(BigDecimal ggDefectoPct) { this.ggDefectoPct = ggDefectoPct; }
    public BigDecimal getMargenMinimoPct() { return margenMinimoPct; }
    public void setMargenMinimoPct(BigDecimal margenMinimoPct) { this.margenMinimoPct = margenMinimoPct; }
    public BigDecimal getIvaPct() { return ivaPct; }
    public void setIvaPct(BigDecimal ivaPct) { this.ivaPct = ivaPct; }
    public String getPuntoVenta() { return puntoVenta; }
    public void setPuntoVenta(String puntoVenta) { this.puntoVenta = puntoVenta; }
    public Integer getProximoNumero() { return proximoNumero; }
    public void setProximoNumero(Integer proximoNumero) { this.proximoNumero = proximoNumero; }
    public Integer getValidezDias() { return validezDias; }
    public void setValidezDias(Integer validezDias) { this.validezDias = validezDias; }
    public String getTerminos() { return terminos; }
    public void setTerminos(String terminos) { this.terminos = terminos; }
    public LocalDateTime getActualizadoEn() { return actualizadoEn; }
    public void setActualizadoEn(LocalDateTime actualizadoEn) { this.actualizadoEn = actualizadoEn; }
}
