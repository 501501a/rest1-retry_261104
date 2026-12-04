package com.rest1.domain.member.entity;

import com.rest1.global.jpa.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

import static com.rest1.domain.member.entity.Role.ADMIN;
import static com.rest1.domain.member.entity.Role.USER;

@Entity
@NoArgsConstructor
@Getter
public class Member extends BaseEntity {

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String password;

    @Column(unique = true, nullable = false)
    private String nickname;

    @Column(unique = true, nullable = false)
    private String apiKey;

    private LocalDateTime deleteDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    public Member(String username, String password, String nickname, String apiKey){
        this.username = username;
        this.password = password;
        this.nickname = nickname;
        this.apiKey = apiKey;
        this.role = USER;
    }

    public void renewApiKey() {
        this.apiKey = UUID.randomUUID().toString();
    }

    public void grantAdmin() {
        this.role = ADMIN;
    }
}
