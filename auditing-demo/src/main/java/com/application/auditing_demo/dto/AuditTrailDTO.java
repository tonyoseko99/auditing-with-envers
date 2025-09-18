package com.application.auditing_demo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AuditTrailDTO {
    private int revisionNumber;
    private long timestamp;
    private String revisionType;
    private String username;
    private MemberDTO member;
}
