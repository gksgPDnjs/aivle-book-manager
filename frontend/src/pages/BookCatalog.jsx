import { useEffect, useState } from "react";
import BookCard from "../components/common/BookCard";
import BookCover from "../components/common/BookCover";
import { GENRES } from "../genres";

const dateFormat = new Intl.DateTimeFormat("ko-KR", {
  year: "numeric",
  month: "2-digit",
  day: "2-digit",
});

// 한 페이지에 보여줄 도서 수
const PAGE_SIZE = 10;

// 검색어 입력 후 서버에 요청하기까지 기다리는 시간(ms). 글자마다 요청하지 않도록
const SEARCH_DELAY = 300;

// 화면의 필터 이름 → 서버 filter 값
const COVER_FILTERS = [
  { label: "전체", value: "all", countKey: "all" },
  { label: "표지 있음", value: "withCover", countKey: "withCover" },
  { label: "표지 없음", value: "withoutCover", countKey: "withoutCover" },
  { label: "즐겨찾기", value: "favorite", countKey: "favorite" },
];

const EMPTY_RESULT = {
  content: [],
  totalElements: 0,
  totalPages: 1,
  counts: { all: 0, withCover: 0, withoutCover: 0, favorite: 0 },
};

function BookCatalog({
  apiUrl,
  reloadKey,
  onOpen,
  onCreate,
  onToggleFavorite,
}) {
  const [query, setQuery] = useState("");
  const [keyword, setKeyword] = useState(""); // 실제로 서버에 보내는 검색어 (query 를 SEARCH_DELAY 만큼 늦춰서 반영)
  const [filter, setFilter] = useState("all");
  const [sort, setSort] = useState("latest");
  const [genreFilter, setGenreFilter] = useState("all");
  const [previewId, setPreviewId] = useState(null);
  const [page, setPage] = useState(1); // 화면은 1부터, 서버는 0부터
  const [result, setResult] = useState(EMPTY_RESULT);
  const [status, setStatus] = useState("loading");
  const [retryKey, setRetryKey] = useState(0);

  // 검색어 디바운스
  useEffect(() => {
    const timer = setTimeout(() => {
      setKeyword(query.trim());
      setPage(1);
    }, SEARCH_DELAY);
    return () => clearTimeout(timer);
  }, [query]);

  // 서버에서 현재 조건의 한 페이지만 받아오기 (GET /books/search)
  useEffect(() => {
    const controller = new AbortController();

    const params = new URLSearchParams({
      filter,
      sort,
      page: String(page - 1),
      size: String(PAGE_SIZE),
    });
    if (keyword) params.set("keyword", keyword);
    if (genreFilter !== "all") params.set("genre", genreFilter);

    const fetchPage = async () => {
      try {
        const response = await fetch(`${apiUrl}/search?${params}`, {
          signal: controller.signal,
        });

        if (!response.ok) {
          throw new Error("도서 목록을 불러오지 못했습니다.");
        }

        const data = await response.json();

        // 삭제 등으로 마지막 페이지가 비면 실제 마지막 페이지로 이동
        if (data.content.length === 0 && page > 1 && data.totalElements > 0) {
          setPage(data.totalPages);
          return;
        }

        setResult(data);
        setStatus("ready");
      } catch (error) {
        if (controller.signal.aborted) return;

        console.error("도서 목록 조회 오류:", error);
        setStatus("error");
      }
    };

    fetchPage();

    return () => controller.abort();
  }, [apiUrl, keyword, filter, genreFilter, sort, page, reloadKey, retryKey]);

  const pageBooks = result.content;
  const totalPages = result.totalPages;
  const currentPage = Math.min(page, totalPages);

  const coverFilters = COVER_FILTERS.map((item) => ({
    ...item,
    count: result.counts[item.countKey],
  }));

  const selected =
    pageBooks.find((book) => book.id === previewId) ??
    pageBooks[0];

  return (
    <>
      <div className="page-header catalog-heading">
        <h1>도서 목록</h1>

        <button
          type="button"
          className="btn btn-primary"
          onClick={onCreate}
        >
          <span aria-hidden="true">＋</span>
          도서 등록
        </button>
      </div>

      <div className="catalog-layout">
        <section
          className="catalog-panel"
          aria-label="도서 검색 및 목록"
        >
          <div
            className="catalog-filters"
            aria-label="도서 필터"
            role="group"
          >
            {coverFilters.map(({ label, value, count }) => (
              <button
                type="button"
                key={value}
                aria-pressed={filter === value}
                onClick={() => { setFilter(value); setPage(1); }}
              >
                {label}
                {status === "ready" && <span>{count}</span>}
              </button>
            ))}
          </div>

          <div className="catalog-tools">
            <label className="search-field">
              <i aria-hidden="true" />

              <input
                type="search"
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                aria-label="제목 또는 저자 검색"
                placeholder="제목 또는 저자 검색"
              />
            </label>

            <select
              aria-label="도서 분야 필터"
              value={genreFilter}
              onChange={(e) => { setGenreFilter(e.target.value); setPage(1); }}
            >
              <option value="all">전체 분야</option>
              {GENRES.map((genre) => (
                <option key={genre} value={genre}>{genre}</option>
              ))}
            </select>

            <select
              aria-label="도서 정렬"
              value={sort}
              onChange={(e) => { setSort(e.target.value); setPage(1); }}
            >
              <option value="latest">최근 등록순</option>
              <option value="title">제목순</option>
            </select>
          </div>

          {status === "ready" && pageBooks.length > 0 ? (
            <table className="catalog-table">
              <thead>
                <tr>
                  <th scope="col">도서명</th>
                  <th scope="col">저자</th>
                  <th scope="col">분야</th>
                  <th scope="col">등록일</th>
                  <th scope="col">즐겨찾기</th>
                </tr>
              </thead>

              <tbody>
                {pageBooks.map((book) => {
                  const created = Date.parse(book.createdAt);
                  const isFavorite = Boolean(book.isFavorite);

                  return (
                    <tr
                      key={book.id}
                      className={
                        book.id === selected?.id
                          ? "is-selected"
                          : undefined
                      }
                    >
                      <td>
                        <button
                          className="row-book"
                          type="button"
                          onClick={() => setPreviewId(book.id)}
                          aria-label={book.title + " 미리보기"}
                          aria-pressed={book.id === selected?.id}
                        >
                          <BookCover book={book} miniature />
                          <strong>{book.title}</strong>
                        </button>
                      </td>

                      <td>{book.author || "—"}</td>

                      <td>
                        <span className={`genre-badge${book.genre ? "" : " genre-badge-empty"}`}>
                          {book.genre || "미분류"}
                        </span>
                      </td>

                      <td>
                        {Number.isFinite(created)
                          ? dateFormat.format(created)
                          : "—"}
                      </td>

                      <td>
                        <button
                          type="button"
                          className="favorite-btn"
                          aria-label={
                            `${book.title} 즐겨찾기 ` +
                            (isFavorite ? "해제" : "등록")
                          }
                          aria-pressed={isFavorite}
                          title={
                            isFavorite
                              ? "즐겨찾기 해제"
                              : "즐겨찾기 등록"
                          }
                          onClick={(e) => {
                            e.stopPropagation();

                            console.log(
                              "즐겨찾기 버튼 클릭:",
                              book.title,
                              book.id
                            );

                            if (typeof onToggleFavorite === "function") {
                              onToggleFavorite(book);
                            } else {
                              console.error(
                                "onToggleFavorite 함수가 전달되지 않았습니다."
                              );
                            }
                          }}
                          style={{
                            position: "relative",
                            zIndex: 10,
                            pointerEvents: "auto",
                            background: "transparent",
                            border: "none",
                            cursor: "pointer",
                            fontSize: "24px",
                            color: isFavorite
                              ? "#f5b301"
                              : "#9ca3af",
                            padding: "8px 12px",
                          }}
                        >
                          {isFavorite ? "★" : "☆"}
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          ) : (
            <div className="catalog-feedback" role="status">
              {status === "error" ? (
                <>
                  <p>도서 목록을 불러오지 못했어요.</p>
                  <button
                    type="button"
                    className="detail-link"
                    onClick={() => {
                      setStatus("loading");
                      setRetryKey((key) => key + 1);
                    }}
                  >
                    다시 시도
                  </button>
                </>
              ) : status === "loading" ? (
                <p>도서를 불러오는 중…</p>
              ) : (
                <p>
                  {result.counts.all
                    ? "조건에 맞는 도서가 없어요."
                    : "첫 번째 도서를 등록해 주세요."}
                </p>
              )}
            </div>
          )}

          {status === "ready" && totalPages > 1 && (
            <nav className="pagination" aria-label="도서 목록 페이지">
              <button
                type="button"
                onClick={() => setPage(currentPage - 1)}
                disabled={currentPage === 1}
              >
                이전
              </button>

              {Array.from({ length: totalPages }, (_, i) => i + 1).map((num) => (
                <button
                  type="button"
                  key={num}
                  onClick={() => setPage(num)}
                  aria-current={num === currentPage ? "page" : undefined}
                >
                  {num}
                </button>
              ))}

              <button
                type="button"
                onClick={() => setPage(currentPage + 1)}
                disabled={currentPage === totalPages}
              >
                다음
              </button>
            </nav>
          )}

          {status === "ready" && (
            <p className="catalog-total" aria-live="polite">
              전체 {result.counts.all}권 중 {result.totalElements}권 · {currentPage}/{totalPages} 페이지
            </p>
          )}
        </section>

        {selected && status === "ready" && (
          <BookCard
            book={selected}
            onClick={() => onOpen(selected)}
          />
        )}
      </div>
    </>
  );
}

export default BookCatalog;
