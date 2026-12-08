# 구현 캡처 및 검증 자료


## 자료 범위와 공개 기준

| 분류 | 자료 위치 |
|---|---|
| 기본 기능 | 기존 C/U/D/S 및 예외 E 증빙 |
| 사용자 편의 기능 | 기존 즐겨찾기 F + 아래 검색·필터·정렬·페이지 증빙 |
| AI 기능 | 기존 표지 선택·저장/분류 B/C 증빙 |
| 인증 및 관리자 | 기존 인증·댓글·관리자 A/S 증빙, 추가 삭제 보고의 한계는 아래 기록 |
| 백엔드 안정성 | 아래 Repository 실행·FK/CASCADE·롤백 구분 |


## 초기 CRUD 캡처 목록

| ID | 로컬 보존 원본 | 유형 / 공개 이미지 | 화면에서 확인한 내용 | 확인할 수 없는 내용 |
|---|---|---|---|---|
| C01 | `Create/image.png` | 등록·AI 표지 선택 · [01-book-form-and-ai-selection.png](registration/01-book-form-and-ai-selection.png) | 도서 정보 입력, 장르 미입력, 표지 후보 3장과 첫 표지 선택. API Key는 원본부터 점으로 가려짐 | 비밀번호 입력·실제 이미지 생성 요청 상세는 보이지 않음 |
| C02 | `Create/image (1).png` | 등록 후 목록·장르 결과 · [01-created-book-list.png](catalog/01-created-book-list.png) | 가호 1권, 선택 표지, 소설/시 표시, 우측 도서 요약 | 별도 상세 페이지·GET 요청 URL/Method는 보이지 않음 |
| C03 | `Create/image (2).png` | 브라우저 Network · [01-create-response-statuses.png](network/01-create-response-statuses.png) | books 200, generations 200, books 201 및 호출 위치 표시 | Method·전체 URL·본문 미표시. POST 성공을 직접 실측한 자료로 단정하지 않음 |
| C04 | `Create/image (3).png` | H2 등록 결과 · [01-created-book-row.png](database/01-created-book-row.png) | jdbc:h2:mem:bookdb, SELECT * FROM BOOKS, UUID 형태 ID와 저자·본문 1행 | 오른쪽 컬럼이 잘려 표지 원문·문자 수·해시 값은 보이지 않음 |
| C05 | `Create/image (4).png` | 등록 응답 일부 · [01-created-book-timestamps.png](responses/01-created-book-timestamps.png) | genre=소설/시, isFavorite=false, createdAt=updatedAt인 UTC 6자리 Z 시각 | 응답 URL·Method·상태·서버 시계 비교 미표시. 서버 생성 여부를 독립 입증하지 않음 |
| U01 | `Update/image.png` | 제목 수정 화면 · [01-title-edit-form.png](editing/01-title-edit-form.png) | 가호 - 수정 테스트 입력, 기존 표지 유지, 소설/시 표시 | 수정 전 verify 요청·비밀번호 입력·저장 응답 상태는 보이지 않음 |
| U02 | `Update/image (1).png` | 수정 후 목록 · [02-updated-book-list.png](catalog/02-updated-book-list.png) | 변경 제목 가호 - 수정 테스트와 기존 표지·장르 반영 | 수정 뒤 DB 행 및 시각 변경은 보이지 않음 |
| U03 | `Update/image (2).png` | 수정 결과 JSON 일부 · [02-updated-book-response-fragment.png](responses/02-updated-book-response-fragment.png) | 등록 H2 화면과 같은 UUID, 변경 제목·저자·본문 표시 | 도구·Method·URL·상태가 잘려 Postman PATCH 응답으로 단정하지 않음 |
| D01 | `Delete/image.png` | 삭제 후 목록 · [01-empty-book-list.png](removal/01-empty-book-list.png) | 전체·표지 있음·표지 없음·즐겨찾기 0, 빈 목록 표시 | 삭제 비밀번호·DELETE 요청 및 204 응답은 보이지 않음 |
| D02 | `Delete/image (1).png` | H2 삭제 결과 · [02-empty-books-table.png](database/02-empty-books-table.png) | SELECT * FROM BOOKS 결과 no rows. PASSWORD_HASH는 컬럼명만 표시 | 해시 값·삭제 요청·FK 종속 삭제 결과는 없음 |
| D03 | `Delete/image (2).png` | Postman 형식 조회 응답 · [03-empty-array-200.png](responses/03-empty-array-200.png) | 200 OK 및 JSON 빈 배열 [] | Method·요청 URL 미표시. GET /books 및 DELETE 테스트를 직접 입증하지 않음 |

## 기능별 검증 판단 — 초기 자료와 추가 증빙 구분

