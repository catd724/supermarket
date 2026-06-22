package com.supermarket.erp.database;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

public class ConnectionManager {
    private static HikariDataSource dataSource;

    static {
        if (System.getProperty("os.name").toLowerCase().contains("win")) {
            loadNativeAuthLibrary();
        }
        try (InputStream input = ConnectionManager.class.getClassLoader().getResourceAsStream("db.properties")) {
            Properties prop = new Properties();
            if (input == null) {
                throw new RuntimeException("Unable to find db.properties in classpath");
            }
            prop.load(input);

            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(prop.getProperty("db.url"));
            config.setDriverClassName(prop.getProperty("db.driver"));
            config.setMaximumPoolSize(Integer.parseInt(prop.getProperty("db.pool.max-size", "10")));
            config.setMinimumIdle(Integer.parseInt(prop.getProperty("db.pool.min-idle", "2")));
            config.setIdleTimeout(Long.parseLong(prop.getProperty("db.pool.idle-timeout", "30000")));
            config.setConnectionTimeout(Long.parseLong(prop.getProperty("db.pool.connection-timeout", "20000")));
            config.setMaxLifetime(Long.parseLong(prop.getProperty("db.pool.max-lifetime", "1800000")));
            config.setPoolName(prop.getProperty("db.pool.name", "ESMS-Hikari-Pool"));

            dataSource = new HikariDataSource(config);
        } catch (IOException e) {
            e.printStackTrace();
            throw new ExceptionInInitializerError("Database configuration load failed: " + e.getMessage());
        }
    }
    
    private static void loadNativeAuthLibrary() {
        String dllName = "mssql-jdbc_auth-12.6.1.x64.dll";
        try {
            java.net.URL dllUrl = ConnectionManager.class.getClassLoader().getResource(dllName);
            if (dllUrl != null) {
                if (dllUrl.getProtocol().equals("file")) {
                    java.io.File dllFile = new java.io.File(dllUrl.toURI());
                    System.load(dllFile.getAbsolutePath());
                    System.out.println("[ConnectionManager] Loaded native auth library from file: " + dllFile.getAbsolutePath());
                } else {
                    java.io.File tempFile = java.io.File.createTempFile("mssql-jdbc_auth-", ".dll");
                    tempFile.deleteOnExit();
                    try (java.io.InputStream in = dllUrl.openStream();
                         java.io.OutputStream out = new java.io.FileOutputStream(tempFile)) {
                        byte[] buffer = new byte[8192];
                        int bytesRead;
                        while ((bytesRead = in.read(buffer)) != -1) {
                            out.write(buffer, 0, bytesRead);
                        }
                    }
                    System.load(tempFile.getAbsolutePath());
                    System.out.println("[ConnectionManager] Loaded native auth library from extracted file: " + tempFile.getAbsolutePath());
                }
            } else {
                System.err.println("[ConnectionManager] Warning: " + dllName + " not found on classpath.");
            }
        } catch (Exception e) {
            System.err.println("[ConnectionManager] Failed to load native auth library: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    public static void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
}
