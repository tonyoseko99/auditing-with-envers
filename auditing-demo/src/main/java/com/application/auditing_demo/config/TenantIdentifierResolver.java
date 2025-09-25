package com.application.auditing_demo.config;

import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/*
* get tenant id from incoming http headers*/
@Component
public class TenantIdentifierResolver implements CurrentTenantIdentifierResolver<String> {
    private static final String DEFAULT_TENANT = "insurer1";  // Fallback tenant
    private static final Logger log = LoggerFactory.getLogger(TenantIdentifierResolver.class);

    @Override
    public String resolveCurrentTenantIdentifier() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs != null) {
            String tenantId = attrs.getRequest().getHeader("X-Tenant-Id");
            String resolved = tenantId != null && !tenantId.isBlank() ? tenantId : DEFAULT_TENANT;
            log.debug("Resolved tenant identifier from request: {}", resolved);
            return resolved;
        }
        log.debug("No request attributes found; using default tenant: {}", DEFAULT_TENANT);
        return DEFAULT_TENANT;
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return true;  // Allow session reuse
    }
}
