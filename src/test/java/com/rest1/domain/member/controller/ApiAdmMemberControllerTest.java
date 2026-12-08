package com.rest1.domain.member.controller;

import com.rest1.domain.member.repository.MemberRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Transactional
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiAdmMemberControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private MemberRepository memberRepository;

    @Test
    @DisplayName("일반 회원은 회원 목록 조회 불가")
    void t1() throws Exception {
        mvc.perform(get("/api/v1/adm/members")
                        .header("Authorization", "Bearer " + memberRepository.findByUsername("user1").get().getApiKey())
                )
                .andExpect(status().isForbidden())
                .andExpect(content().string("권한이 없습니다."));
    }

    @Test
    @DisplayName("관리자는 회원 목록 조회 가능")
    void t2() throws Exception {
        mvc.perform(get("/api/v1/adm/members")
                        .header("Authorization", "Bearer " + memberRepository.findByUsername("admin").get().getApiKey())
                )
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("로그인 없이 회원 목록 조회 불가")
    void t3() throws Exception {
        mvc.perform(get("/api/v1/adm/members")
                )
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("로그인 후 이용해 주세요."));
    }

}