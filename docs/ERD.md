# 작가의 산책 ERD V1.0

> 공식 개발 설계 · 2026-12-04 · 구현 대조 기준: backend `3cef30a`.
> V1.0은 구현해야 할 데이터 구조를 정의한다. 미구현 여부는 설계 확정을 보류하는 사유가 아니다. 실제 구현·검증 상태는 [README](../README.md)와 [구현 차이](../README.md#13-최종-테스트-및-검증-결과)에서 관리한다.

## 1. 산출물 및 범위

| 산출물 | 내용 |
|---|---|
| [편집 원본](erd/library-erd.drawio) | Conceptual / Logical / Physical ERD 3페이지 |
| [개념적 ERD](erd/conceptual-erd.png) | 팀원 원본의 Chen 표기법 유지 |
| [논리적 ERD](erd/logical-erd.png) | PK·FK·필수 관계·Crow's Foot |
| [물리적 ERD](erd/physical-erd.png) | H2 자료형·길이·NULL·기본값·삭제 규칙 |

테이블은 BOOKS와 COMMENTS 두 개다. 관리자 계정·회원·장르·이미지 이력·통계 테이블은 만들지 않는다. 인증 세션은 서버 메모리에 두고, 집계는 기존 도서 데이터에서 계산한다. 도서 인증·즐겨찾기·익명 댓글·관리자·통계·장르 자동 분류를 유지한다.

## 2. 개념적 ERD

![개념적 ERD](erd/conceptual-erd.png)

BOOKS는 id, title, author, content, cover_image_url, genre, is_favorite, password_hash, created_at, updated_at의 10속성을 갖는다. COMMENTS는 id, author, content, created_at의 4속성을 갖는다. id는 밑줄로 표시한다. 사각형 엔티티·타원 속성·마름모 has 관계를 유지한다.

도서 한 권은 댓글 0개 이상을 갖고, 댓글 하나는 반드시 도서 한 권에 속한다. Chen 개념도에는 물리 FK인 book_id를 별도 속성으로 추가하지 않는다.

## 3. 논리적 ERD

![논리적 ERD](erd/logical-erd.png)

| 테이블 | PK | FK | 관계 |
|---|---|---|---|
| BOOKS | id | 없음 | 도서 1 : 댓글 0..N |
| COMMENTS | id | book_id → BOOKS.id | 모든 댓글은 부모 1개 필수 |

COMMENTS.book_id는 NOT NULL이며 **UNIQUE 제약조건 미적용**이다. 독립 id를 PK로 사용한다. 부모가 없는 댓글의 생성·이동을 허용하지 않는다. 도서 삭제 시 연결된 댓글은 같은 트랜잭션 안에서 모두 삭제하며 댓글 삭제는 도서에 영향을 주지 않는다.

Crow's Foot는 BOOKS 쪽 정확히 1(이중 막대), COMMENTS 쪽 0..N(원과 갈퀴)이다.

## 4. 물리적 ERD 및 테이블 명세

![물리적 ERD](erd/physical-erd.png)

### BOOKS

| DB 컬럼 | Java 속성 / 자료형 | H2 자료형 | NULL | DB 기본값 | 제약·생성 |
|---|---|---|---|---|---|
| id | id / String | VARCHAR(36) | 불가 | 없음 | PK, 신규 UUID |
| title | title / String | VARCHAR(200) | 불가 | 없음 | 공백만 있는 값 금지 |
| author | author / String | VARCHAR(100) | 불가 | 없음 | 공백만 있는 값 금지 |
| content | content / String | TEXT | 불가 | 없음 | 공백만 있는 값 금지 |
| cover_image_url | coverImageUrl / String | TEXT | 허용 | 없음 | Data URL 또는 HTTP(S) URL |
| genre | genre / String | VARCHAR(50) | 허용 | 없음 | NULL 표시명은 미분류 |
| is_favorite | isFavorite / Boolean | BOOLEAN | 불가 | FALSE | 생성 시 미입력은 false |
| password_hash | passwordHash / String | VARCHAR(255) | 허용 | 없음 | bcrypt, 응답 제외 |
| created_at | createdAt / OffsetDateTime | TIMESTAMP(6) WITH TIME ZONE | 불가 | 없음 | 서버 UTC, 생성 후 불변 |
| updated_at | updatedAt / OffsetDateTime | TIMESTAMP(6) WITH TIME ZONE | 불가 | 없음 | 도서 필드 변경 시 서버 UTC |

### COMMENTS

| DB 컬럼 | Java 속성 / 자료형 | H2 자료형 | NULL | DB 기본값 | 제약·생성 |
|---|---|---|---|---|---|
| id | id / String | VARCHAR(36) | 불가 | 없음 | PK, 신규 UUID |
| book_id | book / Book | VARCHAR(36) | 불가 | 없음 | FK fk_comments_book, UNIQUE 미적용 |
| author | author / String | VARCHAR(100) | 불가 | 없음 | 서버가 익명 사용자 지정 |
| content | content / String | VARCHAR(500) | 불가 | 없음 | trim 후 1~500자 |
| created_at | createdAt / OffsetDateTime | TIMESTAMP(6) WITH TIME ZONE | 불가 | 없음 | 서버 UTC |

FK는 `FOREIGN KEY (book_id) REFERENCES books(id) ON DELETE CASCADE`로 정의한다. DB의 FK 삭제 규칙을 종속 삭제의 기준으로 삼는다. API 권한·본문 제한은 [API V1.0](API.md)을 따른다. PK 이외의 UNIQUE 제약은 없다. 내용 공백·길이·비밀번호 정책은 요청/서비스 검증으로 강제한다.

## 5. JPA 매핑 및 저장 정책

### ID와 이관

- 일반 신규 도서·댓글은 String ID와 JPA `GenerationType.UUID`를 사용한다. DB UUID 전용 자료형이나 자동 증가 Long으로 바꾸지 않는다.
- Path ID는 1~36자의 String이며 UUID 파싱을 강제하지 않는다. 기존 7자 ID 19개를 그대로 보존한다.
- 기존 데이터 이전은 일반 POST와 분리한 1회성 적재로 수행한다. 명시적 기존 ID는 JPA 신규 UUID 생성 경로와 분리해 적재하고, PK가 이미 존재하면 덮어쓰지 않고 전체 적재를 실패시킨다. 자동 시작 시 반복 적재하지 않는다.
- 기존 데이터 이전 기능은 개발 대상이며, 이번 문서 작업에서는 데이터나 적재 코드를 변경하지 않는다.

### 기본값·날짜

- Boolean과 DB `NOT NULL DEFAULT FALSE`를 함께 사용한다. 생성 callback은 누락된 favorite를 false로 채운다. 명시적 API null은 400이다.
- DB 정밀도는 6으로 고정한다. Java는 OffsetDateTime, 저장·출력은 UTC, API는 소수초 6자리와 Z를 사용한다. 기존 밀리초 시점은 동일한 Instant로 보존한다.
- 일반 API의 createdAt/updatedAt은 서버가 생성한다. 프론트의 기존 전송값은 호환성을 위해 무시한다. 기존 데이터 적재만 원래 시각을 보존한다.
- 변경된 도서 필드가 있는 PATCH 및 즐겨찾기 토글은 updatedAt을 갱신한다. 동일 값의 PATCH는 변경이 없으면 시각을 유지한다. 댓글 생성·삭제는 부모 도서 updatedAt을 바꾸지 않는다.
- createdAt은 `updatable=false`다. 생성 callback은 적재용 기존 시각을 보존하고, 일반 API에서 서버 시각을 설정하는 책임은 요청/서비스 계층에 둔다.

### 대용량 문자열

본문과 표지는 `String` + `@Column(columnDefinition="TEXT")`로 매핑한다. CLOB와 @Lob로 혼용하지 않는다. 교안의 TEXT 예시와 현재 Book 매핑을 유지한다. API 본문 최대 1,000,000자, 표지 최대 10,485,760자, 전체 요청 최대 20MiB를 적용한다. TEXT 컬럼 자체를 짧은 VARCHAR로 축소하지 않는다.

### 관계

Comment.book은 `@ManyToOne(fetch=LAZY, optional=false)`와 `@JoinColumn(name="book_id", nullable=false, foreignKey=...)`로 매핑한다. Hibernate `@OnDelete(action=CASCADE)`로 FK의 ON DELETE CASCADE를 생성하고 실제 DDL을 검증한다. 댓글을 통한 부모 REMOVE cascade는 설정하지 않는다. 부모의 양방향 컬렉션은 필수로 두지 않으며 응답에 Entity 관계를 직접 직렬화하지 않는다. DB에서 종속 삭제된 댓글이 영속성 컨텍스트에 남아 재사용되지 않도록 삭제 트랜잭션 경계를 지킨다.

### 해시·권한

신규 도서는 비밀번호 필수, bcrypt cost 12로 저장한다. 이전 bcrypt 해시는 재해시 없이 보존하고 호환 비교한다. NULL은 기존 누락 데이터에만 허용하며 무인증 수정 허용을 뜻하지 않는다. NULL 해시 도서는 마스터 비밀번호로만 수정·삭제한다. 관리자 인증은 별도 테이블 없이 서버 MASTER_PASSWORD와 메모리 세션을 사용한다. 평문 비밀번호·API Key·세션 비밀값은 DB에 저장하지 않는다.

## 6. 기존 데이터 대응 및 이관 규칙

| 기존 JSON | DB 대응 | 처리 |
|---|---|---|
| books[].id | BOOKS.id | 기존 19개 ID 유지 |
| title/author/content | 동명 컬럼 | 원문 보존, 필수/길이 위반 시 자동 잘라내지 않고 적재 중단 |
| coverImageUrl | cover_image_url | 원문 전체 보존, 누락·빈 문자열은 NULL |
| genre | genre | 누락 13권은 NULL, 기존 비표준 분야도 50자 이내면 보존 |
| isFavorite | is_favorite | 누락 1권 false, 기존 Boolean 유지 |
| passwordHash | password_hash | 16건 해시 보존, 누락 3건 NULL |
| createdAt/updatedAt | created_at/updated_at | 원래 UTC 시점 유지, 누락·형식 오류는 적재 중단 |
| books[].comments[] | COMMENTS | 부모 ID 연결, 현재 분석 데이터 댓글 0개 |

이관 원문·해시·키는 로그에 남기지 않는다. H2는 `jdbc:h2:mem:bookdb`, `ddl-auto:update`를 유지한다. 재시작 시 소실되는 수업용 환경이며 파일 DB로 임의 전환하지 않는다. 적재와 영구 저장은 별개다.

## 7. 설계 근거 및 검수 기준

String/36은 기존 ID와 신규 UUID를 함께 수용한다. TEXT는 기존 최대 3,731,766자의 표지를 수용할 수 있는 방향이며, 기존 별도 H2 JDBC 원문 왕복 검사는 통과했다. TIMESTAMP(6)는 현재 Hibernate/H2 생성 DDL과 일치한다. 해시 255는 기존 bcrypt를 보존하며 다른 인증 정보를 응답으로 노출하지 않도록 한다.

최종 구현 인수 조건은 다음과 같다.

1. BOOKS 10컬럼·COMMENTS 5컬럼, 자료형·NULL·favorite 기본값·FK ON DELETE CASCADE의 실제 DDL 일치.
2. UUID 생성, 기존 ID 적재, 날짜 시점 보존, 잘못된 데이터의 원자적 실패 확인.
3. 실제 Repository로 최대 기존 표지를 saveAndFlush → clear → 재조회하여 길이·원문 일치 확인. 값 자체는 출력하지 않음.
4. HTTP POST/PATCH 대용량 왕복과 React 이미지 표시 확인. 별도 JDBC 검사와 구분.
5. 부모 삭제 시 댓글 전부 삭제, 댓글 삭제 시 부모 유지, 부모 없는 댓글 저장 실패 확인.

현재 검증 완료 범위와 미완료 항목은 [README](../README.md)에 기록한다. 설계 승인과 구현 검증 통과를 혼동하지 않는다.

## 8. 문서 및 Draw.io 관리

Draw.io 원본은 3페이지의 개별 엔티티·속성·컬럼·관계선을 편집할 수 있는 XML이다. PNG는 동일 XML 요소를 로컬 렌더링한 미리보기이며 Draw.io 네이티브 내보내기 결과로 표시하지 않는다. 앱 직접 열기·편집·내보내기 검증은 미완료다.

V1.0부터 구조와 관계만 다이어그램에 표시한다. 미구현·승인 대기 설명을 도형에 넣지 않는다. 설계 변경 시 본 문서·의사결정 문서·영향받는 Draw.io 페이지/PNG와 API 버전을 함께 갱신한다. 개인 PM 보고서는 저장소 외부에 유지한다.
