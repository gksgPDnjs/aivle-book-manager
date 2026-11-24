import { useState } from "react";
import Button from "../components/common/Button";
import BookCover from "../components/common/BookCover";

function BookDetail({ book, onBack, onEdit, onDelete }) {
  const [password, setPassword] = useState("");
  const [action, setAction] = useState(null);
  const [loading, setLoading] = useState(false);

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
        </div>

        {/* 도서 정보 */}
        <div className="detail-info">
          {/* 도서 상세 상단 오른쪽: 최종 수정일 */}
          {hasUpdatedDate && (
            <time
              dateTime={book.updatedAt}
              style={{
                float: "right",
                margin: "20px 0 12px 20px",
                color: "#64748b",
                fontSize: "14px",
                whiteSpace: "nowrap",
              }}
            >
              수정일: {updatedDate.toLocaleDateString("ko-KR")}
            </time>
          )}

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

          {/* 도서 수정 및 삭제 버튼 */}
          <div className="detail-actions">
            <Button
              onClick={() => handleAction("edit")}
              disabled={loading}
            >
              수정
            </Button>

            <Button
              variant="danger"
              onClick={() => handleAction("delete")}
              disabled={loading}
            >
              삭제
            </Button>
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

    </div>
  );
}

export default BookDetail;