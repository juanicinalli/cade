package com.snap.cade.service;

import com.snap.cade.domain.Configuracion;
import com.snap.cade.domain.Equipo;
import com.snap.cade.domain.ImportacionLista;
import com.snap.cade.domain.MateriaPrima;
import com.snap.cade.domain.Proveedor;
import com.snap.cade.dto.Dtos.CambioPrecioDTO;
import com.snap.cade.dto.Dtos.EquipoAfectadoDTO;
import com.snap.cade.dto.Dtos.NoEncontradoDTO;
import com.snap.cade.dto.Dtos.PreviewImportacionDTO;
import com.snap.cade.dto.Dtos.ResultadoImportacionDTO;
import com.snap.cade.repo.EquipoRepository;
import com.snap.cade.repo.ImportacionListaRepository;
import com.snap.cade.repo.MateriaPrimaRepository;
import com.snap.cade.repo.ProveedorRepository;
import com.snap.cade.security.Permisos;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.ss.util.CellReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Importacion de la lista de precios de un proveedor (Excel o CSV). Cruza por el codigo del proveedor
 * con las materias primas, muestra la vista previa (que sube, que baja, que no se encontro y que equipos
 * cambian de costo) y, al confirmar, actualiza precios, deja historial y recalcula los equipos.
 */
@Service
public class ImportacionService {

    private static final BigDecimal CIEN = new BigDecimal("100");

    private final ProveedorRepository proveedores;
    private final MateriaPrimaRepository materiasPrimas;
    private final EquipoRepository equipos;
    private final ImportacionListaRepository importaciones;
    private final MateriaPrimaService mpService;
    private final CostoService costos;
    private final AuditoriaService auditoria;

    public ImportacionService(ProveedorRepository proveedores, MateriaPrimaRepository materiasPrimas,
                              EquipoRepository equipos, ImportacionListaRepository importaciones,
                              MateriaPrimaService mpService, CostoService costos, AuditoriaService auditoria) {
        this.proveedores = proveedores;
        this.materiasPrimas = materiasPrimas;
        this.equipos = equipos;
        this.importaciones = importaciones;
        this.mpService = mpService;
        this.costos = costos;
        this.auditoria = auditoria;
    }

    record Fila(int numero, String codigo, String descripcion, BigDecimal precio) { }

    private record Analisis(Proveedor proveedor, int filasLeidas, List<CambioPrecioDTO> coincidencias,
                            List<NoEncontradoDTO> noEncontrados) { }

    @Transactional(readOnly = true)
    public PreviewImportacionDTO previsualizar(Long proveedorId, MultipartFile archivo) {
        Analisis a = analizar(proveedorId, archivo);
        Configuracion cfg = costos.config();
        Map<Long, BigDecimal> nuevosUsd = new HashMap<>();
        for (CambioPrecioDTO c : a.coincidencias())
            if (c.precioAnterior().compareTo(c.precioNuevo()) != 0)
                nuevosUsd.put(c.materiaPrimaId(), costos.precioUsd(a.proveedor().getMonedaLista(), c.precioNuevo(), cfg));

        List<EquipoAfectadoDTO> afectados = new ArrayList<>();
        if (!nuevosUsd.isEmpty()) {
            for (Equipo e : equipos.findUsandoMateriasPrimas(nuevosUsd.keySet())) {
                BigDecimal actual = costos.calcular(e, cfg, null).costoTotal();
                BigDecimal nuevo = costos.calcular(e, cfg, nuevosUsd).costoTotal();
                afectados.add(new EquipoAfectadoDTO(e.getId(), e.getCodigo(), e.getNombre(), e.getCategoria().getNombre(),
                        actual, nuevo, variacion(actual, nuevo)));
            }
            afectados.sort(Comparator.comparing((EquipoAfectadoDTO x) -> x.variacionPct().abs()).reversed());
        }
        int suben = 0, bajan = 0, iguales = 0;
        for (CambioPrecioDTO c : a.coincidencias()) {
            int cmp = c.precioNuevo().compareTo(c.precioAnterior());
            if (cmp > 0) suben++; else if (cmp < 0) bajan++; else iguales++;
        }
        return new PreviewImportacionDTO(a.proveedor().getId(), a.proveedor().getRazonSocial(),
                archivo.getOriginalFilename(), a.filasLeidas(), a.coincidencias().size(), suben, bajan, iguales,
                a.noEncontrados().size(), a.coincidencias(), a.noEncontrados(), afectados);
    }

