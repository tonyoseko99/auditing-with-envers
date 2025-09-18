package com.application.auditing_demo.controller;

import com.application.auditing_demo.dto.ClaimDTO;
import com.application.auditing_demo.model.ClaimModel;
import com.application.auditing_demo.model.MemberModel;
import com.application.auditing_demo.service.ClaimService;
import com.application.auditing_demo.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/claims")
@RequiredArgsConstructor
public class ClaimController {
    private final ClaimService claimService;

    @PostMapping
    public ClaimDTO addClaim(@RequestBody ClaimModel model) {
        return claimService.addClaim(model);
    }

    @PutMapping
    public ClaimDTO updateClaim(@RequestBody ClaimModel model) {
        return claimService.updateClaim(model);
    }

    @DeleteMapping
    public void delete(@RequestParam Long claimId) {
        claimService.deleteClaim(claimId);
    }

    /*@GetMapping("getAudit/{claimId}")
    public Object getAuditTrail(@PathVariable Long claimId) {
        return claimService.getAuditTrail(claimId);
    }*/
}
