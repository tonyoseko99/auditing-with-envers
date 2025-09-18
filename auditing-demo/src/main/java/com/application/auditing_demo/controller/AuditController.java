package com.application.auditing_demo.controller;

import com.application.auditing_demo.service.RevisionDiffService;
import com.application.auditing_demo.utils.AuditService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/auditing-demo/audits")
public class AuditController {

    private final AuditService auditService;
    private final RevisionDiffService revisionDiffService;

    @Autowired
    public AuditController(AuditService auditService, RevisionDiffService revisionDiffService) {
        this.auditService = auditService;
        this.revisionDiffService = revisionDiffService;
    }

    // map path entity name to entity Class
    @SuppressWarnings("unchecked")
    private Class resolveEntityClass(String name) {
        switch (name.toLowerCase()) {
            case "member":
            case "members":
                return com.application.auditing_demo.entity.MemberEntity.class;
            case "policy":
            case "policies":
                return com.application.auditing_demo.entity.PolicyEntity.class;
            case "claim":
            case "claims":
                return com.application.auditing_demo.entity.ClaimEntity.class;
            default:
                throw new IllegalArgumentException("Unknown entity: " + name);
        }
    }

    @GetMapping("/{entity}/all")
    public ResponseEntity<?> allForEntity(@PathVariable String entity) {
        Class cls = resolveEntityClass(entity);
        List<?> result = auditService.getAllAuditTrailsForEntity(cls);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{entity}/byUser")
    public ResponseEntity<?> byUser(@PathVariable String entity, @RequestParam String username) {
        Class cls = resolveEntityClass(entity);
        List<?> result = auditService.getAuditTrailsByUsername(cls, username);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{entity}/today")
    public ResponseEntity<?> today(@PathVariable String entity) {
        Class cls = resolveEntityClass(entity);
        List<?> result = auditService.getAuditTrailsForDate(cls, LocalDate.now());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{entity}/between")
    public ResponseEntity<?> between(@PathVariable String entity,
                                     @RequestParam long fromEpochMillis,
                                     @RequestParam long toEpochMillis) {
        Class cls = resolveEntityClass(entity);
        List<?> result = auditService.getAuditTrailsBetween(cls, fromEpochMillis, toEpochMillis);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{entity}/latest")
    public ResponseEntity<?> latest(@PathVariable String entity, @RequestParam(defaultValue = "10") int limit) {
        Class cls = resolveEntityClass(entity);
        List<?> result = auditService.getLatestRevisions(cls, limit);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{entity}/countByUser")
    public ResponseEntity<?> countByUser(@PathVariable String entity) {
        Class cls = resolveEntityClass(entity);
        Map<String, Long> result = auditService.countRevisionsByUser(cls);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{entity}/propertyChanges")
    public ResponseEntity<?> propertyChanges(@PathVariable String entity, @RequestParam String property) {
        Class cls = resolveEntityClass(entity);
        List<?> result = auditService.getRevisionsWithPropertyChange(cls, property);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{entity}/{id}")
    public ResponseEntity<?> byId(@PathVariable String entity, @PathVariable Long id) {
        Class cls = resolveEntityClass(entity);
        List<?> result = auditService.getAuditTrail(cls, id);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/revision/{revId}/events")
    public ResponseEntity<?> revisionEvents(@PathVariable int revId) {
        List<Map<String, Object>> events = revisionDiffService.getRevisionEvents(revId);
        return ResponseEntity.ok(events);
    }
}
