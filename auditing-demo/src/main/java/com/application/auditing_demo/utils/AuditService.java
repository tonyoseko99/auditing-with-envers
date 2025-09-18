package com.application.auditing_demo.utils;

import com.application.auditing_demo.entity.CustomRevisionEntity;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.hibernate.envers.query.AuditQuery;
import org.springframework.stereotype.Service;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AuditService {

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * Fetches the full audit trail (all revisions) for an entity by its ID.
     *
     * @param entityClass The class of the entity (e.g., Member.class)
     * @param id          The primary key of the entity
     * @return List of entity states at each revision, including revision metadata
     */
    public <T> List<AuditTrail<T>> getAuditTrail(Class<T> entityClass, Long id) {
        AuditReader auditReader = AuditReaderFactory.get(entityManager);

        // Query all revisions for the entity
        List<Number> revisionNumbers = auditReader.getRevisions(entityClass, id);

        List<AuditTrail<T>> trail = new ArrayList<>();

        for (Number revNum : revisionNumbers) {
            // Get entity state at this revision
            T entityAtRev = auditReader.find(entityClass, id, revNum);

            // Get revision metadata (timestamp, type, user that did the operation)
            CustomRevisionEntity revEntity = auditReader.findRevision(CustomRevisionEntity.class, revNum);
            String revType = getRevisionType(auditReader, entityClass, id, revNum);  // ADD, UPDATE, DEL

            trail.add(new AuditTrail<>(revNum.intValue(), revEntity.getTimestamp(), revType, revEntity.getUsername(), entityAtRev));
        }

        return trail;
    }

    // map a result entry from forRevisionsOfEntity to AuditTrail
    @SuppressWarnings("unchecked")
    private <T> AuditTrail<T> mapResultToTrail(Object[] result) {
        T entityState = (T) result[0];
        Object revObj = result[1];
        RevisionType revType = (RevisionType) result[2];

        int revNum = extractRevisionNumberFromRevObject(revObj);
        long timestamp = extractTimestampFromRevObject(revObj);
        String username = extractUsernameFromRevObject(revObj);

        return new AuditTrail<>(revNum, timestamp, revType == null ? "UNKNOWN" : revType.name(), username, entityState);
    }

    // Defensive extraction of revision number from revision entity instance
    private int extractRevisionNumberFromRevObject(Object revObj) {
        if (revObj == null) return 0;
        try {
            // try common getter
            Method m = revObj.getClass().getMethod("getId");
            Object val = m.invoke(revObj);
            if (val instanceof Number) return ((Number) val).intValue();
        } catch (Exception ignored) {
        }
        try {
            Method m = revObj.getClass().getMethod("getRevisionNumber");
            Object val = m.invoke(revObj);
            if (val instanceof Number) return ((Number) val).intValue();
        } catch (Exception ignored) {
        }
        // try fields
        try {
            Field f = findFieldRecursive(revObj.getClass(), "id");
            if (f != null) {
                f.setAccessible(true);
                Object val = f.get(revObj);
                if (val instanceof Number) return ((Number) val).intValue();
            }
        } catch (Exception ignored) {
        }
        try {
            Field f = findFieldRecursive(revObj.getClass(), "rev");
            if (f != null) {
                f.setAccessible(true);
                Object val = f.get(revObj);
                if (val instanceof Number) return ((Number) val).intValue();
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    private long extractTimestampFromRevObject(Object revObj) {
        if (revObj == null) return 0L;
        try {
            Method m = revObj.getClass().getMethod("getTimestamp");
            Object val = m.invoke(revObj);
            if (val instanceof Number) return ((Number) val).longValue();
            if (val instanceof Date) return ((Date) val).getTime();
        } catch (Exception ignored) {
        }
        try {
            Field f = findFieldRecursive(revObj.getClass(), "timestamp");
            if (f != null) {
                f.setAccessible(true);
                Object val = f.get(revObj);
                if (val instanceof Number) return ((Number) val).longValue();
                if (val instanceof Date) return ((Date) val).getTime();
            }
        } catch (Exception ignored) {
        }
        return 0L;
    }

    private String extractUsernameFromRevObject(Object revObj) {
        if (revObj == null) return null;
        try {
            Method m = revObj.getClass().getMethod("getUsername");
            Object val = m.invoke(revObj);
            if (val != null) return val.toString();
        } catch (Exception ignored) {
        }
        try {
            Field f = findFieldRecursive(revObj.getClass(), "username");
            if (f != null) {
                f.setAccessible(true);
                Object val = f.get(revObj);
                if (val != null) return val.toString();
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    // helper: recurse up class hierarchy to find declared field
    private Field findFieldRecursive(Class<?> clazz, String name) {
        Class<?> cur = clazz;
        while (cur != null && cur != Object.class) {
            try {
                Field f = cur.getDeclaredField(name);
                if (f != null) return f;
            } catch (NoSuchFieldException ignored) {
            }
            cur = cur.getSuperclass();
        }
        return null;
    }

    private <T> String getRevisionType(AuditReader reader, Class<T> entityClass, Long id, Number revNum) {
        try {
            AuditQuery query = reader.createQuery()
                    .forRevisionsOfEntity(entityClass, false, true)
                    .add(AuditEntity.id().eq(id))
                    .add(AuditEntity.revisionNumber().eq(revNum));

            Object[] result = (Object[]) query.getSingleResult();
            RevisionType revType = (RevisionType) result[2];
            return revType == null ? "UNKNOWN" : revType.name();
        } catch (Exception e) {
            // no single result or other errors
            return "UNKNOWN";
        }
    }

    // helper: extract id via reflection (tries field named "id")
    private Object extractIdFromEntity(Object entity) {
        if (entity == null) return null;
        try {
            Field idField = findFieldRecursive(entity.getClass(), "id");
            if (idField == null) return null;
            idField.setAccessible(true);
            return idField.get(entity);
        } catch (Exception e) {
            return null;
        }
    }

    private Object extractProperty(Object entity, String prop) {
        if (entity == null) return null;
        try {
            Field f = findFieldRecursive(entity.getClass(), prop);
            if (f == null) return null;
            f.setAccessible(true);
            return f.get(entity);
        } catch (Exception e) {
            return null;
        }
    }

    // 1) Get all audit trails for a given entity type (all instances)
    public <T> List<AuditTrail<T>> getAllAuditTrailsForEntity(Class<T> entityClass) {
        AuditReader reader = AuditReaderFactory.get(entityManager);
        AuditQuery query = reader.createQuery().forRevisionsOfEntity(entityClass, false, true);
        List<?> results = query.getResultList();
        List<AuditTrail<T>> trails = new ArrayList<>();
        for (Object row : results) {
            Object[] arr = (Object[]) row;
            trails.add(mapResultToTrail(arr));
        }
        return trails;
    }

    // Filter by username (who made the change) across all instances of an entity
    public <T> List<AuditTrail<T>> getAuditTrailsByUsername(Class<T> entityClass, String username) {
        AuditReader reader = AuditReaderFactory.get(entityManager);
        AuditQuery query = reader.createQuery()
                .forRevisionsOfEntity(entityClass, false, true)
                .add(AuditEntity.revisionProperty("username").eq(username));

        List<?> results = query.getResultList();
        return results.stream()
                .map(r -> this.<T>mapResultToTrail((Object[]) r))
                .collect(Collectors.toList());
    }

    // Get all audit trails for a specific date (based on revision timestamp - server zone)
    public <T> List<AuditTrail<T>> getAuditTrailsForDate(Class<T> entityClass, LocalDate date) {
        Instant start = date.atStartOfDay(ZoneId.systemDefault()).toInstant();
        Instant end = date.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant();
        return getAuditTrailsBetween(entityClass, start.toEpochMilli(), end.toEpochMilli());
    }

    // Generic date-range filter (epoch millis)
    public <T> List<AuditTrail<T>> getAuditTrailsBetween(Class<T> entityClass, long fromEpochMillis, long toEpochMillis) {
        AuditReader reader = AuditReaderFactory.get(entityManager);
        AuditQuery query = reader.createQuery()
                .forRevisionsOfEntity(entityClass, false, true)
                .add(AuditEntity.revisionProperty("timestamp").ge(fromEpochMillis))
                .add(AuditEntity.revisionProperty("timestamp").lt(toEpochMillis));

        List<?> results = query.getResultList();
        return results.stream()
                .map(r -> this.<T>mapResultToTrail((Object[]) r))
                .collect(Collectors.toList());
    }

    // Date-range for a specific entity id
    public <T> List<AuditTrail<T>> getAuditTrailsForEntityBetween(Class<T> entityClass, Long id, long fromEpochMillis, long toEpochMillis) {
        AuditReader reader = AuditReaderFactory.get(entityManager);
        AuditQuery query = reader.createQuery()
                .forRevisionsOfEntity(entityClass, false, true)
                .add(AuditEntity.id().eq(id))
                .add(AuditEntity.revisionProperty("timestamp").ge(fromEpochMillis))
                .add(AuditEntity.revisionProperty("timestamp").lt(toEpochMillis));

        List<?> results = query.getResultList();
        return results.stream().map(r -> this.<T>mapResultToTrail((Object[]) r)).collect(Collectors.toList());
    }

    // Latest revisions across an entity type
    public <T> List<AuditTrail<T>> getLatestRevisions(Class<T> entityClass, int limit) {
        List<AuditTrail<T>> all = getAllAuditTrailsForEntity(entityClass);
        return all.stream()
                .sorted(Comparator.comparingLong((AuditTrail<T> a) -> a.getTimestamp()).reversed())
                .limit(limit)
                .collect(Collectors.toList());
    }

    // Aggregation: count revisions per username for an entity type
    public <T> Map<String, Long> countRevisionsByUser(Class<T> entityClass) {
        List<AuditTrail<T>> all = getAllAuditTrailsForEntity(entityClass);
        return all.stream().collect(Collectors.groupingBy(AuditTrail::getUsername, Collectors.counting()));
    }

    // Find revisions where a specific property changed by comparing consecutive revisions for same entity id
    public <T> List<AuditTrail<T>> getRevisionsWithPropertyChange(Class<T> entityClass, String propertyName) {
        // Collect all revisions and group by entity id (assumes entity has a single "id" field)
        List<AuditTrail<T>> all = getAllAuditTrailsForEntity(entityClass);
        Map<Object, List<AuditTrail<T>>> grouped = new HashMap<>();
        for (AuditTrail<T> at : all) {
            Object id = extractIdFromEntity(at.getEntityState());
            grouped.computeIfAbsent(id, k -> new ArrayList<>()).add(at);
        }
        List<AuditTrail<T>> changed = new ArrayList<>();
        for (List<AuditTrail<T>> group : grouped.values()) {
            group.sort(Comparator.comparingInt(AuditTrail::getRevisionNumber));
            for (int i = 1; i < group.size(); i++) {
                Object prevVal = extractProperty(group.get(i - 1).getEntityState(), propertyName);
                Object curVal = extractProperty(group.get(i).getEntityState(), propertyName);
                if (!Objects.equals(prevVal, curVal)) {
                    changed.add(group.get(i)); // report the revision where change occurred
                }
            }
        }
        return changed;
    }

    // Inner class for audit trail entries
    @Getter
    @AllArgsConstructor
    public static class AuditTrail<T> {
        private final int revisionNumber;
        private final long timestamp;
        private final String revisionType;
        private final String username;
        private final T entityState;

    }
}
