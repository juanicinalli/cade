package com.snap.cade.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "importacion_lista")
public class ImportacionLista {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "proveedor_id")
    private Long proveedorId;

    @Column(name = "archivo")
    private String archivo;

    @Column(name = "filas_leidas")
    private int filasLeidas;

    @Column(name = "coincidencias")
    private int coincidencias;

    @Column(name = "suben")
    private int suben;

    @Column(name = "bajan")
    private int bajan;

    @Column(name = "no_encontrados")
    private int noEncontrados;

    @Column(name = "equipos_recalculados")
    private int equiposRecalculados;

    @Column(name = "usuario")
    private String usuario;

    @Column(name = "fecha")
    private LocalDateTime fecha = LocalDateTime.now();

    public ImportacionLista() { }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getProveedorId() { return proveedorId; }
    public void setProveedorId(Long proveedorId) { this.proveedorId = proveedorId; }
    public String getArchivo() { return archivo; }
    public void setArchivo(String archivo) { this.archivo = archivo; }
    public int getFilasLeidas() { return filasLeidas; }
    public void setFilasLeidas(int filasLeidas) { this.filasLeidas = filasLeidas; }
    public int getCoincidencias() { return coincidencias; }
    public void setCoincidencias(int coincidencias) { this.coincidencias = coincidencias; }
    public int getSuben() { return suben; }
    public void setSuben(int suben) { this.suben = suben; }
    public int getBajan() { return bajan; }
    public void setBajan(int bajan) { this.bajan = bajan; }
    public int getNoEncontrados() { return noEncontrados; }
    public void setNoEncontrados(int noEncontrados) { this.noEncontrados = noEncontrados; }
    public int getEquiposRecalculados() { return equiposRecalculados; }
    public void setEquiposRecalculados(int equiposRecalculados) { this.equiposRecalculados = equiposRecalculados; }
    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }
    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }
}
