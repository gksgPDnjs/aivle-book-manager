# AI 기반 도서관리 시스템

**KT AIVLE School | AI 트랙 미니프로젝트 4차**

React와 json-server를 활용하여 도서를 등록·조회·수정·삭제하고, OpenAI GPT Image API로 도서에 어울리는 AI 표지를 생성하는 웹 애플리케이션입니다. 현재 버전에는 **도서별 비밀번호 인증**, **관리자 로그인·통계 대시보드**, **도서 분야 분류**, **검색·필터·정렬·즐겨찾기·페이지네이션** 기능도 추가되어 있습니다.

## 1. 프로젝트 개요

| 항목 | 내용 |
|---|---|
| 프로젝트명 | AI 표지 생성을 지원하는 도서관리시스템 |
| 서비스명 | 작가의 산책 |
| 프로젝트 유형 | React 기반 웹 애플리케이션 + json-server REST API |
| 개발 방식 | 조별 협업 |
| 프로젝트 기간 | 3일 |
| 주요 기능 | 도서 CRUD, AI 표지 생성·저장, 도서별 비밀번호 인증, 관리자 대시보드, 분야 분류·검색·필터·정렬·즐겨찾기·페이지네이션 |
| 데이터 관리 | `json-server` + `db.json` |
| 협업 도구 | Git, GitHub |

### 프로젝트 목표

- 등록된 도서를 목록·상세 화면에서 조회하고 등록·수정·삭제
- 도서 제목·저자·내용으로 AI 표지 3장을 생성하고 원하는 이미지 선택
- 선택한 AI 이미지를 도서 정보에 저장하고 수정 화면에서 재생성·교체
- 도서 등록 시 비밀번호를 설정하고, 수정·삭제 전에 서버에서 비밀번호 확인
- 제목·저자 검색, 표지 유무·즐겨찾기 필터, 정렬 제공
- 로딩·오류·빈 목록 상태를 사용자에게 안내
- 도서 분야(17종) 분류 및 분야별 검색, 목록 페이지네이션 제공
- 관리자 인증 후 도서 현황 통계와 최근 등록 도서 확인

## 2. 기술 스택

| 구분 | 기술 | 용도 |
|---|---|---|
| Frontend | React, Vite | 화면 구성·개발 서버 |
| Language | JavaScript, HTML, CSS | UI 및 로직 |
| 상태 관리 | React `useState`, `useEffect` | 입력값·조회·로딩·오류 관리 |
| API 통신 | `fetch` | REST API 호출 |
| 데이터 서버 | `json-server@0.17.4`, `express@4` | `db.json` CRUD 및 미들웨어 |
| 비밀번호 | `bcryptjs` | 도서 비밀번호 해시 생성·검증 |
| 환경변수 | `dotenv` | `.env`의 `MASTER_PASSWORD` 로드 |
| AI 이미지 생성 | OpenAI GPT Image API | 도서 표지 3장 생성 |
| 협업 | Git, GitHub | 브랜치 기반 공동 개발 |

## 3. 서비스 구성도

### 3.1 도서 조회·등록·수정·삭제

```text
[React : localhost:5173]
       │
       │ fetch (GET / POST / PATCH / DELETE)
       ▼
[server.cjs : localhost:3000]
       │ json-server / express
       │ ├─ 도서별 비밀번호 확인 (bcryptjs)
       │ ├─ MASTER_PASSWORD 확인 (.env / dotenv)
       │ └─ 요청 JSON 크기 최대 20MB
       ▼
     [db.json]
```

### 3.2 AI 표지 이미지 생성·저장

```text
[React: 도서 제목·저자·내용]
       │ 이미지 생성 요청
       ▼
[OpenAI Images API]
       │ b64_json (이미지 3장)
       ▼
[Data URL 변환 → 사용자가 표지 1장 선택]
       │
       ├─ 도서 등록: POST /books (coverImageUrl 포함)
       └─ 도서 수정: PATCH /books/:id (비밀번호 인증 후)
       ▼
[db.json의 coverImageUrl]
```

## 4. 구현 기능 및 현황

아래의 **구현**은 업로드된 소스코드 기준이며, 모든 환경에서의 통합 테스트 완료를 뜻하지는 않습니다.

