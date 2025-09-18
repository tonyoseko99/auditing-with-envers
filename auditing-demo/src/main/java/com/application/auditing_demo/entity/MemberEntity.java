package com.application.auditing_demo.entity;


import com.application.auditing_demo.model.Address;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.envers.Audited;
import org.hibernate.envers.AuditJoinTable;
import com.fasterxml.jackson.annotation.JsonManagedReference;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(exclude = "policies")
@Entity
@Table(name = "members")
@Audited
public class MemberEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String firstName;
    private String lastName;
    private String email;
    private String phoneNumber;

    @Embedded
    private Address address;

    @OneToMany(mappedBy = "member")
    @Audited
    @AuditJoinTable(name = "member_policies_aud")
    @JsonManagedReference
    private List<PolicyEntity> policies;
}
