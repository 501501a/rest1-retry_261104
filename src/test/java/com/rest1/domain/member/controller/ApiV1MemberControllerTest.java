package com.rest1.domain.member.controller;

import com.rest1.domain.member.entity.Member;
import com.rest1.domain.member.repository.MemberRepository;
import com.rest1.domain.member.service.AuthTokenService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Transactional
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiV1MemberControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private MemberRepository memberRepository;
    @Autowired
    private AuthTokenService authTokenService;

    @Test
    @DisplayName("회원가입")
    void t1() throws Exception {
        mvc.perform(post("/api/v1/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username":"newUser",
                                    "password":"1234",
                                    "nickname":"새유저"
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("newUser"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.id").isNumber());
    }

    @Test
    @DisplayName("아이디 중복 가입")
    void t2() throws Exception {
        mvc.perform(post("/api/v1/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username":"user1",
                                    "password":"1234",
                                    "nickname":"유저1"
                                }
                                """)
                )
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("닉네임 중복 가입")
    void t3() throws Exception {
        mvc.perform(post("/api/v1/members")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username":"newUser2",
                                    "password":"1234",
                                    "nickname":"유저1"
                                }
                                """)
                )
                .andExpect(status().isConflict())
                .andExpect(content().string("이미 사용 중인 닉네임입니다."));
    }

    @Test
    @DisplayName("로그인 성공")
    void t4() throws Exception {
        mvc.perform(post("/api/v1/members/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username":"user1",
                                    "password":"1234"
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.apiKey").exists())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }


    @Test
    @DisplayName("잘못된 비밀번호 요청")
    void t5() throws Exception {
        mvc.perform(post("/api/v1/members/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username":"user1",
                                    "password":"1111"
                                }
                                """)
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("존재 하지 않은 아이디 로그인")
    void t6() throws Exception {
        mvc.perform(post("/api/v1/members/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "username":"nobody",
                                    "password":"1111"
                                }
                                """)
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("내 정보")
    void t7() throws Exception {
        mvc.perform(get("/api/v1/members/me")
                        .header("Authorization", "Bearer " + memberRepository.findByUsername("user1").get().getApiKey())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("user1"));
    }

    @Test
    @DisplayName("엉터리 apiKey + 유효한 accessToken → 내 정보 조회 성공")
    void t8() throws Exception {

        Member member = memberRepository.findByUsername("user1").get();

        mvc.perform(get("/api/v1/members/me")
                        .header("Authorization", "Bearer " + "apiKey-123"+ " " + authTokenService.genAccessToken(member))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("user1"));
    }

    @Test
    @DisplayName("로그인 없이 내 정보 조회")
    void t9() throws Exception {
        mvc.perform(get("/api/v1/members/me")
                )
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("로그인 후 이용해 주세요."));

    }

    @Test
    @DisplayName("로그아웃 후 옛 apiKey로 내 정보 조회 → 401")
    void t10() throws Exception {
        String oldApiKey = memberRepository.findByUsername("user1").get().getApiKey();

        // ② 로그아웃 요청: DELETE + Authorization 헤더에 옛 apiKey → 200 기대
        mvc.perform(delete("/api/v1/members/logout")
                        .header("Authorization", "Bearer " + oldApiKey))
                .andExpect(status().isOk());

        // ③ 옛 apiKey만 실어서 내 정보 요청 → 401 기대
        mvc.perform(get("/api/v1/members/me")
                        .header("Authorization", "Bearer " + oldApiKey))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("apiKey 맞으면 만료된 토큰 재발급")
    void t11() throws Exception {
        String ApiKey = memberRepository.findByUsername("user1").get().getApiKey();

        mvc.perform(get("/api/v1/members/me")
                        .header("Authorization", "Bearer " + ApiKey + " " + "oldAccessToke"))
                .andExpect(status().isOk())
                .andExpect(header().exists("accessToken"));
    }

    @Test
    @DisplayName("토큰이 없으면 재발급 안하기")
    void t12() throws Exception {
        String ApiKey = memberRepository.findByUsername("user1").get().getApiKey();

        mvc.perform(get("/api/v1/members/me")
                        .header("Authorization", "Bearer " + ApiKey + " "))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist("accessToken"));
    }

    @Test
    @DisplayName("Bearer가 아닌 헤더로 내 정보 조회")
    void t13() throws Exception {
        mvc.perform(get("/api/v1/members/me")
                .header("Authorization", "Basic abc"))

                .andExpect(status().isUnauthorized())
                .andExpect(content().string("로그인 후 이용해 주세요."));

    }

    @Test
    @DisplayName("Bearer뒤가 비어 있는 헤더로 내 정보 조회")
    void t14() throws Exception {
        mvc.perform(get("/api/v1/members/me")
                        .header("Authorization", "Bearer "))

                .andExpect(status().isUnauthorized())
                .andExpect(content().string("로그인 후 이용해 주세요."));

    }

    @Test
    @DisplayName("로그인 없이 로그아웃 불가")
    void t15() throws Exception {

        mvc.perform(delete("/api/v1/members/logout"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("로그인 후 이용해 주세요."));
    }

    @Test
    @DisplayName("Bearer 틀린키  틀린 토큰")
    void t16() throws Exception {
        mvc.perform(get("/api/v1/members/me")
                        .header("Authorization", "Bearer "+"apiKey-123"+ " " + 1232131))

                .andExpect(status().isUnauthorized())
                .andExpect(content().string("로그인 후 이용해 주세요."));

    }
}


