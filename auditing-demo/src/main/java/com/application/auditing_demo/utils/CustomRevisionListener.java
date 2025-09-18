package com.application.auditing_demo.utils;

import com.application.auditing_demo.service.RevisionDiffService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import org.hibernate.envers.RevisionListener;

public class CustomRevisionListener implements RevisionListener {
    private static final Logger log = LoggerFactory.getLogger(CustomRevisionListener.class);

    @Override
    public void newRevision(Object revisionEntity) {
        try {
            if (revisionEntity == null) return;
            String username = "system";
           /* try {
                var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
                if (auth != null && auth.getName() != null) username = auth.getName();
            } catch (Exception ignored) {}*/

            // Set tenant id from request header if present
            String tenantId = null;
            RequestAttributes attrs = RequestContextHolder.getRequestAttributes();
            if (attrs instanceof ServletRequestAttributes) {
                HttpServletRequest req = ((ServletRequestAttributes) attrs).getRequest();
                tenantId = req.getHeader("X-Tenant-Id");
            }
            if (tenantId == null || tenantId.isBlank()) tenantId = "insurer1";

            // Try to set fields via reflection so we don't depend strictly on the entity type
            try {
                var cls = revisionEntity.getClass();
                try {
                    var m = cls.getMethod("setUsername", String.class);
                    m.invoke(revisionEntity, username);
                } catch (NoSuchMethodException ignored) {
                    try {
                        var f = cls.getDeclaredField("username");
                        f.setAccessible(true);
                        f.set(revisionEntity, username);
                    } catch (Exception ignored2) {}
                }
                try {
                    var m = cls.getMethod("setTenantId", String.class);
                    m.invoke(revisionEntity, tenantId);
                } catch (NoSuchMethodException ignored) {
                    try {
                        var f = cls.getDeclaredField("tenantId");
                        f.setAccessible(true);
                        f.set(revisionEntity, tenantId);
                    } catch (Exception ignored2) {}
                }
            } catch (Exception e) {
                log.warn("Could not set username/tenant on revision entity: {}", e.getMessage());
            }

            // Register an after-commit task to compute diffs using a Spring-managed bean
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    try {
                        // extract revision id (the id field will be populated later, but Envers sets the id before commit)
                        Integer revId = null;
                        try {
                            var cls = revisionEntity.getClass();
                            try {
                                var gm = cls.getMethod("getId");
                                Object val = gm.invoke(revisionEntity);
                                if (val instanceof Number) revId = ((Number) val).intValue();
                            } catch (NoSuchMethodException ex) {
                                try {
                                    var f = cls.getDeclaredField("id");
                                    f.setAccessible(true);
                                    Object val = f.get(revisionEntity);
                                    if (val instanceof Number) revId = ((Number) val).intValue();
                                } catch (Exception ex2) {}
                            }
                        } catch (Exception e) {
                            log.warn("Failed to extract revision id: {}", e.getMessage());
                        }

                        if (revId != null) {
                            var svc = SpringContextHolder.getBean(RevisionDiffService.class);
                            svc.processRevision(revId);
                        } else {
                            log.warn("Revision id was not available; skipping diff processing");
                        }
                    } catch (Exception ex) {
                        log.error("Error running revision diff processing after commit: {}", ex.getMessage(), ex);
                    }
                }
            });

        } catch (Exception e) {
            log.error("CustomRevisionListener.newRevision error: {}", e.getMessage(), e);
        }
    }
}
