package com.application.auditing_demo.config;

import org.hibernate.engine.jdbc.connections.spi.MultiTenantConnectionProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import com.zaxxer.hikari.HikariDataSource;
/*
* Hold datasource creds per tenant and expose them*/
@Component
public class MultiTenantConnectionProviderImpl implements MultiTenantConnectionProvider<String> {
    private final Map<String, DataSource> dataSources = new HashMap<>();
    private static final Logger log = LoggerFactory.getLogger(MultiTenantConnectionProviderImpl.class);

    public MultiTenantConnectionProviderImpl(
            @Value("${tenants.insurer1.url}") String insurer1Url,
            @Value("${tenants.insurer1.username}") String insurer1Username,
            @Value("${tenants.insurer1.password}") String insurer1Password,
            @Value("${tenants.insurer2.url}") String insurer2Url,
            @Value("${tenants.insurer2.username}") String insurer2Username,
            @Value("${tenants.insurer2.password}") String insurer2Password) {

        // Initialize DataSource per tenant
        dataSources.put("insurer1", createDataSource(insurer1Url, insurer1Username, insurer1Password));
        dataSources.put("insurer2", createDataSource(insurer2Url, insurer2Username, insurer2Password));

        log.debug("Initialized tenant data sources: {}", dataSources.keySet());
    }

    private DataSource createDataSource(String url, String username, String password) {
        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(url);
        dataSource.setUsername(username);
        dataSource.setPassword(password);
        dataSource.setDriverClassName("org.postgresql.Driver");
        dataSource.setMaximumPoolSize(10);  // Tune for prod
        try {
            String masked = url.replaceAll("(//).*(:\\d+)?/", "$1***");
            log.debug("Creating DataSource for URL: {} (username={})", masked, username);
        } catch (Exception ex) {
            log.debug("Creating DataSource (failed to mask URL): {}", url);
        }
        return dataSource;
    }

    @Override
    public Connection getAnyConnection() throws SQLException {
        log.debug("getAnyConnection() called; returning default tenant connection: insurer1");
        // Return default tenant's connection
        return dataSources.get("insurer1").getConnection();
    }

    @Override
    public void releaseAnyConnection(Connection connection) throws SQLException {
        connection.close();
    }

    @Override
    public Connection getConnection(String tenantIdentifier) throws SQLException {
        log.debug("Requesting connection for tenant: {}", tenantIdentifier);
        DataSource dataSource = dataSources.get(tenantIdentifier);
        if (dataSource == null) {
            throw new SQLException("Unknown tenant: " + tenantIdentifier);
        }
        return dataSource.getConnection();
    }

    @Override
    public void releaseConnection(String tenantIdentifier, Connection connection) throws SQLException {
        connection.close();
    }

    @Override
    public boolean supportsAggressiveRelease() {
        return false;
    }

    @Override
    public boolean isUnwrappableAs(Class<?> unwrapType) {
        return false;
    }

    @Override
    public <T> T unwrap(Class<T> unwrapType) {
        throw new UnsupportedOperationException();
    }

    // Expose the map of tenant DataSources for initialization tasks
    public Map<String, DataSource> getDataSources() {
        return Collections.unmodifiableMap(dataSources);
    }
}
