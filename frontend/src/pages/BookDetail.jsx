import { useState, useEffect } from "react";
import Button from "../components/common/Button";
import BookCover from "../components/common/BookCover";

const API_URL = `${
  import.meta.env.VITE_API_URL || "http://localhost:3000"
}/books`;

function BookDetail({
  book,
  onBack,
  onEdit,
  onDelete,
  onToggleFavorite,
}) {
  const [password, setPassword] = useState("");
  const [action, setAction] = useState(null);
  const [loading, setLoading] = useState(false);

  // 더보기 메뉴 상태
  const [menuOpen, setMenuOpen] = useState(false);

  // 즐겨찾기 요청 상태
  const [favoriteLoading, setFavoriteLoading] = useState(false);

  // 댓글 상태
  const [comment, setComment] = useState("");
  const [comments, setComments] = useState([]);
  const [commentSaving, setCommentSaving] = useState(false);
  const [commentError, setCommentError] = useState("");

  // 도서별 댓글 조회
  useEffect(() => {
    setComments([]);
    setComment("");
    setCommentError("");

    if (book?.id == null) return;

    const controller = new AbortController();

    const fetchComments = async () => {
      try {
        const response = await fetch(
          `${API_URL}/${book.id}/comments`,
          { signal: controller.signal }
        );

        if (!response.ok) {
          throw new Error("댓글 조회 실패");
        }

        const data = await response.json();
        setComments(data);
      } catch (error) {
        if (controller.signal.aborted) return;

        console.error("댓글 조회 오류:", error);
        setCommentError("댓글을 불러오지 못했습니다.");
      }
    };

    fetchComments();

    return () => controller.abort();
  }, [book?.id]);

  // 기존 코드 유지
  if (!book) {
    return <p>도서 정보가 없습니다.</p>;
  }

  // 도서 정보에 저장된 최종 수정일을 한국어 날짜로 표시
  const updatedDate = book.updatedAt ? new Date(book.updatedAt) : null;
  const hasUpdatedDate = updatedDate && !Number.isNaN(updatedDate.getTime());

  // 수정 또는 삭제 버튼 클릭
  const handleAction = (selectedAction) => {
    setPassword("");
    setAction(selectedAction);
    setMenuOpen(false);
  };

  // 비밀번호 입력창 닫기
  const handleCancel = () => {
    setPassword("");
    setAction(null);
  };

  // 비밀번호 확인 후 수정 또는 삭제
  const handleConfirm = async () => {
    if (loading) return;

    if (!password.trim()) {
      alert("비밀번호를 입력해 주세요.");
      return;
    }

    setLoading(true);

    try {
      let success = false;

      if (action === "edit") {
        const result = await onEdit(password);

        // App.jsx에서 인증 성공 시 수정 화면으로 이동
        success = result !== false;
      } else if (action === "delete") {
        // 삭제 성공 시 true, 취소 또는 실패 시 false
        success = await onDelete(password);
      }

      if (success) {
        handleCancel();
      }
    } catch (error) {
      console.error("도서 권한 확인 오류:", error);
    } finally {
      setLoading(false);
    }
  };

  // 즐겨찾기 등록 및 해제
  const handleFavorite = async () => {
    if (favoriteLoading) return;

    if (typeof onToggleFavorite !== "function") {
      alert("즐겨찾기 기능이 연결되지 않았습니다.");
      return;
    }

    setFavoriteLoading(true);

    try {
      await onToggleFavorite(book);
    } catch (error) {
      console.error("즐겨찾기 변경 오류:", error);
    } finally {
      setFavoriteLoading(false);
    }
  };

  // 댓글 등록 및 서버 저장
  const handleCommentSubmit = async () => {
    if (commentSaving) return;

    if (!comment.trim()) {
      alert("댓글 내용을 입력해 주세요.");
      return;
    }

    setCommentSaving(true);

    try {
      const response = await fetch(
        `${API_URL}/${book.id}/comments`,
        {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
          },
          body: JSON.stringify({
            content: comment.trim(),
          }),
        }
      );

      if (!response.ok) {
        console.log("요청 주소:", response.url);
        console.log("상태 코드:", response.status);
        console.log("서버 응답:", await response.text());

        throw new Error("댓글 등록에 실패했습니다.");
      }

      const savedComment = await response.json();

      setComments((prev) => [...prev, savedComment]);
      setComment("");
    } catch (error) {
      console.error("댓글 등록 오류:", error);
      alert(error.message);
    } finally {
      setCommentSaving(false);
    }
  };
    // 댓글 삭제
  const handleCommentDelete = async (commentId) => {
    if (!window.confirm("댓글을 삭제하시겠습니까?")) {
      return;
    }

    try {
      const response = await fetch(
        `${API_URL}/${book.id}/comments/${commentId}`,
        {
          method: "DELETE",
          // 댓글 삭제는 관리자 전용: 관리자 세션 쿠키 + 요청 헤더 전송
          credentials: "include",
          headers: { "X-Admin-Request": "1" },
        }
      );

      if (!response.ok) {
        throw new Error("댓글 삭제에 실패했습니다.");
      }

      // 삭제된 댓글을 화면에서 제거
      setComments((prev) =>
        prev.filter(
          (item) => String(item.id) !== String(commentId)
        )
      );
    } catch (error) {
      console.error("댓글 삭제 오류:", error);
      alert(error.message);
    }
  };

  return (
    <div className="book-detail">
      <div className="page-header">
        <h2>도서 상세 정보</h2>

        <Button variant="secondary" onClick={onBack}>
          목록으로
        </Button>
      </div>

      <div className="detail-container">

        {/* 도서 표지 */}
        <div className="detail-cover">
          <BookCover book={book} />

          {/* 즐겨찾기 하트 버튼 */}
          <button
            type="button"
            className={`detail-heart ${
              book.isFavorite ? "is-liked" : ""
            }`}
            onClick={handleFavorite}
            disabled={favoriteLoading}
            aria-label={
              book.isFavorite
                ? "즐겨찾기 해제"
                : "즐겨찾기 등록"
            }
            aria-pressed={Boolean(book.isFavorite)}
            title={
              book.isFavorite
                ? "즐겨찾기 해제"
                : "즐겨찾기 등록"
            }
          >
            <svg
              width="28"
              height="28"
              viewBox="0 0 24 24"
              fill={book.isFavorite ? "currentColor" : "none"}
              stroke="currentColor"
              strokeWidth="1.8"
              strokeLinecap="round"
              strokeLinejoin="round"
              aria-hidden="true"
            >
              <path d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78l1.06 1.06L12 21.23l7.78-7.78 1.06-1.06a5.5 5.5 0 0 0 0-7.78z" />
            </svg>
          </button>
        </div>

        {/* 도서 정보 */}
        <div className="detail-info">

          {/* 도서 상세 상단 오른쪽: 더보기 및 최종 수정일 */}
          <div className="detail-top-right">

            {/* 더보기 버튼 */}
            <div className="detail-more-wrapper">
              <button
                type="button"
                className="detail-more-button"
                onClick={() => setMenuOpen((prev) => !prev)}
                aria-label="더보기"
                aria-expanded={menuOpen}
              >
                ···
              </button>

              {/* 도서 수정 및 삭제 버튼 */}
              {menuOpen && (
                <div className="detail-more-menu">
                  <button
                    type="button"
                    onClick={() => handleAction("edit")}
                    disabled={loading}
                  >
                    수정
                  </button>

                  <button
                    type="button"
                    className="menu-delete"
                    onClick={() => handleAction("delete")}
                    disabled={loading}
                  >
                    삭제
                  </button>
                </div>
              )}
            </div>

            {/* 최종 수정일 */}
            {hasUpdatedDate && (
              <time dateTime={book.updatedAt}>
                수정일: {updatedDate.toLocaleDateString("ko-KR")}
              </time>
            )}
          </div>

          <h2>{book.title}</h2>

          <p>
            <strong>저자:</strong> {book.author}
          </p>

          <div className="detail-description">
            <h3>도서 내용</h3>

            <p>
              {book.content || "등록된 도서 내용이 없습니다."}
            </p>
          </div>

          {/* 도서 열람 버튼 - 실제 기능은 연결하지 않음 */}
          <div className="detail-actions">
            <button
              type="button"
              className="detail-read-button"
              disabled
            >
              열람
            </button>
          </div>

          {/* 수정 및 삭제 비밀번호 입력 */}
          {action && (
            <div
              className="form-group"
              style={{ marginTop: "24px" }}
            >
              <h3>
                {action === "edit"
                  ? "도서 수정 비밀번호 확인"
                  : "도서 삭제 비밀번호 확인"}
              </h3>

              <p className="section-description">
                도서 비밀번호 또는 관리자 마스터 비밀번호를
                입력해 주세요.
              </p>

              <label htmlFor="detail-password">
                관리 비밀번호
              </label>

              <input
                id="detail-password"
                type="password"
                placeholder="비밀번호를 입력하세요"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === "Enter" && !loading) {
                    handleConfirm();
                  }
                }}
                autoComplete="off"
                disabled={loading}
              />

              <div
                className="detail-actions"
                style={{ marginTop: "12px" }}
              >
                <Button
                  variant="secondary"
                  onClick={handleCancel}
                  disabled={loading}
                >
                  취소
                </Button>

                <Button
                  variant={action === "delete" ? "danger" : "primary"}
                  onClick={handleConfirm}
                  disabled={loading}
                >
                  {loading
                    ? "처리 중..."
                    : action === "edit"
                    ? "수정하기"
                    : "삭제하기"}
                </Button>
              </div>
            </div>
          )}

        </div>
      </div>

      {/* 신규: 도서 표지 크게 보기 */}
      {book.coverImageUrl && (
        <section className="book-large-cover">
          <h3>도서 표지</h3>

          <img
            src={book.coverImageUrl}
            alt={`${book.title} 표지`}
            className="large-cover-image"
          />
        </section>
      )}

      {/* 신규: 도서 댓글 영역 */}
      <section className="book-comments">
        <h3>댓글 {comments.length}개</h3>

        {/* 댓글 작성 */}
        <div className="comment-form">
          <textarea
            value={comment}
            onChange={(e) => setComment(e.target.value)}
            placeholder="이 도서에 대한 의견을 남겨주세요."
            aria-label="댓글 내용"
            maxLength={500}
            rows={4}
          />

          <div className="comment-form-footer">
            <span>{comment.length} / 500</span>

            <Button
              onClick={handleCommentSubmit}
              disabled={
                !comment.trim() ||
                commentSaving ||
                !!commentError
              }
            >
              {commentSaving ? "등록 중..." : "댓글 등록"}
            </Button>
          </div>
        </div>
        {/* 댓글 조회 오류 표시 */}
        {commentError && (
          <p role="alert" style={{ color: "#dc2626" }}>
            {commentError}
          </p>
        )}
        {/* 등록된 댓글 목록 */}
        <div className="comment-list">
          {comments.length === 0 ? (
            <p className="comment-empty">
              아직 작성된 댓글이 없습니다.
              첫 번째 댓글을 남겨보세요.
            </p>
          ) : (
            comments.map((item) => (
              <article
                className="comment-item"
                key={item.id}
              >
                <div className="comment-header">
                  <strong>{item.author}</strong>

                  <div className="comment-meta">
                    <time dateTime={item.createdAt}>
                      {new Date(item.createdAt).toLocaleString("ko-KR")}
                    </time>

                    {/* 댓글 삭제 버튼 */}
                    <button
                      type="button"
                      className="comment-delete-button"
                      onClick={() => handleCommentDelete(item.id)}
                      title="댓글 삭제"
                      aria-label="댓글 삭제"
                    >
                      ×
                    </button>
                  </div>
                </div>

                <p>{item.content}</p>
              </article>
            ))
          )}
        </div>
      </section>

    </div>
  );
}

export default BookDetail;