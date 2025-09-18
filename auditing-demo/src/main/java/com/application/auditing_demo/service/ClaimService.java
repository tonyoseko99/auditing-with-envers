package com.application.auditing_demo.service;

import com.application.auditing_demo.dto.ClaimDTO;
import com.application.auditing_demo.entity.ClaimEntity;
import com.application.auditing_demo.model.ClaimModel;
import com.application.auditing_demo.repository.ClaimRepository;
import com.application.auditing_demo.utils.AuditService;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ClaimService {
    private final AuditService auditService;
    private final ClaimRepository claimRepository;
    private final ModelMapper modelMapper;

    public ClaimDTO addClaim(ClaimModel model) {
        var claim = modelMapper.map(model, ClaimEntity.class);
        var savedClaim = claimRepository.save(claim);
        return modelMapper.map(savedClaim, ClaimDTO.class);
    }

    public ClaimDTO updateClaim(ClaimModel model) {
        var existingClaim = claimRepository.findById(model.getId())
                .orElseThrow(() -> new RuntimeException("Claim with id " + model.getId() + " not found"));
        modelMapper.map(model, existingClaim);
        var updatedClaim = claimRepository.save(existingClaim);
        return modelMapper.map(updatedClaim, ClaimDTO.class);
    }

    public void deleteClaim(Long memberId) {
        var existingClaim = claimRepository.findById(memberId)
                .orElseThrow(() -> new RuntimeException("Claim with id " + memberId + " not found"));
        claimRepository.delete(existingClaim);
    }

    /*get auditTrail*/
    /*public List<AuditTrailDTO> getAuditTrail(Long claimId) {
        var auditTrail = auditService.getAuditTrail(ClaimEntity.class, claimId);
        return auditTrail.stream()
                .map(trail -> new AuditTrailDTO(
                        trail.getRevisionNumber(),
                        trail.getTimestamp(),
                        trail.getRevisionType(),
                        trail.getUsername(),
                        modelMapper.map(trail.getEntityState(), ClaimDTO.class)
                ))
                .collect(Collectors.toList());
    }*/
}