| 기능 | 구현 내용 | 현황 |
|---|---|---|
| 도서 목록 조회 | `GET /books`, 전체 도서 목록 표시 | 구현 |
| 도서 상세 조회 | `GET /books/:id`, 선택한 도서 상세 정보 표시 | 구현 |
| 도서 등록 | 제목·저자·내용·표지·비밀번호 입력 후 `POST` | 구현 |
| 도서 수정 | 도서 비밀번호 확인 후 `PATCH`, 표지 재생성·변경 가능 | 구현 |
| 도서 삭제 | 비밀번호 입력과 삭제 확인 후 `DELETE` | 구현 |
| AI 표지 생성 | GPT Image 모델·품질 선택, 표지 이미지 3장 생성 | 구현 |
| AI 표지 선택·저장 | 생성 이미지 선택 후 Data URL을 `coverImageUrl`에 저장 | 구현 |
| 목록 검색 | 제목 또는 저자 검색 | 구현 |
| 목록 필터 | 전체 / 표지 있음 / 표지 없음 / 즐겨찾기 | 구현 |
| 목록 정렬 | 최근 등록순 / 제목순 | 구현 |
| 즐겨찾기 | 별표 버튼으로 등록·해제, 서버에 반영 | 구현 |
| 도서 분야 분류 | 17개 허용 분야 중 선택/입력, 그 외 입력은 서버에서 AI 자동 분류 시도 | 코드 구현 |
| 분야 필터·페이지네이션 | 분야 필터와 페이지당 10권 표시 | 구현 |
| 관리자 페이지 | 관리자 로그인, 세션 확인·로그아웃 및 통계 대시보드 | 코드 구현 |
| 수정일 표시 | 도서 상세 상단에 `updatedAt` 날짜 표시 | 구현 |
| 조회 상태 안내 | 로딩·오류·빈 목록·조건에 맞는 결과 없음 표시, 재시도 | 구현 |
| 비밀번호 보호 | 도서별 8자 이상 비밀번호, bcrypt 해시 저장, 수정·삭제 서버 검증 | 구현 |
| 관리자 비밀번호 | `.env`의 11자 이상 `MASTER_PASSWORD`로 도서 관리 가능 | 구현 |

## 5. 프로젝트 실행 방법

### 5.1 개발 환경

- Node.js / npm
- VS Code
- Git
- GitHub 저장소 접근 권한 (Private 저장소)

### 5.2 프로젝트 다운로드

```cmd
git clone https://github.com/gksgPDnjs/aivle-book-manager.git
cd aivle-book-manager
```

### 5.3 패키지 설치

프로젝트 루트(`package.json`이 있는 위치)에서 실행합니다.

```cmd
npm install
```

기존 서버 구성에 사용한 패키지:

```cmd
npm.cmd install json-server@0.17.4 express@4
```

**도서 비밀번호 인증 및 환경변수 처리에 추가로 필요한 패키지:**

```cmd
npm.cmd install bcryptjs dotenv
```

| 패키지 | 용도 |
|---|---|
| `json-server@0.17.4` | REST API 및 `db.json` 저장 |
| `express@4` | 20MB 크기의 JSON 요청 처리 |
| `bcryptjs` | 비밀번호 해시 생성·비교 |
| `dotenv` | `.env` 환경변수 읽기 |

`npm.cmd`는 Windows PowerShell에서 `npm.ps1` 실행 정책 오류를 피할 때 사용하는 명령입니다. CMD에서는 `npm install ...`도 가능합니다. 위 패키지가 **이미 `package.json`과 `package-lock.json`에 반영되어 GitHub에 커밋된 경우**, 다른 팀원은 `npm install`만 실행하면 됩니다. 처음 의존성을 추가했다면 두 파일도 함께 커밋해야 합니다.

### 5.4 관리자 마스터 비밀번호 설정 (`.env`)

`server.cjs`는 시작할 때 프로젝트 루트의 `.env`에서 `MASTER_PASSWORD`를 읽습니다. **설정값이 없거나 11자 미만이면 서버가 실행되지 않습니다.**

`package.json`, `db.json`, `server.cjs`와 같은 위치에 `.env` 파일을 생성하고 아래 형식으로 입력합니다.

```dotenv
MASTER_PASSWORD=본인이_정한_11자_이상의_비밀번호
```

- 위 값은 **형식 예시**이며, 실제로는 본인만 아는 충분히 긴 비밀번호를 사용하세요.
- `.env`를 GitHub에 올리지 마세요. `.gitignore`에 `.env`가 포함되어 있는지 확인해야 합니다.
- 팀원마다 로컬 환경에 별도로 `.env`를 생성해야 합니다.
- 현재 마스터 비밀번호는 모든 도서의 수정·삭제 검증에서 사용할 수 있습니다.

### 5.5 데이터 서버 실행 (터미널 1)

```cmd
node server.cjs
```

