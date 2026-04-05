/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/JSP_Servlet/Servlet.java to edit this template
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
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * DashboardServlet - Panel de Control Avanzado v2.1
 * @author Eduard Ruiz
 */
@WebServlet(name = "DashboardServlet", urlPatterns = {"/DashboardServlet"})
public class DashboardServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        // 1. Verificar sesión activa
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            response.sendRedirect("LoginServlet");
            return;
        }
        
        // 2. Obtener datos del usuario logueado
        String nombreCompleto = (String) session.getAttribute("nombreCompleto");
        String username = (String) session.getAttribute("username");
        String rol = (String) session.getAttribute("rol");
        String departamento = (String) session.getAttribute("departamento");
        String cargo = (String) session.getAttribute("cargo");
        
        if (nombreCompleto == null || nombreCompleto.trim().isEmpty()) {
            nombreCompleto = username;
        }
        
        // 3. Cargar métricas desde la base de datos
        DashboardData data = cargarDatosDashboard();
        
        // 4. Generar y enviar respuesta HTML
        response.setContentType("text/html;charset=UTF-8");
        try (PrintWriter out = response.getWriter()) {
            out.println(generarHTMLDashboard(nombreCompleto, username, rol, departamento, cargo, data));
        }
    }
    
    /**
     * Consulta la base de datos y pobla el objeto DashboardData
     */
    private DashboardData cargarDatosDashboard() {
        DashboardData data = new DashboardData();
        Connection conn = null;
        
        try {
            conn = DBConnection.getConnection();
            
            // Métricas principales
            String sqlMain = "SELECT * FROM vw_dashboard_admin";
            try (PreparedStatement ps = conn.prepareStatement(sqlMain);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    data.ordenesActivas = rs.getInt("ordenes_activas");
                    data.ordenesPausadas = rs.getInt("ordenes_pausadas");
                    data.ordenesPendientes = rs.getInt("ordenes_pendientes");
                    data.ordenesUrgentes = rs.getInt("ordenes_urgentes");
                    data.avancePromedio = rs.getDouble("avance_promedio_sistema");
                    data.pedidosAtrasados = rs.getInt("pedidos_atrasados");
                    data.totalUnidades = rs.getInt("total_unidades_produccion");
                    data.costoEstimado = rs.getDouble("costo_total_estimado");
                    data.usuariosActivos = rs.getInt("usuarios_activos");
                    data.materialesStockBajo = rs.getInt("materiales_stock_bajo");
                    data.incidenciasCriticas = rs.getInt("incidencias_criticas");
                    data.rechazosCalidad = rs.getInt("rechazos_calidad_30d");
                    data.entregasRetrasadas = rs.getInt("entregas_retrasadas");
                    data.costoReal = rs.getDouble("costo_total_real");
                }
            }
            
            // Listas secundarias
            data.alertasInventario = obtenerLista(conn, 
                "SELECT codigo, nombre, stock_actual, stock_minimo, unidades_faltantes, nivel_alerta FROM vw_alertas_inventario LIMIT 5");
            
            data.ordenesRecientes = obtenerLista(conn, 
                "SELECT codigo_orden, producto_solicitado, cantidad, prioridad, estado, progreso_porcentaje, fecha_fin_estimada FROM ordenes_produccion ORDER BY fecha_creacion DESC LIMIT 5");
            
            data.incidenciasRecientes = obtenerLista(conn, 
                "SELECT i.titulo, i.tipo_incidencia, i.severidad, i.estado, u.nombre_completo, i.fecha_reporte " +
                "FROM incidencias i LEFT JOIN usuarios u ON i.reportado_por = u.id " +
                "WHERE i.estado IN ('reportada', 'en_atencion') ORDER BY i.fecha_reporte DESC LIMIT 5");
                
        } catch (SQLException e) {
            System.err.println("💥 Error cargando dashboard: " + e.getMessage());
            e.printStackTrace();
        } finally {
            try { if (conn != null) conn.close(); } catch (SQLException e) { }
        }
        
        return data;
    }
    
    /**
     * Helper genérico para obtener listas de String[] desde SQL
     */
    private List<String[]> obtenerLista(Connection conn, String sql) throws SQLException {
        List<String[]> lista = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            int columnCount = rs.getMetaData().getColumnCount();
            while (rs.next()) {
                String[] fila = new String[columnCount];
                for (int i = 0; i < columnCount; i++) {
                    Object val = rs.getObject(i + 1);
                    fila[i] = (val != null) ? val.toString() : "N/A";
                }
                lista.add(fila);
            }
        }
        return lista;
    }
    
    /**
     * Genera el HTML completo del dashboard
     */
    private String generarHTMLDashboard(String nombre, String username, String rol, 
                                       String depto, String cargo, DashboardData data) {
        
        String primerNombre = nombre.split(" ")[0];
        StringBuilder h = new StringBuilder();
        
        h.append("<!DOCTYPE html><html lang='es'><head><meta charset='UTF-8'>");
        h.append("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        h.append("<title>Dashboard - ").append(nombre).append("</title>");
        
        // === ESTILOS CSS ===
        h.append("<style>");
        h.append("*{margin:0;padding:0;box-sizing:border-box}");
        h.append("body{font-family:'Segoe UI',Tahoma,Geneva,Verdana,sans-serif;background:#f5f7fa}");
        h.append(".header{background:linear-gradient(135deg,#667eea 0%,#764ba2 100%);color:#fff;padding:1.2rem 2rem;display:flex;justify-content:space-between;align-items:center;box-shadow:0 2px 10px rgba(0,0,0,0.1)}");
        h.append(".header h1{font-size:1.4rem}");
        h.append(".user-info{display:flex;align-items:center;gap:1rem}");
        h.append(".user-details{text-align:right}.user-name{font-weight:600}.user-role{font-size:0.8rem;opacity:0.9}");
        h.append(".badge{background:rgba(255,255,255,0.2);padding:0.25rem 0.7rem;border-radius:15px;font-size:0.7rem;font-weight:700;text-transform:uppercase}");
        h.append(".btn-logout{background:#fff;color:#667eea;padding:0.5rem 1rem;border:none;border-radius:6px;cursor:pointer;text-decoration:none;font-weight:600}");
        h.append(".container{max-width:1300px;margin:0 auto;padding:2rem}");
        h.append(".welcome{margin-bottom:2rem}.welcome h2{color:#333;margin-bottom:0.3rem}.welcome p{color:#666}");
        h.append(".cards{display:grid;grid-template-columns:repeat(auto-fit,minmax(240px,1fr));gap:1.2rem;margin-bottom:2rem}");
        h.append(".card{background:#fff;padding:1.3rem;border-radius:10px;box-shadow:0 2px 8px rgba(0,0,0,0.06);border-left:4px solid #667eea;transition:transform 0.2s}");
        h.append(".card:hover{transform:translateY(-3px)}");
        h.append(".card h3{color:#666;font-size:0.85rem;margin-bottom:0.4rem}");
        h.append(".card .num{font-size:2.2rem;font-weight:bold;color:#667eea}");
        h.append(".card.alert{border-left-color:#e74c3c}.card.alert .num{color:#e74c3c}");
        h.append(".card.success{border-left-color:#27ae60}.card.success .num{color:#27ae60}");
        h.append(".card.warning{border-left-color:#f39c12}.card.warning .num{color:#f39c12}");
        h.append(".card.info{border-left-color:#3498db}.card.info .num{color:#3498db}");
        h.append(".section{background:#fff;padding:1.5rem;border-radius:10px;margin-bottom:1.5rem;box-shadow:0 2px 8px rgba(0,0,0,0.06)}");
        h.append(".section h3{color:#333;margin-bottom:1rem;padding-bottom:0.5rem;border-bottom:2px solid #f0f0f0}");
        h.append("table{width:100%;border-collapse:collapse}");
        h.append("th,td{padding:0.7rem;text-align:left;border-bottom:1px solid #eee}");
        h.append("th{background:#f8f9fa;font-weight:600;color:#555}");
        h.append("tr:hover{background:#fafafa}");
        h.append(".tag{padding:0.2rem 0.5rem;border-radius:4px;font-size:0.75rem;font-weight:600;text-transform:uppercase}");
        h.append(".tag-green{background:#d4edda;color:#155724}.tag-yellow{background:#fff3cd;color:#856404}");
        h.append(".tag-red{background:#f8d7da;color:#721c24}.tag-blue{background:#d1ecf1;color:#0c5460}");
        h.append(".tag-gray{background:#e2e3e5;color:#383d41}");
        h.append(".alert-box{padding:0.8rem 1rem;border-radius:8px;margin-bottom:1.2rem;font-weight:500}");
        h.append(".alert-red{background:#fee;color:#c33;border-left:4px solid #c33}");
        h.append(".alert-yellow{background:#fff8e1;color:#856404;border-left:4px solid #ffc107}");
        h.append(".footer{text-align:center;padding:2rem;color:#999;font-size:0.85rem;border-top:1px solid #e1e1e1;margin-top:2rem}");
        h.append(".stats-row{display:flex;gap:1rem;flex-wrap:wrap}");
        h.append(".stat-box{flex:1;min-width:180px;background:#f8f9fa;padding:1rem;border-radius:8px;text-align:center}");
        h.append(".stat-val{font-size:1.4rem;font-weight:bold;color:#667eea}");
        h.append(".stat-lbl{font-size:0.8rem;color:#666;margin-top:0.2rem}");
        h.append("</style></head><body>");
        
        // === HEADER ===
        h.append("<div class='header'>");
        h.append("<h1>🏭 Gestión de Producción</h1>");
        h.append("<div class='user-info'>");
        h.append("<div class='user-details'><div class='user-name'>👤 ").append(nombre).append("</div>");
        h.append("<div class='user-role'>").append(cargo != null ? cargo : rol).append(" | ").append(depto != null ? depto : "General").append("</div></div>");
        h.append("<span class='badge'>").append(rol.toUpperCase()).append("</span>");
        h.append("<a href='LogoutServlet' class='btn-logout'>🚪 Salir</a>");
        h.append("</div></div>");
        
        // === CONTENIDO ===
        h.append("<div class='container'>");
        h.append("<div class='welcome'><h2>¡Hola, ").append(primerNombre).append("! 👋</h2>");
        h.append("<p>📅 ").append(obtenerFechaActual()).append(" | 🕒 ").append(obtenerHoraActual()).append("</p></div>");
        
        // Alertas dinámicas
        if (data.ordenesUrgentes > 0) {
            h.append("<div class='alert-box alert-red'>🚨 <strong>Atención:</strong> ").append(data.ordenesUrgentes).append(" orden(es) urgente(s) pendientes</div>");
        }
        if (data.materialesStockBajo > 0) {
            h.append("<div class='alert-box alert-yellow'>⚠️ <strong>Inventario:</strong> ").append(data.materialesStockBajo).append(" material(es) por debajo del stock mínimo</div>");
        }
        
        // Tarjetas de métricas
        h.append("<div class='cards'>");
        h.append(card("🔄 Órdenes Activas", data.ordenesActivas, ""));
        h.append(card("⏸️ Pausadas", data.ordenesPausadas, "warning"));
        h.append(card("🚨 Atrasadas", data.pedidosAtrasados, "alert"));
        h.append(card("📊 Avance Prom.", String.format("%.1f%%", data.avancePromedio), "success"));
        h.append(card("📦 Unidades Prod.", data.totalUnidades, "info"));
        h.append(card("⚠️ Incidencias Crít.", data.incidenciasCriticas, "alert"));
        h.append(card("📉 Stock Bajo", data.materialesStockBajo, "warning"));
        h.append(card("👥 Usuarios Activos", data.usuariosActivos, "info"));
        h.append("</div>");
        
        // Resumen Financiero
        h.append("<div class='section'><h3>💰 Resumen Financiero</h3><div class='stats-row'>");
        h.append(statBox("$" + String.format("%,.0f", data.costoEstimado), "Costo Estimado"));
        h.append(statBox("$" + String.format("%,.0f", data.costoReal), "Costo Real"));
        h.append(statBox(String.valueOf(data.entregasRetrasadas), "Entregas Retrasadas"));
        h.append(statBox(String.valueOf(data.rechazosCalidad), "Rechazos Calidad (30d)"));
        h.append("</div></div>");
        
        // Tabla: Alertas Inventario
        h.append("<div class='section'><h3>⚠️ Alertas de Inventario</h3>");
        if (data.alertasInventario.isEmpty()) {
            h.append("<p style='color:#27ae60;text-align:center;padding:1rem;'>✅ Stock en niveles óptimos</p>");
        } else {
            h.append("<table><thead><tr><th>Código</th><th>Material</th><th>Actual</th><th>Mínimo</th><th>Faltante</th><th>Nivel</th></tr></thead><tbody>");
            for (String[] r : data.alertasInventario) {
                h.append("<tr><td><b>").append(r[0]).append("</b></td><td>").append(r[1]).append("</td><td>").append(r[2]).append("</td><td>").append(r[3]).append("</td>");
                h.append("<td style='color:#e74c3c;font-weight:bold'>").append(r[4]).append("</td>");
                h.append("<td><span class='tag ").append(tagColor(r[5])).append("'>").append(r[5]).append("</span></td></tr>");
            }
            h.append("</tbody></table>");
        }
        h.append("</div>");
        
        // Tabla: Órdenes Recientes
        h.append("<div class='section'><h3>📋 Órdenes Recientes</h3>");
        if (data.ordenesRecientes.isEmpty()) {
            h.append("<p style='text-align:center;padding:1rem;color:#999;'>Sin órdenes registradas</p>");
        } else {
            h.append("<table><thead><tr><th>Código</th><th>Producto</th><th>Cant.</th><th>Prioridad</th><th>Progreso</th><th>Estado</th><th>Fecha Est.</th></tr></thead><tbody>");
            for (String[] r : data.ordenesRecientes) {
                h.append("<tr><td><b>").append(r[0]).append("</b></td><td>").append(r[1]).append("</td><td>").append(r[2]).append("</td>");
                h.append("<td><span class='tag ").append(tagColor(r[3])).append("'>").append(r[3].toUpperCase()).append("</span></td>");
                h.append("<td>").append(r[5]).append("%</td><td><span class='tag ").append(tagColorEstado(r[4])).append("'>").append(r[4].toUpperCase()).append("</span></td>");
                h.append("<td>").append(r[6]).append("</td></tr>");
            }
            h.append("</tbody></table>");
        }
        h.append("</div>");
        
        // Tabla: Incidencias Activas
        h.append("<div class='section'><h3>🚨 Incidencias Activas</h3>");
        if (data.incidenciasRecientes.isEmpty()) {
            h.append("<p style='color:#27ae60;text-align:center;padding:1rem;'>✅ Sin incidencias pendientes</p>");
        } else {
            h.append("<table><thead><tr><th>Título</th><th>Tipo</th><th>Severidad</th><th>Estado</th><th>Reportado por</th><th>Fecha</th></tr></thead><tbody>");
            for (String[] r : data.incidenciasRecientes) {
                h.append("<tr><td><b>").append(r[0]).append("</b></td><td>").append(r[1].toUpperCase()).append("</td>");
                h.append("<td><span class='tag ").append(tagColor(r[2])).append("'>").append(r[2].toUpperCase()).append("</span></td>");
                h.append("<td><span class='tag ").append(tagColorEstado(r[3])).append("'>").append(r[3].toUpperCase()).append("</span></td>");
                h.append("<td>").append(r[4]).append("</td><td>").append(r[5]).append("</td></tr>");
            }
            h.append("</tbody></table>");
        }
        h.append("</div>");
        
        h.append("<div class='footer'><p>© 2026 Sistema de Gestión de Producción v2.1 | Desarrollado por Eduard Ruiz</p></div>");
        h.append("</div></body></html>");
        
        return h.toString();
    }
    
    // === HELPERS DE UI ===
    private String card(String title, Object value, String type) {
        return "<div class='card " + type + "'><h3>" + title + "</h3><div class='num'>" + value + "</div></div>";
    }
    
    private String statBox(String val, String label) {
        return "<div class='stat-box'><div class='stat-val'>" + val + "</div><div class='stat-lbl'>" + label + "</div></div>";
    }
    
    private String tagColor(String nivel) {
        if (nivel == null) return "tag-gray";
        switch (nivel.toUpperCase()) {
            case "CRÍTICO": case "URGENTE": case "ALTA": return "tag-red";
            case "BAJO": case "MEDIA": return "tag-yellow";
            default: return "tag-blue";
        }
    }
    
    private String tagColorEstado(String estado) {
        if (estado == null) return "tag-gray";
        switch (estado.toUpperCase()) {
            case "EN_PROCESO": case "COMPLETADO": case "ENTREGADO": case "RESUELTA": case "EN_ATENCION": return "tag-green";
            case "PENDIENTE": case "PAUSADO": case "REPORTADA": return "tag-yellow";
            case "RECHAZADO": case "CRITICA": return "tag-red";
            default: return "tag-blue";
        }
    }
    
    // === CORRECCIÓN DE FECHAS ===
    private String obtenerFechaActual() {
        SimpleDateFormat sdf = new SimpleDateFormat("EEEE, dd 'de' MMMM 'de' yyyy", new Locale("es", "ES"));
        String fecha = sdf.format(new Date());
        return fecha.substring(0, 1).toUpperCase() + fecha.substring(1);
    }
    
    private String obtenerHoraActual() {
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");
        return sdf.format(new Date());
    }
    
    // === CLASE INTERNA DE DATOS ===
    private static class DashboardData {
        int ordenesActivas, ordenesPausadas, ordenesPendientes, ordenesUrgentes, pedidosAtrasados;
        int totalUnidades, usuariosActivos, materialesStockBajo, incidenciasCriticas, rechazosCalidad, entregasRetrasadas;
        double avancePromedio, costoEstimado, costoReal;
        List<String[]> alertasInventario = new ArrayList<>();
        List<String[]> ordenesRecientes = new ArrayList<>();
        List<String[]> incidenciasRecientes = new ArrayList<>();
    }
    
    @Override
    public String getServletInfo() {
        return "DashboardServlet v2.1 - Panel de Control Optimizado";
    }
}