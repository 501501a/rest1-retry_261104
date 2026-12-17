# rest1 — 게시판 REST API

> 회원가입·로그인(JWT)·글·댓글 CRUD를 제공하는 Spring Boot REST API.
> 테스트 → Docker 이미지 빌드 → AWS EC2 배포까지 GitHub Actions로 자동화.

강의에서 만든 게시판 API를 강의 자료 없이 처음부터 다시 구현해 본 연습 프로젝트.

## 기술 스택

| 분류 | 사용 기술 |
|---|---|
| Language | Java 25 |
| Framework | Spring Boot 4.0, Spring Security, Spring Data JPA, Validation |
| 인증 | JWT (jjwt 0.13.0) + API Key |
| DB | MySQL 8.4 (운영·개발), H2 (테스트) |
| Infra | Docker, AWS EC2 (t3.micro, Amazon Linux 2023), AWS SSM |
| CI/CD | GitHub Actions, GitHub Container Registry (ghcr.io) |

## 배포 구조

```mermaid
flowchart LR
    dev[개발자] -- git push --> gh[GitHub]
    subgraph Actions[GitHub Actions]
        test[test<br/>./gradlew test] --> build[build<br/>Docker 이미지 빌드]
        build --> deploy[deploy<br/>SSM 명령 전송·결과 확인]
    end
    gh --> test
    build -- push --> ghcr[(ghcr.io)]
    deploy -- send-command --> ssm[AWS SSM]
    subgraph EC2[AWS EC2]
        app1[app1<br/>Spring Boot :8080]
        mysql[(mysql_1<br/>MySQL 8.4)]
        app1 -- docker network common --> mysql
    end
    ssm --> app1
    ghcr -- docker pull --> app1
    user[사용자] -- HTTP :8080 --> app1
```

- `main`에 push하면 **test → build → deploy**가 차례로 실행됨. 앞 job이 실패하면 다음 job은 실행 안 됨.
- 비밀값(JWT 키, DB 비밀번호)은 **EC2 안의 env 파일**에만 있음 → GitHub을 거치지 않음.
- MySQL 데이터는 볼륨(`-v`)으로 EC2 디스크에 저장 → 앱 컨테이너를 다시 만들어도 데이터 유지.

## API

### Member

| Method | URL | 설명 | 권한 |
|---|---|---|---|
| POST | `/api/v1/members` | 회원가입 | 누구나 |
| POST | `/api/v1/members/login` | 로그인 (apiKey, accessToken 발급) | 누구나 |
| DELETE | `/api/v1/members/logout` | 로그아웃 (apiKey 재발급) | 로그인 |
| GET | `/api/v1/members/me` | 내 정보 | 로그인 |
| GET | `/api/v1/adm/members` | 회원 목록 | 관리자 |

### Post

| Method | URL | 설명 | 권한 |
|---|---|---|---|
| GET | `/api/v1/posts` | 글 목록 | 누구나 |
| GET | `/api/v1/posts/{id}` | 글 상세 | 누구나 |
| POST | `/api/v1/posts` | 글 작성 | 로그인 |
| PUT | `/api/v1/posts/{id}` | 글 수정 | 작성자 |
| DELETE | `/api/v1/posts/{id}` | 글 삭제 | 작성자 |

### Comment

| Method | URL | 설명 | 권한 |
|---|---|---|---|
| GET | `/api/v1/posts/{postId}/comments` | 댓글 목록 | 누구나 |
| GET | `/api/v1/posts/{postId}/comments/{id}` | 댓글 상세 | 누구나 |
| POST | `/api/v1/posts/{postId}/comments` | 댓글 작성 | 로그인 |
| PUT | `/api/v1/posts/{postId}/comments/{id}` | 댓글 수정 | 작성자 |
| DELETE | `/api/v1/posts/{postId}/comments/{id}` | 댓글 삭제 | 작성자 |

## 인증 방식

- 요청 헤더: `Authorization: Bearer {apiKey} {accessToken}`
- 필터(`CustomAuthenticationFilter`) 순서
  1. accessToken(JWT)이 유효하면 → 토큰 안의 정보로 로그인 처리 (DB 조회 없음)
  2. 만료·잘못된 토큰이면 → apiKey로 회원 조회 → 새 accessToken을 응답 헤더 `accessToken`에 담아 재발급
  3. 둘 다 없으면 → 비로그인으로 통과
- 응답 코드
  - 로그인 필요한데 안 함 → **401** `로그인 후 이용해 주세요.`
  - 로그인했지만 권한 없음 (남의 글 수정, 일반 회원의 관리자 API) → **403**

**왜 두 개를 같이 쓰나?**
- 평소에는 accessToken이 DB 조회가 없어서 훨씬 빠름
- 하지만 보통 유효기간을 짧게 두기 때문에, 재발급할 때 apiKey가 필요함

## 설계하며 고민한 것

### 관리자 판별을 role 필드로
- 강의 참고 코드: `username == "admin"`이면 관리자
- 이 프로젝트: `Member.role` (USER / ADMIN) 필드 → `ROLE_ADMIN` 권한
- 왜? 관리자를 늘리거나 바꿀 때 **코드 수정 없이 데이터만 바꾸면 됨**

