# 작가의 산책 (Aivle Library)

**KT AIVLE School 미니프로젝트 5차 · README V0.1 · 1일차 개발 기록**

> 갱신일: 2026-12-04 / 기준 브랜치: `backend` / 기준 커밋: `3cef30a`
> **기본 API 5종의 Controller→Service 연결, POST 입력 검증·전역 예외·CORS가 구현됐다.** Gradle 컴파일 및 테스트 15개가 통과했다. 실제 HTTP·프론트엔드 연동 완료와 구분한다.

## 목차

1. [프로젝트 소개](#01-프로젝트-소개)
2. [프로젝트 목표](#02-프로젝트-목표)
3. [팀원 및 역할 분담](#03-팀원-및-역할-분담)
4. [기술 스택](#04-기술-스택)
5. [시스템 아키텍처](#05-시스템-아키텍처)
6. [프로젝트 폴더 구조](#06-프로젝트-폴더-구조)
7. [ERD](#07-erd)
8. [API 명세서](#08-api-명세서)
9. [프로젝트 실행 방법](#09-프로젝트-실행-방법)
10. [주요 구현 기능](#10-주요-구현-기능)
11. [주요 실행 화면](#11-주요-실행-화면)
12. [일차별 개발 과정](#12-일차별-개발-과정)
13. [테스트 및 검증](#13-테스트-및-검증)
14. [트러블슈팅](#14-트러블슈팅)
15. [배포 및 향후 개선](#15-배포-및-향후-개선)

## 01. 프로젝트 소개

작가의 산책은 사용자가 제목·저자·내용을 입력해 도서를 등록하고, AI 표지를 생성·선택하며 도서 정보를 관리하는 웹 서비스다.

4차에서는 React·Vite와 JSON Server·Express, db.json으로 도서 CRUD·검색·필터·정렬·즐겨찾기·분야 분류·관리자 통계·익명 댓글 등을 구현했다. 5차는 이 프론트엔드를 기반으로 Spring Boot의 Controller–Service–Repository 계층과 JPA/H2를 적용하고, 서버 개발·REST API·예외 처리·통합을 학습하는 것이 목적이다.

교안 필수 도서 CRUD와 AI 표지 저장을 우선하며, 추가 기능 전체를 V1.0 범위로 확정하고 단계적으로 이전한다. 기존 코드에 기능이 있다는 이유만으로 Spring에서도 동작한다고 표시하지 않는다.

기존 설명·실행 이력·화면·4차 R&R은 [4차 README 보관본](docs/archive/README-mini4.md)에 남겼다. 보관본의 루트 실행 경로·완료 체크리스트는 현재 5차 안내와 구분한다.

## 02. 프로젝트 목표

- 기존 프론트엔드의 데이터와 fetch 호출을 분석해 REST API를 설계한다.
- Spring Boot·Spring MVC 기반 계층형 백엔드를 구축한다.
- JPA·H2를 사용해 도서 정보와 대용량 표지를 저장한다.
- 기존 React와 신규 API의 경로·필드·응답·오류를 맞춘다.
- 브라우저의 AI 표지 생성과 Backend의 Data URL 저장 흐름을 유지한다.
- 도서 인증·즐겨찾기·댓글·관리자·분류 등 기존 추가 기능을 단계적으로 이전한다.
- GitHub 브랜치·PR과 담당 역할을 통해 협업하고 설계·검증 기록을 남긴다.

| PM 문서 마일스톤 | 현황 |
|---|---|
| M1 ERD | 공식 개발 설계 V1.0 확정. COMMENTS 포함, 실제 구현·인수 검증 대기 |
| M2 API 명세 | 공식 개발 명세 V1.0 확정. 필수·추가 기능·보안 정책 승인 완료, 구현 차이 별도 관리 |
| M3 README | V0.1, 실제 구현·검증 현황 관리. ERD/API V1.0의 개발 계약과 구분 |
| M4 통합 이슈 / M5 발표·제출 | 후속 진행 예정 |

## 03. 팀원 및 역할 분담

현재 5차의 6인 역할은 다음과 같다.

| 역할 | 담당자 | 주요 업무 |
|---|---|---|
| PM | 배준현 | ERD·API·README·일정·이슈·발표자료 |
| Backend Domain / Repository | 심규현 | Entity·Repository·DB 연동 |
| Backend Service | 유한솔 | 비즈니스 로직·트랜잭션·서비스 예외·단위 테스트 |
| Backend Controller | 한혜원 | REST API·입력 검증·Postman |
| 통합 / 예외 처리 | 이한용 | CORS·환경설정·전역 예외·풀스택 통합 |
| AI / Frontend 연동 | 김지형 | 프론트 분석·신규 API 연동·AI 표지·E2E |


4차 README의 팀원 기록은 배준현(PM·기획), 이한용(발표·문서), 김지형(OpenAI 연동), 유한솔(UI·레이아웃), 심규현(CRUD 연동), 한혜원(스타일링·QA)이다. 이는 **4차 기록**이며 위 표의 5차 역할과 구분한다.

### 최신 반영 역할별 현황 (3e37d7d → 3cef30a)

| 역할 | 확인한 변경 | 남은 확인 |
|---|---|---|
| Domain / Repository | SIMGH 커밋: Entity 검증 및 Repository 테스트 5개 추가 | 기존 ID 이전·최대 이미지 JPA·댓글 FK |
| Service | HANSOL 커밋: 메서드명 통일·테스트 갱신, PATCH CORS 수정 | author/genre PATCH·검증 실패 정책·인증 |
| Controller | hyewon 커밋: CRUD 5종 Service 연결·POST @Valid | HTTP 성공/오류 및 표지 단독 PATCH |
| 통합 / 예외 | GitHub Leeh2 커밋: WebConfig·전역 예외·500 로그 | 허용 출처 범위·PATCH JPA 검증 400·기본 HTTP 예외 상태·민감 로그 |
| AI / Frontend | 해당 범위 frontend 변경 없음 | VITE_API_URL·adminRequest import·실제 CRUD/AI E2E |
| PM | ERD/API/README 기준 갱신, 개인 보고서 링크 제거 | V1.0 계약과 구현 차이·시연·검증 결과 반영 |

PR 병합 이력은 GitHub 통합 사실이며 기능의 HTTP 검증을 대신하지 않는다. build.gradle/application.yaml 및 Repository 메서드/ID 타입은 이전 기준 대비 변경이 없다.

## 04. 기술 스택

선언 버전·lock 버전·실행 검증 버전을 구분한다. 의존성 선언만 있는 항목을 기능 구현 완료로 표시하지 않는다.

| 구분 | 기술·버전 | 현재 사용/확인 수준 |
|---|---|---|
| Java | toolchain 17 | 현재 백엔드 컴파일·테스트 사용 |
| Spring Boot | build.gradle 4.2.0 | 컨텍스트 초기화 성공 |
| Spring MVC | starter-webmvc, 개별 버전은 Boot 관리 | Controller 5종 Service 연결, 코드상 200/201/204 |
| Spring Data JPA | starter-data-jpa, 개별 버전은 Boot 관리 | JpaRepository<Book,String>·Entity 구현 |
| Hibernate | 검증 로그 7.4.15.Final | Entity 기반 BOOKS 생성문 확인 |
| H2 Database | 검증 로그 2.5.252 | mem:bookdb·콘솔 설정. 별도 테스트 DB의 Repository CRUD 테스트 통과 |
| Lombok | 선언·애너테이션 사용, 개별 버전 미확인 | Getter/Setter/생성자·Service 생성자 주입 |
| Validation | starter-validation 선언 | POST @Valid, Entity @NotBlank/@Size 적용. PATCH HTTP 오류 처리 보완 필요 |
| Gradle | Wrapper 9.9.3 | compileJava·compileTestJava·test 성공 기록 |
| React / React DOM | 선언 ^19.3.1 / lock 19.3.1 | 기존 프론트엔드 코드 |
| Vite | 선언 ^8.3.6 / lock 8.3.8 | 기존 개발·빌드 설정. 이동 후 실행은 재검증 예정 |
| JSON Server / Express | lock 0.17.4 / 4.22.3 | 4차 레거시 실행 경로 유지 |
| bcryptjs / dotenv | lock 3.0.3 / 18.0.10 | 기존 Node 인증·환경변수 처리. Spring으로 자동 이전되지 않음 |
| OpenAI API | 코드 기본 이미지 모델 gpt-image-2 | 기존 React 직접 호출 코드. 이번 단계 실제 유료 호출 미수행 |
| Git / GitHub | 버전 별도 고정 없음 | backend 통합 브랜치·PR 병합 이력 확인 |
| IntelliJ IDEA | 버전 미확인 | PM의 백엔드 프로젝트 열기 완료 전달 |
| VS Code | 버전 미확인 | 기존 프론트엔드 개발 도구 기록 |
| Postman | 버전 미확인 | 교안 권장 검증 도구, 신규 HTTP 테스트 미수행 |
| Draw.io | 파일 버전은 앱 버전이 아님 | ERD·아키텍처 XML/PNG 제작, 앱 직접 열기·내보내기 미검증 |

설정 근거는 [build.gradle](backend/build.gradle), [Gradle Wrapper](backend/gradle/wrapper/gradle-wrapper.properties), [package.json](frontend/package.json), [package-lock.json](frontend/package-lock.json)이다. 현재 도구 확인값은 Node v26.13.1·npm 11.20.0이지만 권장/최소 버전으로 확정한 값은 아니다. package.json에 engines 지정은 없다.

## 05. 시스템 아키텍처

### 4차 기존 구조

React ↔ JSON Server / Express ↔ db.json. 기존 Node가 도서 인증·즐겨찾기·댓글·관리자·분류 등을 처리한다.

![4차 기존 아키텍처](docs/architecture/legacy-architecture.png)

### 5차 목표 구조와 현재 상태

React ↔ Controller ↔ Service ↔ Repository ↔ H2가 목표다. 현재 Entity·Repository·Service는 구현됐고 JPA/H2 초기화는 확인했다. **Controller→Service는 연결됐고, React 연동은 검증 대기다.** 그림의 실선도 실제 CRUD 통합 테스트를 모두 통과했다는 의미는 아니다.

![5차 목표 아키텍처](docs/architecture/target-architecture.png)

구조도는 기존 3e37d7d 시점의 상태 라벨을 포함한다. 현재는 그림의 Controller→Service 미연결·501 표기가 해소됐다. 계층 구조 변경이 없어 원본·PNG는 이번에 변경하지 않았으며 최신 구현 상태는 본문과 API 명세를 따른다.

### AI 표지 생성 및 저장

기존 React는 사용자가 입력한 API Key로 OpenAI를 직접 호출해 b64_json을 받고, PNG Data URL로 변환해 표지를 선택한다. 5차 목표는 그 결과를 PATCH /books/{id}의 coverImageUrl로 보내 H2에 저장하는 것이다. 현재 표지 갱신 Service와 TEXT 매핑은 있으나 HTTP 저장·표시 연동은 미완료다.

![AI 표지 생성·저장 흐름](docs/architecture/ai-cover-flow.png)

위 흐름도의 501·Service 미연결 라벨은 3e37d7d 기록이다. 현재 PATCH 연결은 완료됐고 실제 대용량 저장·React 표시는 미검증이다.

표지 생성 Key는 브라우저 직접 호출에 사용한다. 기존 **장르 분류**가 Node 서버에서 요청 Key를 일시 사용하는 흐름과 구분한다. 편집 원본은 [system-architecture.drawio](docs/architecture/system-architecture.drawio)이며 3페이지로 구성된다. XML·PNG 검수와 Draw.io 앱 직접 열기·내보내기 검증은 별개이며, 후자는 미완료다.

## 06. 프로젝트 폴더 구조

현재 존재하는 주요 파일만 표시한다. 생성되는 build·node_modules는 생략했다.

```text
aivle-book-manager/
├─ README.md
├─ frontend/
│  ├─ package.json / package-lock.json / vite.config.js
│  ├─ .env.example
│  ├─ db.json / db.backup.json
│  ├─ server.cjs
│  ├─ admin-auth.cjs / admin-stats.cjs / genreClassifier.cjs
│  ├─ src/
│  │  ├─ App.jsx / admin-api.js / genres.js
│  │  ├─ pages/                 # 도서·관리자 화면
│  │  └─ components/            # cover·admin·common·layout
│  └─ tests/                    # 기존 Node 인증·통계·서버 검사
├─ backend/
│  ├─ build.gradle / settings.gradle
│  ├─ gradlew / gradlew.bat / gradle/wrapper/
│  └─ src/
│     ├─ main/java/com/aivle/bookapp/
│     │  ├─ BookappApplication.java
│     │  ├─ domain/Book.java
│     │  ├─ repository/BookRepository.java
│     │  ├─ service/BookService.java
│     │  ├─ controller/BookController.java
│     │  ├─ config/WebConfig.java              # localhost:5173 CORS
│     │  └─ exception/                        # 400/401/403/404/500 전역 처리
│     ├─ main/resources/application.yaml
│     └─ test/java/com/aivle/bookapp/          # 컨텍스트·Service·Repository 테스트
└─ docs/
   ├─ ERD.md / ERD-decisions.md
   ├─ API.md / API-decisions.md
   ├─ erd/                      # Draw.io·개념/논리/물리 PNG
   ├─ architecture/             # Draw.io·구조/흐름 PNG
   ├─ archive/README-mini4.md
   └─ 01~07 화면 PNG            # 4차 화면 기록
```

개인 PM 분석·검증 보고서는 저장소 외부에서 관리하며 공용 문서에서는 링크하지 않는다. ERD·API 본문 및 의사결정 문서는 공용 docs에 유지한다.

Comment Entity·Repository는 아직 존재하지 않는다. 현재 설정 파일 이름은 application.yml이 아닌 **application.yaml**이다.

## 07. ERD

ERD는 공식 개발 설계 **V1.0으로 확정**했다. BOOKS·COMMENTS·필수 book_id FK·ON DELETE CASCADE를 모두 포함한다. 현재 코드는 BOOKS만 구현됐으며 COMMENTS·FK·댓글 종속 삭제 구현 및 실제 검증은 대기다. 다이어그램은 최종 개발 구조를 표시한다.

### 개념적 ERD

![개념적 ERD](docs/erd/conceptual-erd.png)

### 논리적 ERD

![논리적 ERD](docs/erd/logical-erd.png)

### 물리적 ERD

![물리적 ERD](docs/erd/physical-erd.png)

Book은 String UUID/VARCHAR(36), 본문·표지 TEXT, hash VARCHAR(255), nullable genre/hash, 날짜 TIMESTAMP(6) WITH TIME ZONE, Java Boolean을 사용한다. favorite는 NOT NULL·DEFAULT FALSE와 PrePersist null 보정이 있다.

상세 정의: [ERD.md](docs/ERD.md) · [설계 결정·구현 차이](docs/ERD-decisions.md) · [편집 가능한 Draw.io](docs/erd/library-erd.drawio).

## 08. API 명세서

API는 공식 개발 명세 **V1.0으로 확정**했다. 목표 요청·응답·검증·권한은 API.md가 개발 기준이다. 아래 표는 현재 Controller 코드 기준이며 HTTP 실측 완료를 뜻하지 않는다. 구현 차이는 API-decisions.md에서 관리한다.

| ID | Method | Endpoint | 목표 성공 응답 | 현재 Spring |
|---|---|---|---|---|
| BOOK-01 | GET | /books | 200, 도서 배열 | Service 연결·200 배열 |
| BOOK-02 | GET | /books/{id} | 200, 도서 객체 | Service 연결·200 객체 / 없음 404 |
| BOOK-03 | POST | /books | 201, 저장 도서 | Service 연결·201 / POST 검증 400 |
| BOOK-04 | PATCH | /books/{id} | 200, 수정 도서 | Service 연결·200 / 없음 404 |
| BOOK-05 | DELETE | /books/{id} | 204, 빈 본문 | Service 연결·204 / 없음 404 |

Service PATCH는 title/content/coverImageUrl만 변경한다. V1.0에 확정된 author/genre 수정과 null/presence 규칙은 구현 측 수정 과제다. AI 표지 저장은 기존 PATCH를 재사용한다.

| 기존 추가 기능 | 기존 호출 경로 | Spring 상태 |
|---|---|---|
| 도서 비밀번호 확인 | POST /books/{id}/verify | 구현 예정 |
| 즐겨찾기 전환 | PATCH /books/{id}/favorite | 구현 예정 |
| 댓글 조회·등록 | GET/POST /books/{id}/comments | 구현 예정 |
| 댓글 삭제 | DELETE /books/{id}/comments/{commentId} | 구현 예정 |
| 관리자 로그인·로그아웃 | POST /admin/login, /admin/logout | 구현 예정 |
| 관리자 세션·통계 | GET /admin/session, /admin/stats | 구현 예정 |
| AI 장르 자동 분류 | 독립 경로 없음, 기존 POST /books 내부 처리 | 이전 예정 |

상세 요청·응답·검증·권한은 [API.md](docs/API.md), 정책·현재 차이·팀 요청은 [API-decisions.md](docs/API-decisions.md)를 따른다. README에서 상세 JSON 규격을 중복 확정하지 않는다.

## 09. 프로젝트 실행 방법

### 9.1 저장소 받기 — 새 clone 명령 검증 예정

```bash
git clone --branch backend https://github.com/gksgPDnjs/aivle-book-manager.git
cd aivle-book-manager
git status --short --branch
```

기존 clone은 로컬 변경을 확인한 뒤 backend 브랜치를 사용한다. 위 clone은 이번 문서 작업에서 새로 실행하지 않았다. 접근 권한이 필요한 저장소라면 팀 계정 권한을 확인한다.

### 9.2 Frontend 설치·실행 — 이동 후 구조에서 재검증 예정

```bash
cd frontend
npm ci
npm run dev
```

`package.json`은 루트가 아닌 frontend에 있다. Windows PowerShell 실행 정책 문제가 있으면 npm 대신 npm.cmd를 사용할 수 있다. Vite 기본 안내 주소는 http://localhost:5173 이며, 포트 사용 중이면 다른 포트가 선택될 수 있다.

새 Spring으로 전환할 때 frontend의 로컬 .env 또는 .env.local에 다음 공개 주소 설정을 사용한다. 이는 **연동 목표 설정**이며 현재 Spring CORS는 http://localhost:5173만 허용한다. 5174·127.0.0.1·배포 출처는 담당자 설정 변경이 필요하다.

```dotenv
VITE_API_URL=http://localhost:8080
```

주소에는 /books를 붙이지 않는다. Vite 환경변수 변경 후 재시작하고, 배포 빌드 값 변경 시 재빌드한다. 기존 Node 모드는 3000을 사용한다. VITE_ 변수는 클라이언트에 노출되므로 비밀번호·세션 비밀값·API Key를 넣지 않는다.

### 9.3 Backend 환경·컴파일·테스트

JDK 17과 Gradle Wrapper를 사용한다. 별도 전역 Gradle 설치는 필요하지 않지만 최초 Wrapper·의존성 다운로드에는 네트워크가 필요할 수 있다.

```powershell
cd backend
java -version
.\gradlew.bat --no-daemon compileJava test
```

기본 명령형은 환경별 검증 예정이다. 이 PC의 이전 성공 검증에서는 JAVA_HOME과 사용자 Gradle 캐시 경로를 명시했다. 실제 경로를 넣어 실행하는 템플릿은 다음과 같다.

```powershell
$env:JAVA_HOME='<JDK_17_설치_경로>'
.\gradlew.bat --gradle-user-home '<사용자_Gradle_캐시_경로>' --no-daemon compileJava test
```

위 꺾쇠 경로는 실제 값으로 바꿔야 한다. 이번 3cef30a 검증은 위 템플릿에 이 PC의 JDK 17·사용자 캐시 경로를 지정해 통과했다. 테스트 범위는 아래 13절에 기록한다. macOS/Linux의 ./gradlew 실행은 이번 환경에서 검증하지 않았다.

### 9.4 Spring 실행 — bootRun·HTTP 직접 검증 예정

backend 디렉터리에서 실행한다.

```powershell
.\gradlew.bat bootRun
```

설정상 서버는 http://localhost:8080 이다. 이전 검증은 컨텍스트 테스트 시작까지이며, 이 명령을 통한 지속 서버 실행·브라우저 연동은 별도 검증 대상이다. 현재 /books는 Service와 연결돼 200/201/204를 반환하도록 구현됐다. 실제 HTTP 성공·오류 실측은 미완료다.

### 9.5 H2 Console — 접속·수동 확인 예정

| 항목 | 설정 기준 안내 |
|---|---|
| URL | http://localhost:8080/h2-console |
| JDBC URL | jdbc:h2:mem:bookdb |
| 계정·비밀번호 | backend/src/main/resources/application.yaml의 로컬 설정 확인. 실제 값은 문서에 복사하지 않음 |
| 데이터 수명 | In-memory. 재시작 후 데이터 영구 보존 안 됨 |
| JPA 스키마 | ddl-auto:update. V1.0은 현재 update 유지로 확정, 교안 create 예시와 구분 |

콘솔 활성화와 JPA 시작은 이전 로그에서 확인했지만 브라우저 로그인·수동 데이터 조회는 검증하지 않았다. 자세한 현재 설정은 [application.yaml](backend/src/main/resources/application.yaml)을 따른다.

### 9.6 기존 4차 Node 모드 — 비교·회귀 확인용

Spring 기능을 검증하는 경로가 아니라 기존 구현을 비교하는 경로다. frontend에서 실행하며, 현재 구조에서의 재실행은 검증 예정이다.

```bash
cd frontend
npm start
```

다른 터미널에서 frontend의 npm run dev를 실행하고 VITE_API_URL은 http://localhost:3000으로 설정한다. Node 저장 파일은 frontend/db.json이며 데이터가 실제로 변경될 수 있으므로 기존 자료를 임의 테스트로 덮어쓰지 않는다.

| 기존 Node 환경변수 | 용도·주의 |
|---|---|
| MASTER_PASSWORD | 기존 도서 수정·삭제 및 관리자 로그인. 로컬 설정, 최소 11자 |
| ADMIN_SESSION_SECRET | 기존 세션 서명 비밀값, 32바이트 이상. 저장소·클라이언트 노출 금지 |
| ADMIN_ALLOWED_ORIGINS | 실제 프론트 출처를 쉼표로 지정. 기존 Node의 출처 검사에 사용 |
| ADMIN_SESSION_TTL_SECONDS | 기존 관리자 세션 수명, 기본 3600초 |
| VITE_API_URL | 프론트 공개 API 기본 주소, Node/Spring 모드 구분 |

형식은 [frontend/.env.example](frontend/.env.example)을 참고하되 예시 비밀값을 그대로 사용하지 않는다. Node는 실행 디렉터리의 dotenv를 사용하며 Spring은 이 파일을 자동으로 읽는 구현이 아니다. 현재 Spring에는 마스터 비밀번호·관리자 세션 환경변수를 연결한 코드가 없다.

JSON Server CLI만 직접 실행하면 server.cjs의 인증·댓글·분류·큰 본문 처리 등이 적용되지 않는다. 레거시 확인에도 npm start 또는 node server.cjs를 사용한다.

### 9.7 API Key

기존 AI 표지 화면에서 사용자가 Key를 직접 입력하는 방식을 유지한다. 실제 Key를 코드·README·스크린샷·VITE_ 변수·Git에 넣지 않는다. 이미지 생성 Key와 도서 등록 요청의 장르 분류 Key 흐름을 구분하고, 후자는 현재 Node에서 요청 동안만 사용한다. Spring의 장르 분류 이전과 유료 API 실호출 검증은 아직 미완료다.

## 10. 주요 구현 기능

아래 '구현 완료'는 해당 계층 코드 기준이며 HTTP·E2E 완료를 뜻하지 않는다.

| 기능/계층 | 구분 | 확인 내용 |
|---|---|---|
| 목록·상세·등록·수정·삭제 화면 | 기존 프론트엔드 기능 | 기존 Node 연동 코드. Spring 연결은 대기 |
| 검색·분야/표지/즐겨찾기 필터·정렬·페이지네이션 | 기존 프론트엔드 기능 | 기존 화면 및 상태 처리 유지 |
| AI 표지 3장 생성·선택·재생성 | 기존 프론트엔드 기능 | 외부 API 호출 코드 있음. 5차 저장 E2E 미검증 |
| Book Entity·Repository | 신규 백엔드 구현 완료 | 타입·컬럼·JPA UUID·String Repository·H2 초기화 확인 |
| BookService CRUD·사용자 예외·트랜잭션 | 신규 백엔드 구현 완료 | Mock 단위 테스트 9개 통과 |
| Controller 기본 API 5종 | 신규 백엔드 코드 구현 | Service 연결, 코드상 GET/PATCH 200·POST 201·DELETE 204. HTTP 미검증 |
| CORS·전역 예외·입력 검증 | 신규 백엔드 코드 구현 | localhost:5173·PATCH 허용, status/message/errors 처리, POST @Valid. 브라우저/HTTP 및 PATCH 오류 매핑 미검증 |
| 실제 React↔Spring CRUD·표지 저장 | 연동 대기 | 성공 HTTP·대용량·화면 검증 필요 |
| 도서 인증·즐겨찾기·익명 댓글·관리자·통계·분류 | 구현 예정 | V1.0 범위 확정, Spring 이전 미완료. 댓글 삭제는 관리자 전용 |
| COMMENTS·FK·댓글 종속 삭제 | 구현 예정 | ERD V1.0 확정 구조, 아직 코드 없음 |

기존 상세의 열람 버튼은 disabled이며 실제 전자책 열람 기능은 없다. 기존 댓글은 공개 익명 삭제지만, 승인된 V1.0은 삭제를 관리자 전용으로 변경한다. 기존 프론트엔드의 권한 UI·credentials·헤더 수정은 아직 미완료다.

## 11. 주요 실행 화면

### 11.1 5차 연동 화면 — 추가 예정

| 추가할 화면 | 필요한 확인 | 현재 상태 |
|---|---|---|
| 신규 Backend의 목록·상세 | 200 JSON·빈 목록·오류 표시 | 이미지 추가 예정 |
| 등록·수정·삭제 | 201/200/204·검증/404 | 이미지 추가 예정 |
| AI 표지 저장·표시 | 실제 최대 이미지 저장·목록/상세 표시 | 이미지 추가 예정 |
| H2 Console | BOOKS 컬럼·저장 데이터·스키마 확인 | 이미지 추가 예정 |
| 단계별 확장 기능 | 인증·즐겨찾기·댓글·관리자 | 구현·연동 후 추가 예정 |

### 11.2 기존 4차 화면 기록 — 5차 성공 증거 아님

| 기존 화면 | 기록 이미지 |
|---|---|
| 도서 목록 | [01-book-catalog.png](docs/01-book-catalog.png) |
| 도서 상세 | [02-book-detail.png](docs/02-book-detail.png) |
| 도서 등록 | [03-book-create.png](docs/03-book-create.png) |
| AI 표지 선택 | [04-ai-cover-selection.png](docs/04-ai-cover-selection.png) |
| 도서 수정 | [05-book-edit.png](docs/05-book-edit.png) |
| 관리자 로그인 | [06-admin-login.png](docs/06-admin-login.png) |
| 관리자 대시보드 | [07-admin-dashboard.png](docs/07-admin-dashboard.png) |

기존 검증 체크리스트는 [보관본](docs/archive/README-mini4.md)에 그대로 남기되 이번 신규 백엔드 검증 결과로 승계하지 않는다.

## 12. 일차별 개발 과정

교안의 미션 1~8 번호와 PM의 M1~M5는 다른 체계다. 현재는 **1일차**이며 2~4일차 표는 목표다. 일부 Service 구현을 선행했다고 해당 일차 전체를 완료 처리하지 않는다.

### 1일차 — 미션 1·2, 현재 기록

| 작업 | 현황 |
|---|---|
| 6인 역할 분담 | 6인 역할·담당자 표 작성 |
| 기존 frontend/db.json·fetch 분석 | 기존 분석 완료, 개인 보고서는 저장소 외부 관리 |
| ERD·API | ERD/API V1.0 개발 기준 확정·범위/보안 정책 PM 승인 완료. 실제 구현 인수 검증 대기 |
| 폴더 분리 | frontend·backend 분리 확인 |
| 공통 프로젝트 | com.aivle.bookapp·Gradle·JPA/H2 설정 확인 |
| Entity·Repository | 구현·컴파일·컨텍스트 및 실제 Repository CRUD 테스트 확인 |
| Service | 기본 CRUD·예외·트랜잭션·Mock 테스트 선행 구현 |
| Controller | 기본 5종 Service 연결, POST 검증 코드 완료. HTTP 미검증 |
| CORS·환경설정 | 8080·H2 mem·콘솔, localhost:5173 CORS(PATCH 포함) 코드 완료. 브라우저 검증 대기, V1.0 mem/update 유지 확정 |
| GitHub 통합 | Domain/Service/Controller PR 병합 이력 확인, 최신 기준 3cef30a |
| README | V0.1 제작 |

### 2~4일차 — 예정 목표

| 일차 | 교안 미션 | 목표 | 현재 선행분/남은 일 |
|---|---|---|---|
| 2일차 | 3: Repository·조회 Service·GET 2종 | 실제 데이터 조회·H2 확인·React 1차 연동 | Controller 연결·Repository 실제 CRUD 테스트 통과. HTTP·H2 콘솔·React 미검증 |
| 2일차 | 4: POST/PATCH/DELETE·검증 | 기본 CUD·부분 수정·@Valid 및 풀스택 검증 | CUD 연결·POST 검증 선행 구현. PATCH 검증·author/genre 확정 규격·HTTP 연동 대기 |
| 3일차 | 5: 사용자 예외·트랜잭션 | 없음 예외·CUD 원자성·조회 readOnly | 코드 일부 선행 구현. 실제 롤백 검증 대기 |
| 3일차 | 6: 전역 예외 처리 | 400/404 등 공통 오류·클라이언트 확인 | 전역 400/401/403/404/500 코드 구현. HTTP 검증·PATCH 예외 보완 대기 |
| 4일차 | 7: AI 표지 흐름 | 브라우저 생성→PATCH→H2→화면 표시 E2E | TEXT·표지 Service는 있음. 큰 이미지 JPA/API·표시 대기 |
| 4일차 | 8: 최종 마무리·발표 | README 갱신·시연·PPT·제출물 | 예정. 교안은 조별 5분 발표·소스/보고서/README 제출 안내 |

1일차 미션 1·2의 분석·문서 초안·공통 계층 골격·CORS 코드·컴파일 항목은 작성/구현됐다. ERD/API의 설계 확정 및 H2 mem/update 유지 결정은 완료했다. 실제 실행·CORS·화면 연동 검증이 남아 이를 포함한 최종 인수 완료로 표시하지 않는다. 미션 3~6의 CRUD·검증·전역 예외 코드는 선행 구현됐지만 각 미션의 HTTP·화면·롤백 검증은 남아 있다.

각 일차 종료 시 담당자·기준 커밋·검증 결과·이슈·산출물 링크를 갱신한다. 예정 작업을 완료 체크로 바꾸려면 실제 증거를 함께 남긴다.

## 13. 테스트 및 검증

| 검증 | 기준/범위 | 결과 |
|---|---|---|
| Gradle 컴파일 | backend 3cef30a, compileJava·compileTestJava | 성공 |
| Service Mockito | 같은 커밋, 목록/빈 목록/상세/없음/등록/제목 PATCH/표지/삭제/없는 삭제 | 9개 통과 |
| Spring 컨텍스트 | 같은 커밋, 실제 Spring·JPA/H2 초기화 및 BOOKS 생성 | 1개 통과 |
| 별도 H2 대용량 표지 | Java 17·H2 2.5.252, 별도 메모리 DB에서 3,731,766자 TEXT/CLOB 저장·조회 | 원문 일치·밀리초 시점 보존 통과 |
| Repository 통합·Bean Validation | 같은 커밋, 별도 mem:bookdb_test/create-drop. CRUD·UUID·false/시각 callback·등록일 보존·수정일 비감소·필수/길이/정상/잘못된 저장 | 5개 통과. Service 롤백 원자성은 미검증 |
| 실제 JPA 대용량 이미지 | 현재 Entity·Repository와 HTTP 본문·응답 | 미완료 |
| HTTP API·CORS·보안·React E2E | 신규 Spring 성공·오류 및 확장 API | 미완료 |
| Frontend 이동 후 설치·실행 | frontend 디렉터리 기준 | 재검증 예정 |
| 문서·아키텍처 XML·PNG | 이번 V0.1의 상대경로·구조·가독성 | 제작 후 검사, 앱 직접 열기/내보내기는 미검증 |
| ERD/API V1.0 문서 검수 | 상대경로·JSON 예시 14개·ERD 3페이지 XML 참조·PNG 3장 시각 확인 | 통과. Draw.io 앱 직접 열기/내보내기는 미검증 |


직전 최신 코드 검수(3cef30a): BUILD SUCCESSFUL(29초), 총 15개 테스트, 실패·오류·건너뜀 0. 테스트 결과 XML과 HTML은 backend/build의 로컬 빌드 산출물로 확인했으며 별도 검증 보고서는 생성하지 않았다. 대용량 검증 방법과 한계: [ERD.md](docs/ERD.md).

## 14. 트러블슈팅

| 항목 | 확인한 사실 | 상태·다음 조치 |
|---|---|---|
| 폴더 이동 | 기존 frontend를 frontend/로 옮김 | 구조 반영 완료. 루트 npm 안내는 새 경로로 정정, 실제 설치·연동 재검증 필요 |
| Entity·Service 호환 | ID String 등으로 Service/테스트 수정, 컴파일·Mock 테스트 통과 | 타입 정렬 확인. findAll/findById/create/update/delete로 통일·연결 완료 |
| 날짜 정밀도 | 초기 ERD 후보 3과 실제 생성 DDL 6이 달랐음 | V1.0 TIMESTAMP(6)·UTC 소수초 6자리 Z 확정. 실제 HTTP 직렬화 검증 대기 |
| PATCH 필드 차이 | Service는 제목·본문·표지만, UI는 저자·분야도 전송 | 미해결. V1.0 확정 5필드·null/presence 규칙에 맞춰 Service/Controller 수정 필요 |
| Base64 크기 | 기존 최대 3,731,766자, 일반 짧은 VARCHAR로 처리하면 부족 | TEXT 매핑 및 별도 H2 검사 확인. 실제 JPA/API 대용량 검사 대기 |
| adminRequest import | App.jsx에 호출은 있으나 import 누락 | 미해결. AI/Frontend 담당 확인 |
| .gitignore 표식 | `<<<<<<< HEAD` 잔여 | 미해결. PM/통합 확인. Git 미해결 충돌 상태와 구분 |
| Gradle 캐시 권한 | 기본 `C:\.gradle` 잠금 디렉터리 생성 실패 | 기존 검증은 실제 사용자 캐시를 명시해 통과. 소스 컴파일 오류와 구분 |
| CORS·전역 오류 | 설정 및 전역 핸들러 구현, localhost:5173만 허용 | 코드 반영 완료·HTTP 미검증. 5174/127.0.0.1 정책과 PATCH 검증 위반의 일반 500 처리 보완 필요 |


## 15. 배포 및 향후 개선

| 구분 | 현재 기록 |
|---|---|
| 4차 배포 경험 | 프론트 Vercel·Node 백엔드 Render 사용 이력. 현재 운영 URL·가용성은 이번 작업에서 확인하지 않음 |
| 4차 저장 제약 | Render 무료 환경의 db.json은 재배포/재시작 시 보존 제약이 있었음 |
| 5차 배포 | Spring Boot 배포 대상·설정·URL 미확정, 배포 완료로 표시하지 않음 |
| 5차 데이터 지속성 | 현재 H2 In-memory. 영속성·배포 데이터 정책은 팀 검토 필요 |

우선순위는 실제 CRUD·오류·CORS·표지 연동 검증 및 PATCH 검증 보완 → V1.0에 포함된 추가 기능 이전이다. 그 후 기존 ID 19권 이전·인증·댓글 무결성·시연·문서와 제출물을 정리한다. 회원·새 저장소·추가 API를 이 README에서 임의 도입하지 않는다.

### V0.1 갱신 체크리스트

- 5차 역할별 진행 현황·R&R 지속 갱신
- 기준 커밋·HTTP 실측 결과·확장 미구현 기능 갱신
- ERD/API V1.0과 실제 구현 차이·인수 검증 결과 기록
- 실행 방법·HTTP·프론트·Postman·H2 콘솔 확인 결과
- 검증 범위가 명시된 테스트·스크린샷·트러블슈팅 기록
- 2~4일차 진행 결과·발표·배포·최종 제출물 링크
