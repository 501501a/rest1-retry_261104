package com.rest1.global.security;

import com.rest1.domain.member.entity.Member;
import com.rest1.domain.member.service.MemberService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class CustomAuthenticationFilter extends OncePerRequestFilter {

    private final MemberService memberService;

    @Override
    // 헤더에서 "누구인지(username)" 알아내서 SecurityContextHolder에 적어 두기
    // 헤더 모양: "Bearer apiKey accessToken" (accessToken은 없어도 됨)
    // 순서: accessToken → 안 되면 apiKey로 DB 조회 → 둘 다 안 되면 손님
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        // ① 헤더가 없거나 "Bearer "로 시작 안 하면 → 손님으로 그냥 통과 (로그인 필요한 곳이면 나중에 401)
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // ② "Bearer " 떼고 공백으로 나누기 → token[0] = apiKey, token[1] = accessToken(있으면)
        String credentials = header.replace("Bearer ", "");

        String[] tokens = credentials.split(" ");
        String apiKey = tokens[0];

        boolean isAccessTokenExists = false;
        if (1 < tokens.length) {
            isAccessTokenExists = true;
        }
        // ③ accessToken이 있으면 JWT 검사 → 유효하면 payload(안에 id, username), 만료·위조면 null
        Map<String, Object> payload = null;

        if (isAccessTokenExists) {
            String accessToken = tokens[1];
            payload = memberService.payloadOrNull(accessToken);
        }

        // ④ 사원증 통과 → payload에서 username 꺼냄 (DB 조회 없음)
        String username = "";
        String role = null;
        if (payload != null) {
            username = (String) payload.get("username");
            role = (String) payload.get("role");
        }

        // ⑤ 아직 username 없음(토큰 없음/만료) → apiKey로 DB에서 회원 찾기
        if (username.isEmpty()) {
            Member member = memberService.findByApiKey(apiKey).orElse(null);
            if (member != null) {
                username = member.getUsername();
                role = member.getRole().name();
                // 토큰 보냈는 실패했으면 재발급
                if (isAccessTokenExists) {
                    String accessToken = memberService.genAccessToken(member);
                    response.setHeader("accessToken", accessToken);
                }
            }
        }

        // ⑥ 둘 다 실패 → 손님으로 통과
        if (username.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }

        // ⑦ SecurityContextHolder(출입 기록부)에 username 적기
        //    → 컨트롤러에서 getAuthentication().getName()으로 꺼냄
        UserDetails user = new User(
                username,
                "",
                List.of(new SimpleGrantedAuthority("ROLE_" + role))
        );

        Authentication authentication = new UsernamePasswordAuthenticationToken(
                user,
                user.getPassword(),
                user.getAuthorities()
        );

        SecurityContextHolder
                .getContext()
                .setAuthentication(authentication);

        // ⑧ 다음 필터 → 컨트롤러로 넘기기
        filterChain.doFilter(request, response);

    }

}
