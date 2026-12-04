import { useEffect, useState } from 'react';
import { adminRequest } from '../admin-api';

function Bars({ items }) {
  const max = Math.max(1, ...items.map(item => item.count));
  return items.length ? <ul className="admin-distribution">{items.map(item => <li key={item.label}><span>{item.label}</span><meter min="0" max={max} value={item.count} aria-label={`${item.label} ${item.count}권`} /><strong>{item.count}권</strong></li>)}</ul> : <p>해당 조건의 도서가 없습니다.</p>;
}

export default function AdminDashboard({ onBack, onLogout, loggingOut, onSessionExpired }) {
  const [period, setPeriod] = useState('all');
  const [category, setCategory] = useState('');
  const [result, setResult] = useState(null);
  const [error, setError] = useState('');
  const [request, setRequest] = useState(0);
  const key = JSON.stringify([period, category, request]);
  const data = result?.key === key ? result.data : null;
  useEffect(() => {
    const controller = new AbortController();
    adminRequest(`stats?${new URLSearchParams({ period, category })}`, { signal: controller.signal })
      .then(data => { setResult({ key, data }); setError(''); })
      .catch(err => {
        if (controller.signal.aborted) return;
        if (err.status === 401) onSessionExpired();
        else setError(err.message || '통계를 불러오지 못했습니다.');
      });
    return () => controller.abort();
  }, [period, category, key, onSessionExpired]);
  const refresh = () => { setError(''); setRequest(value => value + 1); };
  return <div className="admin-dashboard">
    <div className="admin-header"><div><h2>관리자 대시보드</h2><p>도서 등록 및 운영 현황</p></div><div className="admin-actions"><button onClick={onBack}>도서 목록으로</button><button onClick={onLogout} disabled={loggingOut}>{loggingOut ? '로그아웃 중...' : '로그아웃'}</button></div></div>
    <div className="admin-filters">
      <label>기간 <select value={period} onChange={e => { setError(''); setPeriod(e.target.value); }}><option value="all">전체 기간</option><option value="7">최근 7일</option><option value="30">최근 30일</option></select></label>
      <label>도서 분야 <select value={category} onChange={e => { setError(''); setCategory(e.target.value); }}><option value="">전체 도서 분야</option>{(result?.data.categories || []).map(label => <option key={label} value={label}>{label}</option>)}</select></label>
      <button onClick={refresh}>새로고침</button>
    </div>
    <p className="admin-note">선택한 기간·도서 분야 기준입니다. 최근 기간은 한국 시간 기준 오늘을 포함합니다. AI 표지는 저장된 표지 이미지 유무로 집계합니다.</p>
    {error ? <div role="alert"><p>{error}</p><button onClick={refresh}>다시 시도</button></div> : !data ? <p role="status">통계를 불러오는 중입니다...</p> : <>
      <div className="admin-stats">{[{ label: '등록 도서 수', value: data.total }, { label: 'AI 표지 보유', value: data.withCover }, { label: '표지 없음', value: data.withoutCover }, { label: '즐겨찾기 도서', value: data.favorites }].map(item => <div className="admin-card" key={item.label}><p>{item.label}</p><h3>{item.value}권</h3></div>)}</div>
      {data.total === 0 && <p role="status">해당 조건에 등록된 도서가 없습니다.</p>}
      <div className="admin-charts">
        <section className="admin-panel"><h3>요일별 도서 등록 현황</h3><Bars items={data.weekdays} />{data.undated > 0 && <p>등록일 없음: {data.undated}권 (요일 집계 제외)</p>}</section>
        <section className="admin-panel"><h3>도서 분야별 도서 현황</h3><Bars items={data.byCategory} /></section>
        <section className="admin-panel"><h3>AI 표지 보유 현황</h3><Bars items={[{ label: '표지 보유', count: data.withCover }, { label: '표지 없음', count: data.withoutCover }]} /></section>
      </div>
      <section className="admin-panel"><h3>최근 등록 도서</h3>{data.recentBooks.length ? <div className="admin-table-wrap"><table className="admin-recent"><thead><tr><th>제목</th><th>작가</th><th>도서 분야</th><th>등록일 (한국 시간)</th></tr></thead><tbody>{data.recentBooks.map(book => <tr key={book.id}><td>{book.title || '제목 없음'}</td><td>{book.author || '—'}</td><td>{book.category}</td><td>{book.createdAt ? new Date(book.createdAt).toLocaleString('ko-KR', { timeZone: 'Asia/Seoul' }) : '등록일 없음'}</td></tr>)}</tbody></table></div> : <p>등록된 도서가 없습니다.</p>}</section>
    </>}
  </div>;
}
