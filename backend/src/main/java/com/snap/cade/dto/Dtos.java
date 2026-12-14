package com.snap.cade.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** DTOs del dominio de CADE, agrupados en un solo archivo. */
public final class Dtos {

    private Dtos() { }

    // ---- Materias primas ----
    public record MateriaPrimaDTO(Long id, String codigo, String descripcion, String rubro, String unidad,
                                  Long proveedorId, String proveedor, String codigoProveedor,
                                  BigDecimal precio, String moneda, BigDecimal precioUsd, BigDecimal ivaPct,
                                  LocalDateTime actualizadoEn, long equiposQueLaUsan, BigDecimal ultimaVariacionPct,
                                  boolean activo) { }

    public record MateriaPrimaRequest(String codigo, String descripcion, String rubro, String unidad,
                                      Long proveedorId, String codigoProveedor, BigDecimal precio,
                                      String moneda, BigDecimal ivaPct, Boolean activo) { }

    public record PrecioHistDTO(LocalDateTime fecha, BigDecimal precioAnterior, BigDecimal precioNuevo,
                                String moneda, String origen, String usuario) { }

    // ---- Equipos ----
    public record ComponenteDTO(Long id, Long materiaPrimaId, String codigo, String descripcion, String unidad,
                                String proveedor, BigDecimal cantidad, BigDecimal precioUnitUsd,
                                BigDecimal subtotalUsd, LocalDateTime precioActualizadoEn) { }

    public record EquipoDTO(Long id, String codigo, String nombre, Long categoriaId, String categoria,
                            String descripcion, BigDecimal horasMo, BigDecimal otrosCostos,
                            BigDecimal ggPct, BigDecimal margenPct, boolean tieneFoto,
                            // Costos: null para quien no puede verlos (comercial / consulta)
                            BigDecimal costoMateriales, BigDecimal manoObra, BigDecimal gg,
                            BigDecimal ggPctEfectivo, BigDecimal costoTotal, BigDecimal margenPctEfectivo,
                            BigDecimal precioVenta, LocalDateTime recalculadoEn, boolean activo,
                            List<ComponenteDTO> componentes) { }

    public record ComponenteRequest(Long materiaPrimaId, BigDecimal cantidad) { }

    public record EquipoRequest(String codigo, String nombre, Long categoriaId, String descripcion,
                                BigDecimal horasMo, BigDecimal otrosCostos, BigDecimal ggPct,
                                BigDecimal margenPct, Boolean activo, List<ComponenteRequest> componentes) { }

    public record CostoHistDTO(LocalDateTime fecha, BigDecimal costoAnterior, BigDecimal costoNuevo, String motivo) { }

    // ---- Importacion de listas ----
    public record CambioPrecioDTO(String codigoProveedor, Long materiaPrimaId, String codigo, String descripcion,
                                  BigDecimal precioAnterior, BigDecimal precioNuevo, BigDecimal variacionPct) { }

    public record NoEncontradoDTO(int fila, String codigoProveedor, String descripcion, BigDecimal precio) { }

    public record EquipoAfectadoDTO(Long id, String codigo, String nombre, String categoria,
                                    BigDecimal costoActual, BigDecimal costoNuevo, BigDecimal variacionPct) { }

    public record PreviewImportacionDTO(Long proveedorId, String proveedor, String archivo, int filasLeidas,
                                        int coincidencias, int suben, int bajan, int sinCambio, int noEncontrados,
                                        List<CambioPrecioDTO> cambios, List<NoEncontradoDTO> sinCoincidencia,
                                        List<EquipoAfectadoDTO> equiposAfectados) { }

    public record ResultadoImportacionDTO(Long importacionId, int actualizadas, int equiposRecalculados) { }

    // ---- Presupuestos ----
    public record ItemRequest(Long equipoId, BigDecimal cantidad) { }

    public record PresupuestoRequest(Long clienteId, String moneda, BigDecimal descuentoPct, Integer validezDias,
                                     String plazoEntrega, String condicionPago, String observaciones,
                                     List<ItemRequest> items) { }

    public record PresupuestoItemDTO(Long id, Long equipoId, String codigo, String descripcion, BigDecimal cantidad,
                                     BigDecimal precioUnit, BigDecimal subtotal, boolean tieneFoto) { }

    public record PresupuestoDTO(Long id, String numero, Long clienteId, String cliente, LocalDate fecha, String estado,
                                 String moneda, BigDecimal cotizacion, BigDecimal descuentoPct, BigDecimal ivaPct,
                                 Integer validezDias, String plazoEntrega, String condicionPago, String observaciones,
                                 BigDecimal subtotal, BigDecimal descuento, BigDecimal iva, BigDecimal total,
                                 String usuario, int cantidadEquipos, List<PresupuestoItemDTO> items) { }

    // ---- Panel de inicio ----
    public record DashboardDTO(long presupuestosMes, BigDecimal montoCotizadoMesUsd, long aceptadosMes,
                               long materiasPrimasDesactualizadas, BigDecimal cotizacionDolar, String fuenteCotizacion,
                               List<PresupuestoDTO> ultimosPresupuestos, List<String> alertas) { }
}
