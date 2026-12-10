# ① 빌드 스테이지: JDK 25가 깔린 이미지에서 jar 만들기
FROM eclipse-temurin:25-jdk AS builder
WORKDIR /app

# ② Gradle 실행기와 설정 파일 먼저 복사 → 라이브러리 미리 받기
#    (소스보다 먼저 하는 이유는 아래 설명)
COPY gradlew .
COPY gradle gradle
COPY build.gradle.kts settings.gradle.kts ./
RUN ./gradlew dependencies --no-daemon

# ③ 소스 복사 → jar 만들기
COPY src src
RUN ./gradlew bootJar --no-daemon        # 빈칸 1: 오늘 jar 만들 때 쓴 task 이름

# ④ 실행 스테이지: 자바 "실행"만 가능한 가벼운 이미지
FROM eclipse-temurin:25-jre
WORKDIR /app

# ⑤ 빌드 스테이지에서 만든 jar만 가져와서 app.jar로 이름 바꾸기
COPY --from=builder /app/build/libs/rest1-0.0.1-SNAPSHOT.jar app.jar
# 빈칸 2: jar가 생기는 폴더/파일 이름

# ⑥ 컨테이너가 켜질 때 실행할 명령 (오늘 터미널에서 친 것과 같은 모양)
ENTRYPOINT ["java", "-Dspring.profiles.active=prod", "-jar", "app.jar"]
# 빈칸 3: prod로 켜는 옵션