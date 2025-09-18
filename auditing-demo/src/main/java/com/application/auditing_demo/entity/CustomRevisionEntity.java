package com.application.auditing_demo.entity;

import com.application.auditing_demo.utils.CustomRevisionListener;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.GenerationType;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.hibernate.envers.RevisionEntity;
import org.hibernate.envers.RevisionNumber;
import org.hibernate.envers.RevisionTimestamp;

@Data
@Entity
@RevisionEntity(CustomRevisionListener.class)
@SequenceGenerator(name = "custom_rev_seq", sequenceName = "custom_revision_entity_SEQ", allocationSize = 1)
public class CustomRevisionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "custom_rev_seq")
    @RevisionNumber
    private int id;

    @RevisionTimestamp
    private long timestamp;
    private String username;
    private String tenantId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private JsonNode changes;


}
