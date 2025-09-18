package com.application.auditing_demo.controller;

import com.application.auditing_demo.entity.CustomRevisionEntity;
import com.application.auditing_demo.service.RevisionDiffService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/debug/revision")
public class RevisionDebugController {
    private static final Logger log = LoggerFactory.getLogger(RevisionDebugController.class);

    private final RevisionDiffService revisionDiffService;

    public RevisionDebugController(RevisionDiffService revisionDiffService) {
        this.revisionDiffService = revisionDiffService;
    }

    @PersistenceContext
    private EntityManager em;

    @GetMapping("/run/{revId}")
    public ResponseEntity<?> runAndFetch(@PathVariable int revId) {
        try {
            revisionDiffService.processRevision(revId);

            // Fetch the row directly via native query to show tenant_id and changes
            Object row = em.createNativeQuery("SELECT id, timestamp, username, tenant_id, changes FROM custom_revision_entity WHERE id = :rid")
                    .setParameter("rid", revId)
                    .getSingleResult();

            return ResponseEntity.ok(Map.of("revId", revId, "row", row));
        } catch (Exception ex) {
            log.error("Debug run failed for rev={}: {}", revId, ex.getMessage(), ex);
            return ResponseEntity.status(500).body(Map.of("error", ex.getMessage()));
        }
    }
}

