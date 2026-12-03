```mermaid
classDiagram
    direction TB

    class Cliente {
        -int id
        -String dni
        -String nombre
        -String apellido
    }

    class Factura {
        -int numero
        -LocalDate fecha
        -double total
    }

    class DetalleFactura {
        -int cantidad
        -double precioUnitario
        -double subtotal
    }

    class Articulo {
        -int codigo
        -String descripcion
        -double precioUnitario
        -int stockActual
        -int stockMinimo
        +descontarStock(int cantidad)
        +agregarStock(int cantidad)
    }

    class Rubro {
        -int id
        -String nombre
        -String descripcion
    }

    class Proveedor {
        -int id
        -String cuit
        -String razonSocial
        -String telefono
    }

    class CompraProveedor {
        -int id
        -LocalDate fecha
        -double total
    }

    class DetalleCompra {
        -int cantidad
        -double precioUnitario
        -double subtotal
    }

    class ArticuloDAO {
        <<DAO>>
        +guardar(Articulo a)
        +buscarPorCodigo(int cod) Articulo
        +actualizar(Articulo a)
        +obtenerTodos() List~Articulo~
    }

    class FacturaDAO {
        <<DAO>>
        +guardar(Factura f)
        +obtenerTodas() List~Factura~
    }

    class CompraProveedorDAO {
        <<DAO>>
        +guardar(CompraProveedor c)
        +obtenerPorFechas(LocalDate, LocalDate) List~CompraProveedor~
    }

    class JPAUtil {
        <<Singleton>>
        -EntityManagerFactory emf
        +getEntityManager() EntityManager
    }

    class FacturaPdfService {
        <<Service>>
        +generarFacturaPdf(Factura f) File
    }

    class StockObserver {
        <<interface>>
        +enStockMinimoAlcanzado(Articulo a)
    }

    class AlertaStockListener {
        +enStockMinimoAlcanzado(Articulo a)
    }

    class MainFrame {
        <<GUI>>
        -JTable tablaArticulos
        -ArticuloDAO articuloDAO
        +initUI()
        +enStockMinimoAlcanzado(Articulo a)
    }

    class PanelVentasFacturacion {
        <<GUI>>
    }

    class PanelComprasProveedores {
        <<GUI>>
    }

    class PanelABMEntidades {
        <<GUI>>
    }

    %% Relaciones de Dominio
    Factura "*" --> "1" Cliente : emitida a
    Factura "1" *-- "1..*" DetalleFactura : contiene
    DetalleFactura "*" --> "1" Articulo : refiere a
    Articulo "*" --> "1" Rubro : pertenece a
    Articulo "*" --> "1" Proveedor : provisto por
    CompraProveedor "*" --> "1" Proveedor : realizada a
    CompraProveedor "1" *-- "1..*" DetalleCompra : contiene
    DetalleCompra "*" --> "1" Articulo : ingresa

    %% Relaciones de Arquitectura
    MainFrame ..|> StockObserver : implementa
    AlertaStockListener ..|> StockObserver : implementa
    MainFrame o-- PanelVentasFacturacion
    MainFrame o-- PanelComprasProveedores
    MainFrame o-- PanelABMEntidades
    MainFrame --> AlertaStockListener

    MainFrame ..> ArticuloDAO : utiliza
    PanelABMEntidades ..> ArticuloDAO : utiliza
    PanelVentasFacturacion ..> FacturaDAO : utiliza
    PanelVentasFacturacion ..> ArticuloDAO : utiliza
    PanelVentasFacturacion ..> FacturaPdfService : utiliza
    PanelComprasProveedores ..> CompraProveedorDAO : utiliza
    PanelComprasProveedores ..> ArticuloDAO : utiliza

    ArticuloDAO ..> Articulo : gestiona
    FacturaDAO ..> Factura : gestiona
    CompraProveedorDAO ..> CompraProveedor : gestiona
    FacturaPdfService ..> Factura : lee

    ArticuloDAO ..> JPAUtil : utiliza
    FacturaDAO ..> JPAUtil : utiliza
    CompraProveedorDAO ..> JPAUtil : utiliza
```
