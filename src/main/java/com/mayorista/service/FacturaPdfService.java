package com.mayorista.service;

import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.mayorista.model.Cliente;
import com.mayorista.model.DetalleFactura;
import com.mayorista.model.Factura;

import java.awt.Color;
import java.awt.Desktop;
import java.io.File;
import java.io.FileOutputStream;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public class FacturaPdfService {

    private final DecimalFormat formatoMonedaARS;

    public FacturaPdfService() {
        DecimalFormatSymbols simbolosARS = new DecimalFormatSymbols(Locale.forLanguageTag("es-AR"));
        simbolosARS.setGroupingSeparator('.');
        simbolosARS.setDecimalSeparator(',');
        this.formatoMonedaARS = new DecimalFormat("$ #,##0.00", simbolosARS);
    }

    public File generarYAbrirPdf(Factura factura) throws Exception {
        File carpetaSalida = new File("facturas_pdf");
        if (!carpetaSalida.exists()) {
            carpetaSalida.mkdirs();
        }

        String nombreArchivo = "Factura_" + factura.getNumeroFactura().replaceAll("[^a-zA-Z0-9-]", "_") + ".pdf";
        File archivoPdf = new File(carpetaSalida, nombreArchivo);

        Document document = new Document(PageSize.A4, 40, 40, 40, 40);
        PdfWriter.getInstance(document, new FileOutputStream(archivoPdf));
        document.open();

        Color azulHeader = new Color(10, 37, 64);
        Color grisClaro = new Color(248, 250, 252);
        Color bordeGris = new Color(226, 232, 240);

        Font fontEmpresa = new Font(Font.HELVETICA, 18, Font.BOLD, Color.WHITE);
        Font fontSubEmpresa = new Font(Font.HELVETICA, 10, Font.NORMAL, new Color(203, 213, 225));
        Font fontTituloSeccion = new Font(Font.HELVETICA, 11, Font.BOLD, azulHeader);
        Font fontTexto = new Font(Font.HELVETICA, 10, Font.NORMAL, Color.DARK_GRAY);
        Font fontNegrita = new Font(Font.HELVETICA, 10, Font.BOLD, Color.BLACK);
        Font fontHeaderTabla = new Font(Font.HELVETICA, 10, Font.BOLD, Color.WHITE);
        Font fontTotal = new Font(Font.HELVETICA, 14, Font.BOLD, azulHeader);

        // 1. Encabezado Institucional
        PdfPTable tablaHeader = new PdfPTable(2);
        tablaHeader.setWidthPercentage(100);
        tablaHeader.setWidths(new float[]{65f, 35f});

        PdfPCell cellEmpresa = new PdfPCell();
        cellEmpresa.setBackgroundColor(azulHeader);
        cellEmpresa.setPadding(15);
        cellEmpresa.setBorder(Rectangle.NO_BORDER);
        cellEmpresa.addElement(new Paragraph("MAYORISTA COMPUTACIÓN", fontEmpresa));
        cellEmpresa.addElement(new Paragraph("Sistema de Gestión de Stock | IVA Responsable Inscripto", fontSubEmpresa));

        PdfPCell cellComprobante = new PdfPCell();
        cellComprobante.setBackgroundColor(azulHeader);
        cellComprobante.setPadding(15);
        cellComprobante.setBorder(Rectangle.NO_BORDER);
        Paragraph pNro = new Paragraph("FACTURA\n" + factura.getNumeroFactura(), new Font(Font.HELVETICA, 13, Font.BOLD, Color.WHITE));
        pNro.setAlignment(Element.ALIGN_RIGHT);
        Paragraph pFecha = new Paragraph("Fecha: " + factura.getFechaEmision(), fontSubEmpresa);
        pFecha.setAlignment(Element.ALIGN_RIGHT);
        cellComprobante.addElement(pNro);
        cellComprobante.addElement(pFecha);

        tablaHeader.addCell(cellEmpresa);
        tablaHeader.addCell(cellComprobante);
        document.add(tablaHeader);
        document.add(new Paragraph(" "));

        // 2. Datos del Cliente
        Cliente cli = factura.getCliente();
        PdfPTable tablaCliente = new PdfPTable(1);
        tablaCliente.setWidthPercentage(100);
        PdfPCell cellCliente = new PdfPCell();
        cellCliente.setBackgroundColor(grisClaro);
        cellCliente.setBorderColor(bordeGris);
        cellCliente.setPadding(12);
        cellCliente.addElement(new Paragraph("DATOS DEL CLIENTE", fontTituloSeccion));
        cellCliente.addElement(new Paragraph("Cliente: " + cli.getNombreCompleto() + " (Cód. " + cli.getCodigo() + ")", fontNegrita));
        cellCliente.addElement(new Paragraph("DNI / CUIT: " + cli.getDni(), fontTexto));
        if (cli.getDireccion() != null && !cli.getDireccion().isBlank()) {
            cellCliente.addElement(new Paragraph("Dirección: " + cli.getDireccion(), fontTexto));
        }
        tablaCliente.addCell(cellCliente);
        document.add(tablaCliente);
        document.add(new Paragraph(" "));

        // 3. Tabla de Detalle de Artículos
        PdfPTable tablaDetalle = new PdfPTable(5);
        tablaDetalle.setWidthPercentage(100);
        tablaDetalle.setWidths(new float[]{12f, 42f, 12f, 17f, 17f});

        String[] headers = {"Código", "Descripción", "Cant.", "Precio Unit.", "Subtotal"};
        for (String h : headers) {
            PdfPCell cellH = new PdfPCell(new Phrase(h, fontHeaderTabla));
            cellH.setBackgroundColor(azulHeader);
            cellH.setPadding(8);
            cellH.setHorizontalAlignment(h.equals("Descripción") ? Element.ALIGN_LEFT : Element.ALIGN_RIGHT);
            if (h.equals("Código") || h.equals("Cant.")) cellH.setHorizontalAlignment(Element.ALIGN_CENTER);
            tablaDetalle.addCell(cellH);
        }

        for (DetalleFactura det : factura.getDetalles()) {
            double precioUnit = det.getCantidad() > 0 ? (det.getSubtotal() / det.getCantidad()) : 0.0;

            PdfPCell cCod = new PdfPCell(new Phrase(String.valueOf(det.getArticulo().getCodigo()), fontTexto));
            cCod.setHorizontalAlignment(Element.ALIGN_CENTER);
            cCod.setPadding(7);

            PdfPCell cDesc = new PdfPCell(new Phrase(det.getArticulo().getDescripcion(), fontTexto));
            cDesc.setPadding(7);

            PdfPCell cCant = new PdfPCell(new Phrase(String.valueOf(det.getCantidad()), fontTexto));
            cCant.setHorizontalAlignment(Element.ALIGN_CENTER);
            cCant.setPadding(7);

            PdfPCell cPrecio = new PdfPCell(new Phrase(formatoMonedaARS.format(precioUnit), fontTexto));
            cPrecio.setHorizontalAlignment(Element.ALIGN_RIGHT);
            cPrecio.setPadding(7);

            PdfPCell cSub = new PdfPCell(new Phrase(formatoMonedaARS.format(det.getSubtotal()), fontNegrita));
            cSub.setHorizontalAlignment(Element.ALIGN_RIGHT);
            cSub.setPadding(7);

            tablaDetalle.addCell(cCod);
            tablaDetalle.addCell(cDesc);
            tablaDetalle.addCell(cCant);
            tablaDetalle.addCell(cPrecio);
            tablaDetalle.addCell(cSub);
        }

        document.add(tablaDetalle);
        document.add(new Paragraph(" "));

        // 4. Total Final
        PdfPTable tablaTotal = new PdfPTable(1);
        tablaTotal.setWidthPercentage(100);
        PdfPCell cellTotal = new PdfPCell();
        cellTotal.setBackgroundColor(grisClaro);
        cellTotal.setBorderColor(azulHeader);
        cellTotal.setPadding(12);
        Paragraph pTotal = new Paragraph("TOTAL FACTURADO: " + formatoMonedaARS.format(factura.getTotal()), fontTotal);
        pTotal.setAlignment(Element.ALIGN_RIGHT);
        cellTotal.addElement(pTotal);
        tablaTotal.addCell(cellTotal);
        document.add(tablaTotal);

        document.close();

        // Abre automáticamente el PDF en el visor del sistema (desde donde se puede imprimir)
        if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().open(archivoPdf);
        }
        return archivoPdf;
    }
}