package com.soundwave.soundwave_backend;

import org.junit.jupiter.api.Test;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

public class ClearCacheTest {

    @Test
    public void clearCache() {
        String url = "jdbc:mysql://localhost:3309/soundwave";
        String user = "root";
        String password = "280825";

        try (Connection conn = DriverManager.getConnection(url, user, password);
             Statement stmt = conn.createStatement()) {
            
            stmt.executeUpdate("TRUNCATE TABLE youtube_search_cache");
            System.out.println("===========================================");
            System.out.println("SUCCESS_CLEAR_CACHE: DA XOA CACHE YOUTUBE");
            System.out.println("===========================================");
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
