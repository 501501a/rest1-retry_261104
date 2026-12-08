package com.rest1.domain.post.comment.controller;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiV1CommentControllerTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private MemberRepository memberRepository;

    @Test
    @DisplayName("댓글 작성 성공")
    void t1() throws Exception {
        mvc.perform(post("/api/v1/posts/{postId}/comments",1)
                        .header("Authorization", "Bearer " + memberRepository.findByUsername("user1").get().getApiKey())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "content":"새로운 댓글"
                                }
                                """)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("새로운 댓글"))
                .andExpect(jsonPath("$.authorNickname").value("유저1"));
    }

    @Test
    @DisplayName("로그인 없이 댓글 작성 불가")
    void t2() throws Exception {
        mvc.perform(post("/api/v1/posts/{postId}/comments",1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "content":"새로운 댓글"
                                }
                                """)
                )
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("로그인 후 이용해 주세요."));
    }

    @Test
    @DisplayName("남의 댓글 수정 불가")
    void t3() throws Exception {
        mvc.perform(put("/api/v1/posts/{postId}/comments/{id}", 1, 1)
                        .header("Authorization", "Bearer " + memberRepository.findByUsername("user2").get().getApiKey())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "content":"수정된 댓글"
                                }
                                """)
                )
                .andExpect(status().isForbidden())
                .andExpect(content().string("1번 댓글 작성자가 아닙니다."));
    }

    @Test
    @DisplayName("내 댓글 수정 가능")
    void t4() throws Exception {
        mvc.perform(put("/api/v1/posts/{postId}/comments/{id}", 1, 1)
                        .header("Authorization", "Bearer " + memberRepository.findByUsername("user1").get().getApiKey())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "content":"수정된 댓글"
                                }
                                """)
                )
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("남의 댓글 삭제 불가")
    void t5() throws Exception {
        mvc.perform(delete("/api/v1/posts/{postId}/comments/{id}", 1, 1)
                        .header("Authorization", "Bearer " + memberRepository.findByUsername("user2").get().getApiKey())
                )
                .andExpect(status().isForbidden())
                .andExpect(content().string("1번 댓글 작성자가 아닙니다."));
    }

    @Test
    @DisplayName("내 댓글 삭제 가능")
    void t6() throws Exception {
        mvc.perform(delete("/api/v1/posts/{postId}/comments/{id}", 1, 1)
                        .header("Authorization", "Bearer " + memberRepository.findByUsername("user1").get().getApiKey())
                )
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("로그인 없이 댓글 수정 불가")
    void t7() throws Exception {
        mvc.perform(put("/api/v1/posts/{postId}/comments/{id}", 1, 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "content":"수정된 댓글"
                                }
                                """)
                )
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("로그인 후 이용해 주세요."));
    }

    @Test
    @DisplayName("로그인 없이 댓글 삭제 불가")
    void t8() throws Exception {
        mvc.perform(delete("/api/v1/posts/{postId}/comments/{id}", 1, 1)
                )
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("로그인 후 이용해 주세요."));
    }
}