| 기능 | 캡처 판단 | 근거와 한계 |
|---|---|---|
| 등록 | 입력→목록·H2 저장 시나리오 확인 | C01~C04. Network 201은 보이지만 Method는 없음 |
| 목록/조회 | 목록·요약·JSON 결과 일부 확인 | C02/U02/U03/D03. 독립 상세 페이지 및 GET /books 전체 요청은 추가 필요 |
| 수정 | 정상 수정 및 잘못된 비밀번호 거절 확인 | U01~U03, 추가 S02/S03에 인증/수정 200·DB 제목/시각, E05/E08/E09에 거절/유지 |
| 삭제 | 정상 삭제 및 잘못된 비밀번호 거절 확인 | D01~D03, 추가 S04/S05/S06에 입력·204·GET, E06/E08/E09에 거절/유지 |
| AI 표지 | 후보·선택·표시 및 추가 DB 저장 증빙 | C01/C02/U01, 추가 B01에 Data URL·3,169,942자 표시. 최대 용량은 미검증 |
| 장르 자동 분류 | 장르 미입력 화면과 소설/시 결과 확인 | C01/C02/C05. 분류 시나리오 결과이며 외부 AI 요청·응답/예외 처리 전체 검증은 아님 |
| UUID | 동일한 UUID 형태 식별자 확인 | C04/U03. 생성 전략 및 기존 ID 이관 테스트를 대체하지 않음 |
| bcrypt·비밀번호 인증 | 해시 저장 형식 확인, 전체 인증 검증 별도 | B01/F03 원본에서 bcrypt 형식/cost 12 확인 후 값 마스킹. 전체 인증·권한 보안 시험 통과를 뜻하지 않음 |
| 시각 | 생성 시각 유지·수정 시각 갱신 확인 | C05/B01과 S03, F04 비교. 서버 시계 원천 및 모든 기능의 갱신 계약은 별도 |
| 약 316만자 표지 저장 | 추가 H2 증빙 확인 | B01에 Data URL과 3,169,942 characters 표시. 최대 허용량 검증과 구분 |
| 즐겨찾기 | 구현·기본 통합 검증 완료 | 별표·favorite 200·DB FALSE→TRUE·응답 true·updatedAt 갱신 확인. 동시성 등 심화 검증은 별도 |
| 댓글 조회·등록 / 관리자 통계 | 기존 추가 증빙 확인 | 아래 2일차 오후 자료 참조. 관리자 댓글 삭제는 추가 DB 감소/팀원 보고만 확인, 권한·로그아웃은 미검증 |

## 추가로 필요한 캡처

- 등록·조회·수정·삭제 요청의 전체 URL·Method·Status 응답. Postman GET과 POST/PATCH/DELETE 검증을 각각 구분한다.
- verify 200은 S02, 잘못된 수정·삭제 비밀번호 거절은 E05/E06에 보충. verified:true 응답 본문·기타 인증 경계는 추가 필요.
- 삭제 비밀번호 UI·204·GET 요청은 S04~S06에 보충. 기존 D01~D03 사후 결과와 함께 확인.
- 수정 후 TITLE/CREATED_AT/UPDATED_AT은 S03에 보충. 기존 등록 시각과 비교 확인.
- 독립 상세 화면, 즐겨찾기 동시성·재시도·실패, 댓글의 추가 경계값·관리자 삭제·FK/CASCADE, 관리자 로그아웃·세션 만료·CSRF·CORS·기간 경계·AI 오류/타임아웃 및 최신 자동화 결과.

## 2일차 오후 추가 통합 테스트


