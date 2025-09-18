package com.application.auditing_demo.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ClaimModel {
    private Long id;
    private String claimNumber;
    private String description;
    private Double amount;
}
