package com.mayorista.gui;

import com.mayorista.dao.ArticuloDAO;
import com.mayorista.model.Articulo;
import com.mayorista.model.Cliente;
import com.mayorista.model.Proveedor;
import com.mayorista.model.Rubro;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;

public class PanelABMEntidades {

    private final ArticuloDAO dao;
    private final Component parent;
    private final Runnable onDatosModificados;

    public PanelABMEntidades(Component parent, ArticuloDAO dao, Runnable onDatosModificados) {
        this.parent = parent;
        this.dao = dao;
        this.onDatosModificados = onDatosModificados;
    }

    // --- EDITAR Y ELIMINAR ARTÍCULO DESDE MAINFRAME ---
    public void editarArticulo(Articulo articulo) {
        if (articulo == null) {
            JOptionPane.showMessageDialog(parent, "Selecciona un artículo de la tabla primero.");
            return;
        }
        JDialog dialog = new JDialog((java.awt.Frame) null, "Editar Producto - Código " + articulo.getCodigo(), true);
        dialog.setSize(420, 320);
        dialog.setLocationRelativeTo(parent);
        dialog.setLayout(new GridLayout(7, 2, 8, 8));

        JTextField txtDesc = new JTextField(articulo.getDescripcion());
        JTextField txtPrecio = new JTextField(String.valueOf(articulo.getPrecioUnitario()));
        JTextField txtStock = new JTextField(String.valueOf(articulo.getStockActual()));
        JTextField txtMin = new JTextField(String.valueOf(articulo.getStockMinimo()));

        List<Rubro> rubros = dao.listarRubros();
        JComboBox<Rubro> cbRubro = new JComboBox<>(rubros.toArray(new Rubro[0]));
        if (articulo.getRubro() != null) {
            for (int i = 0; i < rubros.size(); i++) {
                if (rubros.get(i).getId().equals(articulo.getRubro().getId())) {
                    cbRubro.setSelectedIndex(i);
                    break;
                }
            }
        }

        List<Proveedor> proveedores = dao.listarProveedores();
        JComboBox<Proveedor> cbProv = new JComboBox<>(proveedores.toArray(new Proveedor[0]));
        if (articulo.getProveedor() != null) {
            for (int i = 0; i < proveedores.size(); i++) {
                if (proveedores.get(i).getId().equals(articulo.getProveedor().getId())) {
                    cbProv.setSelectedIndex(i);
                    break;
                }
            }
        }

        dialog.add(new JLabel("  Descripción:")); dialog.add(txtDesc);
        dialog.add(new JLabel("  Precio Unitario:")); dialog.add(txtPrecio);
        dialog.add(new JLabel("  Stock Actual:")); dialog.add(txtStock);
        dialog.add(new JLabel("  Stock Mínimo:")); dialog.add(txtMin);
        dialog.add(new JLabel("  Rubro:")); dialog.add(cbRubro);
        dialog.add(new JLabel("  Proveedor:")); dialog.add(cbProv);

        JButton btnGuardar = new JButton("Guardar Cambios");
        JButton btnCancelar = new JButton("Cancelar");
        btnGuardar.addActionListener(e -> {
            try {
                articulo.setDescripcion(txtDesc.getText().trim());
                articulo.setPrecioUnitario(Double.parseDouble(txtPrecio.getText().trim()));
                articulo.setStockActual(Integer.parseInt(txtStock.getText().trim()));
                articulo.setStockMinimo(Integer.parseInt(txtMin.getText().trim()));
                articulo.setRubro((Rubro) cbRubro.getSelectedItem());
                articulo.setProveedor((Proveedor) cbProv.getSelectedItem());
                dao.actualizar(articulo);
                dialog.dispose();
                if (onDatosModificados != null) onDatosModificados.run();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(dialog, "Revisa los valores ingresados: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        btnCancelar.addActionListener(e -> dialog.dispose());

        dialog.add(btnGuardar);
        dialog.add(btnCancelar);
        dialog.setVisible(true);
    }

    public void eliminarArticulo(Articulo articulo) {
        if (articulo == null) {
            JOptionPane.showMessageDialog(parent, "Selecciona un artículo de la tabla primero.");
            return;
        }
        int resp = JOptionPane.showConfirmDialog(
                parent,
                "¿Eliminar el artículo '" + articulo.getDescripcion() + "' (Código " + articulo.getCodigo() + ")?",
                "Confirmar Baja",
                JOptionPane.YES_NO_OPTION);
        if (resp == JOptionPane.YES_OPTION) {
            try {
                dao.eliminar(Articulo.class, articulo.getId());
                if (onDatosModificados != null) onDatosModificados.run();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(parent, ex.getMessage(), "Error al eliminar", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // --- PANEL ABM RUBROS ---
    public JPanel crearPanelRubros() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        DefaultTableModel modelo = new DefaultTableModel(new Object[]{"ID", "Código", "Nombre", "Descripción"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tabla = new JTable(modelo);
        Runnable recargar = () -> {
            modelo.setRowCount(0);
            for (Rubro r : dao.listarRubros()) {
                modelo.addRow(new Object[]{r.getId(), r.getCodigo(), r.getNombre(), r.getDescripcion()});
            }
        };
        recargar.run();

        JButton btnNuevo = new JButton("[+] Nuevo Rubro");
        JButton btnEditar = new JButton("Editar");
        JButton btnEliminar = new JButton("Eliminar");

        btnNuevo.addActionListener(e -> {
            JTextField txtCod = new JTextField();
            JTextField txtNom = new JTextField();
            JTextField txtDesc = new JTextField();
            Object[] campos = {"Código:", txtCod, "Nombre:", txtNom, "Descripción:", txtDesc};
            if (JOptionPane.showConfirmDialog(panel, campos, "Alta de Rubro", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                try {
                    Rubro r = new Rubro(Integer.parseInt(txtCod.getText().trim()), txtNom.getText().trim(), txtDesc.getText().trim());
                    dao.guardar(r);
                    recargar.run();
                    if (onDatosModificados != null) onDatosModificados.run();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(panel, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        btnEditar.addActionListener(e -> {
            int fila = tabla.getSelectedRow();
            if (fila < 0) { JOptionPane.showMessageDialog(panel, "Selecciona un rubro."); return; }
            int codigo = (int) modelo.getValueAt(fila, 1);
            Rubro r = dao.buscarRubroPorCodigo(codigo);
            if (r == null) return;
            JTextField txtNom = new JTextField(r.getNombre());
            JTextField txtDesc = new JTextField(r.getDescripcion());
            Object[] campos = {"Nombre:", txtNom, "Descripción:", txtDesc};
            if (JOptionPane.showConfirmDialog(panel, campos, "Editar Rubro", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                r.setNombre(txtNom.getText().trim());
                r.setDescripcion(txtDesc.getText().trim());
                dao.actualizar(r);
                recargar.run();
                if (onDatosModificados != null) onDatosModificados.run();
            }
        });

        btnEliminar.addActionListener(e -> {
            int fila = tabla.getSelectedRow();
            if (fila < 0) { JOptionPane.showMessageDialog(panel, "Selecciona un rubro."); return; }
            Long id = (Long) modelo.getValueAt(fila, 0);
            if (JOptionPane.showConfirmDialog(panel, "¿Eliminar este rubro?", "Confirmar", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                try {
                    dao.eliminar(Rubro.class, id);
                    recargar.run();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(panel, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        JPanel sur = new JPanel(new FlowLayout(FlowLayout.LEFT));
        sur.add(btnNuevo); sur.add(btnEditar); sur.add(btnEliminar);
        panel.add(new JScrollPane(tabla), BorderLayout.CENTER);
        panel.add(sur, BorderLayout.SOUTH);
        return panel;
    }

    // --- PANEL ABM PROVEEDORES ---
    public JPanel crearPanelProveedores() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        DefaultTableModel modelo = new DefaultTableModel(
                new Object[]{"ID", "Código", "CUIL/CUIT", "Razón Social", "Dirección", "Teléfono", "Email"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tabla = new JTable(modelo);
        Runnable recargar = () -> {
            modelo.setRowCount(0);
            for (Proveedor p : dao.listarProveedores()) {
                modelo.addRow(new Object[]{
                    p.getId(), p.getCodigo(), p.getCuilCuit(), p.getRazonSocial(),
                    p.getDireccion(), p.getTelefono(), p.getEmail()
                });
            }
        };
        recargar.run();

        JButton btnNuevo = new JButton("[+] Nuevo Proveedor");
        JButton btnEditar = new JButton("Editar");
        JButton btnEliminar = new JButton("Eliminar");

        btnNuevo.addActionListener(e -> {
            JTextField txtCod = new JTextField();
            JTextField txtCuit = new JTextField();
            JTextField txtRazon = new JTextField();
            JTextField txtDir = new JTextField();
            JTextField txtTel = new JTextField();
            JTextField txtMail = new JTextField();
            Object[] campos = {
                "Código:", txtCod, "CUIL/CUIT:", txtCuit, "Razón Social:", txtRazon,
                "Dirección:", txtDir, "Teléfono:", txtTel, "Email:", txtMail
            };
            if (JOptionPane.showConfirmDialog(panel, campos, "Alta de Proveedor", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                try {
                    Proveedor p = new Proveedor(
                            Integer.parseInt(txtCod.getText().trim()), txtCuit.getText().trim(),
                            txtRazon.getText().trim(), txtDir.getText().trim(),
                            txtTel.getText().trim(), txtMail.getText().trim());
                    dao.guardar(p);
                    recargar.run();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(panel, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        btnEditar.addActionListener(e -> {
            int fila = tabla.getSelectedRow();
            if (fila < 0) { JOptionPane.showMessageDialog(panel, "Selecciona un proveedor."); return; }
            Proveedor p = dao.buscarProveedorPorCodigo((int) modelo.getValueAt(fila, 1));
            if (p == null) return;
            JTextField txtCuit = new JTextField(p.getCuilCuit());
            JTextField txtRazon = new JTextField(p.getRazonSocial());
            JTextField txtDir = new JTextField(p.getDireccion());
            JTextField txtTel = new JTextField(p.getTelefono());
            JTextField txtMail = new JTextField(p.getEmail());
            Object[] campos = {
                "CUIL/CUIT:", txtCuit, "Razón Social:", txtRazon,
                "Dirección:", txtDir, "Teléfono:", txtTel, "Email:", txtMail
            };
            if (JOptionPane.showConfirmDialog(panel, campos, "Editar Proveedor", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                p.setCuilCuit(txtCuit.getText().trim());
                p.setRazonSocial(txtRazon.getText().trim());
                p.setDireccion(txtDir.getText().trim());
                p.setTelefono(txtTel.getText().trim());
                p.setEmail(txtMail.getText().trim());
                dao.actualizar(p);
                recargar.run();
            }
        });

        btnEliminar.addActionListener(e -> {
            int fila = tabla.getSelectedRow();
            if (fila < 0) { JOptionPane.showMessageDialog(panel, "Selecciona un proveedor."); return; }
            Long id = (Long) modelo.getValueAt(fila, 0);
            if (JOptionPane.showConfirmDialog(panel, "¿Eliminar este proveedor?", "Confirmar", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                try {
                    dao.eliminar(Proveedor.class, id);
                    recargar.run();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(panel, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        JPanel sur = new JPanel(new FlowLayout(FlowLayout.LEFT));
        sur.add(btnNuevo); sur.add(btnEditar); sur.add(btnEliminar);
        panel.add(new JScrollPane(tabla), BorderLayout.CENTER);
        panel.add(sur, BorderLayout.SOUTH);
        return panel;
    }

    // --- PANEL ABM CLIENTES ---
    public JPanel crearPanelClientes() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        DefaultTableModel modelo = new DefaultTableModel(
                new Object[]{"ID", "Código", "Apellido", "Nombre", "DNI", "Dirección", "Teléfono", "Email"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable tabla = new JTable(modelo);
        Runnable recargar = () -> {
            modelo.setRowCount(0);
            for (Cliente c : dao.listarClientes()) {
                modelo.addRow(new Object[]{
                    c.getId(), c.getCodigo(), c.getApellido(), c.getNombre(),
                    c.getDni(), c.getDireccion(), c.getTelefono(), c.getEmail()
                });
            }
        };
        recargar.run();

        JButton btnNuevo = new JButton("[+] Nuevo Cliente");
        JButton btnEditar = new JButton("Editar");
        JButton btnEliminar = new JButton("Eliminar");

        btnNuevo.addActionListener(e -> {
            JTextField txtCod = new JTextField();
            JTextField txtApe = new JTextField();
            JTextField txtNom = new JTextField();
            JTextField txtDni = new JTextField();
            JTextField txtDir = new JTextField();
            JTextField txtTel = new JTextField();
            JTextField txtMail = new JTextField();
            Object[] campos = {
                "Código:", txtCod, "Apellido:", txtApe, "Nombre:", txtNom,
                "DNI:", txtDni, "Dirección:", txtDir, "Teléfono:", txtTel, "Email:", txtMail
            };
            if (JOptionPane.showConfirmDialog(panel, campos, "Alta de Cliente", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                try {
                    Cliente c = new Cliente(
                            Integer.parseInt(txtCod.getText().trim()), txtApe.getText().trim(),
                            txtNom.getText().trim(), txtDni.getText().trim(),
                            txtDir.getText().trim(), txtTel.getText().trim(), txtMail.getText().trim());
                    dao.guardar(c);
                    recargar.run();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(panel, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        btnEditar.addActionListener(e -> {
            int fila = tabla.getSelectedRow();
            if (fila < 0) { JOptionPane.showMessageDialog(panel, "Selecciona un cliente."); return; }
            Cliente c = dao.buscarClientePorCodigo((int) modelo.getValueAt(fila, 1));
            if (c == null) return;
            JTextField txtApe = new JTextField(c.getApellido());
            JTextField txtNom = new JTextField(c.getNombre());
            JTextField txtDni = new JTextField(c.getDni());
            JTextField txtDir = new JTextField(c.getDireccion());
            JTextField txtTel = new JTextField(c.getTelefono());
            JTextField txtMail = new JTextField(c.getEmail());
            Object[] campos = {
                "Apellido:", txtApe, "Nombre:", txtNom, "DNI:", txtDni,
                "Dirección:", txtDir, "Teléfono:", txtTel, "Email:", txtMail
            };
            if (JOptionPane.showConfirmDialog(panel, campos, "Editar Cliente", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                c.setApellido(txtApe.getText().trim());
                c.setNombre(txtNom.getText().trim());
                c.setDni(txtDni.getText().trim());
                c.setDireccion(txtDir.getText().trim());
                c.setTelefono(txtTel.getText().trim());
                c.setEmail(txtMail.getText().trim());
                dao.actualizar(c);
                recargar.run();
            }
        });

        btnEliminar.addActionListener(e -> {
            int fila = tabla.getSelectedRow();
            if (fila < 0) { JOptionPane.showMessageDialog(panel, "Selecciona un cliente."); return; }
            Long id = (Long) modelo.getValueAt(fila, 0);
            if (JOptionPane.showConfirmDialog(panel, "¿Eliminar este cliente?", "Confirmar", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                try {
                    dao.eliminar(Cliente.class, id);
                    recargar.run();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(panel, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        JPanel sur = new JPanel(new FlowLayout(FlowLayout.LEFT));
        sur.add(btnNuevo); sur.add(btnEditar); sur.add(btnEliminar);
        panel.add(new JScrollPane(tabla), BorderLayout.CENTER);
        panel.add(sur, BorderLayout.SOUTH);
        return panel;
    }
}