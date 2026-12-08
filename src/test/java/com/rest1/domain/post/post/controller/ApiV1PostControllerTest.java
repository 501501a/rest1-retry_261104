package com.rest1.domain.post.post.controller;

import com.rest1.domain.member.repository.MemberRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiV1PostControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private MemberRepository memberRepository;

    @Test
    @DisplayName("단건조회 성공")
    void t1() throws Exception {
        mvc.perform(get("/api/v1/posts/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("글1"));
    }

    @Test
    @DisplayName("단건조회 실패")
    void t2() throws Exception {
        mvc.perform(get("/api/v1/posts/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("999번 글이 존재하지 않습니다."));
    }

    @Test
    @DisplayName("글 작성 성공")
    void t3() throws Exception {
        mvc.perform(post("/api/v1/posts")
                        .header("Authorization", "Bearer " + memberRepository.findByUsername("user1").get().getApiKey())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title":"새로운 글",
                                    "content":"새로운 내용"
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("새로운 글"))
                .andExpect(jsonPath("$.authorNickname").value("유저1"));
    }

    @Test
    @DisplayName("로그인 없이 글 작성 불가")
    void t4() throws Exception {
        mvc.perform(post("/api/v1/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title":"새로운 글",
                                    "content":"새로운 내용"
                                }
                                """)
                )
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("로그인 후 이용해 주세요."));
    }

    @Test
    @DisplayName("남의 글 수정 불가")
    void t5() throws Exception {
        mvc.perform(put("/api/v1/posts/{id}", 1)
                        .header("Authorization", "Bearer " + memberRepository.findByUsername("user2").get().getApiKey())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title":"수정된 글",
                                    "content":"수정된 내용"
                                }
                                """)
                )
                .andExpect(status().isForbidden())
                .andExpect(content().string("1번 글 작성자가 아닙니다."));
    }

    @Test
    @DisplayName("내 글 수정 가능")
    void t6() throws Exception {
        mvc.perform(put("/api/v1/posts/{id}", 1)
                        .header("Authorization", "Bearer " + memberRepository.findByUsername("user1").get().getApiKey())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title":"수정된 글",
                                    "content":"수정된 내용"
                                }
                                """)
                )
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("남의 글 삭제 불가")
    void t7() throws Exception {
        mvc.perform(delete("/api/v1/posts/{id}", 1)
                        .header("Authorization", "Bearer " + memberRepository.findByUsername("user2").get().getApiKey())
                )
                .andExpect(status().isForbidden())
                .andExpect(content().string("1번 글 작성자가 아닙니다."));
    }

    @Test
    @DisplayName("내 글 삭제 가능")
    void t8() throws Exception {
        mvc.perform(delete("/api/v1/posts/{id}", 1)
                        .header("Authorization", "Bearer " + memberRepository.findByUsername("user1").get().getApiKey())
                )
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("로그인 없이 글 수정 불가")
    void t9() throws Exception {
        mvc.perform(put("/api/v1/posts/{id}", 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "title":"수정된 글",
                                    "content":"수정된 내용"
                                }
                                """)
                )
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("로그인 후 이용해 주세요."));
    }

    @Test
    @DisplayName("로그인 없이 글 삭제 불가")
    void t10() throws Exception {
        mvc.perform(delete("/api/v1/posts/{id}", 1)
                )
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("로그인 후 이용해 주세요."));
    }
}