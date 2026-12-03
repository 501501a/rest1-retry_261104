package com.rest1.global.rq;

import com.rest1.domain.member.entity.Member;
import com.rest1.domain.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class Rq {

    private final MemberService memberService;

    public Member getActor(){
        String findName = SecurityContextHolder.getContext().getAuthentication().getName();
        return memberService.findByUsername(findName).get();
    }
}
// 사용자 인증 절차 Rq로 리팩토링