    @Transactional
    public ResultadoImportacionDTO confirmar(Long proveedorId, MultipartFile archivo) {
        Analisis a = analizar(proveedorId, archivo);
        ImportacionLista imp = new ImportacionLista();
        imp.setProveedorId(proveedorId);
        imp.setArchivo(archivo.getOriginalFilename());
        imp.setFilasLeidas(a.filasLeidas());
        imp.setCoincidencias(a.coincidencias().size());
        imp.setNoEncontrados(a.noEncontrados().size());
        imp.setUsuario(Permisos.usuarioActual());
        imp.setFecha(LocalDateTime.now());
        importaciones.save(imp);

        List<Long> cambiadas = new ArrayList<>();
        int suben = 0, bajan = 0;
        for (CambioPrecioDTO c : a.coincidencias()) {
            int cmp = c.precioNuevo().compareTo(c.precioAnterior());
            if (cmp == 0) continue;
            if (cmp > 0) suben++; else bajan++;
            MateriaPrima mp = materiasPrimas.findById(c.materiaPrimaId()).orElseThrow();
            mp.setPrecio(c.precioNuevo());
            mp.setMoneda(a.proveedor().getMonedaLista());
            mp.setActualizadoEn(LocalDateTime.now());
            materiasPrimas.save(mp);
            mpService.registrarPrecio(mp, c.precioAnterior(), c.precioNuevo(), "IMPORTACION", imp.getId());
            cambiadas.add(mp.getId());
        }
        int recalculados = costos.recalcularPorMateriasPrimas(cambiadas,
                "Lista de " + a.proveedor().getRazonSocial() + " (" + archivo.getOriginalFilename() + ")");
        imp.setSuben(suben);
        imp.setBajan(bajan);
        imp.setEquiposRecalculados(recalculados);
        importaciones.save(imp);
        auditoria.registrar("IMPORTACION_LISTA", "proveedor", proveedorId,
                a.proveedor().getRazonSocial() + ": " + cambiadas.size() + " precios actualizados, "
                        + recalculados + " equipos recalculados, " + a.noEncontrados().size() + " codigos no encontrados");
        return new ResultadoImportacionDTO(imp.getId(), cambiadas.size(), recalculados);
    }

    public List<ImportacionLista> recientes() {
        return importaciones.findTop50ByOrderByFechaDesc();
    }

