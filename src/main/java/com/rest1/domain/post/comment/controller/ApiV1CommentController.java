package com.rest1.domain.post.comment.controller;

import com.rest1.domain.member.entity.Member;
import com.rest1.domain.member.service.MemberService;
import com.rest1.domain.post.comment.dto.CommentDto;
import com.rest1.domain.post.comment.service.CommentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ApiV1CommentController {

    private final CommentService commentService;
    private final MemberService memberService;

    @GetMapping("/api/v1/posts/{postId}/comments")
    public List<CommentDto> list(
            @PathVariable Long postId
    ) {
        return commentService.getComments(postId);
    }

    @GetMapping("/api/v1/posts/{postId}/comments/{id}")
    public CommentDto detail(
            @PathVariable Long postId,
            @PathVariable Long id
    ) {
        return commentService.getComment(postId, id);
    }

    record PostCommentsReqBody(
            @NotBlank String content
    ) {
    }

    @PostMapping("/api/v1/posts/{postId}/comments")
    public CommentDto write(
            @PathVariable Long postId,
            @Valid @RequestBody PostCommentsReqBody reqBody
    ) {
        String findName = SecurityContextHolder.getContext().getAuthentication().getName();
        Member actor = memberService.findByUsername(findName).get();

        return commentService.write(actor, postId, reqBody.content());
    }

    record PostCommentModifyReqBody(
            @NotBlank String content
    ) {
    }

    @PutMapping("/api/v1/posts/{postId}/comments/{id}")
    public CommentDto modify(
            @PathVariable Long postId,
            @PathVariable Long id,
            @Valid @RequestBody PostCommentModifyReqBody reqBody
    ) {
        String findName = SecurityContextHolder.getContext().getAuthentication().getName();
        Member actor = memberService.findByUsername(findName).get();

        return commentService.modify(postId, id, actor, reqBody.content());
    }

    @DeleteMapping("/api/v1/posts/{postId}/comments/{id}")
    public String delete(
            @PathVariable Long postId,
            @PathVariable Long id
    ) {
        String findName = SecurityContextHolder.getContext().getAuthentication().getName();
        Member actor = memberService.findByUsername(findName).get();

        commentService.delete(postId, id, actor);
        return "삭제 완료";
    }
}