| ID | ZIP 원본 이름 | 유형 / 공개 이미지 | 캡처로 확인한 내용 | 판단 한계 |
|---|---|---|---|---|
| F01 | `image 17.png` | 즐겨찾기 화면 · [01-active-star.png](favorite/01-active-star.png) | 별표 활성화, 즐겨찾기 도서 1권 | 다중 사용자·동시 토글 검증 아님 |
| F02 | `image 18.png` | 즐겨찾기 Network · [02-favorite-status.png](network/02-favorite-status.png) | favorite 상태 200 | Method·전체 URL은 미표시; PATCH 경로는 팀원 보고 |
| F03 | `image 19.png` | 즐겨찾기 H2 · [03-favorite-true-redacted.png](database/03-favorite-true-redacted.png) | IS_FAVORITE TRUE, UPDATED_AT 05:50:14.727342+00 | PASSWORD_HASH 값만 마스킹. ID는 이 조각에 없음 |
| F04 | `image 20.png` | 즐겨찾기 Postman 응답 일부 · [04-favorite-state-and-timestamps.png](responses/04-favorite-state-and-timestamps.png) | isFavorite true, createdAt 05:36:21.941546Z, updatedAt 05:50:14.727342Z | 도구·Method·상태가 잘린 조각; Postman 출처는 팀원 보고 |
| A01 | `image 27.png` | 관리자 대시보드 · [01-statistics-dashboard.png](admin/01-statistics-dashboard.png) | 전체 도서 1·표지 1·표지 없음 0·즐겨찾기 1, 분야/요일 분포·최근 도서 | 표시된 단일 스냅샷; 기간 경계·전체 집계 정확성·로그아웃 미검증 |
| A02 | `image 28.png` | 관리자 Network · [03-admin-statuses.png](network/03-admin-statuses.png) | stats?period=all&category= 및 session 200 | 로그인 요청·쿠키 속성·만료·CSRF·로그아웃은 없음 |
| CM01 | `image 29.png` | 댓글 화면 · [01-three-anonymous-comments.png](comments/01-three-anonymous-comments.png) | 댓글 3개, 익명 사용자, 내용·작성 시각 | 삭제 버튼은 보이지만 관리자 권한·삭제 성공 검증은 아님 |
| CM02 | `image 30.png` | 댓글 Network · [04-comment-statuses.png](network/04-comment-statuses.png) | comments 200 및 201 | GET/POST는 팀원 보고; 캡처 Method 컬럼 없음 |
| CM03 | `image 31.png` | 댓글 H2 · [04-three-comments.png](database/04-three-comments.png) | COMMENTS 3행, 동일 BOOK_ID, 익명 사용자·내용·시각 | 부모 ID 연결 데이터 확인이며 FK DDL·CASCADE 검증은 아님 |
| CM04 | `image 32.png` | 댓글 Postman 요청 · [05-comments-get-request.png](responses/05-comments-get-request.png) | GET·localhost:8080/books/도서ID/commen… 표시 | URL 끝부분이 잘렸고 이 이미지 자체의 응답 상태는 없음 |
| CM05 | `image 33.png` | 댓글 Postman 응답 · [06-three-comments-array.png](responses/06-three-comments-array.png) | 댓글 배열 3개와 id/author/content/createdAt. H2와 댓글 ID 일치 | 별도 응답 조각으로 HTTP 상태는 미표시 |
| B01 | `image 7.png` | 등록 H2 보충 자료 · [05-created-book-image-metadata-redacted.png](database/05-created-book-image-metadata-redacted.png) | IS_FAVORITE FALSE, Data URL 형식, 3169942 characters, 생성/수정 시각 동일 | PASSWORD_HASH 값만 마스킹. 최대 허용량 테스트 아님 |

### 검증 결과와 남은 범위

- 즐겨찾기: F01의 활성 별표·1권, F02의 200, B01의 FALSE와 F03의 TRUE, F04의 isFavorite:true를 확인했다. B01/F04의 createdAt은 05:36:21.941546Z로 같고 F04 updatedAt은 05:50:14.727342Z로 이후 시각이다. 
- 댓글: CM01의 익명 댓글 3개, CM02의 200/201, CM03의 COMMENTS 3행과 동일 BOOK_ID를 확인했다. CM04의 GET 대상 도서 ID와 CM03 BOOK_ID가 대응하고 CM05의 댓글 ID·내용·시각도 DB 결과에 대응한다. 
- 관리자: A01은 전체 도서 1·표지 보유 1·표지 없음 0·즐겨찾기 1, 소설/시 분포, 요일별 집계, 최근 등록 도서와 로그아웃 버튼을 보여준다. A02에는 stats와 session 200이 보인다.
- 보충 H2 B01은 data:image/png;base64 접두부와 3,169,942자(316만자대) 표시를 보여준다. 실제 저장된 표지 한 건의 크기 증빙이며 최대 허용량·부하·전송 한도 테스트가 아니다. bcrypt 저장 형식 확인과 전체 인증 보안 검증도 구분한다.
- 댓글의 부모 ID, 즐겨찾기의 수정 제목, 관리자 최근 도서와 시각이 서로 달라 전체 자료를 동일 도서·한 번의 연속 E2E로 합치지 않는다.


## 3일차 오전 보충 검증 — 2026-12-08

출처는 새 ZIP의 「3일차 - 오전(예외처리 테스트)」와 함께 제공된 「2일차 - 오후 테스트」다. 아래 완료 표시는 통합 테스트 보고와 캡처를 검토한 범위다. 

### 완료 상태

