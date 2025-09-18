package com.application.auditing_demo.repository;

import com.application.auditing_demo.entity.PolicyEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PolicyRepository extends JpaRepository<PolicyEntity, Long> {
    List<PolicyEntity> findByMember_Id(Long memberId);
}