### 메서드 이름: `checkActorCanModify` → `checkIsAuthor`
- 글·댓글 수정/삭제 전에 요청한 사람이 작성자인지 확인하는 메서드
- 왜? 처음 이름은 "수정할 때 쓰는 것"(언제)이라 삭제에서 쓰면 어색함 → **무엇을 확인하는지**로 이름 지음

## 트러블슈팅

### 1. 컨테이너 안에서 DB에 연결이 안 됨
- 문제: Docker로 앱을 띄우자 `Unable to determine Dialect` 에러
- 원인: `DB_URL`이 `localhost:3306` → **컨테이너 안의 localhost는 컨테이너 자기 자신**이라 MySQL이 없음 (Dialect 에러 = DB 연결 실패)
- 해결
  - 로컬: `localhost` → `host.docker.internal` (컨테이너에서 Mac을 가리키는 주소)
  - EC2: `docker network common`으로 앱과 MySQL 컨테이너를 같은 네트워크에 두고, 주소를 `mysql_1`로
- 배운 점: 같은 네트워크 안에서는 **컨테이너 이름이 주소**

### 2. JWT 키를 환경변수로 바꾸자 테스트 39개 전부 실패
- 문제: `secretPattern`을 `${JWT_SECRET}`으로 바꾸자 모든 테스트 실패
- 원인: 테스트 실행 환경에는 `JWT_SECRET` 환경변수가 없음 → 값을 못 채워 앱이 안 뜸 (스프링은 .env 파일을 자동으로 안 읽음)
- 해결: `application-test.yaml`에 가짜 키로 덮어쓰기
- 배운 점: 운영 비밀값은 기본값 없이 두고(없으면 바로 실패), 테스트는 테스트 프로필에서 따로 채움

### 3. 자동 배포가 초록불인데 진짜 성공이 아니었음
- 문제: deploy job이 7초 만에 성공으로 끝남 → 이미지 받고 앱 띄우기엔 너무 짧음
- 원인: 사용하던 action은 SSM에 명령을 **보내기만** 하고 EC2에서 끝날 때까지 기다리지 않음 → 초록불 = "전송 성공"
- 확인: EC2에서 `docker ps`의 CREATED로 실제로 새로 떴는지 확인
- 해결: AWS CLI로 `send-command` → `wait command-executed` → 실행 결과가 `Success`일 때만 통과. EC2 명령 맨 앞에 `set -e` (중간 한 줄이라도 실패하면 실패)
- 배운 점: 초록불이 **무엇의 성공인지** 확인해야 함

## 로컬 실행

**준비물:** JDK 25, Docker

**1. 코드 받기**
```bash
git clone https://github.com/501501a/rest1-retry_261104.git
cd rest1-retry_261104
```

**2. MySQL 띄우기 (Docker)**
- 개발용 설정(`application-dev.yaml`)이 `localhost:3306`의 `rest1_dev` DB, `root` / `1234`를 보도록 되어 있음 → 같은 값으로 띄움
```bash
docker run -d --name rest1-mysql -e MYSQL_ROOT_PASSWORD=1234 -e MYSQL_DATABASE=rest1_dev -p 3306:3306 mysql:8.4
```
- MySQL이 처음 뜨는 데 10~20초 걸림 → 바로 3번을 하면 DB 연결 에러가 날 수 있음

**3. 앱 실행**
- 기본 프로필이 `dev` → 위 MySQL에 연결
- JWT 서명 키는 코드에 없음 → 환경변수로 넣어야 함 (64자 이상)
```bash
JWT_SECRET=$(openssl rand -hex 64) ./gradlew bootRun
```
- 처음 실행하면 테스트용 계정이 자동으로 만들어짐: `admin` / `admin`, `user1` ~ `user3` / `1234`

**4. 써 보기**
```bash
# 글 목록 (로그인 불필요)
curl http://localhost:8080/api/v1/posts

# 로그인 → 응답의 apiKey, accessToken을 다음 요청 헤더에 사용
curl -X POST http://localhost:8080/api/v1/members/login \
  -H "Content-Type: application/json" \
  -d '{"username":"user1","password":"1234"}'

# 내 정보 (로그인 필요)
curl http://localhost:8080/api/v1/members/me \
  -H "Authorization: Bearer {apiKey} {accessToken}"
```

**테스트만 돌리기** (H2 사용 → MySQL, JWT_SECRET 불필요)
```bash
./gradlew test
```

| 환경변수 | 설명 | 필요한 프로필 |
|---|---|---|
| `JWT_SECRET` | JWT 서명 키 | dev, prod |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | DB 접속 정보 | prod |

## 테스트

- MockMvc 통합 테스트 39개: 회원가입·로그인·인증 실패(401)·권한 없음(403)·글/댓글 CRUD·토큰 재발급
- 테스트는 `test` 프로필 + H2로 실행 → CI에서 DB나 비밀값 없이 돌아감
