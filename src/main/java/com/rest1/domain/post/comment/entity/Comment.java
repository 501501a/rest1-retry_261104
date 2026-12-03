package com.rest1.domain.post.comment.entity;

import com.rest1.domain.member.entity.Member;
import com.rest1.domain.post.post.entity.Post;
import com.rest1.global.exception.ServiceException;
import com.rest1.global.jpa.entity.BaseEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;

@Entity
@NoArgsConstructor
@Getter
public class Comment extends BaseEntity {
    private String content;

    @ManyToOne
    private Post post;

    @ManyToOne
    private Member author;

    public Comment(Post post, Member author, String content){
        this.post = post;
        this.author = author;
        this.content = content;
    }

    public void modify(String content){
        this.content = content;
    }

    public void checkIsAuthor(Member member){
        if (!(this.getAuthor().getId().equals(member.getId()))){
            throw new ServiceException(HttpStatus.FORBIDDEN, "%d번 댓글 작성자가 아닙니다.".formatted(this.getId()));
        }
    }
}
