package com.application.auditing_demo.controller;

import com.application.auditing_demo.dto.MemberDTO;
import com.application.auditing_demo.model.MemberModel;
import com.application.auditing_demo.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/members")
@RequiredArgsConstructor
public class MemberController {
    private final MemberService memberService;

    @PostMapping
    public MemberDTO addMember(@RequestBody  MemberModel model) {
        return memberService.addMember(model);
    }

    @PutMapping
    public MemberDTO updateMember(@RequestBody MemberModel model) {
        return memberService.updateMember(model);
    }

    @DeleteMapping
    public void deleteMember(@RequestParam Long memberId) {
        memberService.deleteMember(memberId);
    }

}
