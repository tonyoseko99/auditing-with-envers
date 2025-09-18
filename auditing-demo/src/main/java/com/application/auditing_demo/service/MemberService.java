package com.application.auditing_demo.service;

import com.application.auditing_demo.dto.AuditTrailDTO;
import com.application.auditing_demo.dto.MemberDTO;
import com.application.auditing_demo.entity.MemberEntity;
import com.application.auditing_demo.model.MemberModel;
import com.application.auditing_demo.repository.MemberRepository;
import com.application.auditing_demo.utils.AuditService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.modelmapper.ModelMapper;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MemberService {
    private final AuditService auditService;
    private final MemberRepository memberRepository;
    private final ModelMapper modelMapper;

    public MemberDTO addMember(MemberModel model) {
        if (memberRepository.findByEmail(model.getEmail()).isPresent()) {
            throw new RuntimeException("Member with email " + model.getEmail() + " already exists");
        }
        var member = modelMapper.map(model, MemberEntity.class);
        System.out.println(">>>> Address: " + model.getAddress());
        member.setAddress(model.getAddress());
        var savedMember = memberRepository.save(member);
        return modelMapper.map(savedMember, MemberDTO.class);
    }

    public MemberDTO updateMember(MemberModel model) {
        var existingMember = memberRepository.findById(model.getId())
                .orElseThrow(() -> new RuntimeException("Member with id " + model.getId() + " not found"));
        existingMember.setFirstName(model.getFirstName());
        existingMember.setLastName(model.getLastName());
        existingMember.setEmail(model.getEmail());
        existingMember.setPhoneNumber(model.getPhoneNumber());
        var updatedMember = memberRepository.save(existingMember);
        return modelMapper.map(updatedMember, MemberDTO.class);
    }

    public void deleteMember(Long memberId) {
        var existingMember = memberRepository.findById(memberId)
                .orElseThrow(() -> new RuntimeException("Member with id " + memberId + " not found"));
        memberRepository.delete(existingMember);
    }
}
