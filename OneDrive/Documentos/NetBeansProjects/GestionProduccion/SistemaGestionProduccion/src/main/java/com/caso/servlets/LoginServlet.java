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
import java.sql.Timestamp;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * LoginServlet - Sistema de Autenticación Mejorado v2.2
 * @author Eduard Ruiz
 */
@WebServlet(name = "LoginServlet", urlPatterns = {"/LoginServlet"})
public class LoginServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        request.setCharacterEncoding("UTF-8");
        response.setContentType("text/html;charset=UTF-8");
        
        // ✅ CORRECCIÓN: Obtener parámetros AQUÍ donde request está disponible
        String error = request.getParameter("error");
        String errorMessage = getErrorMessage(error);
        
        try (PrintWriter out = response.getWriter()) {
            out.println(generateLoginHTML(errorMessage));
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        request.setCharacterEncoding("UTF-8");
        
        String username = request.getParameter("username");
        String password = request.getParameter("password");
        
        System.out.println("🔐 Intento de login - Usuario: " + username);
        
        if (username == null || password == null || username.trim().isEmpty() || password.trim().isEmpty()) {
            response.sendRedirect("LoginServlet?error=vacios");
            return;
        }
        
        username = username.trim();
        password = password.trim();
        
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        
        try {
            conn = DBConnection.getConnection();
            
            String sql = "SELECT u.id, u.nombre_completo, u.username, u.email, u.departamento, u.cargo, " +
                         "r.nombre as rol, r.permisos, u.activo " +
                         "FROM usuarios u " +
                         "INNER JOIN roles r ON u.rol_id = r.id " +
                         "WHERE u.username = ? AND u.password_hash = ?";
            
            ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            ps.setString(2, password);
            
            rs = ps.executeQuery();
            
            if (rs.next()) {
                boolean activo = rs.getBoolean("activo");
                if (!activo) {
                    response.sendRedirect("LoginServlet?error=inactivo");
                    return;
                }
                
                HttpSession session = request.getSession();
                session.setAttribute("userId", rs.getInt("id"));
                session.setAttribute("username", rs.getString("username"));
                session.setAttribute("nombreCompleto", rs.getString("nombre_completo"));
                session.setAttribute("email", rs.getString("email"));
                session.setAttribute("rol", rs.getString("rol"));
                session.setAttribute("departamento", rs.getString("departamento"));
                session.setAttribute("cargo", rs.getString("cargo"));
                session.setAttribute("permisos", rs.getString("permisos"));
                session.setAttribute("loginTime", new Timestamp(System.currentTimeMillis()));
                session.setMaxInactiveInterval(30 * 60);
                
                actualizarUltimoAcceso(conn, rs.getInt("id"));
                
                System.out.println("✅ Login exitoso: " + rs.getString("nombre_completo"));
                
                response.sendRedirect("DashboardServlet");
                
            } else {
                System.out.println("❌ Credenciales incorrectas: " + username);
                response.sendRedirect("LoginServlet?error=invalido");
            }
            
        } catch (SQLException e) {
            System.err.println("💥 Error en login: " + e.getMessage());
            e.printStackTrace();
            response.sendRedirect("LoginServlet?error=sistema");
            
        } finally {
            try { if (rs != null) rs.close(); } catch (SQLException e) { }
            try { if (ps != null) ps.close(); } catch (SQLException e) { }
            try { if (conn != null) conn.close(); } catch (SQLException e) { }
        }
    }
    
    /**
     * Mapea códigos de error a mensajes legibles
     */
    private String getErrorMessage(String errorCode) {
        if (errorCode == null) return "";
        switch (errorCode) {
            case "invalido": return "❌ Usuario o contraseña incorrectos";
            case "inactivo": return "⚠️ Tu cuenta está inactiva. Contacta al administrador.";
            case "vacios": return "⚠️ Por favor completa todos los campos";
            case "sistema": return "💥 Error del sistema. Intenta de nuevo más tarde.";
            default: return "❌ Error de autenticación";
        }
    }
    
    /**
     * Genera el HTML del login - AHORA SIN DEPENDENCIA DE request
     */
    private String generateLoginHTML(String errorMessage) {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>");
        html.append("<html lang='es'>");
        html.append("<head>");
        html.append("    <meta charset='UTF-8'>");
        html.append("    <meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        html.append("    <title>Login - Sistema de Gestión de Producción</title>");
        html.append("    <style>");
        html.append("        * { margin: 0; padding: 0; box-sizing: border-box; }");
        html.append("        body { font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;");
        html.append("            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);");
        html.append("            min-height: 100vh; display: flex; justify-content: center; align-items: center; padding: 20px; }");
        html.append("        .login-container { background: white; padding: 3rem; border-radius: 12px;");
        html.append("            box-shadow: 0 10px 40px rgba(0,0,0,0.3); width: 100%; max-width: 450px; }");
        html.append("        .logo { text-align: center; margin-bottom: 2rem; }");
        html.append("        .logo h1 { font-size: 2.5rem; color: #667eea; margin-bottom: 0.5rem; }");
        html.append("        .logo p { color: #666; font-size: 1rem; }");
        html.append("        .form-group { margin-bottom: 1.5rem; }");
        html.append("        label { display: block; margin-bottom: 0.5rem; color: #333; font-weight: 600; }");
        html.append("        .input-icon { position: relative; }");
        html.append("        .input-icon input { width: 100%; padding: 12px 15px 12px 45px;");
        html.append("            border: 2px solid #e1e1e1; border-radius: 8px; font-size: 1rem; }");
        html.append("        .input-icon input:focus { outline: none; border-color: #667eea; }");
        html.append("        .input-icon .icon { position: absolute; left: 15px; top: 50%; transform: translateY(-50%); color: #999; }");
        html.append("        .btn-login { width: 100%; padding: 14px; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);");
        html.append("            color: white; border: none; border-radius: 8px; font-size: 1.1rem; font-weight: 600; cursor: pointer; margin-top: 1rem; }");
        html.append("        .btn-login:hover { transform: translateY(-2px); box-shadow: 0 5px 20px rgba(102,126,234,0.4); }");
        html.append("        .error-message { background: #fee; color: #c33; padding: 12px; border-radius: 8px; margin-bottom: 1rem; text-align: center; border-left: 4px solid #c33; }");
        html.append("        .test-creds { background: #f8f9fa; padding: 15px; border-radius: 8px; margin-top: 1.5rem; font-size: 0.85rem; border: 1px solid #dee2e6; }");
        html.append("        .test-creds strong { color: #667eea; display: block; margin-bottom: 0.5rem; }");
        html.append("        .footer { text-align: center; margin-top: 2rem; color: #999; font-size: 0.85rem; }");
        html.append("    </style>");
        html.append("</head>");
        html.append("<body>");
        html.append("    <div class='login-container'>");
        html.append("        <div class='logo'><h1>🏭</h1><h2>Gestión de Producción</h2><p>Sistema de Control Industrial v2.2</p></div>");
        
        // ✅ Mostrar mensaje de error (recibido como parámetro)
        if (errorMessage != null && !errorMessage.isEmpty()) {
            html.append("        <div class='error-message'>").append(errorMessage).append("</div>");
        }
        
        html.append("        <form action='LoginServlet' method='POST'>");
        html.append("            <div class='form-group'>");
        html.append("                <label for='username'>👤 Usuario</label>");
        html.append("                <div class='input-icon'>");
        html.append("                    <span class='icon'>👤</span>");
        html.append("                    <input type='text' id='username' name='username' placeholder='Ingresa tu usuario' required autofocus>");
        html.append("                </div>");
        html.append("            </div>");
        html.append("            <div class='form-group'>");
        html.append("                <label for='password'>🔒 Contraseña</label>");
        html.append("                <div class='input-icon'>");
        html.append("                    <span class='icon'>🔒</span>");
        html.append("                    <input type='password' id='password' name='password' placeholder='Ingresa tu contraseña' required>");
        html.append("                </div>");
        html.append("            </div>");
        html.append("            <button type='submit' class='btn-login'>🚀 Ingresar al Sistema</button>");
        html.append("        </form>");
        
        html.append("        <div class='test-creds'>");
        html.append("            <strong>🧪 Usuarios de Prueba:</strong>");
        html.append("            <div>• eduard.ruiz / eduard123 (Super Admin)</div>");
        html.append("            <div>• maria.admin / maria123 (Admin)</div>");
        html.append("            <div>• ana.torres / ana123 (Supervisor)</div>");
        html.append("            <div>• carlos.ruiz / carlos123 (Operario)</div>");
        html.append("            <div>• distri.norte / cliente123 (Cliente)</div>");
        html.append("        </div>");
        
        html.append("        <div class='footer'><p>© 2026 Sistema de Gestión de Producción | Eduard Ruiz</p></div>");
        html.append("    </div>");
        html.append("</body>");
        html.append("</html>");
        
        return html.toString();
    }
    
    private void actualizarUltimoAcceso(Connection conn, int userId) throws SQLException {
        String sql = "UPDATE usuarios SET ultimo_acceso = NOW() WHERE id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.executeUpdate();
        }
    }
    
    @Override
    public String getServletInfo() {
        return "LoginServlet v2.2 - Autenticación Corregida";
    }
}