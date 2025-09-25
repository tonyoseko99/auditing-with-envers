package com.application.auditing_demo.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.DatabasePopulatorUtils;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Map;

/*for applying sql migrations,
*
* TODO: adopt flyway for custom migrations*/
@Component
public class TenantSchemaInitializer implements ApplicationListener<ContextRefreshedEvent> {
    private static final Logger log = LoggerFactory.getLogger(TenantSchemaInitializer.class);

    private final MultiTenantConnectionProviderImpl multiTenantConnectionProvider;

    @Autowired
    public TenantSchemaInitializer(MultiTenantConnectionProviderImpl multiTenantConnectionProvider) {
        this.multiTenantConnectionProvider = multiTenantConnectionProvider;
    }

    @Override
    public void onApplicationEvent(ContextRefreshedEvent event) {
        Map<String, DataSource> tenants = multiTenantConnectionProvider.getDataSources();
        if (tenants == null || tenants.isEmpty()) {
            log.debug("No tenant data sources found to initialize");
            return;
        }

        ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
        populator.addScript(new ClassPathResource("schema-tenants.sql"));
        populator.setContinueOnError(true);

        tenants.forEach((tenantId, ds) -> {
            // Log which physical JDBC URL / user the DataSource uses and verify schema application
            try (Connection c = ds.getConnection()) {
                String jdbcUrl = c.getMetaData().getURL();
                String jdbcUser = c.getMetaData().getUserName();
                log.info("Tenant '{}' DataSource metadata: url='{}' user='{}'", tenantId, jdbcUrl, jdbcUser);
            } catch (Exception ex) {
                log.warn("Could not open connection to tenant '{}' just to log metadata: {}", tenantId, ex.getMessage());
            }

            try {
                log.info("Applying schema-tenants.sql to tenant '{}'", tenantId);
                DatabasePopulatorUtils.execute(populator, ds);
                log.info("Applied schema to tenant '{}' successfully", tenantId);

                // Verify members table existence
                try (Connection verifyConn = ds.getConnection();
                     PreparedStatement ps = verifyConn.prepareStatement(
                             "SELECT count(*) FROM information_schema.tables WHERE table_schema='public' AND table_name='members'")) {
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            int count = rs.getInt(1);
                            log.info("After schema apply: tenant '{}' members table exists? {}", tenantId, count > 0);
                        }
                    }
                } catch (Exception ex) {
                    log.warn("Verification query failed for tenant '{}': {}", tenantId, ex.getMessage());
                }

            } catch (Exception ex) {
                log.error("Failed to apply schema to tenant '{}'", tenantId, ex);
            }
        });
    }
}
