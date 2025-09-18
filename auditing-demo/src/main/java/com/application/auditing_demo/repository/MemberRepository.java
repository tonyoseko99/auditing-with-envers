package com.application.auditing_demo.repository;

import com.application.auditing_demo.entity.MemberEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MemberRepository extends JpaRepository<MemberEntity,Long> {
    Optional findByEmail(String email);
}
