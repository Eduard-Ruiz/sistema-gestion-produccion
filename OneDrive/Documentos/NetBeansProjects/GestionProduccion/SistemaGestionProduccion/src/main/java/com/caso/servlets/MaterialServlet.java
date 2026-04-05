/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.caso.servlets;

/**
 *
 * @author RuizX
 */


import com.caso.db.DBConnection;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * MaterialServlet - CRUD Completo de Materiales v1.1
 * @author Eduard Ruiz
 */
@WebServlet(name = "MaterialServlet", urlPatterns = {"/MaterialServlet"})
public class MaterialServlet extends HttpServlet {

   @Override
protected void doGet(HttpServletRequest request, HttpServletResponse response)
        throws ServletException, IOException {
    
    HttpSession session = request.getSession(false);
    if (session == null || session.getAttribute("userId") == null) {
        response.sendRedirect("LoginServlet");
        return;
    }
    
    String accion = request.getParameter("accion");
    if (accion == null) accion = "listar";
    
    response.setContentType("text/html;charset=UTF-8");
    
    try (PrintWriter out = response.getWriter()) {
        switch (accion) {
            case "crear":
                out.println(formularioCrear(request, session));
                break;
            case "editar":
                out.println(formularioEditar(request, session));
                break;
            case "eliminar":
                try {
                    eliminarMaterial(request);
                } catch (SQLException e) {
                    e.printStackTrace();
                    request.setAttribute("mensaje", "Error al eliminar: " + e.getMessage());
                    request.setAttribute("tipoMensaje", "error");
                }
                response.sendRedirect("MaterialServlet");
                return; // ✅ Importante: retornar después de redirigir
            case "ver":
                out.println(verDetalle(request, session));
                break;
            default:
                out.println(listarMateriales(session));
        }
    } catch (SQLException e) {
        // ✅ Capturar SQLException y mostrar error amigable
        e.printStackTrace();
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter errorWriter = response.getWriter(); // ✅ Usar nombre diferente
        errorWriter.println("<!DOCTYPE html><html><head><meta charset='UTF-8'><title>Error</title>");
        errorWriter.println("<style>body{font-family:sans-serif;padding:2rem;background:#fee;color:#c33}</style></head>");
        errorWriter.println("<body><h1>💥 Error de Base de Datos</h1><p>" + e.getMessage() + "</p>"); // ✅ Concatenar en lugar de append
        errorWriter.println("<a href='DashboardServlet'>← Volver al Dashboard</a></body></html>");
        errorWriter.close(); // ✅ Cerrar el writer
    }
}
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendRedirect("LoginServlet");
            return;
        }
        
        String accion = request.getParameter("accion");
        String mensaje = "";
        String tipoMensaje = "";
        
        try {
            if ("guardar".equals(accion)) {
                mensaje = guardarMaterial(request) ? "Material guardado exitosamente" : "Error al guardar el material";
                tipoMensaje = "success";
            } else if ("actualizar".equals(accion)) {
                mensaje = actualizarMaterial(request) ? "Material actualizado exitosamente" : "Error al actualizar el material";
                tipoMensaje = "success";
            }
        } catch (SQLException e) {
            mensaje = "Error de base de datos: " + e.getMessage();
            tipoMensaje = "error";
            e.printStackTrace();
        } catch (Exception e) {
            mensaje = "Error: " + e.getMessage();
            tipoMensaje = "error";
            e.printStackTrace();
        }
        
        request.setAttribute("mensaje", mensaje);
        request.setAttribute("tipoMensaje", tipoMensaje);
        response.sendRedirect("MaterialServlet");
    }
    
    // === MÉTODOS DE BASE DE DATOS (todos lanzan SQLException) ===
    
    private boolean guardarMaterial(HttpServletRequest request) throws SQLException {
        String sql = "INSERT INTO materiales (codigo, nombre, descripcion, categoria_id, unidad_medida, " +
                     "stock_actual, stock_minimo, stock_maximo, precio_unitario, proveedor_id, ubicacion_almacen) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, request.getParameter("codigo"));
            ps.setString(2, request.getParameter("nombre"));
            ps.setString(3, request.getParameter("descripcion"));
            ps.setInt(4, getIntParam(request, "categoria_id"));
            ps.setString(5, request.getParameter("unidad_medida"));
            ps.setInt(6, getIntParam(request, "stock_actual"));
            ps.setInt(7, getIntParam(request, "stock_minimo"));
            ps.setInt(8, getIntParam(request, "stock_maximo"));
            ps.setDouble(9, getDoubleParam(request, "precio_unitario"));
            ps.setInt(10, getIntParam(request, "proveedor_id"));
            ps.setString(11, request.getParameter("ubicacion_almacen"));
            
            return ps.executeUpdate() > 0;
        }
    }
    
    private boolean actualizarMaterial(HttpServletRequest request) throws SQLException {
        String sql = "UPDATE materiales SET codigo=?, nombre=?, descripcion=?, categoria_id=?, " +
                     "unidad_medida=?, stock_actual=?, stock_minimo=?, stock_maximo=?, " +
                     "precio_unitario=?, proveedor_id=?, ubicacion_almacen=? WHERE id=?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, request.getParameter("codigo"));
            ps.setString(2, request.getParameter("nombre"));
            ps.setString(3, request.getParameter("descripcion"));
            ps.setInt(4, getIntParam(request, "categoria_id"));
            ps.setString(5, request.getParameter("unidad_medida"));
            ps.setInt(6, getIntParam(request, "stock_actual"));
            ps.setInt(7, getIntParam(request, "stock_minimo"));
            ps.setInt(8, getIntParam(request, "stock_maximo"));
            ps.setDouble(9, getDoubleParam(request, "precio_unitario"));
            ps.setInt(10, getIntParam(request, "proveedor_id"));
            ps.setString(11, request.getParameter("ubicacion_almacen"));
            ps.setInt(12, getIntParam(request, "id"));
            
            return ps.executeUpdate() > 0;
        }
    }
    
    private void eliminarMaterial(HttpServletRequest request) throws SQLException {
        int id = getIntParam(request, "id");
        String sql = "DELETE FROM materiales WHERE id=?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }
    
    // === GENERADORES DE HTML (todos lanzan SQLException) ===
    
    private String listarMateriales(HttpSession session) throws SQLException {
        StringBuilder h = new StringBuilder();
        
        h.append("<!DOCTYPE html><html><head><meta charset='UTF-8'><title>Materiales</title>");
        h.append("<style>");
        h.append("*{margin:0;padding:0;box-sizing:border-box}body{font-family:'Segoe UI',sans-serif;background:#f5f7fa}");
        h.append(".header{background:linear-gradient(135deg,#667eea,#764ba2);color:#fff;padding:1rem 2rem;display:flex;justify-content:space-between;align-items:center}");
        h.append(".btn{padding:0.5rem 1rem;border:none;border-radius:6px;cursor:pointer;text-decoration:none;display:inline-block}");
        h.append(".btn-primary{background:#667eea;color:#fff}.btn-success{background:#27ae60;color:#fff}");
        h.append(".btn-danger{background:#e74c3c;color:#fff}.btn-warning{background:#f39c12;color:#fff}");
        h.append(".container{max-width:1200px;margin:0 auto;padding:2rem}");
        h.append(".card{background:#fff;padding:1.5rem;border-radius:10px;box-shadow:0 2px 10px rgba(0,0,0,0.1);margin-bottom:1.5rem}");
        h.append("table{width:100%;border-collapse:collapse}th,td{padding:0.8rem;text-align:left;border-bottom:1px solid #eee}");
        h.append("th{background:#f8f9fa;font-weight:600}tr:hover{background:#fafafa}");
        h.append(".badge{padding:0.2rem 0.5rem;border-radius:4px;font-size:0.75rem;font-weight:600}");
        h.append(".badge-danger{background:#fee;color:#c33}.badge-success{background:#d4edda;color:#155724}");
        h.append(".badge-warning{background:#fff3cd;color:#856404}");
        h.append("</style></head><body>");
        
        h.append("<div class='header'><h1>📦 Gestión de Materiales</h1>");
        h.append("<div><a href='DashboardServlet' class='btn btn-primary'>← Dashboard</a> ");
        h.append("<a href='MaterialServlet?accion=crear' class='btn btn-success'>+ Nuevo Material</a> ");
        h.append("<a href='LogoutServlet' class='btn btn-danger'>Cerrar Sesión</a></div></div>");
        
        h.append("<div class='container'><div class='card'>");
        h.append("<h2>📋 Lista de Materiales</h2><br>");
        
        String sql = "SELECT m.id, m.codigo, m.nombre, m.stock_actual, m.stock_minimo, m.precio_unitario, " +
                     "cm.nombre as categoria, p.razon_social as proveedor " +
                     "FROM materiales m " +
                     "LEFT JOIN categorias_materiales cm ON m.categoria_id = cm.id " +
                     "LEFT JOIN proveedores p ON m.proveedor_id = p.id " +
                     "WHERE m.activo = TRUE ORDER BY m.codigo";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            
            h.append("<table><thead><tr><th>Código</th><th>Nombre</th><th>Categoría</th>");
            h.append("<th>Stock</th><th>Mínimo</th><th>Precio</th><th>Proveedor</th><th>Acciones</th></tr></thead><tbody>");
            
            while (rs.next()) {
                int stock = rs.getInt("stock_actual");
                int minimo = rs.getInt("stock_minimo");
                String badgeClass = stock == 0 ? "badge-danger" : (stock < minimo ? "badge-warning" : "badge-success");
                String stockText = stock == 0 ? "SIN STOCK" : (stock < minimo ? "STOCK BAJO" : "OK");
                
                h.append("<tr><td><b>").append(rs.getString("codigo")).append("</b></td>");
                h.append("<td>").append(rs.getString("nombre")).append("</td>");
                h.append("<td>").append(rs.getString("categoria") != null ? rs.getString("categoria") : "Sin categoría").append("</td>");
                h.append("<td><span class='badge ").append(badgeClass).append("'>").append(stock).append(" - ").append(stockText).append("</span></td>");
                h.append("<td>").append(minimo).append("</td>");
                h.append("<td>$").append(String.format("%,.0f", rs.getDouble("precio_unitario"))).append("</td>");
                h.append("<td>").append(rs.getString("proveedor") != null ? rs.getString("proveedor") : "Sin proveedor").append("</td>");
                h.append("<td><a href='MaterialServlet?accion=ver&id=").append(rs.getInt("id")).append("' class='btn btn-primary' style='font-size:0.8rem'>Ver</a> ");
                h.append("<a href='MaterialServlet?accion=editar&id=").append(rs.getInt("id")).append("' class='btn btn-warning' style='font-size:0.8rem'>Editar</a> ");
                h.append("<a href='MaterialServlet?accion=eliminar&id=").append(rs.getInt("id")).append("' class='btn btn-danger' style='font-size:0.8rem' onclick=\"return confirm('¿Eliminar este material?')\">Eliminar</a></td></tr>");
            }
            h.append("</tbody></table>");
        }
        
        h.append("</div></div></body></html>");
        return h.toString();
    }
    
    private String formularioCrear(HttpServletRequest request, HttpSession session) throws SQLException {
        return formularioMaterial(null, "Crear", session);
    }
    
    private String formularioEditar(HttpServletRequest request, HttpSession session) throws SQLException {
        int id = getIntParam(request, "id");
        Material m = obtenerMaterial(id);
        return formularioMaterial(m, "Editar", session);
    }
    
    private String formularioMaterial(Material material, String titulo, HttpSession session) throws SQLException {
        StringBuilder h = new StringBuilder();
        
        h.append("<!DOCTYPE html><html><head><meta charset='UTF-8'><title>").append(titulo).append(" Material</title>");
        h.append("<style>");
        h.append("*{margin:0;padding:0;box-sizing:border-box}body{font-family:'Segoe UI',sans-serif;background:#f5f7fa}");
        h.append(".header{background:linear-gradient(135deg,#667eea,#764ba2);color:#fff;padding:1rem 2rem}");
        h.append(".container{max-width:800px;margin:0 auto;padding:2rem}");
        h.append(".card{background:#fff;padding:2rem;border-radius:10px;box-shadow:0 2px 10px rgba(0,0,0,0.1)}");
        h.append(".form-group{margin-bottom:1rem}label{display:block;margin-bottom:0.5rem;font-weight:600}");
        h.append("input,select,textarea{width:100%;padding:0.7rem;border:2px solid #e1e1e1;border-radius:6px;font-size:1rem}");
        h.append("input:focus,select:focus,textarea:focus{outline:none;border-color:#667eea}");
        h.append(".btn{padding:0.7rem 1.5rem;border:none;border-radius:6px;cursor:pointer;font-size:1rem}");
        h.append(".btn-primary{background:#667eea;color:#fff}.btn-secondary{background:#95a5a6;color:#fff;margin-left:0.5rem}");
        h.append(".row{display:flex;gap:1rem}.col{flex:1}");
        h.append("</style></head><body>");
        
        h.append("<div class='header'><h1>📦 ").append(titulo).append(" Material</h1></div>");
        h.append("<div class='container'><div class='card'>");
        h.append("<form method='POST' action='MaterialServlet'>");
        h.append("<input type='hidden' name='accion' value='").append("Crear".equals(titulo) ? "guardar" : "actualizar").append("'>");
        
        if (material != null) {
            h.append("<input type='hidden' name='id' value='").append(material.id).append("'>");
        }
        
        h.append("<div class='row'><div class='col'><div class='form-group'>");
        h.append("<label>Código *</label><input type='text' name='codigo' required value='").append(material != null ? material.codigo : "").append("'></div></div>");
        
        h.append("<div class='col'><div class='form-group'>");
        h.append("<label>Unidad de Medida *</label><input type='text' name='unidad_medida' placeholder='Ej: und, kg, gal' required value='").append(material != null ? material.unidadMedida : "und").append("'></div></div></div>");
        
        h.append("<div class='form-group'><label>Nombre *</label>");
        h.append("<input type='text' name='nombre' required value='").append(material != null ? material.nombre : "").append("'></div>");
        
        h.append("<div class='form-group'><label>Descripción</label>");
        h.append("<textarea name='descripcion' rows='3'>").append(material != null ? material.descripcion : "").append("</textarea></div>");
        
        h.append("<div class='row'><div class='col'><div class='form-group'>");
        h.append("<label>Categoría</label><select name='categoria_id'>");
        h.append("<option value=''>Seleccione...</option>");
        List<Categoria> categorias = obtenerCategorias();
        for (Categoria c : categorias) {
            String selected = (material != null && material.categoriaId == c.id) ? "selected" : "";
            h.append("<option value='").append(c.id).append("' ").append(selected).append(">").append(c.nombre).append("</option>");
        }
        h.append("</select></div></div>");
        
        h.append("<div class='col'><div class='form-group'>");
        h.append("<label>Proveedor</label><select name='proveedor_id'>");
        h.append("<option value=''>Seleccione...</option>");
        List<Proveedor> proveedores = obtenerProveedores();
        for (Proveedor p : proveedores) {
            String selected = (material != null && material.proveedorId == p.id) ? "selected" : "";
            h.append("<option value='").append(p.id).append("' ").append(selected).append(">").append(p.razonSocial).append("</option>");
        }
        h.append("</select></div></div></div>");
        
        h.append("<div class='row'><div class='col'><div class='form-group'>");
        h.append("<label>Stock Actual *</label><input type='number' name='stock_actual' required min='0' value='").append(material != null ? material.stockActual : "0").append("'></div></div>");
        
        h.append("<div class='col'><div class='form-group'>");
        h.append("<label>Stock Mínimo *</label><input type='number' name='stock_minimo' required min='0' value='").append(material != null ? material.stockMinimo : "10").append("'></div></div>");
        
        h.append("<div class='col'><div class='form-group'>");
        h.append("<label>Stock Máximo *</label><input type='number' name='stock_maximo' required min='0' value='").append(material != null ? material.stockMaximo : "1000").append("'></div></div></div>");
        
        h.append("<div class='row'><div class='col'><div class='form-group'>");
        h.append("<label>Precio Unitario *</label><input type='number' name='precio_unitario' step='0.01' min='0' required value='").append(material != null ? material.precioUnitario : "0").append("'></div></div>");
        
        h.append("<div class='col'><div class='form-group'>");
        h.append("<label>Ubicación en Almacén</label><input type='text' name='ubicacion_almacen' placeholder='Ej: A-01-02' value='").append(material != null ? material.ubicacionAlmacen : "").append("'></div></div></div>");
        
        h.append("<div style='margin-top:1.5rem'>");
        h.append("<button type='submit' class='btn btn-primary'>💾 Guardar</button>");
        h.append("<a href='MaterialServlet' class='btn btn-secondary'>❌ Cancelar</a>");
        h.append("</div></form></div></div></body></html>");
        
        return h.toString();
    }
    
    private String verDetalle(HttpServletRequest request, HttpSession session) throws SQLException {
        int id = getIntParam(request, "id");
        Material m = obtenerMaterial(id);
        
        StringBuilder h = new StringBuilder();
        h.append("<!DOCTYPE html><html><head><meta charset='UTF-8'><title>Detalle Material</title>");
        h.append("<style>");
        h.append("*{margin:0;padding:0;box-sizing:border-box}body{font-family:'Segoe UI',sans-serif;background:#f5f7fa}");
        h.append(".header{background:linear-gradient(135deg,#667eea,#764ba2);color:#fff;padding:1rem 2rem}");
        h.append(".container{max-width:800px;margin:0 auto;padding:2rem}");
        h.append(".card{background:#fff;padding:2rem;border-radius:10px;box-shadow:0 2px 10px rgba(0,0,0,0.1);margin-bottom:1rem}");
        h.append(".detail-row{display:flex;justify-content:space-between;padding:0.8rem 0;border-bottom:1px solid #eee}");
        h.append(".detail-label{font-weight:600;color:#666}.detail-value{color:#333}");
        h.append(".btn{padding:0.5rem 1rem;border:none;border-radius:6px;cursor:pointer;text-decoration:none}");
        h.append(".btn-primary{background:#667eea;color:#fff}.btn-secondary{background:#95a5a6;color:#fff}");
        h.append("</style></head><body>");
        
        h.append("<div class='header'><h1>📦 Detalle del Material</h1></div>");
        h.append("<div class='container'>");
        
        if (m == null) {
            h.append("<div class='card'><p>Material no encontrado</p>");
            h.append("<a href='MaterialServlet' class='btn btn-secondary'>← Volver</a></div>");
        } else {
            h.append("<div class='card'>");
            h.append("<div class='detail-row'><span class='detail-label'>Código:</span><span class='detail-value'>").append(m.codigo).append("</span></div>");
            h.append("<div class='detail-row'><span class='detail-label'>Nombre:</span><span class='detail-value'>").append(m.nombre).append("</span></div>");
            h.append("<div class='detail-row'><span class='detail-label'>Descripción:</span><span class='detail-value'>").append(m.descripcion != null ? m.descripcion : "N/A").append("</span></div>");
            h.append("<div class='detail-row'><span class='detail-label'>Categoría:</span><span class='detail-value'>").append(m.categoriaNombre != null ? m.categoriaNombre : "Sin categoría").append("</span></div>");
            h.append("<div class='detail-row'><span class='detail-label'>Proveedor:</span><span class='detail-value'>").append(m.proveedorNombre != null ? m.proveedorNombre : "Sin proveedor").append("</span></div>");
            h.append("<div class='detail-row'><span class='detail-label'>Unidad:</span><span class='detail-value'>").append(m.unidadMedida).append("</span></div>");
            h.append("<div class='detail-row'><span class='detail-label'>Stock Actual:</span><span class='detail-value'>").append(m.stockActual).append("</span></div>");
            h.append("<div class='detail-row'><span class='detail-label'>Stock Mínimo:</span><span class='detail-value'>").append(m.stockMinimo).append("</span></div>");
            h.append("<div class='detail-row'><span class='detail-label'>Stock Máximo:</span><span class='detail-value'>").append(m.stockMaximo).append("</span></div>");
            h.append("<div class='detail-row'><span class='detail-label'>Precio Unitario:</span><span class='detail-value'>$").append(String.format("%,.0f", m.precioUnitario)).append("</span></div>");
            h.append("<div class='detail-row'><span class='detail-label'>Ubicación:</span><span class='detail-value'>").append(m.ubicacionAlmacen != null ? m.ubicacionAlmacen : "N/A").append("</span></div>");
            h.append("</div>");
            
            h.append("<div style='display:flex;gap:0.5rem'>");
            h.append("<a href='MaterialServlet?accion=editar&id=").append(m.id).append("' class='btn btn-primary'>✏️ Editar</a>");
            h.append("<a href='MaterialServlet' class='btn btn-secondary'>← Volver</a>");
            h.append("</div>");
        }
        
        h.append("</div></body></html>");
        return h.toString();
    }
    
    // === HELPERS DE BASE DE DATOS ===
    
    private Material obtenerMaterial(int id) throws SQLException {
        String sql = "SELECT m.*, cm.nombre as categoria_nombre, p.razon_social as proveedor_nombre " +
                     "FROM materiales m " +
                     "LEFT JOIN categorias_materiales cm ON m.categoria_id = cm.id " +
                     "LEFT JOIN proveedores p ON m.proveedor_id = p.id " +
                     "WHERE m.id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Material m = new Material();
                    m.id = rs.getInt("id");
                    m.codigo = rs.getString("codigo");
                    m.nombre = rs.getString("nombre");
                    m.descripcion = rs.getString("descripcion");
                    m.categoriaId = rs.getInt("categoria_id");
                    m.categoriaNombre = rs.getString("categoria_nombre");
                    m.unidadMedida = rs.getString("unidad_medida");
                    m.stockActual = rs.getInt("stock_actual");
                    m.stockMinimo = rs.getInt("stock_minimo");
                    m.stockMaximo = rs.getInt("stock_maximo");
                    m.precioUnitario = rs.getDouble("precio_unitario");
                    m.proveedorId = rs.getInt("proveedor_id");
                    m.proveedorNombre = rs.getString("proveedor_nombre");
                    m.ubicacionAlmacen = rs.getString("ubicacion_almacen");
                    return m;
                }
            }
        }
        return null;
    }
    
    private List<Categoria> obtenerCategorias() throws SQLException {
        List<Categoria> lista = new ArrayList<>();
        String sql = "SELECT id, nombre FROM categorias_materiales WHERE activo = TRUE ORDER BY nombre";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Categoria c = new Categoria();
                c.id = rs.getInt("id");
                c.nombre = rs.getString("nombre");
                lista.add(c);
            }
        }
        return lista;
    }
    
    private List<Proveedor> obtenerProveedores() throws SQLException {
        List<Proveedor> lista = new ArrayList<>();
        String sql = "SELECT id, razon_social FROM proveedores WHERE activo = TRUE ORDER BY razon_social";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Proveedor p = new Proveedor();
                p.id = rs.getInt("id");
                p.razonSocial = rs.getString("razon_social");
                lista.add(p);
            }
        }
        return lista;
    }
    
    // === HELPERS DE PARÁMETROS ===
    
    private int getIntParam(HttpServletRequest req, String name) {
        try { return Integer.parseInt(req.getParameter(name)); } catch (Exception e) { return 0; }
    }
    
    private double getDoubleParam(HttpServletRequest req, String name) {
        try { return Double.parseDouble(req.getParameter(name)); } catch (Exception e) { return 0.0; }
    }
    
    // === CLASES INTERNAS ===
    private static class Material {
        int id, categoriaId, proveedorId, stockActual, stockMinimo, stockMaximo;
        String codigo, nombre, descripcion, unidadMedida, ubicacionAlmacen, categoriaNombre, proveedorNombre;
        double precioUnitario;
    }
    private static class Categoria { int id; String nombre; }
    private static class Proveedor { int id; String razonSocial; }
    
    @Override
    public String getServletInfo() {
        return "MaterialServlet v1.1 - CRUD de Materiales con manejo de excepciones";
    }
}