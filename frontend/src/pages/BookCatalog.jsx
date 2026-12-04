
import { useState } from "react";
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

function BookCatalog({
  books,
  status,
  onRetry,
  onOpen,
  onCreate,
  onToggleFavorite,
}) {
  const [query, setQuery] = useState("");
  const [filter, setFilter] = useState("전체");
  const [sort, setSort] = useState("latest");
  const [genreFilter, setGenreFilter] = useState("all");
  const [previewId, setPreviewId] = useState(null);
  const [page, setPage] = useState(1);

  const withCoverCount = books.filter(
    (book) => book.coverImageUrl
  ).length;

  const favoriteCount = books.filter(
    (book) => Boolean(book.isFavorite)
  ).length;

  const coverFilters = [
    { label: "전체", count: books.length },
    { label: "표지 있음", count: withCoverCount },
    { label: "표지 없음", count: books.length - withCoverCount },
    { label: "즐겨찾기", count: favoriteCount },
  ];

  const term = query.trim().toLocaleLowerCase();

  const visible = books
    .filter((book) => {
      let matchesFilter = true;

      if (filter === "표지 있음") {
        matchesFilter = Boolean(book.coverImageUrl);
      } else if (filter === "표지 없음") {
        matchesFilter = !book.coverImageUrl;
      } else if (filter === "즐겨찾기") {
        matchesFilter = Boolean(book.isFavorite);
      }

      const matchesSearch = [book.title, book.author].some(
        (value) =>
          String(value ?? "")
            .toLocaleLowerCase()
            .includes(term)
      );

      const matchesGenre = genreFilter === "all" || book.genre === genreFilter;
      return matchesFilter && matchesSearch && matchesGenre;
    })
    .sort((a, b) => {
      if (sort === "title") {
        return (a.title ?? "").localeCompare(
          b.title ?? "",
          "ko"
        );
      }

      return (
        (Date.parse(b.createdAt) || 0) -
        (Date.parse(a.createdAt) || 0)
      );
    });

  // 페이지네이션: 필터·정렬된 목록(visible)을 PAGE_SIZE개씩 자르기
  const totalPages = Math.max(1, Math.ceil(visible.length / PAGE_SIZE));
  const currentPage = Math.min(page, totalPages); // 삭제 등으로 페이지가 줄어도 범위 유지
  const pageBooks = visible.slice(
    (currentPage - 1) * PAGE_SIZE,
    currentPage * PAGE_SIZE
  );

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
            {coverFilters.map(({ label, count }) => (
              <button
                type="button"
                key={label}
                aria-pressed={filter === label}
                onClick={() => { setFilter(label); setPage(1); }}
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
                onChange={(e) => { setQuery(e.target.value); setPage(1); }}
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

          {status === "ready" && visible.length > 0 ? (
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
                    onClick={onRetry}
                  >
                    다시 시도
                  </button>
                </>
              ) : status === "loading" ? (
                <p>도서를 불러오는 중…</p>
              ) : (
                <p>
                  {books.length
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
              전체 {books.length}권 중 {visible.length}권 · {currentPage}/{totalPages} 페이지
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
