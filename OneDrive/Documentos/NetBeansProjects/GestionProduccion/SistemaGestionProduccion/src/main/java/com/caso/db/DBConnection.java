/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.caso.db;

/**
 *
 * @author RuizX
 */


import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.ResultSet;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Clase para gestionar la conexión a la base de datos MySQL.
 * Patrón: Conexión simple con validación de estado.
 */



/**
 * Clase para gestionar la conexión a la base de datos MySQL.
 * Compatible con Java 8 (sin uso de 'var')
 */
public class DBConnection {

    // === CONFIGURACIÓN DE LA BASE DE DATOS ===
    private static final String URL = "jdbc:mysql://localhost:3306/sistema_gestion_produccion_v2" +
                                      "?useSSL=false" +
                                      "&serverTimezone=UTC" +
                                      "&allowPublicKeyRetrieval=true" +
                                      "&characterEncoding=utf8";
    
    private static final String USER = "root";
    private static final String PASSWORD = "MyNewPass1";  // ← Tu contraseña de MySQL
    
    private static final String DRIVER = "com.mysql.cj.jdbc.Driver";
    private static final Logger LOGGER = Logger.getLogger(DBConnection.class.getName());

    // Constructor privado para evitar instancias directas
    private DBConnection() {}

    /**
     * Obtiene una conexión activa a la base de datos.
     * @return Connection objeto de conexión
     * @throws SQLException si falla la conexión
     */
    public static Connection getConnection() throws SQLException {
        Connection conn = null;
        try {
            // Cargar el driver JDBC de MySQL
            Class.forName(DRIVER);
            LOGGER.info("✅ Driver MySQL cargado correctamente");
            
            // Establecer la conexión
            conn = DriverManager.getConnection(URL, USER, PASSWORD);
            
            if (conn != null && !conn.isClosed()) {
                LOGGER.info("✅ Conexión establecida: " + conn.getCatalog());
            }
            
            return conn;
            
        } catch (ClassNotFoundException e) {
            LOGGER.log(Level.SEVERE, "❌ Driver JDBC no encontrado. ¿Agregaste mysql-connector-j.jar?", e);
            throw new SQLException("Error crítico: Driver de MySQL no encontrado. Revisa las librerías del proyecto.", e);
        } catch (SQLException e) {
            LOGGER.log(Level.SEVERE, "❌ Error al conectar con MySQL: " + e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Método de prueba rápida para validar la conexión.
     * Ejecuta esto desde main() para verificar que todo funcione.
     */
    public static void probarConexion() {
        System.out.println("=== PRUEBA DE CONEXIÓN A MYSQL ===");
        System.out.println("🔄 Intentando conectar...");
        System.out.println("   URL: " + URL);
        System.out.println("   Usuario: " + USER);
        
        Connection conn = null;
        Statement stmt = null;
        ResultSet rs = null;
        
        try {
            conn = getConnection();
            
            if (conn != null && !conn.isClosed()) {
                System.out.println("\n✅ ¡CONEXIÓN EXITOSA!");
                System.out.println("   📦 Base de datos: " + conn.getCatalog());
                System.out.println("   👤 Usuario conectado: " + USER);
                System.out.println("   🌐 URL completa: " + URL);
                
                // Verificar hora del servidor (CORREGIDO: sin 'var')
                stmt = conn.createStatement();
                rs = stmt.executeQuery("SELECT NOW()");
                
                if (rs.next()) {
                    System.out.println("   🕒 Hora del servidor BD: " + rs.getTimestamp(1));
                }
                
                System.out.println("\n🎉 ¡Todo funciona correctamente!");
                System.out.println("=== FIN DE PRUEBA ===\n");
            }
        } catch (SQLException e) {
            System.out.println("\n❌ ERROR DE CONEXIÓN:");
            System.out.println("   Mensaje: " + e.getMessage());
            System.out.println("   Código SQL: " + e.getSQLState());
            System.out.println("   Código de error: " + e.getErrorCode());
            
            System.out.println("\n💡 POSIBLES SOLUCIONES:");
            System.out.println("   1. Verifica que MySQL esté corriendo (puerto 3306)");
            System.out.println("   2. Confirma que la contraseña es: MyNewPass1");
            System.out.println("   3. Ejecuta el script SQL para crear 'sistema_gestion_produccion'");
            System.out.println("   4. Verifica que mysql-connector-j esté en Dependencies (Maven)");
            System.out.println("   5. Verifica que el usuario 'root' tenga privilegios");
            
            e.printStackTrace();
        } finally {
            // Cerrar recursos en orden inverso
            try { if (rs != null) rs.close(); } catch (SQLException e) { }
            try { if (stmt != null) stmt.close(); } catch (SQLException e) { }
            try { if (conn != null) conn.close(); } catch (SQLException e) { }
        }
    }

    /**
     * Cierra la conexión de forma segura (evita fugas de recursos).
     * @param conn La conexión a cerrar (puede ser null)
     */
    public static void closeConnection(Connection conn) {
        if (conn != null) {
            try {
                if (!conn.isClosed()) {
                    conn.close();
                    LOGGER.fine("🔌 Conexión cerrada correctamente");
                }
            } catch (SQLException e) {
                LOGGER.log(Level.WARNING, "⚠️ Error al cerrar la conexión", e);
            }
        }
    }
    
    /**
     * Método main para probar la conexión rápidamente.
     * Right-click en el archivo → Run File
     */
    public static void main(String[] args) {
        probarConexion();
    }
}