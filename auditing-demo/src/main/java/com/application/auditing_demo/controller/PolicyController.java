package com.application.auditing_demo.controller;

import com.application.auditing_demo.dto.PolicyDTO;
import com.application.auditing_demo.model.PolicyModel;
import com.application.auditing_demo.service.PolicyService;
import com.application.auditing_demo.utils.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/policies")
@RequiredArgsConstructor
public class PolicyController {
    private final PolicyService policyService;

    @PostMapping
    public PolicyDTO addPolicy(@RequestBody PolicyModel model) {
        return policyService.addPolicy(model);
    }

    @PutMapping
    public PolicyDTO updatePolicy(@RequestBody PolicyModel model) {
        return policyService.updatePolicy(model);
    }

    @DeleteMapping
    public void deletePolicy(@RequestParam Long policyId) {
        policyService.deletePolicy(policyId);
    }

    @GetMapping("/by-member/{memberId}")
    public List<PolicyDTO> getByMember(@PathVariable Long memberId) {
        return policyService.getPoliciesByMember(memberId);
    }

    @GetMapping("getAudit/{policyId}")
    public Object getAuditTrail(@PathVariable Long policyId) {
        return policyService.getAuditTrail(policyId);
    }

    @GetMapping("auditTrails/all")
    public Object getAllAuditTrails() {
        return policyService.getAllAuditTrails();
    }
}

