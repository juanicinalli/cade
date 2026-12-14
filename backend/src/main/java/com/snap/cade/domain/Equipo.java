package com.snap.cade.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "equipo")
public class Equipo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo")
    private String codigo;

    @Column(name = "nombre")
    private String nombre;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    @Column(name = "descripcion", columnDefinition = "text")
    private String descripcion;

    @Column(name = "horas_mo")
    private BigDecimal horasMo = BigDecimal.ZERO;

    @Column(name = "otros_costos")
    private BigDecimal otrosCostos = BigDecimal.ZERO;

    @Column(name = "gg_pct")
    private BigDecimal ggPct;

    @Column(name = "margen_pct")
    private BigDecimal margenPct;

    @JsonIgnore
    @Basic(fetch = FetchType.LAZY)
    @Column(name = "foto")
    private byte[] foto;

    @Column(name = "foto_tipo")
    private String fotoTipo;

    @Column(name = "costo_materiales")
    private BigDecimal costoMateriales = BigDecimal.ZERO;

    @Column(name = "costo_total")
    private BigDecimal costoTotal = BigDecimal.ZERO;

    @Column(name = "precio_venta")
    private BigDecimal precioVenta = BigDecimal.ZERO;

    @Column(name = "recalculado_en")
    private LocalDateTime recalculadoEn;

    @Column(name = "activo")
    private boolean activo = true;

    @JsonIgnore
    @OneToMany(mappedBy = "equipo", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<EquipoComponente> componentes = new ArrayList<>();

    public Equipo() { }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public BigDecimal getHorasMo() { return horasMo; }
    public void setHorasMo(BigDecimal horasMo) { this.horasMo = horasMo; }
    public BigDecimal getOtrosCostos() { return otrosCostos; }
    public void setOtrosCostos(BigDecimal otrosCostos) { this.otrosCostos = otrosCostos; }
    public BigDecimal getGgPct() { return ggPct; }
    public void setGgPct(BigDecimal ggPct) { this.ggPct = ggPct; }
    public BigDecimal getMargenPct() { return margenPct; }
    public void setMargenPct(BigDecimal margenPct) { this.margenPct = margenPct; }
    public byte[] getFoto() { return foto; }
    public void setFoto(byte[] foto) { this.foto = foto; }
    public String getFotoTipo() { return fotoTipo; }
    public void setFotoTipo(String fotoTipo) { this.fotoTipo = fotoTipo; }
    public BigDecimal getCostoMateriales() { return costoMateriales; }
    public void setCostoMateriales(BigDecimal costoMateriales) { this.costoMateriales = costoMateriales; }
    public BigDecimal getCostoTotal() { return costoTotal; }
    public void setCostoTotal(BigDecimal costoTotal) { this.costoTotal = costoTotal; }
    public BigDecimal getPrecioVenta() { return precioVenta; }
    public void setPrecioVenta(BigDecimal precioVenta) { this.precioVenta = precioVenta; }
    public LocalDateTime getRecalculadoEn() { return recalculadoEn; }
    public void setRecalculadoEn(LocalDateTime recalculadoEn) { this.recalculadoEn = recalculadoEn; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public List<EquipoComponente> getComponentes() { return componentes; }
    public void setComponentes(List<EquipoComponente> componentes) { this.componentes = componentes; }
}
