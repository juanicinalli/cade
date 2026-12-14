package com.snap.cade.service;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import com.snap.cade.domain.Cliente;
import com.snap.cade.domain.Configuracion;
import com.snap.cade.domain.Equipo;
import com.snap.cade.domain.Presupuesto;
import com.snap.cade.domain.PresupuestoItem;
import com.snap.cade.repo.ConfiguracionRepository;
import com.snap.cade.repo.EquipoRepository;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * PDF del presupuesto. Es un formato provisorio con la identidad de CADE: se reemplaza por el modelo
 * que use CADE hoy (encabezado, tabla, totales y terminos y condiciones al pie).
 */
@Service
public class PdfService {

    private static final Color AZUL = new Color(0x00, 0x35, 0x5E);
    private static final Color ROJO = new Color(0xE6, 0x30, 0x20);
    private static final Color GRIS = new Color(0x5B, 0x63, 0x6B);
    private static final Color GRIS_CLARO = new Color(0xF3, 0xF5, 0xF8);
    private static final Locale AR = new Locale("es", "AR");

    private final PresupuestoService presupuestos;
    private final ConfiguracionRepository configuracion;
    private final EquipoRepository equipos;

    public PdfService(PresupuestoService presupuestos, ConfiguracionRepository configuracion, EquipoRepository equipos) {
        this.presupuestos = presupuestos;
        this.configuracion = configuracion;
        this.equipos = equipos;
    }

