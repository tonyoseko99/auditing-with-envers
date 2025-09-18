package com.application.auditing_demo.entity;
import com.application.auditing_demo.utils.enums.PolicyStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import com.fasterxml.jackson.annotation.JsonBackReference;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Data
@Entity
@Getter
@Setter
@Audited
@Table(name = "policies")
public class PolicyEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JsonBackReference
    private MemberEntity member;

    private String productName;
    private BigDecimal premium;
    private LocalDate startDate;
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    private PolicyStatus policyStatus;
    @ElementCollection
    private List<String> coverageTypes;
}
