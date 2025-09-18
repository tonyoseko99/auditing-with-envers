package com.application.auditing_demo.model;

import com.application.auditing_demo.utils.enums.PolicyStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PolicyModel {
    private Long id;
    private Long memberId;
    private String productName;
    private BigDecimal premium;
    private LocalDate startDate;
    private LocalDate endDate;
    private PolicyStatus policyStatus;
    private List<String> coverageTypes;
}
