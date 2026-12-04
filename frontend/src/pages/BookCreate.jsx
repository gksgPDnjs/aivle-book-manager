
import { useState } from "react";
import Button from "../components/common/Button";
import AICoverGenerator from "../components/cover/AICoverGenerator";
import { GENRES } from "../genres";

function BookCreate({ onCreate }) {
  const [title, setTitle] = useState("");
  const [author, setAuthor] = useState("");
  const [content, setContent] = useState("");
  const [coverImageUrl, setCoverImageUrl] = useState("");
  const [genre, setGenre] = useState("");
  // 기존 AI 표지 입력창의 API Key를 장르 분류 요청에도 공유 (DB 저장하지 않음)
  const [genreApiKey, setGenreApiKey] = useState("");

  // 도서 비밀번호
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");

  const [saving, setSaving] = useState(false);

  const handleReset = () => {
    setTitle("");
    setAuthor("");
    setContent("");
    setCoverImageUrl("");
    setGenre("");
    setPassword("");
    setConfirmPassword("");
  };

  const handleCreate = async () => {
    if (saving) return;
    if (!title.trim() || !author.trim() || !content.trim()) {
      alert("제목, 저자, 내용을 모두 입력해 주세요.");
      return;
    }

    if (password.length < 8) {
      alert("도서 비밀번호는 8자 이상 입력해 주세요.");
      return;
    }

    if (password !== confirmPassword) {
      alert("비밀번호가 일치하지 않습니다.");
      return;
    }

    // 입력된 API Key는 AI 표지 생성 및 장르 자동 분류에 공통으로 사용합니다.
    // 정확히 17개 중 하나를 입력하면 분류 API는 호출하지 않습니다.
    if (!GENRES.includes(genre.trim()) && !genreApiKey.trim()) {
      alert("AI 분야 분류를 위해 왼쪽 OpenAI API Key를 입력해 주세요.");
      return;
    }
    setSaving(true);

    try {
      await onCreate({
        title: title.trim(),
        author: author.trim(),
        content: content.trim(),
        coverImageUrl,
        genre: genre.trim(),
        password,
        genreApiKey: genreApiKey.trim(),
      });

      handleReset();
    } catch (error) {
      console.error("도서 등록 오류:", error);
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="book-create">
      <div className="page-header">
        <h2>도서 등록</h2>
      </div>

      <div className="book-create-container">

        {/* 왼쪽: AI 표지 미리보기 */}
        <section className="book-create-cover">
          <h3 className="section-title">AI 표지 이미지</h3>
          <p className="section-description">
            AI가 생성한 도서 표지를 선택할 수 있습니다.
          </p>

          <AICoverGenerator
            book={{ title, author, content }}
            onSelect={setCoverImageUrl}
            apiKey={genreApiKey}
            onApiKeyChange={setGenreApiKey}
          />
        </section>

        {/* 오른쪽: 도서 정보 입력 */}
        <section className="book-create-info">
          <h3 className="section-title">도서 정보</h3>
          <p className="section-description">
            등록할 도서 정보를 입력해 주세요.
          </p>

          <div className="form-group">
            <label htmlFor="create-title">도서 제목</label>
            <input
              id="create-title"
              type="text"
              placeholder="도서 제목을 입력하세요"
              value={title}
              onChange={(e) => setTitle(e.target.value)}
            />
          </div>

          <div className="form-group">
            <label htmlFor="create-author">저자</label>
            <input
              id="create-author"
              type="text"
              placeholder="저자 이름을 입력하세요"
              value={author}
              onChange={(e) => setAuthor(e.target.value)}
            />
          </div>

          <div className="form-group">
            <label htmlFor="create-content">도서 내용</label>
            <textarea
              id="create-content"
              rows={8}
              placeholder="도서 내용을 입력하세요"
              value={content}
              onChange={(e) => setContent(e.target.value)}
            />
          </div>

          {/* 신규: 도서 분야 (비워두면 서버 AI가 자동 분류) */}
          <div className="form-group">
            <label htmlFor="create-genre">도서 분야</label>
            <input
              id="create-genre"
              type="text"
              placeholder="미입력 시 내용 기반으로 자동 분류 (예: 소설)"
              value={genre}
              onChange={(e) => setGenre(e.target.value)}
              maxLength={50}
              disabled={saving}
            />
            <p className="section-description">
              분야 미입력 또는 지정 외 분야 입력 시 왼쪽 OpenAI API Key를 입력해야 AI가 자동 분류합니다.
            </p>
          </div>

          {/* 도서 비밀번호 입력 */}
          <div className="form-group">
            <label htmlFor="create-password">
              도서 비밀번호
            </label>
            <input
              id="create-password"
              type="password"
              placeholder="8자 이상 입력해 주세요"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              minLength={8}
              autoComplete="new-password"
            />
            <p className="section-description">
              도서를 수정하거나 삭제할 때 사용합니다.
            </p>
          </div>

          {/* 도서 비밀번호 확인 */}
          <div className="form-group">
            <label htmlFor="create-confirm-password">
              비밀번호 확인
            </label>
            <input
              id="create-confirm-password"
              type="password"
              placeholder="비밀번호를 다시 입력해 주세요"
              value={confirmPassword}
              onChange={(e) => setConfirmPassword(e.target.value)}
              minLength={8}
              autoComplete="new-password"
            />
          </div>
        </section>

        {/* 하단 버튼 */}
        <div className="book-create-actions">
          <Button
            variant="secondary"
            onClick={handleReset}
            disabled={saving}
          >
            초기화
          </Button>

          <Button onClick={handleCreate} disabled={saving}>
            {saving ? "등록 중..." : "도서 등록"}
          </Button>
        </div>

      </div>
    </div>
  );
}

export default BookCreate;