- 서버: <http://localhost:3000>
- 도서 목록 API: <http://localhost:3000/books>
- 저장 파일: `db.json`
- 요청 JSON 제한: **20MB** (AI 이미지 Data URL 저장 지원)

**주의:** `json-server --watch db.json --port 3000`으로 실행하면 `server.cjs`의 20MB 제한 설정, 비밀번호 인증, 즐겨찾기 전용 API, `.env` 마스터 비밀번호 검증이 적용되지 않습니다. **반드시 `node server.cjs`로 실행하세요.**

### 5.6 React 개발 서버 실행 (터미널 2)

```cmd
npm run dev
```

웹페이지: <http://localhost:5173>

React와 데이터 서버는 **서로 다른 터미널 2개**에서 각각 실행합니다. 브라우저에서 `localhost:3000/`에 직접 접속할 경우 루트 경로는 `404`일 수 있으므로, 서버 확인은 반드시 `/books`로 진행하세요.

## 6. 데이터 구조 (`db.json`)

도서 데이터는 프로젝트 루트의 `db.json`에 보관됩니다. 빈 데이터 구조는 다음과 같습니다.

```json
{
  "books": []
}
```

### 도서 필드

| 필드 | 타입 | 설명 |
|---|---|---|
| `id` | String | 도서 고유 ID (서버가 생성) |
| `title` | String | 도서 제목 |
| `author` | String | 저자 |
| `content` | String | 도서 내용 |
| `coverImageUrl` | String | AI 표지 이미지 Data URL, 없으면 빈 문자열 |
| `isFavorite` | Boolean | 즐겨찾기 여부 (`true` / `false`) |
| `genre` | String | 도서 분야(허용된 17개 항목 중 하나) |
| `createdAt` | String | 등록 시각 (ISO 문자열) |
| `updatedAt` | String | 수정 시각 (ISO 문자열) |
| `passwordHash` | String | 신규 등록 시 서버가 생성하는 bcrypt 해시 (저장용, GET 응답에서 제외) |

## 7. API 명세

**Base URL:** `http://localhost:3000`

| 기능 | HTTP | Endpoint | 요청 또는 인증 |
|---|---|---|---|
| 도서 목록 | GET | `/books` | 전체 도서 조회 |
| 도서 상세 | GET | `/books/:id` | ID로 조회 |
| 도서 등록 | POST | `/books` | 본문에 도서 정보와 `password`(8자 이상) |
| 도서 수정 전 인증 | POST | `/books/:id/verify` | 본문에 `{ "password": "..." }` |
| 도서 수정 | PATCH | `/books/:id` | `X-Book-Password` 헤더 필요 |
| 도서 삭제 | DELETE | `/books/:id` | `X-Book-Password` 헤더 필요 |
| 즐겨찾기 전환 | PATCH | `/books/:id/favorite` | 서버에서 `isFavorite` 반전 |
| AI 표지 저장 | PATCH | `/books/:id` | 수정 인증 후 `coverImageUrl` 업데이트 |

### API 처리 원칙

- **GET**: 도서 조회 결과에서 비밀번호 관련 필드를 제거합니다.
- **POST**: 비밀번호를 평문으로 DB에 저장하지 않고 bcrypt 해시로 변환합니다.
- **PATCH/DELETE**: 도서 비밀번호 또는 관리자 마스터 비밀번호가 틀리면 서버가 요청을 거부합니다.
- **PATCH `/books/:id/favorite`**: 별도 즐겨찾기 엔드포인트로 동작합니다. 현재 코드에서는 비밀번호 인증이 필요하지 않습니다.
- **AI 표지**: 이미지 3개 중 1개를 선택한 후 등록 또는 수정 시 `coverImageUrl`로 저장합니다. 이미지를 재생성할 때 기존 생성 이력을 서버에 모두 저장하는 기능은 없습니다.

## 8. UI 화면 및 컴포넌트 구성

