function Header({ children, onNavigate }) {
  return (
    <header className="workspace-header">
      <div className="workspace-bar">
        <div
          className="wordmark"
          role="button"
          tabIndex={0}
          onClick={() => onNavigate("list")}
          onKeyDown={(e) => {
            if (e.key === "Enter" || e.key === " ") {
              e.preventDefault();
              onNavigate("list");
            }
          }}
          aria-label="도서 목록으로 이동"
          style={{ cursor: "pointer" }}
        >
          <span className="library-mark" aria-hidden="true"><i /><i /><i /></span>
          Aivle <strong>Library</strong>
        </div>
        {children}
      </div>
    </header>
  );
}

export default Header;
