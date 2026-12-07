
import { useState, useEffect, useCallback } from "react";
import MainLayout from "./components/layout/MainLayout";
import BookCreate from "./pages/BookCreate";
import BookDetail from "./pages/BookDetail";
import BookEdit from "./pages/BookEdit";
import BookCatalog from "./pages/BookCatalog";
import AdminLogin from "./pages/AdminLogin";
import AdminButton from "./components/admin/AdminButton";
import AdminDashboard from "./pages/AdminDashboard";
import { adminRequest } from "./admin-api";
import "./App.css";
import "./book-pages.css";

const API_URL = `${import.meta.env.VITE_API_URL || "http://localhost:3000"}/books`;

function App() {
  const [page, setPage] = useState("list");
  const [books, setBooks] = useState([]);
  const [selectedBook, setSelectedBook] = useState(null);

  // 도서 목록 조회 상태
  const [listStatus, setListStatus] = useState("loading");
  const [listRequest, setListRequest] = useState(0);

  // M3: 도서 상세 조회 상태
  const [detailLoading, setDetailLoading] = useState(false);
  const [detailError, setDetailError] = useState("");

  // 수정 인증에 사용한 비밀번호
  const [editPassword, setEditPassword] = useState("");

  // 관리자 인증 
  const [adminSession, setAdminSession] = useState(null);
  const [adminChecking, setAdminChecking] = useState(false);
  const [adminError, setAdminError] = useState("");
  const handleAdminExpired = useCallback(() => {
    setAdminSession(null);
    setPage("admin-login");
  }, []);
  const enterAdmin = async () => {
    setPage("admin-login"); setAdminChecking(true); setAdminError("");
    try { setAdminSession(await adminRequest("session")); setPage("admin"); }
    catch { setAdminSession(null); }
    finally { setAdminChecking(false); }
  };
  useEffect(() => {
    if (page !== "admin" || !adminSession) return;
    const expire = () => { setAdminSession(null); setPage("admin-login"); };
    const verify = () => adminRequest("session").catch(expire);
    const timeout = window.setTimeout(expire, Math.max(0, adminSession.expiresAt - Date.now()));
    const interval = window.setInterval(verify, 30000);
    window.addEventListener("focus", verify);
    return () => { window.clearTimeout(timeout); window.clearInterval(interval); window.removeEventListener("focus", verify); };
  }, [page, adminSession]);
  const logoutAdmin = async () => {
    setAdminChecking(true); setAdminError("");
    try {
      await adminRequest("logout", { method: "POST", body: "{}" });
      setAdminSession(null); setPage("list");
    } catch (error) {
      if (error.status === 401) { setAdminSession(null); setPage("list"); }
      else setAdminError("로그아웃하지 못했습니다. 다시 시도해 주세요.");
    } finally { setAdminChecking(false); }
  };

  // 서버 오류 메시지 읽기
  const getErrorMessage = async (response, fallback) => {
    try {
      const data = await response.json();
      return data.message || fallback;
    } catch {
      return fallback;
    }
  };

  // 도서 목록 조회
  useEffect(() => {
    const controller = new AbortController();

    const fetchBooks = async () => {
      setListStatus("loading");

      try {
        const response = await fetch(API_URL, {
          signal: controller.signal,
        });

        if (!response.ok) {
          throw new Error("도서 목록을 불러오지 못했습니다.");
        }

        const data = await response.json();

        setBooks(data);
        setListStatus("ready");
      } catch (error) {
        if (controller.signal.aborted) return;

        console.error("도서 목록 조회 오류:", error);
        setListStatus("error");
      }
    };

    fetchBooks();

    return () => controller.abort();
  }, [listRequest]);

  // 도서 상세 조회
  const handleBookClick = async (book) => {
    setSelectedBook(null);
    setEditPassword("");
    setDetailError("");
    setDetailLoading(true);
    setPage("detail");

    try {
      const response = await fetch(`${API_URL}/${book.id}`);

      if (!response.ok) {
        throw new Error("도서 상세 조회 실패");
      }

      const data = await response.json();

      setSelectedBook(data);
    } catch (error) {
      console.error("도서 상세 조회 오류:", error);
      setDetailError("도서 상세 정보를 불러오지 못했습니다.");
    } finally {
      setDetailLoading(false);
    }
  };

  // 도서 수정 전 비밀번호 인증
  const handleEdit = async (password) => {
    if (!selectedBook) return false;

    if (typeof password !== "string" || !password.trim()) {
      alert("비밀번호를 입력해 주세요.");
      return false;
    }

    try {
      const response = await fetch(
        `${API_URL}/${selectedBook.id}/verify`,
        {
          method: "POST",
          headers: {
            "Content-Type": "application/json",
          },
          body: JSON.stringify({ password }),
        }
      );

      if (!response.ok) {
        throw new Error(
          await getErrorMessage(response, "비밀번호 확인 실패")
        );
      }

      setEditPassword(password);
      setPage("edit");

      return true;
    } catch (error) {
      console.error("수정 인증 오류:", error);
      alert(error.message);

      return false;
    }
  };

  // 즐겨찾기 등록 및 해제
  const handleToggleFavorite = async (book) => {
    try {
      const response = await fetch(
        `${API_URL}/${book.id}/favorite`,
        {
          method: "PATCH",
        }
      );

      if (!response.ok) {
        throw new Error(
          await getErrorMessage(response, "즐겨찾기 변경 실패")
        );
      }

      const updatedBook = await response.json();

      setBooks((prevBooks) =>
        prevBooks.map((item) =>
          String(item.id) === String(updatedBook.id)
            ? updatedBook
            : item
        )
      );

      setSelectedBook((prevBook) =>
        prevBook &&
        String(prevBook.id) === String(updatedBook.id)
          ? updatedBook
          : prevBook
      );
    } catch (error) {
      console.error("즐겨찾기 변경 오류:", error);
      alert(error.message);
    }
  };

  // 도서 등록
  const handleCreate = async (newBook) => {
    try {
      const now = new Date().toISOString();

      // 왼쪽 AI 표지 입력창에서 받은 키는 분류 요청에만 사용됩니다.
      // 백엔드 server.cjs가 저장 전에 genreApiKey를 제거합니다.
      const response = await fetch(API_URL, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          ...newBook,
          genreApiKey: newBook.genreApiKey || "",
          isFavorite: false,
          createdAt: now,
          updatedAt: now,
        }),
      });

      if (!response.ok) {
        throw new Error(
          await getErrorMessage(response, "도서 등록 실패")
        );
      }

      const savedBook = await response.json();

      setBooks((prevBooks) => [...prevBooks, savedBook]);
      setPage("list");

      alert("도서가 등록되었습니다.");

      return true;
    } catch (error) {
      console.error("도서 등록 오류:", error);
      alert(error.message);
      throw error;
    }
  };

  // 도서 수정 저장
  const handleSave = async (updatedBook) => {
    if (!editPassword) {
      alert("수정 인증 정보가 없습니다. 다시 인증해 주세요.");
      setPage("detail");
      return false;
    }

    try {
      const response = await fetch(
        `${API_URL}/${updatedBook.id}`,
        {
          method: "PATCH",
          headers: {
            "Content-Type": "application/json",
            "X-Book-Password": editPassword,
          },
          body: JSON.stringify({
            title: updatedBook.title,
            author: updatedBook.author,
            content: updatedBook.content,
            genre: updatedBook.genre,
            coverImageUrl: updatedBook.coverImageUrl,
            updatedAt: new Date().toISOString(),
          }),
        }
      );

      if (!response.ok) {
        throw new Error(
          await getErrorMessage(response, "도서 수정 실패")
        );
      }

      const savedBook = await response.json();

      setBooks((prevBooks) =>
        prevBooks.map((book) =>
          String(book.id) === String(savedBook.id)
            ? savedBook
            : book
        )
      );

      setSelectedBook(savedBook);
      setEditPassword("");
      setPage("detail");

      alert("도서가 수정되었습니다.");

      return true;
    } catch (error) {
      console.error("도서 수정 오류:", error);
      alert(error.message);
      throw error;
    }
  };

  // 도서 삭제
  const handleDelete = async (password) => {
    if (!selectedBook) return false;

    if (typeof password !== "string" || !password.trim()) {
      alert("비밀번호를 입력해 주세요.");
      return false;
    }

    // 삭제 확인창에서 취소하면 false 반환
    if (!window.confirm("이 도서를 삭제하시겠습니까?")) {
      return false;
    }

    try {
      const response = await fetch(
        `${API_URL}/${selectedBook.id}`,
        {
          method: "DELETE",
          headers: {
            "X-Book-Password": password,
          },
        }
      );

      if (!response.ok) {
        throw new Error(
          await getErrorMessage(response, "도서 삭제 실패")
        );
      }

      setBooks((prevBooks) =>
        prevBooks.filter(
          (book) => String(book.id) !== String(selectedBook.id)
        )
      );

      setSelectedBook(null);
      setEditPassword("");
      setPage("list");

      alert("도서가 삭제되었습니다.");

      // 삭제 성공 시 true 반환
      return true;
    } catch (error) {
      console.error("도서 삭제 오류:", error);
      alert(error.message);

      // 비밀번호 오류 또는 서버 오류 시 false 반환
      return false;
    }
  };

  return (
    <MainLayout
      onNavigate={(nextPage) => {
        setEditPassword("");
        setPage(nextPage);
      }}
      currentPage={page}
    >
      {/* 기존 UI: 도서 목록, 검색, 필터, 정렬, 즐겨찾기 */}
      <div hidden={page !== "list"}>
        <BookCatalog
          books={books}
          status={listStatus}
          onOpen={handleBookClick}
          onCreate={() => {
            setEditPassword("");
            setPage("create");
          }}
          onToggleFavorite={handleToggleFavorite}
          onRetry={() => {
            setListStatus("loading");
            setListRequest((request) => request + 1);
          }}
        />
      </div>

      {/* 도서 등록 */}
      {page === "create" && (
        <BookCreate onCreate={handleCreate} />
      )}

      {/* 도서 상세 조회 */}
      {page === "detail" && (
        detailLoading ? (
          <p role="status">
            도서 상세 정보를 불러오는 중입니다...
          </p>
        ) : detailError ? (
          <div>
            <p role="alert">{detailError}</p>
            <button onClick={() => setPage("list")}>
              목록으로
            </button>
          </div>
        ) : (
          <BookDetail
            book={selectedBook}
            onBack={() => {
              setEditPassword("");
              setPage("list");
            }}
            onEdit={handleEdit}
            onDelete={handleDelete}
            onToggleFavorite={handleToggleFavorite}
          />
        )
      )}

      {/* 도서 수정 */}
      {page === "edit" && (
        <BookEdit
          book={selectedBook}
          onBack={() => {
            setEditPassword("");
            setPage("detail");
          }}
          onSave={handleSave}
        />
      )}
      
      {page === "admin-login" && (adminChecking ? <p role="status">관리자 세션을 확인하는 중입니다...</p> : (
        <AdminLogin onSuccess={(session) => { setAdminSession(session); setPage("admin"); }} onBack={() => setPage("list")} />
      ))}
      {page === "admin" && adminSession && <>
        {adminError && <p role="alert">{adminError}</p>}
        <AdminDashboard onBack={() => setPage("list")} onLogout={logoutAdmin} loggingOut={adminChecking} onSessionExpired={handleAdminExpired} />
      </>}
      {page !== "admin" && page !== "admin-login" && <AdminButton onClick={enterAdmin} />}
    </MainLayout>
  );
}

export default App;
