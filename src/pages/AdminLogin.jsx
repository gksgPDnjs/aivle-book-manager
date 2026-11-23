
import { useState } from "react";

import { adminRequest } from "../admin-api";

function AdminLogin({ onSuccess, onBack }) {
  const [password, setPassword] = useState("");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const handleLogin = async (e) => {
    e.preventDefault();
    if (loading || !password) return;

    setLoading(true);
    setError("");

    try {
      await adminRequest("login", { method: "POST", body: JSON.stringify({ password }) });
      const session = await adminRequest("session").catch(() => {
        throw new Error("세션 쿠키를 확인하지 못했습니다. 브라우저 쿠키 설정과 서버 연결을 확인해 주세요.");
      });
      setPassword("");
      onSuccess(session);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="admin-login">
      <form className="admin-login-card" onSubmit={handleLogin}>
        <h2>관리자 인증</h2>
        <p>관리자 비밀번호를 입력해 주세요.</p>

        <input
          aria-label="관리자 비밀번호"
          disabled={loading}
          type="password"
          placeholder="관리자 비밀번호"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          autoComplete="current-password"
          required
        />

        {error && <p role="alert" className="admin-login-error">
          {error}
        </p>}

        <button type="submit" disabled={loading}>
          {loading ? "확인 중..." : "관리자 입장"}
        </button>

        <button type="button" disabled={loading} onClick={onBack}>
          취소
        </button>
      </form>
    </div>
  );
}

export default AdminLogin;
