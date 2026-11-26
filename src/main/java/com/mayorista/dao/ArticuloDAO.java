package com.mayorista.dao;

import com.mayorista.model.Articulo;
import com.mayorista.model.Cliente;
import com.mayorista.model.Proveedor;
import com.mayorista.model.Rubro;
import com.mayorista.model.Factura;
import com.mayorista.config.JPAUtil;
import java.util.Collections;
import java.util.List;
import javax.persistence.EntityManager;
import javax.persistence.TypedQuery;

public class ArticuloDAO {

    public void guardar(Object entidad) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            em.persist(entidad);
            em.getTransaction().commit();
        } catch (Exception e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw new RuntimeException("Error al guardar el registro: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    public <T> T actualizar(T entidad) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            T actualizada = em.merge(entidad);
            em.getTransaction().commit();
            return actualizada;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw new RuntimeException("Error al actualizar el registro: " + e.getMessage(), e);
        } finally {
            em.close();
        }
    }

    public <T> void eliminar(Class<T> clase, Long id) {
        if (id == null) return;
        EntityManager em = JPAUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            T ref = em.find(clase, id);
            if (ref != null) {
                em.remove(ref);
            }
            em.getTransaction().commit();
        } catch (Exception e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw new RuntimeException("No se puede eliminar porque existen registros asociados o hay un error en la base.", e);
        } finally {
            em.close();
        }
    }

    // --- ARTÍCULOS ---
    public List<Articulo> listarTodos() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT a FROM Articulo a ORDER BY a.codigo ASC", Articulo.class).getResultList();
        } finally {
            em.close();
        }
    }

    public Articulo buscarArticuloPorCodigo(int codigo) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Articulo> q = em.createQuery(
                    "SELECT a FROM Articulo a WHERE a.codigo = :codigo", Articulo.class);
            q.setParameter("codigo", codigo);
            List<Articulo> res = q.getResultList();
            return res.isEmpty() ? null : res.get(0);
        } finally {
            em.close();
        }
    }

    public List<Articulo> listarStockCritico() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery(
                    "SELECT a FROM Articulo a WHERE a.stockActual <= a.stockMinimo ORDER BY a.codigo ASC",
                    Articulo.class).getResultList();
        } finally {
            em.close();
        }
    }

    // --- RUBROS ---
    public List<Rubro> listarRubros() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT r FROM Rubro r ORDER BY r.codigo ASC", Rubro.class).getResultList();
        } finally {
            em.close();
        }
    }

    public Rubro buscarRubroPorCodigo(int codigo) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Rubro> q = em.createQuery(
                    "SELECT r FROM Rubro r WHERE r.codigo = :codigo", Rubro.class);
            q.setParameter("codigo", codigo);
            List<Rubro> res = q.getResultList();
            return res.isEmpty() ? null : res.get(0);
        } finally {
            em.close();
        }
    }

    // --- PROVEEDORES ---
    public List<Proveedor> listarProveedores() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT p FROM Proveedor p ORDER BY p.codigo ASC", Proveedor.class).getResultList();
        } finally {
            em.close();
        }
    }

    public Proveedor buscarProveedorPorCodigo(int codigo) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Proveedor> q = em.createQuery(
                    "SELECT p FROM Proveedor p WHERE p.codigo = :codigo", Proveedor.class);
            q.setParameter("codigo", codigo);
            List<Proveedor> res = q.getResultList();
            return res.isEmpty() ? null : res.get(0);
        } finally {
            em.close();
        }
    }

    // --- CLIENTES ---
    public List<Cliente> listarClientes() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT c FROM Cliente c ORDER BY c.codigo ASC", Cliente.class).getResultList();
        } finally {
            em.close();
        }
    }

    public Cliente buscarClientePorCodigo(int codigo) {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            TypedQuery<Cliente> q = em.createQuery(
                    "SELECT c FROM Cliente c WHERE c.codigo = :codigo", Cliente.class);
            q.setParameter("codigo", codigo);
            List<Cliente> res = q.getResultList();
            return res.isEmpty() ? null : res.get(0);
        } finally {
            em.close();
        }
    }
    public List<Articulo> obtenerTodosArticulos() {
        return listarTodos();
    }

    public List<Articulo> obtenerArticulosBajoStock() {
        return listarStockCritico();
    }

    public List<Cliente> obtenerTodosClientes() {
        return listarClientes();
    }
    public List<Factura> obtenerTodasFacturas() {
        EntityManager em = JPAUtil.getEntityManager();
        try {
            return em.createQuery("SELECT f FROM Factura f ORDER BY f.id DESC", Factura.class).getResultList();
        } finally {
            em.close();
        }
    }
}