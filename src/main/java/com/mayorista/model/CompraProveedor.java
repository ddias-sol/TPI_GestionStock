package com.mayorista.model;

import javax.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "compras_proveedores")
public class CompraProveedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "numero_comprobante", nullable = false)
    private String numeroComprobante;

    @Column(name = "fecha_compra", nullable = false)
    private LocalDate fechaCompra;

    @ManyToOne(optional = false)
    @JoinColumn(name = "proveedor_id")
    private Proveedor proveedor;

    @OneToMany(mappedBy = "compra", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<DetalleCompra> detalles = new ArrayList<>();

    @Column(nullable = false)
    private double total;

    public CompraProveedor() {}

    public CompraProveedor(String numeroComprobante, LocalDate fechaCompra, Proveedor proveedor) {
        this.numeroComprobante = numeroComprobante;
        this.fechaCompra = fechaCompra;
        this.proveedor = proveedor;
    }

    public void agregarDetalle(DetalleCompra detalle) {
        detalle.setCompra(this);
        this.detalles.add(detalle);
        recalcularTotal();
    }

    public void recalcularTotal() {
        this.total = detalles.stream().mapToDouble(DetalleCompra::getSubtotal).sum();
    }

    public Long getId() { return id; }
    public String getNumeroComprobante() { return numeroComprobante; }
    public void setNumeroComprobante(String numeroComprobante) { this.numeroComprobante = numeroComprobante; }
    public LocalDate getFechaCompra() { return fechaCompra; }
    public void setFechaCompra(LocalDate fechaCompra) { this.fechaCompra = fechaCompra; }
    public Proveedor getProveedor() { return proveedor; }
    public void setProveedor(Proveedor proveedor) { this.proveedor = proveedor; }
    public List<DetalleCompra> getDetalles() { return detalles; }
    public double getTotal() { return total; }
}