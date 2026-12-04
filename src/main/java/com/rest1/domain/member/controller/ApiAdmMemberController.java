package com.rest1.domain.member.controller;

import com.rest1.domain.member.dto.MemberDto;
import com.rest1.domain.member.entity.Member;
import com.rest1.domain.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ApiAdmMemberController {

    private final MemberService memberService;

    @GetMapping("/api/v1/adm/members")
    public List<MemberDto> list(){
       List<Member> list = memberService.findAll();
        return list.stream()
                .map(MemberDto::new)
                .toList();
    }
}
