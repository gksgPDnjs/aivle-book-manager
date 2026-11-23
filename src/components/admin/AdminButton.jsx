
function AdminButton({ onClick }) {
  return (
    <button
      type="button"
      className="admin-entry-button"
      onClick={onClick}
    >
      ⚙ 관리자
    </button>
  );
}

export default AdminButton;