| 항목 | 상태 | 근거 |
|---|---|---|
| 즐겨찾기 | 구현·기본 통합 검증 완료 | F01~F04/B01의 별표·200·DB FALSE→TRUE·응답 true·시각 갱신. 새 ZIP의 해당 4장은 이전 원본과 바이트가 같아 재사용 |
| React 필수 입력 | 제공 시나리오 검증 완료 | E01의 안내창. 서버 요청 전 차단은 보고, 서버 400 검증과 구분 |
| 없는 도서 조회 | 제공 시나리오 검증 완료 | E02의 GET·404·message |
| 제목 공백 등록 | 제공 시나리오 검증 완료 | E03의 POST·400·errors.title |
| 틀린 비밀번호 수정 | 제공 시나리오 검증 완료 | E04/E05의 헤더 설정·PATCH 403, E08/E09의 기존 데이터 |
| 틀린 비밀번호 삭제 | 제공 시나리오 검증 완료 | E04/E06의 DELETE 403, E08/E09의 도서 유지 |
| 빈 댓글 등록 | 제공 시나리오 검증 완료 | E07의 POST /comments·400·errors.content.  |


### 남은 검증과 알려진 문제

- 단수형 `/books/{id}/comment`를 잘못 호출했을 때 500이 발생했다는 이슈가 있다. 복수형 `/comments`의 빈 내용 400과 별개의 경로 오류이며, V1.0의 없는 경로 404 처리 과제로 남긴다.
- E03/E04/S03 공개 사본의 비밀번호·인증 헤더 값·해시 값만 기존 승인 방식의 불투명 픽셀 마스킹을 적용했다. 원본과 원문 보고서는 private-originals/day3-morning에 보존하고 Git에서 제외한다. 

## 사용자 편의 기능 — 3차 테스트

| ID | 공개 증빙 | 확인 내용 / 한계 |
|---|---|---|
| Q01 | [페이지 2](convenience/01-pagination-last-page.png) | 11권 중 마지막 1권·2/2 페이지. 첫 페이지 10권은 Q05/Q06에서 확인 |
| Q02 | [제목 검색](convenience/02-title-search.png) / [저자 검색](convenience/03-author-search.png) | 이기적/도킨스 각 1권. 검색 결과 0건 |
| Q03 | [분야 필터](convenience/04-genre-filter.png) | 소설/시 5권 |
| Q04 | [표지 없음](convenience/07-without-cover-filter.png) / [즐겨찾기 빈 목록](convenience/08-empty-favorites.png) | 전체 11·표지 있음 8·없음 3·즐겨찾기 0 표시 |
| Q05 | [제목순](convenience/05-title-order.png) | 제목순 첫 10권 및 다음 페이지 버튼 |
| Q06 | [최근 등록순](convenience/06-latest-order.png) | 제목순과 다른 배열·첫 페이지 10권 |
| Q07 | **대표:** [검색 + 분야](convenience/09-search-and-genre.png) | 악의 + 소설/시 복합 조건 2권·1/1 페이지 |
| Q08 | [보고된 페이지 응답 일부](convenience/10-reported-page-response-fragment.png) | page=0,size=10,totalElements=3,totalPages=1 및 counts=11/8/3/0. |


## 백엔드 안정성 — 테스트와 트랜잭션

| ID | 공개 증빙 | 확인 내용 / 한계 |
|---|---|---|
| T01 | **대표:** [Repository 실행 요약](stability/01-repository-tests-21-passed.png) | 2026-12-08 10:57 생성 화면: BookRepositoryTest 10 + CommentRepositoryTest 11 = 21개, 실패 0·스킵 0·100%, 38.652초 |
| T02 | [FK 삭제 규칙](stability/02-comment-fk-delete-cascade.png) | FK_COMMENTS_BOOK, DELETE_RULE=CASCADE, UPDATE_RULE=NO ACTION |
| T03 | [부모 삭제 전](stability/03-parent-and-comments-before-delete.png) → [삭제 후](stability/04-parent-and-comments-after-delete.png) | 동일 도서 ID의 BOOK_COUNT/COMMENT_COUNT 각각 1→0. 종속 삭제 |



## 기존 4차 화면 — 신규 Spring 검증 증거 아님

| 유형 | 기존 자료 |
|---|---|
| 도서 목록 | [01-book-catalog.png](01-book-catalog.png) |
| 도서 상세 | [02-book-detail.png](02-book-detail.png) |
| 도서 등록 | [03-book-create.png](03-book-create.png) |
| AI 표지 선택 | [04-ai-cover-selection.png](04-ai-cover-selection.png) |
| 도서 수정 | [05-book-edit.png](05-book-edit.png) |
| 관리자 인증 | [06-admin-login.png](06-admin-login.png) |
| 관리자 대시보드 | [07-admin-dashboard.png](07-admin-dashboard.png) |

