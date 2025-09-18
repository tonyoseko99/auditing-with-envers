package com.application.auditing_demo.service;

import com.application.auditing_demo.dto.PolicyDTO;
import com.application.auditing_demo.entity.PolicyEntity;
import com.application.auditing_demo.model.PolicyModel;
import com.application.auditing_demo.repository.MemberRepository;
import com.application.auditing_demo.repository.PolicyRepository;
import com.application.auditing_demo.utils.AuditService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PolicyService {
    private final PolicyRepository policyRepository;
    private final MemberRepository memberRepository;
    private final AuditService auditService;

    private final ModelMapper modelMapper;

    public PolicyDTO addPolicy(PolicyModel model) {
        var member = memberRepository.findById(model.getMemberId())
                .orElseThrow(() -> new RuntimeException("Member with id " + model.getMemberId() + " not found"));
        PolicyEntity policy = modelMapper.map(model, PolicyEntity.class);
        policy.setMember(member);
        var saved = policyRepository.save(policy);
        return modelMapper.map(saved, PolicyDTO.class);
    }

    public PolicyDTO updatePolicy(PolicyModel model) {
        var existing = policyRepository.findById(model.getId())
                .orElseThrow(() -> new RuntimeException("Policy with id " + model.getId() + " not found"));

        if (model.getMemberId() != null) {
            var member = memberRepository.findById(model.getMemberId())
                    .orElseThrow(() -> new RuntimeException("Member with id " + model.getMemberId() + " not found"));
            existing.setMember(member);
        }

        existing.setProductName(model.getProductName());
        existing.setPremium(model.getPremium());
        existing.setStartDate(model.getStartDate());
        existing.setEndDate(model.getEndDate());
        existing.setPolicyStatus(model.getPolicyStatus());
        existing.setCoverageTypes(model.getCoverageTypes());

        var updated = policyRepository.save(existing);
        return modelMapper.map(updated, PolicyDTO.class);
    }

    public void deletePolicy(Long policyId) {
        var existing = policyRepository.findById(policyId)
                .orElseThrow(() -> new RuntimeException("Policy with id " + policyId + " not found"));
        policyRepository.delete(existing);
    }

    public List<PolicyDTO> getPoliciesByMember(Long memberId) {
        var list = policyRepository.findByMember_Id(memberId);
        return list.stream().map(p -> modelMapper.map(p, PolicyDTO.class)).collect(Collectors.toList());
    }

    public Object getAuditTrail(Long policyId) {
        return auditService.getAuditTrail(PolicyEntity.class, policyId);
    }

    public Object getAllAuditTrails() {
        return auditService.getAllAuditTrailsForEntity(PolicyEntity.class);
    }
}
