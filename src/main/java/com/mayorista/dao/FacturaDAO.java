package com.mayorista.dao;

import com.mayorista.config.JPAUtil;
import com.mayorista.model.Articulo;
import com.mayorista.model.DetalleFactura;
import com.mayorista.model.Factura;

import javax.persistence.EntityManager;
import javax.persistence.EntityTransaction;
import java.util.List;

public class FacturaDAO {

    public void registrarFactura(Factura factura) {
        EntityManager em = JPAUtil.getEntityManagerFactory().createEntityManager();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            for (DetalleFactura det : factura.getDetalles()) {
                Articulo artManaged = em.find(Articulo.class, det.getArticulo().getId());
                if (artManaged == null) {
                    throw new IllegalArgumentException("Artículo no encontrado.");
                }
                if (!artManaged.descontarStock(det.getCantidad())) {
                    throw new IllegalStateException("Stock insuficiente para: " + artManaged.getDescripcion());
                }
                em.merge(artManaged);
            }
            em.persist(factura);
            tx.commit();
        } catch (Exception e) {
            if (tx.isActive()) tx.rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public List<Factura> listarTodas() {
        EntityManager em = JPAUtil.getEntityManagerFactory().createEntityManager();
        try {
            // LEFT JOIN FETCH evita LazyInitializationException al generar el PDF luego
            return em.createQuery(
                "SELECT DISTINCT f FROM Factura f LEFT JOIN FETCH f.detalles ORDER BY f.id DESC",
                Factura.class)
                .getResultList();
        } finally {
            em.close();
        }
    }

    public Factura buscarPorIdConDetalles(Long id) {
        EntityManager em = JPAUtil.getEntityManagerFactory().createEntityManager();
        try {
            return em.createQuery(
                "SELECT f FROM Factura f LEFT JOIN FETCH f.detalles WHERE f.id = :id",
                Factura.class)
                .setParameter("id", id)
                .getSingleResult();
        } finally {
            em.close();
        }
    }
}