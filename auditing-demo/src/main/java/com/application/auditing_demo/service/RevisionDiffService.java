package com.application.auditing_demo.service;

import com.application.auditing_demo.entity.ClaimEntity;
import com.application.auditing_demo.entity.CustomRevisionEntity;
import com.application.auditing_demo.entity.MemberEntity;
import com.application.auditing_demo.entity.PolicyEntity;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.hibernate.envers.query.AuditQuery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class RevisionDiffService {
    private static final Logger log = LoggerFactory.getLogger(RevisionDiffService.class);

    @PersistenceContext
    private EntityManager em;

    private final ObjectMapper mapper = new ObjectMapper();

    // Entities to inspect for diffs
    private final List<Class<?>> auditedEntities = List.of(MemberEntity.class, PolicyEntity.class, ClaimEntity.class);

    public RevisionDiffService() {
        // register modules (JavaTimeModule etc.) so dates/complex types are handled
        mapper.findAndRegisterModules();
    }


    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processRevision(int revId) {
        log.debug("processRevision called for revId={}", revId);
        try {
            AuditReader reader = AuditReaderFactory.get(em);

            CustomRevisionEntity revEntity = em.find(CustomRevisionEntity.class, revId);
            long revisionTs = revEntity != null ? revEntity.getTimestamp() : System.currentTimeMillis();
            String tenantId = revEntity != null ? revEntity.getTenantId() : null;
            String username = revEntity != null ? revEntity.getUsername() : null;

            List<Map<String, Object>> perEntityEvents = new ArrayList<>();

            for (Class<?> entityClass : auditedEntities) {
                AuditQuery q = reader.createQuery()
                        .forRevisionsOfEntity(entityClass, false, true)
                        .add(AuditEntity.revisionNumber().eq(revId));

                @SuppressWarnings("unchecked")
                List<Object[]> rows = q.getResultList();
                if (rows == null || rows.isEmpty()) continue;

                for (Object[] arr : rows) {
                    Object entityState = arr[0];
                    RevisionType revType = (RevisionType) arr[2];

                    Object idVal = extractIdFromEntity(entityState);
                    if (idVal == null) continue;

                    Number prevRev = findPreviousRevision(reader, entityClass, idVal, revId);
                    Object prevEntity = null;
                    if (prevRev != null) prevEntity = reader.find(entityClass, convertIdToLong(idVal), prevRev);

                    @SuppressWarnings("unchecked")
                    Map<String, Object> currMap = mapper.convertValue(entityState, Map.class);
                    @SuppressWarnings("unchecked")
                    Map<String, Object> prevMap = prevEntity != null ? mapper.convertValue(prevEntity, Map.class) : Collections.emptyMap();

                    List<Map<String, Object>> changes = computeChanges(prevMap, currMap);

                    Map<String, Object> event = new LinkedHashMap<>();
                    event.put("entity", entityClass.getSimpleName());
                    event.put("entityId", String.valueOf(idVal));
                    event.put("revision", revId);
                    event.put("revType", revType == null ? "UNKNOWN" : revType.name());
                    event.put("timestamp", revisionTs);
                    event.put("username", username);
                    event.put("tenantId", tenantId);
                    event.put("changes", changes);

                    perEntityEvents.add(event);
                }
            }

            // serialize aggregated events
            String aggregated = "null";
            try {
                aggregated = mapper.writeValueAsString(perEntityEvents);
            } catch (Exception ex) {
                log.warn("Failed to serialize perEntityEvents for rev={}: {}", revId, ex.getMessage());
            }

            log.debug("Aggregated JSON for rev={} ({} chars)", revId, aggregated == null ? 0 : aggregated.length());

            // Try JPA merge first (JsonNode mapping). If that doesn't persist, use native update with explicit jsonb cast.
            if (revEntity != null) {
                try {
                    JsonNode node = mapper.readTree(aggregated);
                    revEntity.setChanges(node);
                    em.merge(revEntity);
                    em.flush();

                    CustomRevisionEntity check = em.find(CustomRevisionEntity.class, revId);
                    if (check != null && check.getChanges() != null) {
                        log.info("Persisted aggregated changes via JPA for rev={}", revId);
                        return;
                    } else {
                        log.warn("JPA merge did not persist changes for rev={}; falling back to native update", revId);
                    }
                } catch (Exception ex) {
                    log.warn("Error during JPA merge for rev={}: {}", revId, ex.getMessage());
                }
            }

            // Native update fallback: explicit cast to jsonb
            try {
                int updated = em.createNativeQuery("UPDATE custom_revision_entity SET changes = (?::jsonb) WHERE id = ?")
                        .setParameter(1, aggregated)
                        .setParameter(2, revId)
                        .executeUpdate();
                log.info("Native update affected {} rows for rev={}", updated, revId);
            } catch (Exception ex) {
                log.error("Native update of custom_revision_entity.changes failed for rev={}: {}", revId, ex.getMessage(), ex);
            }

        } catch (Exception e) {
            log.error("processRevision({}) unexpected error: {}", revId, e.getMessage(), e);
        }
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getRevisionEvents(int revId) {
        try {
            CustomRevisionEntity revEntity = em.find(CustomRevisionEntity.class, revId);
            if (revEntity != null && revEntity.getChanges() != null) {
                try {
                    TypeReference<List<Map<String, Object>>> tr = new TypeReference<>() {};
                    return mapper.convertValue(revEntity.getChanges(), tr);
                } catch (Exception ex) {
                    log.warn("Failed to convert changes JsonNode to List for rev={}: {}", revId, ex.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("getRevisionEvents({}) error: {}", revId, e.getMessage(), e);
        }
        return Collections.emptyList();
    }

    private Number findPreviousRevision(AuditReader reader, Class<?> entityClass, Object idVal, int currentRev) {
        try {
            List<Number> revs = reader.getRevisions(entityClass, convertIdToLong(idVal));
            Number prev = null;
            for (Number n : revs) {
                if (n.intValue() < currentRev && (prev == null || n.intValue() > prev.intValue())) prev = n;
            }
            return prev;
        } catch (Exception e) {
            return null;
        }
    }

    private Long convertIdToLong(Object idVal) {
        if (idVal instanceof Number) return ((Number) idVal).longValue();
        try { return Long.parseLong(String.valueOf(idVal)); } catch (Exception e) { return null; }
    }

    private Object extractIdFromEntity(Object entity) {
        if (entity == null) return null;
        try {
            var cls = entity.getClass();
            try {
                var gm = cls.getMethod("getId");
                Object val = gm.invoke(entity);
                if (val != null) return val;
            } catch (NoSuchMethodException ex) {
                var f = findFieldRecursive(cls, "id");
                if (f != null) {
                    f.setAccessible(true);
                    return f.get(entity);
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private List<Map<String, Object>> computeChanges(Map<String, Object> prev, Map<String, Object> curr) {
        List<Map<String, Object>> changes = new ArrayList<>();
        try {
            java.util.Set<String> keys = new java.util.LinkedHashSet<>();
            keys.addAll(prev.keySet());
            keys.addAll(curr.keySet());
            for (String k : keys) {
                Object pv = prev.get(k);
                Object cv = curr.get(k);
                if (!java.util.Objects.equals(pv, cv)) {
                    Map<String, Object> ch = new LinkedHashMap<>();
                    ch.put("property", k);
                    ch.put("old", pv);
                    ch.put("new", cv);
                    changes.add(ch);
                }
            }
        } catch (Exception ignored) {}
        return changes;
    }

    private Field findFieldRecursive(Class<?> clazz, String name) {
        Class<?> cur = clazz;
        while (cur != null && cur != Object.class) {
            try {
                Field f = cur.getDeclaredField(name);
                return f;
            } catch (NoSuchFieldException ignored) {}
            cur = cur.getSuperclass();
        }
        return null;
    }
}