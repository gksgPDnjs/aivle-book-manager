# 작가의 산책 API 명세서 V1.0

> 공식 개발 명세 · 2026-12-04 · 구현 대조 기준: backend `3cef30a`. 기존 추가 기능 전체 유지 및 보안 정책에 대해 PM 승인을 받았다. 본문은 목표 계약이며 미구현 항목도 준수해야 한다. 구현 현황은 [README](../README.md)와 [구현 차이](../README.md#13-최종-테스트-및-검증-결과)에서 별도 관리한다.

## 1. 적용 범위

교안 필수 BOOK-01~05, AI 표지 PATCH 저장, 기존 도서 비밀번호 인증·즐겨찾기·댓글·관리자 인증/통계·AI 장르 분류를 개발 범위에 포함한다. 구현 순서는 필수 CRUD·표지 저장 우선이며 추가 기능도 V1.0 인수 대상이다. 미구현 기능은 성공한 것처럼 응답하거나 인증을 생략하지 않는다.

frontend/Node 호출 경로와 camelCase·배열/객체 응답을 유지한다. **댓글 삭제만 관리자 전용으로 변경**하며, 프론트엔드의 권한 UI·쿠키 전송 수정이 필요하다. 나머지 구현 차이는 README의 최종 검증 결과에 기록한다.

근거: [BookController](../backend/src/main/java/com/aivle/bookapp/controller/BookController.java), [BookService](../backend/src/main/java/com/aivle/bookapp/service/BookService.java), [ERD](ERD.md), [기존 Node 서버](../frontend/server.cjs), [관리자 인증](../frontend/admin-auth.cjs), [관리자 집계](../frontend/admin-stats.cjs), 기존 fetch 코드 및 교안 필수 CRUD/AI 표지 흐름.

## 2. 공통 규격

### 주소·헤더·식별자

| 항목 | 규격 |
|---|---|
| Spring 기본 주소 | http://localhost:8080. 기존 Node는 http://localhost:3000 |
| frontend 설정 | VITE_API_URL에 기본 주소만 지정, /books를 붙이지 않음. App/BookDetail/admin-api 모두 확인 |
| JSON | camelCase. 요청 본문이 있는 API는 Content-Type: application/json |
| 응답 | JSON 본문이 있으면 application/json. 204는 본문 없음 |
| ID | 모든 Path ID는 1~36자 String. 신규 UUID, 기존 7자 ID 허용. UUID 파싱 강제 금지 |
| 공통 인증 | 일반 조회·등록·즐겨찾기·댓글 조회/등록은 공개. 도서 수정/삭제는 X-Book-Password, 댓글 삭제/관리자는 서버 검증 쿠키. 상세는 4절 |
| CORS | 개발 기본 허용 출처는 http://localhost:5173, http://localhost:5174, http://127.0.0.1:5173, http://127.0.0.1:5174. 운영은 환경변수의 정확한 출처 목록, 와일드카드 금지. GET/POST/PATCH/DELETE/OPTIONS, Content-Type/X-Book-Password/X-Admin-Request, credentials=true, maxAge=3600. 허용되지 않은 브라우저 Origin은 403. Vary: Origin, Retry-After 노출 |
| Query | 각 API에 정의된 것만 계약 대상. JSON Server의 임의 쿼리 기능을 자동 이전하지 않음 |

### 날짜·읽기 전용 필드

createdAt/updatedAt은 UTC ISO 8601, 소수초 6자리와 Z로 반환한다. 예: `2026-12-04T05:00:00.123456Z`. DB는 TIMESTAMP(6) WITH TIME ZONE이다. 관리자 expiresAt은 호환성을 위해 epoch milliseconds 정수다.

id/createdAt/updatedAt/passwordHash는 클라이언트가 수정할 수 없다. 기존 UI 호환을 위해 전송되면 무시한다. POST/PATCH는 요청 DTO 또는 동등한 허용 필드 매핑을 사용하며 Entity 전체를 덮어쓰지 않는다. 이외 정의되지 않은 본문/쿼리 필드는 400이다. 댓글 요청의 author/id/createdAt도 서버 관리값으로 무시한다.

### 입력값·부분 수정

- JSON 객체만 허용한다. 문자열/숫자/Boolean 사이 자동 형변환을 허용하지 않는다. 비밀번호·API Key는 trim하지 않고 인증 정보로 처리한다(API Key는 외부 요청 시 앞뒤 공백 제거).
- 길이는 별도 바이트 표시가 없으면 Java String.length의 UTF-16 코드 단위다. title/author는 trim 후 각각 1~200/1~100자, content는 원문을 보존하되 공백만 있는 값은 금지하고 최대 1,000,000자다.
- genre는 trim 후 허용 17개 중 하나 또는 NULL이다. POST에서 누락/null/빈 값/미등록 분야는 장르 자동 분류를 거친다. PATCH에서는 null 또는 빈 문자열로 NULL을 저장할 수 있고, 나머지는 허용 분야여야 한다. 과거 비표준 장르는 조회 시 원문 보존한다.
- 표지는 null/빈 문자열을 NULL로 정규화한다. `data:image/png;base64,`, `data:image/jpeg;base64,`, `data:image/webp;base64,`의 유효한 Base64 Data URL 또는 HTTP(S) URL을 허용한다. SVG·기타 스킴은 400이다. URL을 서버가 가져오지 않는다. Data URL 최대 10,485,760자, 일반 URL 최대 2,048자다.
- 전체 JSON 요청의 UTF-8 본문 상한은 20MiB(20,971,520바이트), 관리자 API는 2KiB(2,048바이트)다. Content-Length 유무와 관계없이 누적 읽기에도 적용한다. 초과는 413, 필드 형식/길이 위반은 400이다.
- PATCH 허용 변경 필드는 title/author/content/genre/coverImageUrl이다. 미전송은 유지, 명시적 null은 genre/coverImageUrl만 비우며 나머지는 400이다. 읽기 전용 필드를 제거한 뒤 변경 대상이 없는 `{}` 등은 400이다. 동일 값만 전송한 PATCH는 200과 기존 시각을 반환한다.
- 값 검증은 모든 경로에 적용한다. JPA 검증·DB 제약 위반도 잘못된 사용자 입력에 해당하면 400으로 변환한다. 검증 실패 시 전체 요청을 취소하고 일부 필드만 저장하지 않는다.

### 공통 오류 응답

모든 오류는 `{status:Number,message:String}`를 반환한다. 필드 검증 오류에는 `errors:{필드명:String}`를 추가하고 같은 필드의 첫 오류만 기록한다. 클라이언트는 문구 대신 HTTP 상태와 errors 키를 사용한다. 인증 정보·해시·키·내부 스택을 응답/일반 요청 로그에 노출하지 않는다.

```json
{
  "status": 400,
  "message": "입력값이 올바르지 않습니다.",
  "errors": { "title": "제목은 필수입니다." }
}
```

| 상태 | 적용 |
|---|---|
| 400 | 잘못된 JSON/타입·필수값·길이·허용 필드·쿼리·빈 PATCH |
| 401 | 관리자 비밀번호 불일치, 쿠키 없음/만료/무효 |
| 403 | 도서 변경 헤더 누락/불일치, Origin/CSRF 거절 |
| 404 | 경로·도서·해당 도서의 댓글 없음 |
| 405 | 존재 경로의 미지원 메서드, Allow 헤더 포함 |
| 413 | 요청 본문 바이트 상한 초과 |
| 415 | 본문 API의 미지원 Content-Type |
| 429 | 관리자 로그인 제한, Retry-After 초 단위 |
| 500 | 예기치 않은 내부 오류, 고정 일반 안내문 |
| 502/504 | 장르 분류 외부 실패·유효하지 않은 결과 / 30초 초과 |
| 503 | 관리자 필수 설정 누락·세션 수용 한계 등 일시 수용 불가 |

오류 우선순위는 본문 상한/미디어/파싱 → 요청 형식 → 해당 API의 세션·CSRF → 부모 도서 존재 → 도서 비밀번호 → 업무 처리다. 보호 API는 유효 세션 없으면 대상 존재를 조회하기 전에 401을 반환한다. 비허용 Origin은 진입 시 403이다. 라우팅 단계 404/405/415도 일반 Exception 핸들러로 500으로 덮지 않는다.

## 3. 공통 응답 모델

### BookResponse

| 필드 | JSON 타입 | 응답 필수/NULL | 설명 |
|---|---|---|---|
| id | String | 필수, non-null | 기존 ID 또는 신규 UUID |
| title | String | 필수, non-null | 최대 200자 |
| author | String | 필수, non-null | 최대 100자 |
| content | String | 필수, non-null | 본문 |
| coverImageUrl | String 또는 null | 필수, null 허용 | Data URL. 기존 빈 문자열도 표지 없음으로 호환 처리 |
| genre | String 또는 null | 필수, null 허용 | 최대 50자. 미분류는 저장값이 아닌 표시명 |
| isFavorite | Boolean | 필수, non-null | DB NOT NULL, 저장 전 기본값 false |
| createdAt | String | 필수, non-null | UTC ISO 8601, 소수초 6자리 Z |
| updatedAt | String | 필수, non-null | UTC ISO 8601, 소수초 6자리 Z |

passwordHash/password/genreApiKey는 응답에서 제외한다. BookResponse는 위 9필드를 모두 반환하며 comments 배열·JPA 관계·세션 정보는 포함하지 않는다. 댓글은 별도 조회 API로 가져온다.

```json
{
  "id": "11111111-1111-4111-8111-111111111111",
  "title": "산책의 기록",
  "author": "예시 작가",
  "content": "일상 속 산책을 기록한 이야기입니다.",
  "coverImageUrl": null,
  "genre": "에세이",
  "isFavorite": false,
  "createdAt": "2026-12-04T05:00:00.123456Z",
  "updatedAt": "2026-12-04T05:00:00.123456Z"
}
```

예시 ID·문구는 가상 데이터다. 이미지 예시는 요청 구조 설명용이며 실제 Base64 원문·인증 정보는 문서에 넣지 않는다.

## 4. 인증·권한 및 쿠키 정책

| 작업 | 인증/권한 |
|---|---|
| 도서 목록·상세·등록 | 공개. 등록 시 도서 비밀번호는 필수 |
| 도서 verify·PATCH·DELETE | 도서 비밀번호 또는 MASTER_PASSWORD. verify는 별도 권한 토큰을 발급하지 않으며 변경 요청마다 헤더 재검증 |
| NULL 해시 도서 | MASTER_PASSWORD만 허용, 인증 생략 금지 |
| 즐겨찾기·댓글 조회/등록 | 공개, 댓글 작성자명은 서버 익명 사용자 |
| 댓글 삭제 | 관리자 세션 필수. 일반 공개 삭제는 허용하지 않음 |
| 관리자 로그인 | MASTER_PASSWORD, 입력 오류 400·불일치 401 |
| 관리자 세션·통계·로그아웃 | 유효 관리자 세션 필수 |

도서 비밀번호는 8자 이상이고 UTF-8 72바이트 이하, bcrypt cost 12로 저장한다. 비밀번호를 trim하거나 72바이트에서 잘라 저장하지 않는다. 이전 bcrypt 해시는 그대로 비교한다. 인증 요청은 비어 있지 않은 문자열·UTF-8 최대 1,024바이트다. 도서 bcrypt 경로에서 72바이트를 초과하면 불일치로 처리하되 마스터 비교는 먼저 수행한다. MASTER_PASSWORD는 서버 전용, 최소 11자·UTF-8 최대 1,024바이트다. 상수 시간 비교를 사용하고 하드코딩하지 않는다. 마스터가 없어도 기존 도서 자체 비밀번호 인증은 가능하지만 NULL 해시 도서의 마스터 전용 인증 및 관리자 기능은 503이다.

관리자 쿠키는 도서 수정 비밀번호를 대신하지 않는다. 관리자 세션 ID는 충분한 난수(최소 256비트)로 생성하고 서버 메모리에서 검증하며 ADMIN_SESSION_SECRET(최소 32바이트)으로 서명한다. TTL 3,600초, 자동 연장 없음, 로그인 시 세션 회전, 로그아웃·만료·서버 재시작 시 폐기한다. 세션/로그인 응답은 Cache-Control: no-store다.

개발 쿠키는 `admin_session`, HttpOnly·SameSite=Lax·Secure=false. HTTPS 운영은 `__Secure-admin_session`, HttpOnly·Secure=true이며 동일 사이트는 Lax, 서로 다른 사이트 배포는 None이다. Domain은 지정하지 않고 **Path=/**로 설정한다. 댓글 삭제가 /books 아래에 있기 때문이다. 쿠키 삭제도 동일 이름·Path·속성을 사용한다. 크로스 사이트 쿠키 차단 환경은 인증 성공으로 우회하지 않으며 같은 사이트 프록시 등 배포 구성을 조정한다.

관리자 API와 관리자 전용 댓글 삭제는 frontend `credentials: include`, `X-Admin-Request: 1`을 사용한다. POST/DELETE 변경 요청은 허용된 정확한 Origin과 커스텀 헤더를 검증한다. 관리자 POST는 JSON 필수, 댓글 DELETE는 본문 없이 허용한다. 일반 API CORS 허용 목록과 관리자/CSRF 허용 목록은 동일한 설정으로 관리한다. 세션 GET도 커스텀 헤더를 요구한다. CORS만으로 인증·CSRF를 대체하지 않는다.

관리자 로그인은 허용 Origin 확인 후 입력 검증/파싱 전에 시도를 집계한다. 서버가 식별한 IP별 최초 시도부터 15분 동안 10회 허용, 11회부터 429/Retry-After다. 형식 오류·실패·성공 모두 카운트하며 성공해도 초기화하지 않는다. 프록시의 임의 X-Forwarded-For를 신뢰하지 않고 운영에서 신뢰 프록시를 명시한다. 세션·제한 저장소는 각각 최대 10,000개이며 만료 항목 정리 후에도 가득 차면 세션 발급은 503, 새 로그인 제한 항목 수용은 429로 거절한다.

서버 설정은 MASTER_PASSWORD, ADMIN_SESSION_SECRET, ADMIN_ALLOWED_ORIGINS, ADMIN_SESSION_TTL_SECONDS(기본 3600, V1.0 배포값 3600)를 사용한다. NODE_ENV 값에 의존한 Spring 설정을 가정하지 말고 개발/운영 프로필에서 쿠키 속성을 설정한다. 실제 값은 .env·Git·VITE_ 변수·문서에 공개하지 않는다.

## 5. 필수 API 상세

### BOOK-01 도서 목록

| 항목 | 내용 |
|---|---|
| 기능 / Method / Endpoint | 전체 도서 목록 / GET /books |
| Header | Accept: application/json. 인증 헤더 없음 |
| Path / Query / Body | 모두 없음. 검색·필터·페이지네이션의 서버 파라미터는 정의하지 않음 |
| Response | BookResponse 배열, 빈 목록은 [] |
| Status | 200, 내부 오류 500(공통 오류) |
| 검증 / 권한 | 요청 필수 필드 없음 / 기존 공개 조회 |
| 업무 규칙 | 저장된 도서를 반환, 해시·API Key 제외. createdAt 내림차순, 동률이면 id 오름차순 |

```json
[]
```

### BOOK-02 도서 상세

| 항목 | 내용 |
|---|---|
| 기능 / Method / Endpoint | 단일 도서 조회 / GET /books/{id} |
| Header | Accept: application/json. 인증 헤더 없음 |
| Path | id: String, 필수. 1~36자, 기존 비UUID ID 허용 |
| Query / Body | 없음 |
| Response | 3절 BookResponse 객체 |
| Status | 200 / 없음 404 / 경로 형식/길이 오류 400 / 내부 오류 500 |
| 검증 / 권한 | ID 존재 여부 확인, 무조건 UUID 파싱 금지 / 공개 조회 |
| 업무 규칙 | findById로 조회, 없음 예외를 공통 오류로 변환 |

### BOOK-03 도서 등록

| 항목 | 내용 |
|---|---|
| 기능 / Method / Endpoint | 신규 도서 저장 / POST /books |
| Header | Content-Type: application/json, Accept: application/json |
| Path / Query | 없음 |
| Request | 아래 등록 필드 표. password 필수, genreApiKey는 자동 분류 필요 시 필수 |
| Response | 저장된 BookResponse |
| Status | 201 / 검증 400 / 외부 분류 확장 실패 502·504 / 내부 오류 500 |
| 권한 | 공개 등록, 도서 비밀번호 입력 필수 |
| 업무 규칙 | 신규 UUID, 날짜·기본값 부여, bcrypt 생성·필요 시 장르 분류 후 원자적으로 저장. 해시·Key 응답 제외 |

| 필드 | 타입 | 필수/선택 | 검증·업무 규칙 |
|---|---|---|---|
| title | String | 필수 | 공백 금지, 최대 200자 |
| author | String | 필수 | 공백 금지, 최대 100자 |
| content | String | 필수 | 공백 금지, 최대 1,000,000자 |
| coverImageUrl | String/null | 선택 | 2절 형식/상한 적용, 누락/null/빈 문자열은 NULL |
| genre | String/null | 선택 | 최대 50자, 17개 분야·자동 분류는 7절 |
| isFavorite | Boolean | 선택 | 누락 시 false, 명시 Boolean true/false 허용, null은 400 |
| password | String | 필수 | 8자 이상·UTF-8 72바이트 이하, bcrypt cost 12, 평문 저장/응답 금지 |
| genreApiKey | String | AI 분야 분류 필요 시 필수 | 요청 동안만 사용, 저장·응답·로그 금지. 분류 불필요 시 무시 |
| id | String | 일반 신규 요청의 서버 관리값 | 전송되어도 무시, 서버 신규 UUID |
| createdAt/updatedAt | String | 서버 관리값 | 일반 POST는 전송값을 무시하고 서버 UTC 부여 |

```json
{
  "title": "산책의 기록",
  "author": "예시 작가",
  "content": "일상 속 산책을 기록한 이야기입니다.",
  "genre": "에세이",
  "coverImageUrl": "",
  "isFavorite": false,
  "password": "<8자 이상 도서 비밀번호>"
}
```

위 예시는 실제 등록 계약이다. genre가 허용 분야이므로 외부 분류 Key는 필요하지 않다. 비밀번호를 빼거나 잘못된 값을 보내면 400이다. password/genreApiKey는 요청 전용이며 응답하지 않는다.

### BOOK-04 도서 부분 수정 및 AI 표지 저장

| 항목 | 내용 |
|---|---|
| 기능 / Method / Endpoint | 지정한 도서 필드 일부 수정 / PATCH /books/{id} |
| Header | Content-Type: application/json. X-Book-Password 필수 |
| Path | id: String, 필수. 기존 ID 허용 |
| Query | 없음 |
| Request | title/author/content/genre/coverImageUrl 중 수정할 필드만 전송 |
| Response | 수정된 BookResponse |
| Status | 200 / 검증 400 / 인증 실패 403(V1.0 규격) / 없음 404 / 500 |
| 권한 | 도서 비밀번호 또는 MASTER_PASSWORD 검증 필수 |
| 업무 규칙 | 요청 형식 확인 → 존재·권한 검증 → 포함 필드 변경 → 변경이 있으면 updatedAt 갱신. 표지 저장에 별도 엔드포인트 만들지 않음 |

| 수정 가능 필드 | JSON 타입 | 필수 여부 | 검증/명시적 null | 동작 |
|---|---|---|---|---|
| title | String | 선택 | 포함 시 공백 금지·최대 200, null 거부 | 미전송 유지, 명시값 반영 |
| author | String | 선택 | 포함 시 공백 금지·최대 100, null 거부 | 포함 시 반영 |
| content | String | 선택 | 포함 시 공백 금지, null 거부 | 미전송 유지, 명시값 반영 |
| genre | String/null | 선택 | 최대 50자·허용 분야, null/빈 문자열은 NULL 저장 | 포함 시 반영 |
| coverImageUrl | String/null | 선택 | Data URL/빈 문자열, null/빈 문자열은 NULL 저장 | 미전송 유지, 명시값 반영 |

```json
{
  "author": "수정 작가",
  "genre": "소설/시"
}
```

이 요청은 저자와 장르를 함께 변경한다.

```json
{
  "coverImageUrl": ""
}
```

빈 문자열은 표지를 NULL로 제거한다. 실제 AI 저장은 유효한 전체 Data URL을 보내며, title/author/content를 같이 요구하면 안 된다. 대용량 표지 JPA/API 왕복은 구현 인수 조건이다. id/passwordHash/isFavorite/createdAt/updatedAt은 이 PATCH의 수정 허용 목록에 넣지 않는다.

### BOOK-05 도서 삭제

| 항목 | 내용 |
|---|---|
| 기능 / Method / Endpoint | 도서 삭제 / DELETE /books/{id} |
| Header | X-Book-Password 필수. 본문 없으므로 Content-Type 필수 아님 |
| Path | id: String, 필수. 기존 ID 허용 |
| Query / Body | 없음 |
| Response | 없음 |
| Status | 204 / 인증 403(V1.0 규격) / 없음 404 / 내부 오류 500 |
| 검증 / 권한 | 도서 존재 및 도서 비밀번호/MASTER_PASSWORD 확인 |
| 업무 규칙 | 존재 확인 후 삭제. COMMENTS의 FK ON DELETE CASCADE로 함께 삭제 |

기존 React는 DELETE 성공 응답 본문을 파싱하지 않으므로 204 응답과 충돌하지 않는다. Node의 응답과 다르다는 이유로 JSON 성공 본문을 새로 요구하지 않는다.

## 6. 추가 기능 API

다음 추가 기능은 V1.0의 개발 범위다. 구현 완료 여부와 관계없이 아래 권한·상태 코드·응답을 준수한다. 공통 오류는 2절을 따른다.

### AUTH-BOOK-01 도서 비밀번호 확인

| 항목 | 규격 |
|---|---|
| Method / Endpoint | POST /books/{id}/verify |
| Header | Content-Type: application/json |
| Path / Query | id String 필수 / Query 없음 |
| Body | password String 필수. 비어 있지 않은 문자열, UTF-8 최대 1,024바이트 |
| Response / Status | 200 {verified:Boolean}, 성공은 true / 누락·형식 오류 400 / 비어 있지 않은 불일치 403 / 도서 없음 404 / 500 |
| 권한·업무 | 도서 bcrypt 또는 MASTER_PASSWORD 비교. NULL 해시는 마스터 경로만 가능. 확인 자체가 수정 토큰 발급은 아님 |

```json
{ "password": "<사용자가 입력한 도서 비밀번호>" }
```
```json
{ "verified": true }
```

예시의 꺾쇠 문자열은 실제 비밀번호가 아니라 입력 위치 설명이다.

### FAVORITE-01 즐겨찾기 전환

| 항목 | 규격 |
|---|---|
| Method / Endpoint | PATCH /books/{id}/favorite |
| Header / Body | 기존 호출은 본문·Content-Type 없음 |
| Path / Query | id String 필수 / Query 없음 |
| Response / Status | 200 BookResponse / 없음 404 / 500 |
| 권한·업무 | 공개 토글. 현재 상태를 반전, 서버 updatedAt 갱신, 동시 요청은 각각 한 번씩 원자적으로 반전. 재시도 시 두 번 토글될 수 있음 |
| 검증 | 도서 존재 검사. 전용 토글이며 일반 PATCH의 isFavorite 변경으로 대체하지 않음. 자동 재시도 금지 |

### COMMENT-01 댓글 목록

| 항목 | 규격 |
|---|---|
| Method / Endpoint | GET /books/{id}/comments |
| Header / Body / Query | Accept: application/json / 없음 / 없음 |
| Path | id String 필수 |
| Response / Status | 200 CommentResponse 배열, 없으면 [] / 도서 없음 404 / 500 |
| 권한·업무 | 공개 조회, 부모 도서 존재 확인, createdAt 오름차순, 동률이면 id 오름차순 |

### COMMENT-02 댓글 등록

| 항목 | 규격 |
|---|---|
| Method / Endpoint | POST /books/{id}/comments |
| Header | Content-Type: application/json |
| Path / Query | id String 필수 / 없음 |
| Body | content String 필수, trim 후 1~500자. author는 요청 필수 필드가 아님 |
| Response / Status | 201 CommentResponse / 내용 오류 400 / 도서 없음 404 / 500 |
| 권한·업무 | 공개 익명 작성. 서버가 UUID·익명 표시명·UTC createdAt·부모 관계를 부여 |

```json
{ "content": "잘 읽었습니다." }
```

### COMMENT-03 댓글 삭제

| 항목 | 규격 |
|---|---|
| Method / Endpoint | DELETE /books/{id}/comments/{commentId} |
| Header / Body / Query | Cookie 및 X-Admin-Request:1, credentials:include / 없음 / 없음 |
| Path | id String 필수, commentId String 필수 |
| Response / Status | 200 {message:String} / 세션 없음·만료 401 / 출처·CSRF 403 / 도서 또는 해당 댓글 없음 404 / 설정 부족 503 / 500 |
| 권한·업무 | 관리자 세션·허용 Origin·X-Admin-Request 검증 필수. 401 세션 없음/만료, 403 출처/CSRF 거절. 해당 도서의 댓글만 제거하고 부모·다른 댓글 유지 |

```json
{ "message": "댓글이 삭제되었습니다." }
```

### CommentResponse

| 필드 | 타입 | 필수/NULL | 설명 |
|---|---|---|---|
| id | String | 필수, non-null | UUID |
| author | String | 필수, non-null | 서버 표시명 '익명 사용자' |
| content | String | 필수, non-null | 최대 500자 |
| createdAt | String | 필수, non-null | UTC ISO 문자열, 소수초 6자리 Z |

bookId는 관계 저장에 필요하지만 기존 댓글 응답에는 없다. bookId를 응답에 추가하지 않는다.

```json
{
  "id": "22222222-2222-4222-8222-222222222222",
  "author": "익명 사용자",
  "content": "잘 읽었습니다.",
  "createdAt": "2026-12-04T05:00:00.123000Z"
}
```

### ADMIN-01 관리자 로그인

| 항목 | 규격 |
|---|---|
| Method / Endpoint | POST /admin/login |
| Header | JSON, X-Admin-Request: 1, 허용 Origin. frontend credentials: include |
| Path / Query | 없음 / 없음 |
| Body | password String 필수, 비어 있지 않음, UTF-8 최대 1024바이트 |
| Response / Status | 200 AdminSessionResponse + Set-Cookie / 형식 400 / 불일치 401 / 출처·CSRF 403 / 크기 413 / 시도 제한 429 / 미설정 503 |
| 권한·업무 | 별도 계정 테이블 없이 서버 MASTER_PASSWORD 비교. 4절 메모리 세션·서명 쿠키 발급. 로그인 전에 유효 세션은 불필요 |
| 제한 | IP당 15분 10회, 초과 Retry-After. 성공 후에도 제한 카운트를 초기화하지 않음 |

```json
{ "password": "<사용자가 입력한 마스터 비밀번호>" }
```
```json
{ "authenticated": true, "expiresAt": 1796364000000 }
```

expiresAt 숫자는 형식 설명용 예시다. 실제 쿠키·세션 ID·서명값은 예시에 넣지 않는다.

### ADMIN-02 관리자 세션 확인

| 항목 | 규격 |
|---|---|
| Method / Endpoint | GET /admin/session |
| Header | Cookie는 브라우저가 전송, frontend X-Admin-Request:1 및 credentials:include |
| Path / Query / Body | 모두 없음 |
| Response / Status | 200 AdminSessionResponse / 없음·만료 401 / 출처 403 / 설정 부족 503 |
| 권한·업무 | 서버 검증 세션 필수. 메모리 재시작·만료·로그아웃 후 재인증 |

### ADMIN-03 관리자 로그아웃

| 항목 | 규격 |
|---|---|
| Method / Endpoint | POST /admin/logout |
| Header | JSON, X-Admin-Request:1, 허용 Origin, credentials:include |
| Path / Query / Body | 없음 / 없음 / {} |
| Response / Status | 204 빈 본문 + 쿠키 만료 / 세션 없음·만료 401 / 출처·CSRF 403 / 설정 부족 503 |
| 권한·업무 | 유효 관리자 세션을 서버에서 폐기. frontend는 성공 또는 401이면 로컬 인증 상태 초기화 |

### AdminSessionResponse

| 필드 | 타입 | 필수 여부 | 설명 |
|---|---|---|---|
| authenticated | Boolean | 필수 | 성공 true. 미인증은 401 오류 |
| expiresAt | Number | 필수 | 서버 만료 시각의 epoch milliseconds. ISO 문자열 아님 |

### ADMIN-04 관리자 통계

| 항목 | 규격 |
|---|---|
| Method / Endpoint | GET /admin/stats |
| Header | Cookie 세션, frontend X-Admin-Request:1, credentials:include |
| Path / Body | 없음 / 없음 |
| Query | period String 선택(all 기본, 7, 30), category String 선택('' 기본=전체). category는 저장 필드 genre의 필터명 |
| Response / Status | 200 AdminStatsResponse / 필터 400 / 세션 401 / 출처 403 / 설정 503 |
| 권한·업무 | 관리자만 접근, 모든 수치는 선택 기간·분야 기준. 최근 기간은 한국 시간 오늘 포함 7/30일, 미래 시각 제외. 유효 등록일 불명 자료가 있다면 전체에 포함하되 요일/최근 기간에서 제외(정상 V1.0 데이터는 undated=0) |

| 응답 필드 | 타입 | 규칙 |
|---|---|---|
| total / withCover / withoutCover / favorites | Number(정수) | 필터된 전체/표지 보유/표지 없음/즐겨찾기 수 |
| categories | String[] | 17개 분야·실제 데이터 분야·미분류의 중복 제거 목록 |
| weekdays | {label:String,count:Number}[] | 일~토 7개, 한국 시간 요일 |
| undated | Number(정수) | 전체 선택 범위의 유효 등록일 없는 수 |
| byCategory | {label:String,count:Number}[] | 분야별 집계, 미분류 포함 |
| recentBooks | {id:String,title:String,author:String,category:String,createdAt:String/null}[] | 선택 범위 최근 최대 10개. category는 genre의 표시용 값. 날짜 불명 null |

모든 응답 필드는 필수다. 과거 데이터에 title/author 자체가 없을 때의 표시 처리는 목표 신규 필수값과 별도로 정제한다. 비밀번호 해시·이미지 원문·API Key는 통계 응답에 넣지 않는다. 표지 보유 수는 이미지 문자열 유무이며 AI 생성 출처를 별도 증명하지 않는다.

```json
{
  "total": 0,
  "withCover": 0,
  "withoutCover": 0,
  "favorites": 0,
  "categories": ["경제경영", "과학", "로맨스", "만화", "사회과학", "소설/시", "어린이", "에세이", "역사", "예술", "인문학", "자기계발", "종교", "청소년", "판타지", "잡지", "건강", "미분류"],
  "weekdays": [{"label":"일","count":0},{"label":"월","count":0},{"label":"화","count":0},{"label":"수","count":0},{"label":"목","count":0},{"label":"금","count":0},{"label":"토","count":0}],
  "undated": 0,
  "byCategory": [],
  "recentBooks": []
}
```

## 7. GENRE-01 AI 장르 자동 분류 — 등록 흐름 확장

| 항목 | 규격 |
|---|---|
| Method / Endpoint | **독립 경로 없음. POST /books의 내부 분류 흐름** |
| Header / Path / Query | JSON / 없음 / 없음 |
| Request | BOOK-03의 title/author/content와 선택 genre, 분류 필요 시 genreApiKey |
| Response | 별도 응답 없이 저장된 BookResponse.genre |
| Status | 등록 성공 201 / 분류 필요하지만 Key 없음 400 / 외부 응답·분류 결과 오류 502 / 시간 초과 504 / 기타 500 |
| 권한 | API Key는 사용자 요청에서 전달받아 일시 사용. 저장·응답·로그 금지 |
| 업무 규칙 | genre가 허용 17개 중 하나면 외부 호출 없이 사용. 그 외는 서버에서 제목/저자/내용으로 분류. 결과도 반드시 허용 목록 중 하나 |

허용 분야는 경제경영, 과학, 로맨스, 만화, 사회과학, 소설/시, 어린이, 에세이, 역사, 예술, 인문학, 자기계발, 종교, 청소년, 판타지, 잡지, 건강이다. 기존 분류 호출은 최대 30초이며 프롬프트용 잘라내기는 DB 입력 길이 검증이 아니다.

DB genre의 NULL 허용은 기존 데이터·PATCH 분류 제거를 위한 것이다. 신규 POST에서는 허용된 분야를 지정하거나 자동 분류에 성공해야 하며 실패 시 도서를 저장하지 않는다. PATCH는 분류를 재호출하지 않는다. /genres/classify 같은 별도 경로는 V1.0에 없다.

## 8. AI 표지 생성·저장 흐름

기존 React는 사용자 입력 API Key로 외부 이미지 생성 API를 직접 호출하고 b64_json을 Data URL로 변환한다. 자체 Spring 이미지 생성 엔드포인트는 현재 없으며 V1.0에 추가하지 않는다. 표지 저장은 BOOK-04의 coverImageUrl만 전송하는 PATCH를 재사용한다. 생성 후보 이력 테이블이나 API Key 저장 기능을 추가하지 않는다.

교안에서 Backend가 이미지 생성 Key를 다루지 않는다는 설명과, 기존 분야 분류 확장에서 서버가 Key를 일시 사용하는 흐름은 구분한다. 두 AI 기능의 요청 경로·실패·비용을 혼동하지 않는다.

## 9. 개발 인수 조건 및 버전 관리

- BOOK-01~05 성공/실패 HTTP·일반 조회 공개·변경 비밀번호·해시 응답 제외를 확인한다. POST/PATCH 검증 실패는 400, 없는 도서는 404다.
- PATCH는 5필드·미전송/null/빈 문자열/빈 객체·동일 값·변경 시각 규칙을 검증한다. 큰 표지 단독 PATCH에 title/author/content를 요구하지 않는다.
- 회원 없이 익명 댓글 등록·조회, 관리자만 댓글 삭제, 다른 도서의 댓글 삭제 거절, 부모 삭제 시 FK 종속 삭제를 검증한다.
- 관리자 로그인·세션·만료·로그아웃·재시작 무효화·비허용 출처·CSRF·로그인 제한·설정 미비·쿠키 Path=/를 검증한다.
- 등록 시 장르 지정/자동 분류·Key 누락·외부 오류/시간 초과·저장 원자성, 최대 기존 표지의 JPA/API 왕복과 React 표시를 검증한다. 실제 유료 호출 여부를 분리 기록한다.
- 일반 목록은 createdAt 내림차순, 동률이면 id 오름차순이다. 서버 검색/필터/페이지 쿼리는 없고 클라이언트에서 처리한다. 통계 categories는 기간·분야 필터와 무관하게 전체 데이터의 선택지를 반환한다. 고정 17개 순서 후 추가 기존 장르는 한국어 이름순, 미분류는 마지막이다. byCategory는 필터된 데이터에 존재하는 분야만 count 내림차순·동률이면 한국어 label 오름차순으로 반환한다. recentBooks는 필터된 데이터를 createdAt 내림차순/id 오름차순으로 최대 10개 반환하며 날짜 불명은 마지막에 배치한다. 기간 all에는 날짜 불명·미래 도서를 포함하고 최근 7/30일은 KST 오늘 포함 시작일 00:00 이상, 현재 시각 이하로 제한한다. 알려지지 않은 category 문자열은 빈 집계이며 400이 아니다.
- 현재 구현 차이는 [README의 구현 차이](../README.md#13-최종-테스트-및-검증-결과), 실제 구현·테스트 결과는 [README](../README.md)에 관리한다. 설계 변경 시 V1.1 등 버전과 본문을 함께 갱신하고 영향을 받는 ERD·프론트·백엔드 담당자에게 변경 범위를 공유한다.
