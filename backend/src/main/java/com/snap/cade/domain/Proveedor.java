package com.snap.cade.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "proveedor")
public class Proveedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "razon_social")
    private String razonSocial;

    @Column(name = "cuit")
    private String cuit;

    @Column(name = "rubro")
    private String rubro;

    @Column(name = "contacto")
    private String contacto;

    @Column(name = "email")
    private String email;

    @Column(name = "telefono")
    private String telefono;

    @Column(name = "moneda_lista")
    private String monedaLista = "USD";

    @Column(name = "col_codigo")
    private String colCodigo = "A";

    @Column(name = "col_descripcion")
    private String colDescripcion;

    @Column(name = "col_precio")
    private String colPrecio = "B";

    @Column(name = "fila_inicio")
    private Integer filaInicio = 2;

    @Column(name = "precios_con_iva")
    private boolean preciosConIva;

    @Column(name = "activo")
    private boolean activo = true;

    public Proveedor() { }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRazonSocial() { return razonSocial; }
    public void setRazonSocial(String razonSocial) { this.razonSocial = razonSocial; }
    public String getCuit() { return cuit; }
    public void setCuit(String cuit) { this.cuit = cuit; }
    public String getRubro() { return rubro; }
    public void setRubro(String rubro) { this.rubro = rubro; }
    public String getContacto() { return contacto; }
    public void setContacto(String contacto) { this.contacto = contacto; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getMonedaLista() { return monedaLista; }
    public void setMonedaLista(String monedaLista) { this.monedaLista = monedaLista; }
    public String getColCodigo() { return colCodigo; }
    public void setColCodigo(String colCodigo) { this.colCodigo = colCodigo; }
    public String getColDescripcion() { return colDescripcion; }
    public void setColDescripcion(String colDescripcion) { this.colDescripcion = colDescripcion; }
    public String getColPrecio() { return colPrecio; }
    public void setColPrecio(String colPrecio) { this.colPrecio = colPrecio; }
    public Integer getFilaInicio() { return filaInicio; }
    public void setFilaInicio(Integer filaInicio) { this.filaInicio = filaInicio; }
    public boolean isPreciosConIva() { return preciosConIva; }
    public void setPreciosConIva(boolean preciosConIva) { this.preciosConIva = preciosConIva; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
}
