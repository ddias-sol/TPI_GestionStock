package com.mayorista.gui;

import com.mayorista.config.JPAUtil;
import com.mayorista.dao.ArticuloDAO;
import com.mayorista.dao.CompraProveedorDAO;
import com.mayorista.model.Articulo;
import com.mayorista.model.CompraProveedor;
import com.mayorista.model.DetalleCompra;
import com.mayorista.model.Proveedor;

import javax.persistence.EntityManager;
import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PanelComprasProveedores extends JPanel {

    private final CompraProveedorDAO compraDAO;
    private final ArticuloDAO articuloDAO;
    private final Runnable onStockActualizado;
    private final DecimalFormat formatoMonedaARS;
    private final DateTimeFormatter formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // Paleta de colores idéntica a MainFrame
    private final Color AZUL_HEADER = Color.decode("#0A2540");
    private final Color AZUL_ACCENT = Color.decode("#635BFF");
    private final Color AZUL_BOTON = Color.decode("#0052CC");
    private final Color CELESTE_BORDE = Color.decode("#E2E8F0");
    private final Color BLANCO = Color.WHITE;
    private final Color FONDO_GENERAL = Color.decode("#F8FAFC");
    private final Color TEXTO_DARK = Color.decode("#1E293B");

    // Componentes de Nueva Compra
    private JComboBox<Proveedor> cmbProveedores;
    private JTextField txtNroComprobante;
    private JTextField txtFechaCompra;
    private JComboBox<Articulo> cmbArticulos;
    private JTextField txtCantidad;
    private JTextField txtCostoUnitario;
    private DefaultTableModel modelCarrito;
    private JLabel lblTotalCompra;
    private final List<DetalleCompra> detallesTemporales = new ArrayList<>();

    // Componentes de Historial y Filtro por Fechas
    private JTextField txtFechaDesde;
    private JTextField txtFechaHasta;
    private DefaultTableModel modelHistorial;

    public PanelComprasProveedores(ArticuloDAO articuloDAO, Runnable onStockActualizado) {
        this.compraDAO = new CompraProveedorDAO();
        this.articuloDAO = articuloDAO;
        this.onStockActualizado = onStockActualizado;

        DecimalFormatSymbols simbolosARS = new DecimalFormatSymbols(Locale.forLanguageTag("es-AR"));
        simbolosARS.setGroupingSeparator('.');
        simbolosARS.setDecimalSeparator(',');
        this.formatoMonedaARS = new DecimalFormat("$ #,##0.00", simbolosARS);

        setLayout(new GridLayout(1, 2, 15, 0));
        setBackground(FONDO_GENERAL);
        setBorder(new EmptyBorder(15, 20, 15, 20));

        add(crearPanelNuevaCompra());
        add(crearPanelHistorialCompras());

        recargarCombos();
        cargarHistorialCompleto();
    }

    private JPanel crearPanelNuevaCompra() {
        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBackground(BLANCO);
        card.setBorder(new CompoundBorder(
                new LineBorder(CELESTE_BORDE, 1, true),
                new EmptyBorder(15, 18, 15, 18)
        ));

        JLabel lblTitulo = new JLabel("<html><h3 style='color:#0A2540; margin:0;'>Registrar Compra a Proveedor</h3><span style='color:#64748B; font-size:11px;'>Aumenta automáticamente el stock en catálogo</span></html>");
        card.add(lblTitulo, BorderLayout.NORTH);

        // Formulario superior + carga de ítems
        JPanel formContainer = new JPanel(new GridBagLayout());
        formContainer.setBackground(BLANCO);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        cmbProveedores = new JComboBox<>();
        cmbProveedores.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Proveedor p) {
                    setText(p.getCodigo() + " - " + p.getRazonSocial());
                }
                return this;
            }
        });

        txtNroComprobante = new JTextField("FC-A-0001-00001");
        txtFechaCompra = new JTextField(LocalDate.now().format(formatoFecha));

        cmbArticulos = new JComboBox<>();
        cmbArticulos.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Articulo a) {
                    setText("[" + a.getCodigo() + "] " + a.getDescripcion() + " (Stock: " + a.getStockActual() + ")");
                }
                return this;
            }
        });

        txtCantidad = new JTextField(6);
        txtCostoUnitario = new JTextField(10);

        JButton btnAgregarItem = crearBoton("+ Agregar Ítem", AZUL_BOTON);
        btnAgregarItem.addActionListener(e -> agregarItemAlCarrito());

        // Fila 0: Proveedor
        gbc.gridx = 0; gbc.gridy = 0; formContainer.add(new JLabel("Proveedor:"), gbc);
        gbc.gridx = 1; gbc.gridy = 0; gbc.gridwidth = 3; formContainer.add(cmbProveedores, gbc);

        // Fila 1: Nro Comprobante y Fecha
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 1; formContainer.add(new JLabel("N° Factura:"), gbc);
        gbc.gridx = 1; gbc.gridy = 1; formContainer.add(txtNroComprobante, gbc);
        gbc.gridx = 2; gbc.gridy = 1; formContainer.add(new JLabel("Fecha (dd/MM/yyyy):"), gbc);
        gbc.gridx = 3; gbc.gridy = 1; formContainer.add(txtFechaCompra, gbc);

        // Fila 2: Artículo
        gbc.gridx = 0; gbc.gridy = 2; formContainer.add(new JLabel("Artículo:"), gbc);
        gbc.gridx = 1; gbc.gridy = 2; gbc.gridwidth = 3; formContainer.add(cmbArticulos, gbc);

        // Fila 3: Cantidad, Costo y Botón Agregar
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = 3; formContainer.add(new JLabel("Cantidad:"), gbc);
        gbc.gridx = 1; gbc.gridy = 3; formContainer.add(txtCantidad, gbc);
        gbc.gridx = 2; gbc.gridy = 3; formContainer.add(new JLabel("Costo Unit. ($):"), gbc);
        gbc.gridx = 3; gbc.gridy = 3; formContainer.add(txtCostoUnitario, gbc);

        gbc.gridx = 0; gbc.gridy = 4; gbc.gridwidth = 4;
        formContainer.add(btnAgregarItem, gbc);

        // Tabla de ítems agregados a la compra actual
        String[] colsCarrito = {"Artículo", "Cant.", "Costo Unit.", "Subtotal"};
        modelCarrito = new DefaultTableModel(colsCarrito, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable tablaCarrito = new JTable(modelCarrito);
        tablaCarrito.setRowHeight(26);
        estilizarHeaderTabla(tablaCarrito);

        JPanel centroCompra = new JPanel(new BorderLayout(8, 8));
        centroCompra.setBackground(BLANCO);
        centroCompra.add(formContainer, BorderLayout.NORTH);
        centroCompra.add(new JScrollPane(tablaCarrito), BorderLayout.CENTER);

        card.add(centroCompra, BorderLayout.CENTER);

        // Footer con Total y Confirmar
        JPanel footer = new JPanel(new BorderLayout(10, 10));
        footer.setBackground(BLANCO);
        lblTotalCompra = new JLabel("Total Compra: $ 0,00");
        lblTotalCompra.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTotalCompra.setForeground(AZUL_HEADER);

        JButton btnQuitar = crearBoton("Quitar Fila", Color.decode("#DC2626"));
        btnQuitar.addActionListener(e -> {
            int row = tablaCarrito.getSelectedRow();
            if (row >= 0) {
                detallesTemporales.remove(row);
                modelCarrito.removeRow(row);
                actualizarTotalLabel();
            }
        });

        JButton btnGuardarCompra = crearBoton("Confirmar Compra y Sumar Stock", AZUL_ACCENT);
        btnGuardarCompra.addActionListener(e -> confirmarCompra());

        JPanel botonesFooter = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        botonesFooter.setBackground(BLANCO);
        botonesFooter.add(btnQuitar);
        botonesFooter.add(btnGuardarCompra);

        footer.add(lblTotalCompra, BorderLayout.WEST);
        footer.add(botonesFooter, BorderLayout.EAST);

        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    private JPanel crearPanelHistorialCompras() {
        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBackground(BLANCO);
        card.setBorder(new CompoundBorder(
                new LineBorder(CELESTE_BORDE, 1, true),
                new EmptyBorder(15, 18, 15, 18)
        ));

        JPanel topHistorial = new JPanel(new BorderLayout(8, 8));
        topHistorial.setBackground(BLANCO);

        JLabel lblTitulo = new JLabel("<html><h3 style='color:#0A2540; margin:0;'>Historial de Compras a Proveedores</h3><span style='color:#64748B; font-size:11px;'>Filtrado por rango de fechas</span></html>");
        topHistorial.add(lblTitulo, BorderLayout.NORTH);

        // Barra de Filtro por Fechas
        JPanel panelFiltro = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        panelFiltro.setBackground(FONDO_GENERAL);
        panelFiltro.setBorder(new LineBorder(CELESTE_BORDE, 1, true));

        txtFechaDesde = new JTextField(LocalDate.now().minusMonths(1).format(formatoFecha), 8);
        txtFechaHasta = new JTextField(LocalDate.now().format(formatoFecha), 8);

        JButton btnFiltrar = crearBoton("Filtrar", AZUL_BOTON);
        btnFiltrar.addActionListener(e -> filtrarHistorialPorFechas());

        JButton btnVerTodas = crearBoton("Ver Todas", Color.decode("#475569"));
        btnVerTodas.addActionListener(e -> {
            recargarCombos();
            cargarHistorialCompleto();
        });

        panelFiltro.add(new JLabel("Desde:"));
        panelFiltro.add(txtFechaDesde);
        panelFiltro.add(new JLabel("Hasta:"));
        panelFiltro.add(txtFechaHasta);
        panelFiltro.add(btnFiltrar);
        panelFiltro.add(btnVerTodas);

        topHistorial.add(panelFiltro, BorderLayout.SOUTH);
        card.add(topHistorial, BorderLayout.NORTH);

        String[] colsHistorial = {"Fecha", "N° Comprobante", "Proveedor", "Ítems", "Total ($ ARS)"};
        modelHistorial = new DefaultTableModel(colsHistorial, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable tablaHistorial = new JTable(modelHistorial);
        tablaHistorial.setRowHeight(28);
        estilizarHeaderTabla(tablaHistorial);

        card.add(new JScrollPane(tablaHistorial), BorderLayout.CENTER);
        return card;
    }

    private void agregarItemAlCarrito() {
        try {
            Articulo art = (Articulo) cmbArticulos.getSelectedItem();
            if (art == null) {
                JOptionPane.showMessageDialog(this, "Seleccioná un artículo.", "Atención", JOptionPane.WARNING_MESSAGE);
                return;
            }
            int cant = Integer.parseInt(txtCantidad.getText().trim());
            double costo = Double.parseDouble(txtCostoUnitario.getText().trim().replace(",", "."));

            if (cant <= 0 || costo <= 0) {
                JOptionPane.showMessageDialog(this, "La cantidad y el costo deben ser mayores a 0.", "Atención", JOptionPane.WARNING_MESSAGE);
                return;
            }

            DetalleCompra det = new DetalleCompra(art, cant, costo);
            detallesTemporales.add(det);

            modelCarrito.addRow(new Object[]{
                    art.getDescripcion(),
                    cant,
                    formatoMonedaARS.format(costo),
                    formatoMonedaARS.format(det.getSubtotal())
            });

            txtCantidad.setText("");
            txtCostoUnitario.setText("");
            actualizarTotalLabel();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Ingresá valores numéricos válidos para cantidad y costo.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void confirmarCompra() {
        try {
            Proveedor prov = (Proveedor) cmbProveedores.getSelectedItem();
            String nro = txtNroComprobante.getText().trim();
            LocalDate fecha = LocalDate.parse(txtFechaCompra.getText().trim(), formatoFecha);

            if (prov == null || nro.isEmpty() || detallesTemporales.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Completá el proveedor, el N° de comprobante y agregá al menos un artículo.", "Datos incompletos", JOptionPane.WARNING_MESSAGE);
                return;
            }

            CompraProveedor compra = new CompraProveedor(nro, fecha, prov);
            for (DetalleCompra det : detallesTemporales) {
                compra.agregarDetalle(det);
            }

            compraDAO.registrarCompra(compra);

            JOptionPane.showMessageDialog(this, "¡Compra registrada con éxito!\nEl stock de los artículos fue actualizado automáticamente.", "Compra Confirmada", JOptionPane.INFORMATION_MESSAGE);

            // Limpiar formulario y refrescar tablas
            detallesTemporales.clear();
            modelCarrito.setRowCount(0);
            actualizarTotalLabel();
            recargarCombos();
            cargarHistorialCompleto();
            if (onStockActualizado != null) {
                onStockActualizado.run(); // Refresca el inventario en MainFrame
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error al registrar compra (verificá el formato de fecha dd/MM/yyyy): " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void filtrarHistorialPorFechas() {
        try {
            LocalDate desde = LocalDate.parse(txtFechaDesde.getText().trim(), formatoFecha);
            LocalDate hasta = LocalDate.parse(txtFechaHasta.getText().trim(), formatoFecha);
            List<CompraProveedor> lista = compraDAO.listarPorRangoFechas(desde, hasta);
            llenarTablaHistorial(lista);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Formato de fecha inválido. Usá dd/MM/yyyy (ej: 28/11/2026).", "Fecha Inválida", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void cargarHistorialCompleto() {
        llenarTablaHistorial(compraDAO.listarTodas());
    }

    private void llenarTablaHistorial(List<CompraProveedor> compras) {
        modelHistorial.setRowCount(0);
        if (compras == null) return;
        for (CompraProveedor c : compras) {
            modelHistorial.addRow(new Object[]{
                    c.getFechaCompra().format(formatoFecha),
                    c.getNumeroComprobante(),
                    c.getProveedor().getRazonSocial(),
                    c.getDetalles().size() + " art.",
                    formatoMonedaARS.format(c.getTotal())
            });
        }
    }

    public void recargarCombos() {
        cmbProveedores.removeAllItems();
        EntityManager em = JPAUtil.getEntityManagerFactory().createEntityManager();
        try {
            List<Proveedor> proveedores = em.createQuery("SELECT p FROM Proveedor p ORDER BY p.razonSocial", Proveedor.class).getResultList();
            for (Proveedor p : proveedores) cmbProveedores.addItem(p);
        } finally {
            em.close();
        }

        cmbArticulos.removeAllItems();
        List<Articulo> articulos = articuloDAO.obtenerTodosArticulos();
        if (articulos != null) {
            for (Articulo a : articulos) cmbArticulos.addItem(a);
        }
    }

    private void actualizarTotalLabel() {
        double total = detallesTemporales.stream().mapToDouble(DetalleCompra::getSubtotal).sum();
        lblTotalCompra.setText("Total Compra: " + formatoMonedaARS.format(total));
    }

    private void estilizarHeaderTabla(JTable tabla) {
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