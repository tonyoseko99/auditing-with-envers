package com.application.auditing_demo.controller;

import com.application.auditing_demo.config.TenantIdentifierResolver;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TenantController {

    private final TenantIdentifierResolver tenantIdentifierResolver;

    public TenantController(TenantIdentifierResolver tenantIdentifierResolver) {
        this.tenantIdentifierResolver = tenantIdentifierResolver;
    }

    @GetMapping("/tenant-info")
    public String tenantInfo(@RequestHeader(value = "X-Tenant-Id", required = false) String header) {
        // Calling the resolver will read from RequestContextHolder and return resolved tenant
        return tenantIdentifierResolver.resolveCurrentTenantIdentifier();
    }
}

