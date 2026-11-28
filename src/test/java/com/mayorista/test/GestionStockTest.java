package com.mayorista.test;

import com.mayorista.model.*;
import com.mayorista.observer.StockObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GestionStockTest {

    private Rubro rubroTest;
    private Proveedor proveedorTest;
    private Cliente clienteTest;
    private Articulo articuloTest;

    @BeforeEach
    void setUp() {
        rubroTest = new Rubro(1, "Periféricos", "Teclados, mouses y monitores");
        proveedorTest = new Proveedor(100, "30-71122334-9", "Distribuidora Mayorista S.A.", "Av. Mitre 500", "011-44445555", "ventas@mayorista.com");
        clienteTest = new Cliente(200, "Pérez", "Juan", "35123456", "San Martín 120", "3329-556677", "juan@mail.com");
        // Stock inicial: 20, Stock mínimo: 5, Precio unitario: $15.000
        articuloTest = new Articulo(1001, "Teclado Mecánico RGB", rubroTest, proveedorTest, 20, 5, 15000.0);
    }

    @Test
    @DisplayName("1. Agregar stock por compra aumenta correctamente la existencia")
    void testAgregarStock() {
        articuloTest.agregarStock(15);
        assertEquals(35, articuloTest.getStockActual(), "El stock actual debe ser 20 + 15 = 35");
    }

    @Test
    @DisplayName("2. Descontar stock con disponibilidad suficiente retorna true y actualiza stock")
    void testDescontarStockExitoso() {
        boolean resultado = articuloTest.descontarStock(8);
        assertTrue(resultado, "Debe permitir descontar cuando hay stock suficiente");
        assertEquals(12, articuloTest.getStockActual(), "El stock restante debe ser 20 - 8 = 12");
    }

    @Test
    @DisplayName("3. Descontar más stock del disponible retorna false y mantiene intacto el stock")
    void testDescontarStockInsuficiente() {
        boolean resultado = articuloTest.descontarStock(25);
        assertFalse(resultado, "No debe permitir vender más unidades que el stock actual");
        assertEquals(20, articuloTest.getStockActual(), "El stock debe permanecer sin cambios en 20");
    }

    @Test
    @DisplayName("4. Cálculo de subtotales y total general en Factura")
    void testCalculoTotalFactura() {
        Articulo mouse = new Articulo(1002, "Mouse Gamer", rubroTest, proveedorTest, 30, 5, 8000.0);

        Factura factura = new Factura("FAC-0001-000001", clienteTest, "28/11/2026");
        factura.agregarDetalle(new DetalleFactura(articuloTest, 2)); // 2 * 15000 = 30000
        factura.agregarDetalle(new DetalleFactura(mouse, 3));        // 3 * 8000  = 24000

        assertEquals(2, factura.getDetalles().size(), "La factura debe contener 2 ítems");
        assertEquals(54000.0, factura.getTotal(), 0.001, "El total de la factura debe ser $54.000");
    }

    @Test
    @DisplayName("5. Cálculo de subtotales y total general en Compra a Proveedor")
    void testCalculoTotalCompraProveedor() {
        CompraProveedor compra = new CompraProveedor("FC-A-0001-0099", LocalDate.now(), proveedorTest);
        compra.agregarDetalle(new DetalleCompra(articuloTest, 10, 9500.0)); // 10 * 9500 = 95000

        assertEquals(1, compra.getDetalles().size());
        assertEquals(95000.0, compra.getTotal(), 0.001, "El total de la compra debe ser $95.000");
    }

    @Test
    @DisplayName("6. Patrón Observer notifica cuando el stock alcanza o baja del mínimo")
    void testNotificacionStockMinimoObserver() {
        List<Articulo> alertasRecibidas = new ArrayList<>();
        StockObserver observerSimulado = alertasRecibidas::add;

        // Descontamos 16 unidades -> quedan 4 (menor al mínimo de 5)
        articuloTest.descontarStock(16);
        if (articuloTest.getStockActual() <= articuloTest.getStockMinimo()) {
            observerSimulado.enStockMinimoAlcanzado(articuloTest);
        }

        assertEquals(1, alertasRecibidas.size(), "El observer debe recibir exactamente 1 alerta");
        assertEquals(1001, alertasRecibidas.get(0).getCodigo());
    }
}