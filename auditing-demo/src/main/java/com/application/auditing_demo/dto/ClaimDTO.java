package com.application.auditing_demo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ClaimDTO {
    private Long id;
    private String claimNumber;
    private String description;
    private Double amount;
}
