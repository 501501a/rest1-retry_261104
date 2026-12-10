package com.rest1.global.initData;

import com.rest1.domain.member.entity.Member;
import com.rest1.domain.member.service.MemberService;
import com.rest1.domain.post.comment.service.CommentService;
import com.rest1.domain.post.post.entity.Post;
import com.rest1.domain.post.post.service.PostService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.annotation.Transactional;

@Profile({"dev","test"})
@Configuration
@RequiredArgsConstructor
public class BaseInitData {

    @Autowired
    @Lazy
    private BaseInitData self;
    private final PostService postService;
    private final MemberService memberService;
    private final CommentService commentService;

    @Bean
    public ApplicationRunner initData() {
        return args -> {
            self.work1();
            self.work2();
        };
    }

    @Transactional
    public void work1() {
        if (postService.count() > 0) return;

        memberService.join("system", "system", "시스템");
        Member admin = memberService.join("admin", "admin", "운영자");
        admin.grantAdmin();
        memberService.join("user1", "1234", "유저1");
        memberService.join("user2", "1234", "유저2");
        memberService.join("user3", "1234", "유저3");
    }

    @Transactional
    public void work2() {

        if (postService.count() > 0) return;


        Member user1 = memberService.findByUsername("user1").get();
        Member user2 = memberService.findByUsername("user2").get();

        Post post1 = postService.write(user1, "글1", "내용1");
        Post post2 = postService.write(user2, "글2", "내용2");
        commentService.write(user1, post1.getId(), "댓글1");
        commentService.write(user2, post1.getId(), "댓글2");
    }
}
