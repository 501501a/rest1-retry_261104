package com.rest1.domain.post.post.entity;

import com.rest1.domain.member.entity.Member;
import com.rest1.domain.post.comment.entity.Comment;
import com.rest1.global.exception.ServiceException;
import com.rest1.global.jpa.entity.BaseEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;

import java.util.ArrayList;
import java.util.List;

@Entity
@NoArgsConstructor
@Getter
public class Post extends BaseEntity {

    private String title;
    private String content;

    @ManyToOne
    private Member author;

    public Post(Member author, String title, String content) {
        this.author = author;
        this.title = title;
        this.content = content;
    }

    @OneToMany(mappedBy = "post",cascade = CascadeType.REMOVE)
    private List<Comment> comments = new ArrayList<>();

    public void modify(String title, String content){
        this.title = title;
        this.content = content;
    }

    public void checkIsAuthor(Member member){
        if (!(this.getAuthor().getId().equals(member.getId()))){
            throw new ServiceException(HttpStatus.FORBIDDEN, "%d번 글 작성자가 아닙니다.".formatted(this.getId()));
        }
    }
}