| 화면/구성 | 역할 | 관련 파일 |
|---|---|---|
| 도서 목록 | 테이블, 검색·분야/표지 필터·정렬, 즐겨찾기, 10권 단위 페이지네이션, 미리보기 | `BookCatalog.jsx`, `BookCard.jsx`, `BookCover.jsx` |
| 도서 상세 | 도서 정보·수정일, 수정·삭제 및 비밀번호 확인 | `BookDetail.jsx` |
| 도서 등록 | 도서 입력·분야 분류, 비밀번호 설정·확인, AI 표지 선택 | `BookCreate.jsx` |
| 도서 수정 | 기존 정보 변경, AI 표지 재생성·선택 | `BookEdit.jsx` |
| AI 표지 생성 | 모델·품질 선택, 3장 생성, 결과/오류 표시 | `AICoverGenerator.jsx` |
| 공통 레이아웃 | 헤더·내비게이션·작업 영역 | `Header.jsx`, `Sidebar.jsx`, `MainLayout.jsx` |
| API 및 화면 전환 | React 상태, GET/POST/PATCH/DELETE 연결 | `App.jsx` |
| 관리자 로그인/대시보드 | 인증, 세션 상태, 도서 통계 확인 | `AdminLogin.jsx`, `AdminDashboard.jsx`, `admin-api.js`, `admin-auth.cjs`, `admin-stats.cjs` |
| 도서 분야 | 허용된 분야 상수 및 서버 자동 분류 연동 | `genres.js`, `genreClassifier.cjs` |

### 조회 상태 안내

- 목록 로딩: 불러오는 중 안내
- 목록 오류: 실패 메시지 및 **다시 시도** 버튼
- 빈 목록: 첫 도서 등록 유도
- 검색·필터 결과 없음: 조건에 맞는 도서가 없다는 메시지
- 상세 조회: 로딩·실패 안내

## 9. 기존 실행 및 검증 기록

- [V] `npm install` 및 필요 패키지 설치 확인
- [V] `.env`에 `MASTER_PASSWORD` 설정 (Git에 업로드 금지)
- [V] `node server.cjs` 실행 및 `GET /books` 확인
- [V] `npm run dev` 실행 및 UI 접속
- [V] 도서 등록 → 목록/상세 조회 정상 동작 확인
- [V] 올바른 도서 비밀번호로 수정·삭제 확인
- [V] 잘못된 비밀번호로 수정·삭제가 거부되는지 확인
- [V] 관리자 마스터 비밀번호로 수정·삭제 확인
- [V] 즐겨찾기·검색·필터·정렬 동작 확인
- [V] AI 표지 생성·선택·등록·재생성·저장 확인
- [V] 정상 도서 목록 조회 확인 (로컬 개발 서버)
- [V] 목록 조회 중 로딩 안내 표시 확인 (네트워크 속도 제한 테스트)
- [V] 서버 미연결 시 오류 안내 표시 확인
- [V] `books: []`일 때 빈 목록 안내 표시 확인 (테스트 후 데이터 복구)
- [V] 상세 조회의 로딩·실패 상태까지 최종 검증
- [V] API 응답에 따른 재시도 동작 및 브라우저별 표시 검증

## 10. 팀원별 R&R

| 담당자 | 운영 역할 | 기술 역할 |
|---|---|---|
| 배준현 | 조장 | PM·기획 |
| 이한용 | 발표자 | 발표·문서 |
| 김지형 | 서기 | OpenAI 연동 |
| 유한솔 | PPT 제작자 | UI·레이아웃 |
| 심규현 | 검토 담당자 | CRUD 연동 |
| 한혜원 | 타임키퍼 | 스타일링·QA |

---

## 11. 주요 화면 미리보기

### 11.1 도서 목록

제목·저자 검색, 표지 유무/즐겨찾기·도서 분야 필터, 정렬, 즐겨찾기, 페이지네이션이 보이는 화면입니다.

![도서 목록 및 검색·필터·페이지네이션](docs/screenshots/01-book-catalog.png)

### 11.2 도서 상세

도서 표지와 제목·저자·내용, **최종 수정일**, 수정·삭제 버튼이 보이는 화면입니다.

![도서 상세 및 수정일](docs/screenshots/02-book-detail.png)

### 11.3 도서 등록 및 AI 표지 생성

도서 제목·저자·내용·분야·비밀번호 입력 폼과 AI 표지 생성 영역을 보여줍니다.

![도서 등록 화면](docs/screenshots/03-book-create.png)

![AI 표지 3장 생성 및 선택](docs/screenshots/04-ai-cover-selection.png)

### 11.4 도서 수정 및 표지 재생성

비밀번호 확인 후 진입한 수정 화면과 현재 표지·표지 재생성 영역을 보여줍니다.

![도서 정보 수정 및 AI 표지 교체](docs/screenshots/05-book-edit.png)

### 11.5 관리자 화면

관리자 로그인 화면과 통계 대시보드(등록 도서 수·표지 보유 현황·요일/분야별 분포·최근 등록 도서)를 보여줍니다.

![관리자 인증 화면](docs/screenshots/06-admin-login.png)

![관리자 대시보드](docs/screenshots/07-admin-dashboard.png)