    private Analisis analizar(Long proveedorId, MultipartFile archivo) {
        if (proveedorId == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elegi el proveedor");
        if (archivo == null || archivo.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Falta el archivo");
        Proveedor p = proveedores.findById(proveedorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Proveedor inexistente"));
        List<Fila> filas = leer(p, archivo);

        Map<String, MateriaPrima> porCodigo = new HashMap<>();
        for (MateriaPrima mp : materiasPrimas.findByProveedorId(p.getId()))
            if (mp.getCodigoProveedor() != null) porCodigo.put(normalizar(mp.getCodigoProveedor()), mp);

        List<CambioPrecioDTO> coincidencias = new ArrayList<>();
        List<NoEncontradoDTO> noEncontrados = new ArrayList<>();
        for (Fila f : filas) {
            BigDecimal precio = f.precio();
            MateriaPrima mp = porCodigo.get(normalizar(f.codigo()));
            if (mp == null) {
                noEncontrados.add(new NoEncontradoDTO(f.numero(), f.codigo(), f.descripcion(), precio));
                continue;
            }
            if (p.isPreciosConIva()) // se guarda sin IVA
                precio = precio.multiply(CIEN).divide(CIEN.add(mp.getIvaPct()), 4, RoundingMode.HALF_UP);
            coincidencias.add(new CambioPrecioDTO(f.codigo(), mp.getId(), mp.getCodigo(), mp.getDescripcion(),
                    mp.getPrecio(), precio, variacion(mp.getPrecio(), precio)));
        }
        coincidencias.sort(Comparator.comparing((CambioPrecioDTO c) -> c.variacionPct().abs()).reversed());
        return new Analisis(p, filas.size(), coincidencias, noEncontrados);
    }

    /** Lee las filas con codigo y precio segun el formato configurado en el proveedor. */
    List<Fila> leer(Proveedor p, MultipartFile archivo) {
        String nombre = archivo.getOriginalFilename() == null ? "" : archivo.getOriginalFilename().toLowerCase(Locale.ROOT);
        try (InputStream in = archivo.getInputStream()) {
            return nombre.endsWith(".csv") || nombre.endsWith(".txt") ? leerCsv(p, in) : leerExcel(p, in);
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se pudo leer el archivo: " + ex.getMessage());
        }
    }

    private List<Fila> leerExcel(Proveedor p, InputStream in) throws IOException {
        int colCodigo = CellReference.convertColStringToIndex(p.getColCodigo());
        int colPrecio = CellReference.convertColStringToIndex(p.getColPrecio());
        int colDesc = p.getColDescripcion() == null || p.getColDescripcion().isBlank()
                ? -1 : CellReference.convertColStringToIndex(p.getColDescripcion());
        DataFormatter fmt = new DataFormatter(new Locale("es", "AR"));
        List<Fila> filas = new ArrayList<>();
        try (Workbook wb = WorkbookFactory.create(in)) {
            Sheet hoja = wb.getSheetAt(0);
            int desde = Math.max(p.getFilaInicio() == null ? 1 : p.getFilaInicio(), 1) - 1;
            for (int i = desde; i <= hoja.getLastRowNum(); i++) {
                Row r = hoja.getRow(i);
                if (r == null) continue;
                String codigo = texto(r.getCell(colCodigo), fmt);
                BigDecimal precio = numero(r.getCell(colPrecio), fmt);
                if (codigo.isBlank() || precio == null) continue;
                String desc = colDesc < 0 ? null : texto(r.getCell(colDesc), fmt);
                filas.add(new Fila(i + 1, codigo, desc, precio));
            }
        } catch (IOException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El archivo no es un Excel valido");
        }
        return filas;
    }

    private List<Fila> leerCsv(Proveedor p, InputStream in) throws IOException {
        int colCodigo = CellReference.convertColStringToIndex(p.getColCodigo());
        int colPrecio = CellReference.convertColStringToIndex(p.getColPrecio());
        int colDesc = p.getColDescripcion() == null || p.getColDescripcion().isBlank()
                ? -1 : CellReference.convertColStringToIndex(p.getColDescripcion());
        int desde = Math.max(p.getFilaInicio() == null ? 1 : p.getFilaInicio(), 1);
        List<Fila> filas = new ArrayList<>();
        BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        String linea;
        int n = 0;
        while ((linea = br.readLine()) != null) {
            n++;
            if (n < desde || linea.isBlank()) continue;
            String[] cols = linea.split(linea.contains(";") ? ";" : ",", -1);
            if (cols.length <= Math.max(colCodigo, colPrecio)) continue;
            String codigo = cols[colCodigo].replace("\"", "").trim();
            BigDecimal precio = parsear(cols[colPrecio].replace("\"", ""));
            if (codigo.isBlank() || precio == null) continue;
            String desc = colDesc >= 0 && colDesc < cols.length ? cols[colDesc].replace("\"", "").trim() : null;
            filas.add(new Fila(n, codigo, desc, precio));
        }
        return filas;
    }

    private static String texto(Cell c, DataFormatter fmt) {
        return c == null ? "" : fmt.formatCellValue(c).trim();
    }

    private static BigDecimal numero(Cell c, DataFormatter fmt) {
        if (c == null) return null;
        if (c.getCellType() == CellType.NUMERIC) return BigDecimal.valueOf(c.getNumericCellValue());
        if (c.getCellType() == CellType.FORMULA && c.getCachedFormulaResultType() == CellType.NUMERIC)
            return BigDecimal.valueOf(c.getNumericCellValue());
        return parsear(fmt.formatCellValue(c));
    }

    /** Acepta "1234.56", "1.234,56", "1234,56", "USD 98,50", "$ 1.234". */
    static BigDecimal parsear(String s) {
        if (s == null) return null;
        String t = s.replaceAll("[^0-9,.-]", "");
        if (t.isBlank()) return null;
        int coma = t.lastIndexOf(','), punto = t.lastIndexOf('.');
        if (coma > punto) t = t.replace(".", "").replace(',', '.');
        else if (punto > coma && coma >= 0) t = t.replace(",", "");
        try {
            return new BigDecimal(t);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String normalizar(String codigo) {
        return codigo == null ? "" : codigo.trim().toUpperCase(Locale.ROOT).replace(" ", "");
    }

    private static BigDecimal variacion(BigDecimal antes, BigDecimal despues) {
        if (antes == null || antes.signum() == 0) return BigDecimal.ZERO;
        return despues.subtract(antes).multiply(CIEN).divide(antes, 1, RoundingMode.HALF_UP);
    }
}
