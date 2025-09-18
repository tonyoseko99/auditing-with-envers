package com.application.auditing_demo.controller;

import com.application.auditing_demo.config.MultiTenantConnectionProviderImpl;
import com.application.auditing_demo.config.TenantIdentifierResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.DatabasePopulatorUtils;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.web.bind.annotation.*;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/admin")
public class TenantAdminController {
    private static final Logger log = LoggerFactory.getLogger(TenantAdminController.class);

    private final MultiTenantConnectionProviderImpl multiTenantConnectionProvider;
    private final TenantIdentifierResolver tenantIdentifierResolver;

    public TenantAdminController(MultiTenantConnectionProviderImpl multiTenantConnectionProvider, TenantIdentifierResolver tenantIdentifierResolver) {
        this.multiTenantConnectionProvider = multiTenantConnectionProvider;
        this.tenantIdentifierResolver = tenantIdentifierResolver;
    }

    @GetMapping("/tenants")
    public Map<String, Object> tenantsInfo() {
        Map<String, Object> result = new HashMap<>();
        Map<String, DataSource> dsMap = multiTenantConnectionProvider.getDataSources();
        dsMap.forEach((tenantId, ds) -> {
            Map<String, Object> info = new HashMap<>();
            try (Connection c = ds.getConnection()) {
                String url = c.getMetaData().getURL();
                String user = c.getMetaData().getUserName();
                info.put("jdbcUrl", url);
                info.put("jdbcUser", user);

                try (PreparedStatement ps = c.prepareStatement(
                        "SELECT count(*) FROM information_schema.tables WHERE table_schema='public' AND table_name='members'")) {
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            int count = rs.getInt(1);
                            info.put("membersTableExists", count > 0);
                        } else {
                            info.put("membersTableExists", false);
                        }
                    }
                }
            } catch (Exception ex) {
                log.error("Failed checking tenant '{}' : {}", tenantId, ex.getMessage(), ex);
                info.put("error", ex.getMessage());
            }
            result.put(tenantId, info);
        });
        return result;
    }

    @PostMapping("/tenants/{tenantId}/apply-schema")
    public Map<String, Object> applySchemaToTenant(@PathVariable String tenantId) {
        Map<String, Object> result = new HashMap<>();
        Map<String, DataSource> dsMap = multiTenantConnectionProvider.getDataSources();
        DataSource ds = dsMap.get(tenantId);
        if (ds == null) {
            result.put("status", "error");
            result.put("message", "Unknown tenant: " + tenantId);
            return result;
        }

        ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
        populator.addScript(new ClassPathResource("schema-tenants.sql"));
        populator.setContinueOnError(true);

        try {
            log.info("Applying schema-tenants.sql to tenant '{}' on-demand", tenantId);
            DatabasePopulatorUtils.execute(populator, ds);
            // basic verification
            try (Connection c = ds.getConnection();
                 PreparedStatement ps = c.prepareStatement(
                         "SELECT count(*) FROM information_schema.tables WHERE table_schema='public' AND table_name='members_aud'")) {
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        result.put("members_aud_exists", rs.getInt(1) > 0);
                    }
                }
            }
            result.put("status", "applied");
        } catch (Exception ex) {
            log.error("Failed to apply schema to tenant '{}' on-demand", tenantId, ex);
            result.put("status", "error");
            result.put("message", ex.getMessage());
        }
        return result;
    }
}
