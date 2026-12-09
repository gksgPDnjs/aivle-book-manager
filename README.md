# 작가의 산책 (Aivle Library)

**KT AIVLE School 미니프로젝트 5차 — AI 표지 생성을 지원하는 도서관리시스템**

도서를 등록하고 AI 표지를 생성·선택하며, 검색·즐겨찾기·댓글과 관리자 통계로 도서를 관리하는 웹 서비스입니다. 4차 프로젝트의 React 화면을 유지하면서 JSON Server·Express 백엔드를 **Spring Boot·JPA·H2**로 전환했습니다.

최종 정리일: 2026-12-09 · 코드 기준: `backend` / `4a87b2f`

## 목차

1. [프로젝트 소개](#01-프로젝트-소개)
2. [프로젝트 목표](#02-프로젝트-목표)
3. [팀원 및 역할 분담](#03-팀원-및-역할-분담)
4. [기술 스택](#04-기술-스택)
5. [시스템 아키텍처](#05-시스템-아키텍처)
6. [프로젝트 폴더 구조](#06-프로젝트-폴더-구조)
7. [ERD](#07-erd)
8. [API 명세서](#08-api-명세서)
9. [주요 구현 기능](#09-주요-구현-기능)
10. [프로젝트 실행 방법](#10-프로젝트-실행-방법)
11. [주요 실행 화면](#11-주요-실행-화면)
12. [미션별 구현 세부내용](#12-미션별-구현-세부내용)
13. [최종 테스트 및 검증 결과](#13-최종-테스트-및-검증-결과)
14. [트러블슈팅](#14-트러블슈팅)
15. [배포 및 향후 개선](#15-배포-및-향후-개선)

## 01. 프로젝트 소개

작가의 산책은 제목·저자·본문·분야를 입력해 도서를 관리하고, 책의 내용에 맞는 AI 표지를 만드는 서비스입니다. 도서별 비밀번호로 수정·삭제를 보호하며 익명 댓글과 관리자 대시보드를 제공합니다.

이번 프로젝트에서는 기존 `db.json` 중심 구조를 관계형 BOOKS·COMMENTS 모델로 전환하고 Controller–Service–Repository 계층을 분리했습니다. 기존 Node 소스와 데이터는 비교·이전용으로 보존하며 **5차 기본 실행 경로는 Spring Boot**입니다.

## 02. 프로젝트 목표

- 기존 프론트엔드와 호환되는 REST API 및 관계형 데이터 모델 설계
- Spring Boot·JPA CRUD, 입력 검증·전역 예외 처리·트랜잭션 적용
- AI 표지 생성부터 대용량 Data URL 저장·재조회까지 연결
- 검색·필터·페이지, 즐겨찾기·댓글·관리자 기능 연동
- 화면·HTTP·H2 교차 확인과 자동화 테스트, GitHub PR 기반 협업

## 03. 팀원 및 역할 분담

| 담당자 | 역할 | 주요 업무 |
|---|---|---|
| 배준현 | PM | ERD·API·README·일정·이슈·발표자료 |
| 심규현 | Backend Domain / Repository | Entity·Repository·DB 연동·저장 계층 테스트 |
| 유한솔 | Backend Service | 비즈니스 로직·트랜잭션·서비스 예외·단위 테스트 |
| 한혜원 | Backend Controller | REST API·입력 검증·Postman |
| 이한용 | 통합 / 예외 처리 | CORS·환경설정·전역 예외·풀스택 통합 |
| 김지형 | AI / Frontend 연동 | API 연동·AI 표지·E2E 검증 |

## 04. 기술 스택

| 영역 | 기술 | 적용 내용 |
|---|---|---|
| Backend | Java 17, Spring Boot 4.2.0, Spring MVC | REST API·계층 분리 |
| 데이터 | Spring Data JPA, Hibernate, H2 | Entity·Specification/Pageable·인메모리 DB |
| 검증·인증 | Jakarta Validation, Spring Security Crypto | DTO/Entity 검증·bcrypt cost 12; 전체 Spring Security는 미사용 |
| 빌드·코드 | Gradle Wrapper 9.9.3, Lombok | 빌드·테스트·생성자 주입 |
| Frontend | React 19.3.1, Vite 8.3.8(lock 기준) | 화면·fetch·정적 파일 빌드 |
| AI | OpenAI Images / Chat Completions API | 브라우저 표지 생성·서버 장르 분류(gpt-4.1-mini) |
| 테스트 | JUnit 5, Mockito, MockMvc, Postman, H2 Console | 단위·저장 계층·HTTP·수동 통합 검증 |
| 협업·설계 | GitHub, IntelliJ IDEA, VS Code, Draw.io | 개발·PR·편집 가능한 설계 산출물 |

의존성 근거: [build.gradle](backend/build.gradle), [Gradle Wrapper](backend/gradle/wrapper/gradle-wrapper.properties), [package.json](frontend/package.json), [package-lock.json](frontend/package-lock.json). JSON Server·Express는 이전 프로젝트 비교용 코드에 남아 있습니다.

## 05. 시스템 아키텍처

React → REST Controller → Service → JPA Repository → H2 구조입니다. 도서·댓글은 DB, 관리자 인증은 서버 메모리의 HttpSession으로 관리합니다. 검색은 서버 Specification·Pageable로 처리합니다.

![Spring Boot 시스템 아키텍처](docs/architecture/target-architecture.png)

AI 표지는 브라우저가 OpenAI를 직접 호출해 생성합니다. 선택한 `b64_json`을 PNG Data URL로 바꾸고 등록 또는 PATCH의 `coverImageUrl`로 저장합니다. 장르 분류는 별개로, 허용 분야가 입력되지 않은 등록 요청에서 Spring의 `GenreClassifierService`가 OpenAI를 호출합니다.

![AI 표지 생성 및 저장](docs/architecture/ai-cover-flow.png)

[아키텍처 Draw.io 원본](docs/architecture/system-architecture.drawio)은 기존 구조·Spring 구조·AI 흐름의 3페이지입니다. 4차 구조는 비교 이력으로만 보존합니다.

## 06. 프로젝트 폴더 구조

```text
aivle-book-manager/
├─ frontend/
│  ├─ src/App.jsx / admin-api.js / genres.js
│  ├─ src/pages/                  # 도서·관리자 화면
│  ├─ src/components/             # AI 표지·공통 UI
│  ├─ package.json / vite.config.js
│  └─ server.cjs / db.json         # 이전 Node 구현·데이터
├─ backend/
│  ├─ build.gradle / gradlew / gradlew.bat
│  └─ src/
│     ├─ main/java/com/aivle/bookapp/
│     │  ├─ domain/ / repository/ # Book·Comment·검색 조건
│     │  ├─ service/ / controller/
│     │  └─ dto/ / admin/ / config/ / exception/
│     ├─ main/resources/application.yaml
│     └─ test/java/com/aivle/bookapp/
├─ docs/
│  ├─ ERD.md / API.md
│  ├─ erd/ / architecture/         # PNG·Draw.io
│  └─ screenshots/                 # 최종 7장·검증 요약
└─ README.md
```

## 07. ERD

공식 설계: [ERD V1.0](docs/ERD.md) · [편집 가능한 Draw.io](docs/erd/library-erd.drawio).

<details>
<summary>개념적·논리적·물리적 ERD 보기</summary>

![개념적 ERD](docs/erd/conceptual-erd.png)

![논리적 ERD](docs/erd/logical-erd.png)

![물리적 ERD](docs/erd/physical-erd.png)

</details>

BOOKS 10컬럼·COMMENTS 5컬럼을 구현했습니다. String UUID/VARCHAR(36), 본문·표지 TEXT, 해시 VARCHAR(255), OffsetDateTime을 사용하며 즐겨찾기는 NOT NULL·기본 false입니다. 필수 `COMMENTS.book_id`는 UNIQUE 없이 BOOKS를 참조하고 ON DELETE CASCADE로 도서 1 : 댓글 0..N 관계를 유지합니다. 

## 08. API 명세서


| 기능 | Method / Endpoint | 성공 응답 |
|---|---|---|
| 전체·상세 조회 | GET `/books`, `/books/{id}` | 200 · 배열 / 객체 |
| 등록 | POST `/books` | 201 · 생성 도서 |
| 부분 수정·표지 저장 | PATCH `/books/{id}` | 200 · 수정 도서 |
| 삭제 | DELETE `/books/{id}` | 204 · 본문 없음 |
| 검색·필터·정렬·페이지 | GET `/books/search` | 200 · content/page/size/totalElements/totalPages/counts |
| 도서 인증 | POST `/books/{id}/verify` | 200 · verified |
| 즐겨찾기 | PATCH `/books/{id}/favorite` | 200 · 변경 도서 |
| 댓글 조회·등록 | GET / POST `/books/{id}/comments` | 200 배열 / 201 댓글 |
| 댓글 삭제 | DELETE `/books/{id}/comments/{commentId}` | 200 · message |
| 관리자 로그인·로그아웃 | POST `/admin/login`, `/admin/logout` | 200 세션 / 204 |
| 관리자 세션·통계 | GET `/admin/session`, `/admin/stats` | 200 · 세션 / 통계 |

`/books/search`는 `keyword`, `genre`, `filter=all|withCover|withoutCover|favorite`, `sort=latest|title`, `page`(0부터), `size`(1~50, 기본 10)를 받습니다. GET `/books`의 배열 응답은 유지합니다. 통계는 `period=all|7|30`·`category`를 받습니다. 장르 분류는 POST 등록 내부에서 수행합니다.

수정·삭제에는 `X-Book-Password`로 도서 비밀번호 또는 서버 마스터 비밀번호를 보냅니다. NULL 해시 도서는 마스터만 허용합니다. 댓글 조회·등록·즐겨찾기는 공개이고, 댓글 삭제·관리자 API는 관리자 세션을 사용합니다. 관리자 변경 요청은 쿠키와 `X-Admin-Request: 1`이 필요합니다. 비밀번호 해시와 API Key는 응답에서 제외합니다.

## 09. 주요 구현 기능

| 영역 | 구현 결과 |
|---|---|
| 도서 관리 | 등록·목록·상세·수정·삭제, UUID·서버 생성/수정 시각 |
| 탐색 | 서버 제목/저자 검색·분야/표지/즐겨찾기 필터·정렬·10권 단위 페이지 |
| AI | 표지 후보 3장·선택·저장·재조회, 미입력/미등록 분야 자동 분류 |
| 인증 | bcrypt 도서 비밀번호·마스터 인증, HttpSession 로그인·만료·로그아웃 |
| 댓글 | 익명 조회·등록, 관리자 삭제, 도서 삭제 시 종속 삭제 |
| 관리자 | 기간·분야·표지·즐겨찾기·한국 시간 요일별 집계·최근 등록 도서 |
| 안정성 | DTO 검증·공통 오류 응답·트랜잭션·계층별 테스트 |

구현 범위와 전체 보안·부하·배포 검증 완료는 구분합니다. 전자책 본문 열람 서비스는 제공하지 않습니다.

## 10. 프로젝트 실행 방법

### 준비

JDK 17, Node.js/npm, Git이 필요합니다. Gradle은 Wrapper를 사용합니다. Vite는 CORS와 맞춰 **http://localhost:5173**으로 실행합니다.

```bash
git clone --branch backend https://github.com/gksgPDnjs/aivle-book-manager.git
cd aivle-book-manager
```

### Backend — 첫 번째 터미널

서버 환경변수 `MASTER_PASSWORD`에 **11자 이상의 별도 비밀값**을 지정합니다. `ADMIN_SESSION_TTL_SECONDS`는 기본 3600초입니다. `backend/.env`도 로드하지만 Git에 추가하지 않습니다. Spring은 기존 Node의 `ADMIN_SESSION_SECRET`·`ADMIN_ALLOWED_ORIGINS`를 사용하지 않습니다.

```powershell
cd backend
# 먼저 이 터미널 또는 로컬 비밀 설정에서 MASTER_PASSWORD 설정
.\gradlew.bat bootRun
```

JDK 탐색에 실패하면 `JAVA_HOME`을 JDK 17 설치 위치로 설정합니다. macOS/Linux는 `./gradlew bootRun`을 사용하되 제공 실행 검증 환경은 Windows입니다.

### Frontend — 두 번째 터미널

`frontend/.env.local`에 다음 공개 주소를 설정합니다. `/books`나 끝의 `/`는 붙이지 않습니다. 기존 `.env.example`의 3000은 Node용이므로 Spring에서는 8080으로 바꿉니다.

```dotenv
VITE_API_URL=http://localhost:8080
```

```bash
cd frontend
npm ci
npm run dev -- --host localhost --port 5173 --strictPort
```

PowerShell의 `npm.ps1` 실행이 차단되면 `npm.cmd`를 사용합니다. 5173이 사용 중이면 기존 개발 서버를 확인합니다. 현재 CORS는 localhost:5173만 허용하므로 5174·127.0.0.1로 바꾸면 연결이 차단될 수 있습니다.

### H2 Console·검증 명령

| 항목 | 값 |
|---|---|
| Backend / H2 Console | http://localhost:8080 / http://localhost:8080/h2-console |
| JDBC URL | `jdbc:h2:mem:bookdb` |
| 로컬 DB 접속 정보 | [application.yaml](backend/src/main/resources/application.yaml) 확인 |
| 데이터·스키마 | 인메모리, `ddl-auto: update`; 재시작 시 데이터 소멸 |

```powershell
# backend 디렉터리
.\gradlew.bat test --rerun-tasks
.\gradlew.bat bootJar
```

```bash
# frontend 디렉터리
npm run build
```

최초 의존성 다운로드에는 네트워크가 필요합니다. 보고서에는 `test --rerun-tasks`·`npm.cmd run build` 성공이 기록되어 있고, 별도 bootJar·배포 성공은 확인되지 않았습니다. AI 기능은 UI에서 본인의 API Key를 입력하며 비용이 발생할 수 있습니다. Key를 코드·`VITE_` 변수·Git에 넣지 않습니다.

## 11. 주요 실행 화면

모두 5차 Spring 연동 화면입니다. 중간 테스트 상태도 포함되어 있습니다.

![목록·검색·필터·페이지](docs/screenshots/final/01-book-catalog.webp)

![상세·저장된 표지·즐겨찾기](docs/screenshots/final/02-book-detail-favorite.webp)

<details>
<summary>수정·AI 표지·댓글·관리자 화면 보기</summary>

![도서 수정](docs/screenshots/final/03-book-edit.webp)

![AI 표지 후보 및 선택](docs/screenshots/final/04-ai-cover-selection.webp)

![익명 댓글](docs/screenshots/final/05-book-comments.webp)

![관리자 인증](docs/screenshots/final/06-admin-login.webp)

![관리자 대시보드](docs/screenshots/final/07-admin-dashboard.webp)

</details>

등록·삭제와 HTTP/DB 결과는 [화면 및 검증 요약](docs/screenshots/README.md)에 텍스트로 정리했습니다. 이전 4차 화면·반복 테스트 캡처는 제출 화면에서 제외하고 원본은 별도 보관했습니다.

## 12. 미션별 구현 세부내용

교안 46~49쪽의 README 산출물 요구에 따라 목적·구현·핵심 코드·검증을 정리했습니다. 코드는 실제 구현의 핵심 발췌이며 전체 파일을 상대경로로 연결합니다.

### 미션 1. 조별 기획·설계

기존 `db.json`·fetch를 분석해 필드·API·역할을 도출했습니다. [ERD](docs/ERD.md)는 BOOKS–COMMENTS, [API](docs/API.md)는 CRUD·추가 기능·권한 계약을 정의합니다. 기존 String ID 호환·신규 UUID·TEXT 표지·관리자 테이블 미도입을 반영했습니다. 

### 미션 2. 환경설정·계층 골격

`com.aivle.bookapp`에 Domain·Repository·Service·Controller를 구성하고 Lombok 생성자 주입을 적용했습니다. [build.gradle](backend/build.gradle), [application.yaml](backend/src/main/resources/application.yaml), [WebConfig](backend/src/main/java/com/aivle/bookapp/config/WebConfig.java)에 Java 17·JPA/H2·8080·CORS를 설정했습니다. 교안 `ddl-auto: create` 예시 대신 현재 `update`를 유지합니다. 최종 보고서는 Gradle 테스트·React 빌드 성공을 보고합니다.

### 미션 3. Repository·조회 Service·GET 2종

[BookRepository](backend/src/main/java/com/aivle/bookapp/repository/BookRepository.java)는 `JpaRepository<Book, String>`·`JpaSpecificationExecutor<Book>`를 상속합니다. [BookService](backend/src/main/java/com/aivle/bookapp/service/BookService.java)의 `findAll`·`findById`와 [BookController](backend/src/main/java/com/aivle/bookapp/controller/BookController.java)의 GET을 연결하고 응답 DTO로 해시 노출을 막았습니다.

```java
public Book findById(String id) {
    return bookRepository.findById(id)
            .orElseThrow(() -> new BookNotFoundException(id));
}
```

보고서 TEST 02와 Repository 자료에서 조회·DB 반영을 확인했습니다. 확장 검색은 `search` → [BookSpecifications](backend/src/main/java/com/aivle/bookapp/repository/BookSpecifications.java)·`PageRequest`로 DB에서 한 페이지만 조회합니다.

### 미션 4. POST·PATCH·DELETE와 입력 검증

[Book](backend/src/main/java/com/aivle/bookapp/domain/Book.java)의 `@NotBlank`·`@Size`, [등록 DTO](backend/src/main/java/com/aivle/bookapp/dto/BookCreateRequest.java)·[부분 수정 DTO](backend/src/main/java/com/aivle/bookapp/dto/BookUpdateRequest.java)의 Validation을 Controller `@Valid`와 연결했습니다. 등록 201·수정 200·삭제 204를 반환합니다.

```java
// 요청에 포함된 키만 변경; 미전송 표지는 유지
if (request.has("title")) {
    book.setTitle(request.getTitle().trim());
}
if (request.has("coverImageUrl")) {
    book.setCoverImageUrl(blankToNull(request.getCoverImageUrl()));
}
```

저자·본문·장르도 수정하고, 장르/표지의 명시적 null·빈 값은 비웁니다. [App.jsx](frontend/src/App.jsx)가 요청·인증 헤더를 연결합니다. TEST 01·09·29·30은 저장·표지 유지·400/403·삭제를 확인합니다.

### 미션 5. 사용자 정의 예외·트랜잭션

[BookNotFoundException](backend/src/main/java/com/aivle/bookapp/exception/BookNotFoundException.java)은 RuntimeException이며 없는 도서 조회에서 발생합니다. Service 조회 기본값은 readOnly이고 CUD는 쓰기 트랜잭션입니다.

```java
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookService {
    // ...
    @Transactional
    public void delete(String id, String password) {
        Book book = findById(id);
        bookPasswordService.verifyOrThrow(book, password);
        bookRepository.delete(book);
    }
}
```

404·인증 실패 시 데이터 유지를 확인했습니다. Repository 테스트 자동 롤백·FK CASCADE와 서비스 원자성 검증을 구분합니다.

### 미션 6. 전역 예외 처리

[GlobalExceptionHandler](backend/src/main/java/com/aivle/bookapp/exception/GlobalExceptionHandler.java)의 `@RestControllerAdvice`가 사용자 예외·Validation·잘못된 JSON·HTTP 오류를 공통 응답으로 변환합니다.

```java
@ExceptionHandler(BookNotFoundException.class)
public ResponseEntity<Map<String, Object>> handleBookNotFound(BookNotFoundException e) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(Map.of("status", 404, "message", e.getMessage()));
}
```

검증 오류는 400과 `errors`, 인증 401/403, 없는 경로 404, 미지원 Method 405, 기타 오류는 일반 메시지 500으로 처리합니다. TEST 12·22·23·29에서 404/401/400/403을 확인했고 [핸들러 테스트](backend/src/test/java/com/aivle/bookapp/exception/GlobalExceptionHandlerTest.java)도 있습니다. 

### 미션 7. AI 표지 생성·저장

[AICoverGenerator](frontend/src/components/cover/AICoverGenerator.jsx)가 사용자 Key로 후보 3장을 생성합니다. [BookEdit](frontend/src/pages/BookEdit.jsx)·[App](frontend/src/App.jsx)는 선택 표지를 수정 API로 전달하며 TEXT에 저장합니다.

```java
@Column(name = "cover_image_url", columnDefinition = "TEXT")
private String coverImageUrl;
```

`b64_json` → PNG Data URL → PATCH `/books/{id}` → JPA/H2 → GET 재표시 흐름입니다. TEST 04~09는 Key 미입력/오인증·생성·선택·저장·재조회·제목 수정 시 표지 유지를 검증합니다. 별도 표지 저장 엔드포인트는 없습니다.


## 13. 최종 테스트 및 검증 결과

| 검증 영역 | 최종 보고 결과 |
|---|---|
| 백엔드 자동화 | `test --rerun-tasks`: 77개 성공·실패 0, BUILD SUCCESSFUL |
| 테스트 코드 | Repository·Service·MockMvc·예외·컨텍스트 테스트 |
| 수동 통합·API | TEST 01~31 모두 PASS 보고 |
| CRUD·검증 | 등록 201·조회/수정 200·삭제 204, 제목 400·인증 403·없는 도서 404 |
| AI 표지 | 후보 3장·Data URL 저장·재조회·제목 수정 후 유지 |
| 검색·페이지 | 제목/저자·빈 결과·표지 필터·정렬·10권 단위 |
| 댓글·관리자 | 댓글 등록/삭제, 비인증·오인증 401, 통계·로그아웃 204 |
| DB 정합성 | 최종 13권·표지 1/없음 12·즐겨찾기 0·분야 3, 댓글/고아 댓글/잘못된 입력 0 |
| Frontend 빌드 | `npm.cmd run build` 성공·종료 코드 0 |


## 14. 트러블슈팅

| 문제 | 해결 및 결과 |
|---|---|
| Node에서 Spring API로 전환 | DTO·계층·camelCase 응답 연결, 프론트 API 주소 8080 |
| PATCH 미전송과 null 혼동 | setter로 전송 키 기록, 미전송 표지 유지·명시적 비움 구분 |
| 대용량 표지 저장 | TEXT 매핑, 저장·재조회·제목 변경 후 표지 유지 검증 |
| 댓글 종속 데이터 | 필수 FK·ON DELETE CASCADE, 삭제·고아 댓글 0건 보고 |
| 잘못된 경로/Method가 500 처리됨 | 전역 핸들러에 404·405·Content-Type/Accept 처리 추가. 전체 경계 실측은 별도 |
| PowerShell npm 실행 차단 | 정책 변경 대신 `npm.cmd run build`, 빌드 성공 보고 |
| 목록 전체 처리 부담 | Specification/Pageable, 300ms 검색 디바운스·요청 취소 |

## 15. 배포 및 향후 개선

최종 검증은 **Windows 로컬 React 5173·Spring 8080·H2 환경**입니다. 

- H2 인메모리 데이터는 재시작 시 소멸하므로 운영 전 영속 저장·백업 정책 수립
- 보고서 실행 커밋·77개 원본 확인, 서비스 롤백·세션 만료·부하/동시성 검증 보강
- 공식 API와 검색·CORS·보안 차이 협의 및 문서 버전 갱신
- 기존 데이터 이전·이미지 저장소 분리·API Key 중계 정책 검토
- 최종 PPT·제출 ZIP 확인. ZIP에는 `.git`, `node_modules`, 빌드 산출물, `.env`, 개인 원본 증빙을 제외하고 코드·설계·대표 화면 포함

