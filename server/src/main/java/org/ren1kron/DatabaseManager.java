package org.ren1kron;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;

public class DatabaseManager {
    private static DatabaseManager instance;
    private final HikariDataSource ds;

    private DatabaseManager() {
        HikariConfig cfg = new HikariConfig();

        cfg.setJdbcUrl("jdbc:postgresql://localhost:5432/labb7");
        cfg.setUsername("postgres");
        cfg.setPassword("1234");


        cfg.setMaximumPoolSize(10);
        cfg.setMinimumIdle(1);
        cfg.setPoolName("labb7-pool");

        this.ds = new HikariDataSource(cfg);
    }

    public static synchronized void init() {
        if (instance == null) instance = new DatabaseManager();
    }

    public static DatabaseManager getInstance() { return instance; }

    public Connection getConnection() throws SQLException { return ds.getConnection(); }
}
