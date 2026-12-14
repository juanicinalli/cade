package com.snap.cade.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "presupuesto")
public class Presupuesto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero")
    private String numero;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @Column(name = "fecha")
    private LocalDate fecha;

    @Column(name = "estado")
    private String estado = "BORRADOR";

    @Column(name = "moneda")
    private String moneda = "USD";

    @Column(name = "cotizacion")
    private BigDecimal cotizacion;

    @Column(name = "descuento_pct")
    private BigDecimal descuentoPct = BigDecimal.ZERO;

    @Column(name = "iva_pct")
    private BigDecimal ivaPct;

    @Column(name = "validez_dias")
    private Integer validezDias;

    @Column(name = "plazo_entrega")
    private String plazoEntrega;

    @Column(name = "condicion_pago")
    private String condicionPago;

    @Column(name = "observaciones", columnDefinition = "text")
    private String observaciones;

    @Column(name = "subtotal")
    private BigDecimal subtotal = BigDecimal.ZERO;

    @Column(name = "descuento")
    private BigDecimal descuento = BigDecimal.ZERO;

    @Column(name = "iva")
    private BigDecimal iva = BigDecimal.ZERO;

    @Column(name = "total")
    private BigDecimal total = BigDecimal.ZERO;

    @Column(name = "usuario")
    private String usuario;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @JsonIgnore
    @OneToMany(mappedBy = "presupuesto", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orden ASC")
    private List<PresupuestoItem> items = new ArrayList<>();

    public Presupuesto() { }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }
    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getMoneda() { return moneda; }
    public void setMoneda(String moneda) { this.moneda = moneda; }
    public BigDecimal getCotizacion() { return cotizacion; }
    public void setCotizacion(BigDecimal cotizacion) { this.cotizacion = cotizacion; }
    public BigDecimal getDescuentoPct() { return descuentoPct; }
    public void setDescuentoPct(BigDecimal descuentoPct) { this.descuentoPct = descuentoPct; }
    public BigDecimal getIvaPct() { return ivaPct; }
    public void setIvaPct(BigDecimal ivaPct) { this.ivaPct = ivaPct; }
    public Integer getValidezDias() { return validezDias; }
    public void setValidezDias(Integer validezDias) { this.validezDias = validezDias; }
    public String getPlazoEntrega() { return plazoEntrega; }
    public void setPlazoEntrega(String plazoEntrega) { this.plazoEntrega = plazoEntrega; }
    public String getCondicionPago() { return condicionPago; }
    public void setCondicionPago(String condicionPago) { this.condicionPago = condicionPago; }
    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
    public BigDecimal getDescuento() { return descuento; }
    public void setDescuento(BigDecimal descuento) { this.descuento = descuento; }
    public BigDecimal getIva() { return iva; }
    public void setIva(BigDecimal iva) { this.iva = iva; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<PresupuestoItem> getItems() { return items; }
    public void setItems(List<PresupuestoItem> items) { this.items = items; }
}
