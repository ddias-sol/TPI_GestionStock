package com.mayorista.model;

import javax.persistence.*;

@Entity
@Table(name = "detalles_compra")
public class DetalleCompra {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "compra_id")
    private CompraProveedor compra;

    @ManyToOne(optional = false)
    @JoinColumn(name = "articulo_id")
    private Articulo articulo;

    @Column(nullable = false)
    private int cantidad;

    @Column(name = "costo_unitario", nullable = false)
    private double costoUnitario;

    @Column(nullable = false)
    private double subtotal;

    public DetalleCompra() {}

    public DetalleCompra(Articulo articulo, int cantidad, double costoUnitario) {
        this.articulo = articulo;
        this.cantidad = cantidad;
        this.costoUnitario = costoUnitario;
        this.subtotal = cantidad * costoUnitario;
    }

    public Long getId() { return id; }
    public CompraProveedor getCompra() { return compra; }
    public void setCompra(CompraProveedor compra) { this.compra = compra; }
    public Articulo getArticulo() { return articulo; }
    public int getCantidad() { return cantidad; }
    public double getCostoUnitario() { return costoUnitario; }
    public double getSubtotal() { return subtotal; }
}
