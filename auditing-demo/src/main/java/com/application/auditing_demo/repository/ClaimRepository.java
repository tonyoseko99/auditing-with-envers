package com.application.auditing_demo.repository;

import com.application.auditing_demo.entity.ClaimEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClaimRepository extends JpaRepository<ClaimEntity,Long> {
}