    @Transactional(readOnly = true)
    public byte[] generar(Long presupuestoId) {
        Presupuesto p = presupuestos.buscar(presupuestoId);
        Configuracion cfg = configuracion.findById(1L).orElseThrow();
        boolean ars = "ARS".equals(p.getMoneda());
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 40, 40, 36, 60);
        try {
            PdfWriter writer = PdfWriter.getInstance(doc, out);
            writer.setPageEvent(new PiePagina());
            doc.open();

            // Encabezado: logo + numero
            PdfPTable enc = new PdfPTable(new float[]{1.2f, 1f});
            enc.setWidthPercentage(100);
            PdfPCell logo = sinBorde();
            Image img = logo();
            if (img != null) { img.scaleToFit(170, 52); logo.addElement(img); }
            enc.addCell(logo);
            PdfPCell num = sinBorde();
            num.setHorizontalAlignment(Element.ALIGN_RIGHT);
            Paragraph t = new Paragraph("PRESUPUESTO", fuente(16, Font.BOLD, AZUL));
            t.setAlignment(Element.ALIGN_RIGHT);
            num.addElement(t);
            num.addElement(derecha("N° " + p.getNumero(), fuente(10, Font.NORMAL, GRIS)));
            num.addElement(derecha("Carcarañá, " + p.getFecha().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")),
                    fuente(10, Font.NORMAL, GRIS)));
            enc.addCell(num);
            doc.add(enc);
            doc.add(linea(ROJO, 3));

            // Cliente y condiciones
            Cliente c = p.getCliente();
            PdfPTable cli = new PdfPTable(new float[]{1.3f, 1f});
            cli.setWidthPercentage(100);
            cli.setSpacingBefore(10);
            PdfPCell izq = sinBorde();
            izq.addElement(new Paragraph(c.getRazonSocial(), fuente(11, Font.BOLD, AZUL)));
            izq.addElement(new Paragraph(texto(c.getCuit() == null ? null : "CUIT " + c.getCuit(), c.getCondicionIva()), fuente(9, Font.NORMAL, GRIS)));
            if (c.getContacto() != null) izq.addElement(new Paragraph("At.: " + c.getContacto(), fuente(9, Font.NORMAL, GRIS)));
            if (c.getLocalidad() != null) izq.addElement(new Paragraph(texto(c.getLocalidad(), c.getProvincia()), fuente(9, Font.NORMAL, GRIS)));
            cli.addCell(izq);
            PdfPCell der = sinBorde();
            der.addElement(derecha("Validez de la oferta: " + p.getValidezDias() + " días", fuente(9, Font.NORMAL, GRIS)));
            if (p.getPlazoEntrega() != null && !p.getPlazoEntrega().isBlank())
                der.addElement(derecha("Plazo de entrega: " + p.getPlazoEntrega(), fuente(9, Font.NORMAL, GRIS)));
            if (p.getCondicionPago() != null && !p.getCondicionPago().isBlank())
                der.addElement(derecha("Pago: " + p.getCondicionPago(), fuente(9, Font.NORMAL, GRIS)));
            der.addElement(derecha("Moneda: " + (ars ? "Pesos" : "Dólares estadounidenses"), fuente(9, Font.NORMAL, GRIS)));
            cli.addCell(der);
            doc.add(cli);

            // Equipo destacado con foto (el primero que tenga)
            for (PresupuestoItem it : p.getItems()) {
                if (it.getEquipoId() == null) continue;
                Equipo e = equipos.findById(it.getEquipoId()).orElse(null);
                if (e == null || e.getFoto() == null) continue;
                PdfPTable dest = new PdfPTable(new float[]{1f, 2.2f});
                dest.setWidthPercentage(100);
                dest.setSpacingBefore(12);
                PdfPCell foto = new PdfPCell();
                foto.setBorder(Rectangle.NO_BORDER);
                foto.setBackgroundColor(GRIS_CLARO);
                foto.setPadding(6);
                Image fi = Image.getInstance(e.getFoto());
                fi.scaleToFit(140, 110);
                foto.addElement(fi);
                dest.addCell(foto);
                PdfPCell info = new PdfPCell();
                info.setBorder(Rectangle.NO_BORDER);
                info.setBackgroundColor(GRIS_CLARO);
                info.setPadding(8);
                info.addElement(new Paragraph(e.getNombre(), fuente(11, Font.BOLD, AZUL)));
                info.addElement(new Paragraph(e.getCategoria().getNombre() + " · " + e.getCodigo(), fuente(9, Font.NORMAL, GRIS)));
                if (e.getDescripcion() != null) info.addElement(new Paragraph(e.getDescripcion(), fuente(9, Font.NORMAL, Color.DARK_GRAY)));
                dest.addCell(info);
                doc.add(dest);
                break;
            }

            // Items
            PdfPTable tabla = new PdfPTable(new float[]{1.1f, 3.4f, 0.7f, 1.4f, 1.5f});
            tabla.setWidthPercentage(100);
            tabla.setSpacingBefore(12);
            for (String h : new String[]{"Código", "Equipo", "Cant.", "Precio unit.", "Subtotal"})
                tabla.addCell(encabezado(h));
            for (PresupuestoItem it : p.getItems()) {
                tabla.addCell(celda(it.getCodigo(), Element.ALIGN_LEFT));
                tabla.addCell(celda(it.getDescripcion(), Element.ALIGN_LEFT));
                tabla.addCell(celda(numero(it.getCantidad(), 0), Element.ALIGN_RIGHT));
                tabla.addCell(celda(dinero(it.getPrecioUnit(), p), Element.ALIGN_RIGHT));
                tabla.addCell(celda(dinero(it.getSubtotal(), p), Element.ALIGN_RIGHT));
            }
            doc.add(tabla);

            // Totales
            PdfPTable tot = new PdfPTable(new float[]{1.6f, 1.2f});
            tot.setWidthPercentage(45);
            tot.setHorizontalAlignment(Element.ALIGN_RIGHT);
            tot.setSpacingBefore(8);
            filaTotal(tot, "Subtotal", dinero(p.getSubtotal(), p), false);
            if (p.getDescuento().signum() > 0)
                filaTotal(tot, "Descuento " + numero(p.getDescuentoPct(), 1) + " %", "-" + dinero(p.getDescuento(), p), false);
            filaTotal(tot, "IVA " + numero(p.getIvaPct(), 1) + " %", dinero(p.getIva(), p), false);
            filaTotal(tot, "TOTAL " + (ars ? "ARS" : "USD"), dinero(p.getTotal(), p), true);
            doc.add(tot);
            if (ars) {
                Paragraph cot = new Paragraph("Montos en pesos a la cotización del dólar del día de emisión: $ "
                        + numero(p.getCotizacion(), 2) + " (" + cfg.getFuenteCotizacion() + ").", fuente(8, Font.ITALIC, GRIS));
                cot.setAlignment(Element.ALIGN_RIGHT);
                doc.add(cot);
            }

            if (p.getObservaciones() != null && !p.getObservaciones().isBlank()) {
                doc.add(titulo("OBSERVACIONES"));
                doc.add(new Paragraph(p.getObservaciones(), fuente(9, Font.NORMAL, Color.DARK_GRAY)));
            }
            if (cfg.getTerminos() != null && !cfg.getTerminos().isBlank()) {
                doc.add(titulo("TÉRMINOS Y CONDICIONES"));
                doc.add(new Paragraph(cfg.getTerminos(), fuente(8, Font.NORMAL, GRIS)));
            }
            doc.close();
        } catch (DocumentException | java.io.IOException ex) {
            throw new IllegalStateException("No se pudo generar el PDF", ex);
        }
        return out.toByteArray();
    }

    private static class PiePagina extends PdfPageEventHelper {
        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            PdfContentByte cb = writer.getDirectContent();
            cb.setColorStroke(AZUL);
            cb.setLineWidth(2f);
            cb.moveTo(document.left(), 46);
            cb.lineTo(document.right(), 46);
            cb.stroke();
            ColumnText.showTextAligned(cb, Element.ALIGN_LEFT,
                    new Phrase("Güemes 887 · Carcarañá, Santa Fe", fuente(8, Font.NORMAL, GRIS)), document.left(), 32, 0);
            ColumnText.showTextAligned(cb, Element.ALIGN_RIGHT,
                    new Phrase("+54 9 (341) 3553090 · cade.ar · Página " + writer.getPageNumber(), fuente(8, Font.NORMAL, GRIS)),
                    document.right(), 32, 0);
        }
    }

    private static Image logo() {
        try (InputStream in = new ClassPathResource("pdf/logo-cade.png").getInputStream()) {
            return Image.getInstance(in.readAllBytes());
        } catch (Exception e) {
            return null;
        }
    }

    private static Font fuente(float tam, int estilo, Color color) {
        return new Font(Font.HELVETICA, tam, estilo, color);
    }

    private static PdfPCell sinBorde() {
        PdfPCell c = new PdfPCell();
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(2);
        return c;
    }

    private static Paragraph derecha(String s, Font f) {
        Paragraph p = new Paragraph(s, f);
        p.setAlignment(Element.ALIGN_RIGHT);
        return p;
    }

    private static Paragraph titulo(String s) {
        Paragraph p = new Paragraph(s, fuente(9, Font.BOLD, AZUL));
        p.setSpacingBefore(14);
        p.setSpacingAfter(3);
        return p;
    }

    private static PdfPTable linea(Color color, float grosor) {
        PdfPTable t = new PdfPTable(1);
        t.setWidthPercentage(100);
        t.setSpacingBefore(6);
        PdfPCell c = new PdfPCell(new Phrase(new Chunk(" ")));
        c.setBorder(Rectangle.BOTTOM);
        c.setBorderColorBottom(color);
        c.setBorderWidthBottom(grosor);
        c.setFixedHeight(2);
        t.addCell(c);
        return t;
    }

    private static PdfPCell encabezado(String s) {
        PdfPCell c = new PdfPCell(new Phrase(s, fuente(8, Font.BOLD, Color.WHITE)));
        c.setBackgroundColor(AZUL);
        c.setBorder(Rectangle.NO_BORDER);
        c.setPadding(5);
        return c;
    }

    private static PdfPCell celda(String s, int alineacion) {
        PdfPCell c = new PdfPCell(new Phrase(s == null ? "" : s, fuente(9, Font.NORMAL, Color.DARK_GRAY)));
        c.setBorder(Rectangle.BOTTOM);
        c.setBorderColor(new Color(0xE6, 0xE9, 0xED));
        c.setPadding(5);
        c.setHorizontalAlignment(alineacion);
        return c;
    }

    private static void filaTotal(PdfPTable t, String etiqueta, String valor, boolean destacado) {
        Font f = destacado ? fuente(10, Font.BOLD, Color.WHITE) : fuente(9, Font.NORMAL, Color.DARK_GRAY);
        PdfPCell a = new PdfPCell(new Phrase(etiqueta, f));
        PdfPCell b = new PdfPCell(new Phrase(valor, f));
        for (PdfPCell c : new PdfPCell[]{a, b}) {
            c.setBorder(Rectangle.NO_BORDER);
            c.setPadding(4);
            if (destacado) c.setBackgroundColor(AZUL);
        }
        b.setHorizontalAlignment(Element.ALIGN_RIGHT);
        t.addCell(a);
        t.addCell(b);
    }

    private static String dinero(BigDecimal usd, Presupuesto p) {
        if (usd == null) return "";
        if ("ARS".equals(p.getMoneda()))
            return "$ " + numero(usd.multiply(p.getCotizacion()).setScale(0, RoundingMode.HALF_UP), 0);
        return "USD " + numero(usd, 2);
    }

    private static String numero(BigDecimal v, int decimales) {
        NumberFormat nf = NumberFormat.getNumberInstance(AR);
        nf.setMinimumFractionDigits(decimales);
        nf.setMaximumFractionDigits(decimales);
        return nf.format(v == null ? BigDecimal.ZERO : v);
    }

    private static String texto(String a, String b) {
        if (a == null || a.isBlank()) return b == null ? "" : b;
        if (b == null || b.isBlank()) return a;
        return a + " · " + b;
    }
}
