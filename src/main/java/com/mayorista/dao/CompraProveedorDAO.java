package com.mayorista.dao;

import com.mayorista.config.JPAUtil;
import com.mayorista.model.Articulo;
import com.mayorista.model.CompraProveedor;
import com.mayorista.model.DetalleCompra;

import javax.persistence.EntityManager;
import javax.persistence.EntityTransaction;
import java.time.LocalDate;
import java.util.List;

public class CompraProveedorDAO {

    public void registrarCompra(CompraProveedor compra) {
        EntityManager em = JPAUtil.getEntityManagerFactory().createEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            for (DetalleCompra det : compra.getDetalles()) {
                Articulo artManaged = em.find(Articulo.class, det.getArticulo().getId());
                if (artManaged == null) {
                    throw new IllegalArgumentException("Artículo no encontrado con ID: " + det.getArticulo().getId());
                }
                // Suma el stock usando el método propio de tu entidad Articulo
                artManaged.agregarStock(det.getCantidad());
                em.merge(artManaged);
            }
            em.persist(compra);
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public List<CompraProveedor> listarTodas() {
        EntityManager em = JPAUtil.getEntityManagerFactory().createEntityManager();
        try {
            return em.createQuery(
                "SELECT DISTINCT c FROM CompraProveedor c ORDER BY c.fechaCompra DESC",
                CompraProveedor.class)
                .getResultList();
        } finally {
            em.close();
        }
    }

    public List<CompraProveedor> listarPorRangoFechas(LocalDate desde, LocalDate hasta) {
        EntityManager em = JPAUtil.getEntityManagerFactory().createEntityManager();
        try {
            return em.createQuery(
                "SELECT DISTINCT c FROM CompraProveedor c WHERE c.fechaCompra BETWEEN :desde AND :hasta ORDER BY c.fechaCompra DESC",
                CompraProveedor.class)
                .setParameter("desde", desde)
                .setParameter("hasta", hasta)
                .getResultList();
        } finally {
            em.close();
        }
    }
}