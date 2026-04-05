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
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * PortalClienteServlet - Portal de Autoservicio para Clientes
 * @author Eduard Ruiz
 */
@WebServlet(name = "PortalClienteServlet", urlPatterns = {"/PortalClienteServlet"})
public class PortalClienteServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendRedirect("LoginServlet");
            return;
        }
        
        String rol = (String) session.getAttribute("rol");
        if (!"cliente".equals(rol)) {
            response.sendRedirect("DashboardServlet");
            return;
        }
        
        int clienteId = (Integer) session.getAttribute("userId");
        String accion = request.getParameter("accion");
        
        response.setContentType("text/html;charset=UTF-8");
        try (PrintWriter out = response.getWriter()) {
            if ("ver".equals(accion)) {
                out.println(verPedido(request, clienteId, session));
            } else {
                out.println(listarPedidos(clienteId, session));
            }
        } catch (SQLException ex) {
            Logger.getLogger(PortalClienteServlet.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    
    private String listarPedidos(int clienteId, HttpSession session) throws SQLException {
        StringBuilder h = new StringBuilder();
        String nombreCliente = (String) session.getAttribute("nombreCompleto");
        
        h.append("<!DOCTYPE html><html><head><meta charset='UTF-8'><title>Mis Pedidos</title>");
        h.append("<style>");
        h.append("*{margin:0;padding:0;box-sizing:border-box}body{font-family:'Segoe UI',sans-serif;background:#f5f7fa}");
        h.append(".header{background:linear-gradient(135deg,#667eea,#764ba2);color:#fff;padding:1.5rem 2rem}");
        h.append(".container{max-width:1100px;margin:0 auto;padding:2rem}");
        h.append(".welcome{background:#fff;padding:1.5rem;border-radius:10px;margin-bottom:1.5rem;box-shadow:0 2px 10px rgba(0,0,0,0.1)}");
        h.append(".card{background:#fff;padding:1.5rem;border-radius:10px;margin-bottom:1rem;box-shadow:0 2px 8px rgba(0,0,0,0.08);border-left:4px solid #667eea}");
        h.append(".card:hover{transform:translateY(-2px);box-shadow:0 4px 12px rgba(0,0,0,0.15)}");
        h.append(".pedido-header{display:flex;justify-content:space-between;align-items:center;margin-bottom:1rem}");
        h.append(".pedido-code{font-size:1.2rem;font-weight:bold;color:#667eea}");
        h.append(".pedido-status{padding:0.3rem 0.8rem;border-radius:20px;font-size:0.8rem;font-weight:600}");
        h.append(".status-en_proceso{background:#d4edda;color:#155724}.status-pendiente{background:#fff3cd;color:#856404}");
        h.append(".status-completado{background:#d1ecf1;color:#0c5460}.status-entregado{background:#d4edda;color:#155724}");
        h.append(".pedido-info{display:grid;grid-template-columns:repeat(auto-fit,minmax(200px,1fr));gap:0.8rem;margin-top:1rem}");
        h.append(".info-item{background:#f8f9fa;padding:0.8rem;border-radius:6px}");
        h.append(".info-label{font-size:0.8rem;color:#666;margin-bottom:0.3rem}");
        h.append(".info-value{font-weight:600;color:#333}");
        h.append(".btn{padding:0.5rem 1rem;border:none;border-radius:6px;cursor:pointer;text-decoration:none;display:inline-block}");
        h.append(".btn-primary{background:#667eea;color:#fff}.btn-secondary{background:#95a5a6;color:#fff}");
        h.append(".logout{float:right;background:#fff;color:#667eea;padding:0.5rem 1rem;border-radius:6px;text-decoration:none}");
        h.append(".progress-bar{background:#e0e0e0;height:8px;border-radius:4px;margin:0.5rem 0;overflow:hidden}");
        h.append(".progress-fill{background:linear-gradient(90deg,#667eea,#764ba2);height:100%;transition:width 0.3s}");
        h.append("</style></head><body>");
        
        h.append("<div class='header'><h1>🏭 Portal del Cliente</h1>");
        h.append("<a href='LogoutServlet' class='logout'>🚪 Cerrar Sesión</a></div>");
        
        h.append("<div class='container'>");
        h.append("<div class='welcome'><h2>👋 Bienvenido, ").append(nombreCliente).append("</h2>");
        h.append("<p>Visualiza el estado de tus pedidos en tiempo real</p></div>");
        
        String sql = "SELECT o.codigo_orden, o.producto_solicitado, o.cantidad, o.prioridad, " +
                     "o.progreso_porcentaje, o.estado, o.fecha_creacion, o.fecha_fin_estimada, " +
                     "e.estado_entrega, e.codigo_seguimiento, e.transportadora " +
                     "FROM ordenes_produccion o " +
                     "LEFT JOIN entregas e ON o.id = e.orden_id " +
                     "WHERE o.cliente_id = ? AND o.activo = TRUE " +
                     "ORDER BY o.fecha_creacion DESC";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clienteId);
            try (ResultSet rs = ps.executeQuery()) {
                
                int count = 0;
                while (rs.next()) {
                    count++;
                    String estado = rs.getString("estado");
                    String progreso = rs.getString("progreso_porcentaje");
                    
                    h.append("<div class='card'>");
                    h.append("<div class='pedido-header'>");
                    h.append("<div class='pedido-code'>📦 ").append(rs.getString("codigo_orden")).append("</div>");
                    h.append("<span class='pedido-status status-").append(estado).append("'>").append(estado.toUpperCase().replace('_', ' ')).append("</span>");
                    h.append("</div>");
                    
                    h.append("<div><strong>Producto:</strong> ").append(rs.getString("producto_solicitado")).append("</div>");
                    h.append("<div><strong>Cantidad:</strong> ").append(rs.getInt("cantidad")).append(" unidades</div>");
                    h.append("<div><strong>Prioridad:</strong> <span style='color:#e67e22'>").append(rs.getString("prioridad").toUpperCase()).append("</span></div>");
                    
                    h.append("<div class='progress-bar'><div class='progress-fill' style='width:").append(progreso).append("%'></div></div>");
                    h.append("<div style='text-align:center;color:#666;font-size:0.9rem'>Progreso: ").append(progreso).append("%</div>");
                    
                    h.append("<div class='pedido-info'>");
                    h.append("<div class='info-item'><div class='info-label'>Fecha Creación</div><div class='info-value'>").append(rs.getDate("fecha_creacion")).append("</div></div>");
                    h.append("<div class='info-item'><div class='info-label'>Fecha Estimada</div><div class='info-value'>").append(rs.getDate("fecha_fin_estimada") != null ? rs.getDate("fecha_fin_estimada") : "N/A").append("</div></div>");
                    
                    String estadoEntrega = rs.getString("estado_entrega");
                    if (estadoEntrega != null) {
                        h.append("<div class='info-item'><div class='info-label'>Estado Entrega</div><div class='info-value'>").append(estadoEntrega.toUpperCase()).append("</div></div>");
                    }
                    
                    String seguimiento = rs.getString("codigo_seguimiento");
                    if (seguimiento != null) {
                        h.append("<div class='info-item'><div class='info-label'>Tracking</div><div class='info-value'>").append(seguimiento).append("</div></div>");
                    }
                    h.append("</div>");
                    
                    h.append("<div style='margin-top:1rem;text-align:right'>");
                    h.append("<a href='PortalClienteServlet?accion=ver&id=").append(rs.getInt("id")).append("' class='btn btn-primary'>🔍 Ver Detalles</a>");
                    h.append("</div></div>");
                }
                
                if (count == 0) {
                    h.append("<div class='card' style='text-align:center;padding:3rem'>");
                    h.append("<h3>📭 No tienes pedidos registrados</h3>");
                    h.append("<p style='color:#999;margin-top:0.5rem'>Contacta a nuestro equipo de ventas para realizar tu primer pedido</p>");
                    h.append("</div>");
                }
            }
        }
        
        h.append("</div></body></html>");
        return h.toString();
    }
    
    private String verPedido(HttpServletRequest request, int clienteId, HttpSession session) throws SQLException {
        int ordenId = Integer.parseInt(request.getParameter("id"));
        
        StringBuilder h = new StringBuilder();
        h.append("<!DOCTYPE html><html><head><meta charset='UTF-8'><title>Detalle del Pedido</title>");
        h.append("<style>");
        h.append("*{margin:0;padding:0;box-sizing:border-box}body{font-family:'Segoe UI',sans-serif;background:#f5f7fa}");
        h.append(".header{background:linear-gradient(135deg,#667eea,#764ba2);color:#fff;padding:1rem 2rem}");
        h.append(".container{max-width:900px;margin:0 auto;padding:2rem}");
        h.append(".card{background:#fff;padding:2rem;border-radius:10px;margin-bottom:1rem;box-shadow:0 2px 10px rgba(0,0,0,0.1)}");
        h.append(".section{margin-bottom:1.5rem;padding-bottom:1.5rem;border-bottom:2px solid #f0f0f0}");
        h.append(".section:last-child{border-bottom:none}");
        h.append(".section h3{color:#667eea;margin-bottom:1rem}");
        h.append(".detail-row{display:flex;justify-content:space-between;padding:0.6rem 0;border-bottom:1px solid #f5f5f5}");
        h.append(".detail-label{color:#666}.detail-value{font-weight:600;color:#333}");
        h.append(".btn{padding:0.6rem 1.2rem;border:none;border-radius:6px;cursor:pointer;text-decoration:none;display:inline-block}");
        h.append(".btn-primary{background:#667eea;color:#fff}.btn-secondary{background:#95a5a6;color:#fff}");
        h.append(".timeline{position:relative;padding-left:2rem}");
        h.append(".timeline-item{margin-bottom:1rem;padding:0.8rem;background:#f8f9fa;border-radius:6px;border-left:3px solid #667eea}");
        h.append(".timeline-date{font-size:0.85rem;color:#999}");
        h.append(".timeline-title{font-weight:600;color:#333;margin:0.3rem 0}");
        h.append(".timeline-desc{font-size:0.9rem;color:#666}");
        h.append("</style></head><body>");
        
        h.append("<div class='header'><h1>📦 Detalle del Pedido</h1></div>");
        h.append("<div class='container'>");
        
        String sql = "SELECT o.*, c.razon_social as cliente, e.estado_entrega, e.fecha_despacho, " +
                     "e.fecha_entrega_estimada, e.codigo_seguimiento, e.transportadora " +
                     "FROM ordenes_produccion o " +
                     "INNER JOIN clientes c ON o.cliente_id = c.id " +
                     "LEFT JOIN entregas e ON o.id = e.orden_id " +
                     "WHERE o.id = ? AND o.cliente_id = ?";
        
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ordenId);
            ps.setInt(2, clienteId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    h.append("<div class='card'>");
                    h.append("<div class='section'>");
                    h.append("<h3>📋 Información General</h3>");
                    h.append("<div class='detail-row'><span class='detail-label'>Código de Orden:</span><span class='detail-value'>").append(rs.getString("codigo_orden")).append("</span></div>");
                    h.append("<div class='detail-row'><span class='detail-label'>Cliente:</span><span class='detail-value'>").append(rs.getString("cliente")).append("</span></div>");
                    h.append("<div class='detail-row'><span class='detail-label'>Producto:</span><span class='detail-value'>").append(rs.getString("producto_solicitado")).append("</span></div>");
                    h.append("<div class='detail-row'><span class='detail-label'>Cantidad:</span><span class='detail-value'>").append(rs.getInt("cantidad")).append(" unidades</span></div>");
                    h.append("<div class='detail-row'><span class='detail-label'>Prioridad:</span><span class='detail-value'>").append(rs.getString("prioridad").toUpperCase()).append("</span></div>");
                    h.append("<div class='detail-row'><span class='detail-label'>Estado:</span><span class='detail-value'>").append(rs.getString("estado").toUpperCase().replace('_', ' ')).append("</span></div>");
                    h.append("</div>");
                    
                    h.append("<div class='section'>");
                    h.append("<h3>📅 Fechas Importantes</h3>");
                    h.append("<div class='detail-row'><span class='detail-label'>Fecha de Creación:</span><span class='detail-value'>").append(rs.getDate("fecha_creacion")).append("</span></div>");
                    h.append("<div class='detail-row'><span class='detail-label'>Inicio Planificado:</span><span class='detail-value'>").append(rs.getDate("fecha_inicio_planificada") != null ? rs.getDate("fecha_inicio_planificada") : "N/A").append("</span></div>");
                    h.append("<div class='detail-row'><span class='detail-label'>Entrega Estimada:</span><span class='detail-value'>").append(rs.getDate("fecha_fin_estimada") != null ? rs.getDate("fecha_fin_estimada") : "N/A").append("</span></div>");
                    h.append("</div>");
                    
                    String estadoEntrega = rs.getString("estado_entrega");
                    if (estadoEntrega != null) {
                        h.append("<div class='section'>");
                        h.append("<h3>🚚 Información de Entrega</h3>");
                        h.append("<div class='detail-row'><span class='detail-label'>Estado:</span><span class='detail-value'>").append(estadoEntrega.toUpperCase()).append("</span></div>");
                        h.append("<div class='detail-row'><span class='detail-label'>Transportadora:</span><span class='detail-value'>").append(rs.getString("transportadora") != null ? rs.getString("transportadora") : "N/A").append("</span></div>");
                        h.append("<div class='detail-row'><span class='detail-label'>Código de Seguimiento:</span><span class='detail-value'>").append(rs.getString("codigo_seguimiento") != null ? rs.getString("codigo_seguimiento") : "N/A").append("</span></div>");
                        h.append("<div class='detail-row'><span class='detail-label'>Fecha Despacho:</span><span class='detail-value'>").append(rs.getDate("fecha_despacho") != null ? rs.getDate("fecha_despacho") : "N/A").append("</span></div>");
                        h.append("</div>");
                    }
                    
                    h.append("<div class='section'>");
                    h.append("<h3>📊 Progreso de Producción</h3>");
                    h.append("<div style='background:#e0e0e0;height:12px;border-radius:6px;margin:1rem 0;overflow:hidden'>");
                    h.append("<div style='background:linear-gradient(90deg,#667eea,#764ba2);height:100%;width:").append(rs.getDouble("progreso_porcentaje")).append("%;transition:width 0.5s'></div></div>");
                    h.append("<div style='text-align:center;font-weight:600;color:#667eea'>").append(String.format("%.1f", rs.getDouble("progreso_porcentaje"))).append("% COMPLETADO</div>");
                    h.append("</div>");
                    
                    if (rs.getString("notas") != null && !rs.getString("notas").trim().isEmpty()) {
                        h.append("<div class='section'>");
                        h.append("<h3>📝 Notas</h3><p style='color:#666'>").append(rs.getString("notas")).append("</p></div>");
                    }
                    
                    h.append("<div style='text-align:center;margin-top:2rem'>");
                    h.append("<a href='PortalClienteServlet' class='btn btn-primary'>← Volver a Mis Pedidos</a>");
                    h.append("</div></div>");
                } else {
                    h.append("<div class='card'><p style='text-align:center;color:#999'>Pedido no encontrado o no autorizado</p>");
                    h.append("<a href='PortalClienteServlet' class='btn btn-secondary'>← Volver</a></div>");
                }
            }
        }
        
        h.append("</div></body></html>");
        return h.toString();
    }
    
    @Override
    public String getServletInfo() {
        return "PortalClienteServlet - Portal de Clientes v1.0";
    }
}