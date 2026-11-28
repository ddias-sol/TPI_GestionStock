package com.mayorista.gui;

import com.mayorista.config.JPAUtil;
import com.mayorista.dao.ArticuloDAO;
import com.mayorista.dao.FacturaDAO;
import com.mayorista.model.Articulo;
import com.mayorista.model.Cliente;
import com.mayorista.model.DetalleFactura;
import com.mayorista.model.Factura;
import com.mayorista.observer.StockObserver;
import com.mayorista.service.FacturaPdfService;

import javax.persistence.EntityManager;
import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.io.File;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PanelVentasFacturacion extends JPanel {

    private final ArticuloDAO articuloDAO;
    private final FacturaDAO facturaDAO;
    private final FacturaPdfService pdfService;
    private final StockObserver stockObserver;
    private final Runnable onVentaConfirmada;
    private final DecimalFormat formatoMonedaARS;
    private final DateTimeFormatter formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Color AZUL_HEADER = Color.decode("#0A2540");
    private final Color AZUL_ACCENT = Color.decode("#635BFF");
    private final Color AZUL_BOTON = Color.decode("#0052CC");
    private final Color CELESTE_BORDE = Color.decode("#E2E8F0");
    private final Color BLANCO = Color.WHITE;
    private final Color FONDO_GENERAL = Color.decode("#F8FAFC");

    // Nueva Factura
    private JComboBox<Cliente> cmbClientes;
    private JTextField txtNroFactura;
    private JComboBox<Articulo> cmbArticulos;
    private JTextField txtCantidad;
    private DefaultTableModel modelCarrito;
    private JLabel lblTotalFactura;
    private final List<DetalleFactura> detallesTemporales = new ArrayList<>();

    // Historial de Facturas (para recuperar y reimprimir)
    private JTable tablaFacturas;
    private DefaultTableModel modelFacturas;
    private List<Factura> facturasCargadas = new ArrayList<>();

    public PanelVentasFacturacion(ArticuloDAO articuloDAO, StockObserver stockObserver, Runnable onVentaConfirmada) {
        this.articuloDAO = articuloDAO;
        this.facturaDAO = new FacturaDAO();
        this.pdfService = new FacturaPdfService();
        this.stockObserver = stockObserver;
        this.onVentaConfirmada = onVentaConfirmada;

        DecimalFormatSymbols simbolosARS = new DecimalFormatSymbols(Locale.forLanguageTag("es-AR"));
        simbolosARS.setGroupingSeparator('.');
        simbolosARS.setDecimalSeparator(',');
        this.formatoMonedaARS = new DecimalFormat("$ #,##0.00", simbolosARS);

        setLayout(new GridLayout(1, 2, 15, 0));
        setBackground(FONDO_GENERAL);
        setBorder(new EmptyBorder(15, 20, 15, 20));

        add(crearPanelNuevaFactura());
        add(crearPanelHistorialFacturas());

        recargarDatos();
    }

    private JPanel crearPanelNuevaFactura() {
        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBackground(BLANCO);
        card.setBorder(new CompoundBorder(
                new LineBorder(CELESTE_BORDE, 1, true),
                new EmptyBorder(15, 18, 15, 18)
        ));

        JLabel lblTitulo = new JLabel("<html><h3 style='color:#0A2540; margin:0;'>Emitir Nueva Factura de Venta</h3><span style='color:#64748B; font-size:11px;'>Descuenta stock, dispara alertas Observer y genera PDF</span></html>");
        card.add(lblTitulo, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(BLANCO);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        cmbClientes = new JComboBox<>();
        cmbClientes.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Cliente c) {
                    setText(c.getCodigo() + " - " + c.getNombreCompleto() + " (DNI: " + c.getDni() + ")");
                }
                return this;
            }
        });

        txtNroFactura = new JTextField(generarSiguienteNroFactura());

        cmbArticulos = new JComboBox<>();
        cmbArticulos.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Articulo a) {
                    setText("[" + a.getCodigo() + "] " + a.getDescripcion() + " | " + formatoMonedaARS.format(a.getPrecioUnitario()) + " (Stock: " + a.getStockActual() + ")");
                }
                return this;
            }
        });

        txtCantidad = new JTextField(10);
        txtCantidad.setMinimumSize(new Dimension(90, 28));
        txtCantidad.setPreferredSize(new Dimension(110, 28));
        JButton btnAgregar = crearBoton("+ Agregar Artículo", AZUL_BOTON);
        btnAgregar.addActionListener(e -> agregarItem());

        gbc.gridx = 0; gbc.gridy = 0; form.add(new JLabel("Cliente:"), gbc);
        gbc.gridx = 1; gbc.gridy = 0; gbc.gridwidth = 3; form.add(cmbClientes, gbc);

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 1; form.add(new JLabel("N° Factura:"), gbc);
        gbc.gridx = 1; gbc.gridy = 1; gbc.gridwidth = 3; form.add(txtNroFactura, gbc);

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 2; form.add(new JLabel("Artículo:"), gbc);
        gbc.gridx = 1; gbc.gridy = 2; gbc.gridwidth = 3; form.add(cmbArticulos, gbc);

        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 3; form.add(new JLabel("Cantidad:"), gbc);
        gbc.gridx = 1; gbc.gridy = 3; form.add(txtCantidad, gbc);
        gbc.gridx = 2; gbc.gridy = 3; gbc.gridwidth = 2; form.add(btnAgregar, gbc);

        String[] cols = {"Artículo", "Cant.", "Precio Unit.", "Subtotal"};
        modelCarrito = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable tablaCarrito = new JTable(modelCarrito);
        tablaCarrito.setRowHeight(26);
        estilizarHeader(tablaCarrito);

        JPanel centro = new JPanel(new BorderLayout(8, 8));
        centro.setBackground(BLANCO);
        centro.add(form, BorderLayout.NORTH);
        centro.add(new JScrollPane(tablaCarrito), BorderLayout.CENTER);
        card.add(centro, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(8, 8));
        footer.setBackground(BLANCO);
        lblTotalFactura = new JLabel("Total: $ 0,00");
        lblTotalFactura.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTotalFactura.setForeground(AZUL_HEADER);

        JButton btnQuitar = crearBoton("Quitar", Color.decode("#DC2626"));
        btnQuitar.addActionListener(e -> {
            int row = tablaCarrito.getSelectedRow();
            if (row >= 0) {
                detallesTemporales.remove(row);
                modelCarrito.removeRow(row);
                actualizarTotal();
            }
        });

        JButton btnEmitir = crearBoton("Emitir Factura y Abrir PDF", AZUL_ACCENT);
        btnEmitir.addActionListener(e -> confirmarYEmitirFactura());

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setBackground(BLANCO);
        btns.add(btnQuitar);
        btns.add(btnEmitir);

        footer.add(lblTotalFactura, BorderLayout.WEST);
        footer.add(btns, BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);

        return card;
    }

    private JPanel crearPanelHistorialFacturas() {
        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBackground(BLANCO);
        card.setBorder(new CompoundBorder(
                new LineBorder(CELESTE_BORDE, 1, true),
                new EmptyBorder(15, 18, 15, 18)
        ));

        JLabel lblTitulo = new JLabel("<html><h3 style='color:#0A2540; margin:0;'>Facturas Guardadas en Base de Datos</h3><span style='color:#64748B; font-size:11px;'>Seleccioná una factura para exportar a PDF o imprimir</span></html>");
        card.add(lblTitulo, BorderLayout.NORTH);

        String[] cols = {"N° Factura", "Fecha", "Cliente", "Total ($ ARS)"};
        modelFacturas = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        tablaFacturas = new JTable(modelFacturas);
        tablaFacturas.setRowHeight(28);
        estilizarHeader(tablaFacturas);

        card.add(new JScrollPane(tablaFacturas), BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setBackground(BLANCO);

        JButton btnRefrescar = crearBoton("Actualizar Lista", Color.decode("#475569"));
        btnRefrescar.addActionListener(e -> recargarDatos());

        JButton btnImprimirPdf = crearBoton("Exportar / Imprimir PDF Seleccionada", AZUL_BOTON);
        btnImprimirPdf.addActionListener(e -> reimprimirFacturaSeleccionada());

        footer.add(btnRefrescar);
        footer.add(btnImprimirPdf);
        card.add(footer, BorderLayout.SOUTH);

        return card;
    }

    private void agregarItem() {
        try {
            Articulo art = (Articulo) cmbArticulos.getSelectedItem();
            if (art == null) return;
            int cant = Integer.parseInt(txtCantidad.getText().trim());
            if (cant <= 0) {
                JOptionPane.showMessageDialog(this, "La cantidad debe ser mayor a 0.", "Atención", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (art.getStockActual() < cant) {
                JOptionPane.showMessageDialog(this, "Stock insuficiente. Disponible: " + art.getStockActual(), "Stock Insuficiente", JOptionPane.WARNING_MESSAGE);
                return;
            }

            DetalleFactura det = new DetalleFactura(art, cant);
            detallesTemporales.add(det);
            modelCarrito.addRow(new Object[]{
                    art.getDescripcion(),
                    cant,
                    formatoMonedaARS.format(art.getPrecioUnitario()),
                    formatoMonedaARS.format(det.getSubtotal())
            });
            txtCantidad.setText("");
            actualizarTotal();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Ingresá una cantidad numérica válida.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void confirmarYEmitirFactura() {
        try {
            Cliente cli = (Cliente) cmbClientes.getSelectedItem();
            String nro = txtNroFactura.getText().trim();
            if (cli == null || nro.isEmpty() || detallesTemporales.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Seleccioná un cliente, ingresá un N° de factura y agregá artículos.", "Datos incompletos", JOptionPane.WARNING_MESSAGE);
                return;
            }

            String fechaHoy = LocalDate.now().format(formatoFecha);
            Factura factura = new Factura(nro, cli, fechaHoy);
            for (DetalleFactura det : detallesTemporales) {
                factura.agregarDetalle(det);
            }

            facturaDAO.registrarFactura(factura);

            // Verificar alertas Observer en los artículos vendidos
            for (DetalleFactura det : detallesTemporales) {
                Articulo artActualizado = articuloDAO.buscarArticuloPorCodigo(det.getArticulo().getCodigo());
                if (artActualizado != null && artActualizado.getStockActual() <= artActualizado.getStockMinimo() && stockObserver != null) {
                    stockObserver.enStockMinimoAlcanzado(artActualizado);
                }
            }

            File pdf = pdfService.generarYAbrirPdf(factura);
            JOptionPane.showMessageDialog(this, "¡Factura emitida y guardada con éxito!\nArchivo PDF generado en:\n" + pdf.getAbsolutePath(), "Facturación Exitosa", JOptionPane.INFORMATION_MESSAGE);

            detallesTemporales.clear();
            modelCarrito.setRowCount(0);
            actualizarTotal();
            recargarDatos();
            txtNroFactura.setText(generarSiguienteNroFactura());
            if (onVentaConfirmada != null) onVentaConfirmada.run();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al emitir factura: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void reimprimirFacturaSeleccionada() {
        int row = tablaFacturas.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Seleccioná una factura de la tabla derecha.", "Atención", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            Factura seleccionada = facturasCargadas.get(row);
            Factura completa = facturaDAO.buscarPorIdConDetalles(seleccionada.getId());
            pdfService.generarYAbrirPdf(completa);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "No se pudo generar el PDF: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public void recargarDatos() {
        cmbClientes.removeAllItems();
        EntityManager em = JPAUtil.getEntityManagerFactory().createEntityManager();
        try {
            List<Cliente> clientes = em.createQuery("SELECT c FROM Cliente c ORDER BY c.apellido", Cliente.class).getResultList();
            for (Cliente c : clientes) cmbClientes.addItem(c);
        } finally {
            em.close();
        }

        cmbArticulos.removeAllItems();
        List<Articulo> articulos = articuloDAO.obtenerTodosArticulos();
        if (articulos != null) {
            for (Articulo a : articulos) cmbArticulos.addItem(a);
        }

        facturasCargadas = facturaDAO.listarTodas();
        modelFacturas.setRowCount(0);
        for (Factura f : facturasCargadas) {
            modelFacturas.addRow(new Object[]{
                    f.getNumeroFactura(),
                    f.getFechaEmision(),
                    f.getCliente().getNombreCompleto(),
                    formatoMonedaARS.format(f.getTotal())
            });
        }
    }

    private String generarSiguienteNroFactura() {
        int siguiente = (facturasCargadas != null ? facturasCargadas.size() : 0) + 1;
        return String.format("FAC-0001-%06d", siguiente);
    }

    private void actualizarTotal() {
        double total = detallesTemporales.stream().mapToDouble(DetalleFactura::getSubtotal).sum();
        lblTotalFactura.setText("Total: " + formatoMonedaARS.format(total));
    }

    private void estilizarHeader(JTable tabla) {
        JTableHeader header = tabla.getTableHeader();
        header.setFont(new Font("Segoe UI", Font.BOLD, 12));
        header.setBackground(AZUL_HEADER);
        header.setForeground(BLANCO);
        header.setPreferredSize(new Dimension(100, 30));
    }

    private JButton crearBoton(String texto, Color colorFondo) {
        JButton btn = new JButton(texto);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setBackground(colorFondo);
        btn.setForeground(BLANCO);
        btn.setFocusPainted(false);
        btn.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btn.setBorder(new CompoundBorder(
                new LineBorder(colorFondo.darker(), 1, true),
                new EmptyBorder(7, 14, 7, 14)
        ));
        return btn;
    }
}