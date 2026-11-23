const DAY = 86400000;
const KST = 9 * 3600000;
const { GENRES } = require('./genreClassifier.cjs');
// The catalog and creation/classification API store the book's field in genre.
const categoryOf = book => typeof book.genre === 'string' && book.genre.trim() ? book.genre.trim() : '미분류';
const timestamp = book => typeof book.createdAt === 'string' ? Date.parse(book.createdAt) : NaN;

module.exports = function buildStats(books, { period = 'all', category = '' } = {}, now = Date.now()) {
  // Recent periods include today and the preceding 6/29 calendar days in Korea.
  const start = period === 'all' ? -Infinity : Math.floor((now + KST) / DAY) * DAY - KST - (Number(period) - 1) * DAY;
  const categories = [...new Set([...GENRES, ...books.map(categoryOf), '미분류'])];
  const filtered = books.filter(book => (!category || categoryOf(book) === category) && (period === 'all' || (timestamp(book) >= start && timestamp(book) <= now)));
  const weekdays = ['일', '월', '화', '수', '목', '금', '토'].map(label => ({ label, count: 0 }));
  const grouped = new Map();
  let withCover = 0;
  let favorites = 0;
  let undated = 0;
  for (const book of filtered) {
    if (typeof book.coverImageUrl === 'string' && book.coverImageUrl.trim()) withCover++;
    if (book.isFavorite === true) favorites++;
    const date = timestamp(book);
    if (Number.isFinite(date)) weekdays[new Date(date + KST).getUTCDay()].count++;
    else undated++;
    const label = categoryOf(book);
    grouped.set(label, (grouped.get(label) || 0) + 1);
  }
  return {
    total: filtered.length, withCover, withoutCover: filtered.length - withCover, favorites,
    categories, weekdays, undated,
    byCategory: [...grouped].map(([label, count]) => ({ label, count })).sort((a, b) => b.count - a.count || a.label.localeCompare(b.label, 'ko')),
    recentBooks: [...filtered].sort((a, b) => (Number.isFinite(timestamp(b)) ? timestamp(b) : -Infinity) - (Number.isFinite(timestamp(a)) ? timestamp(a) : -Infinity)).slice(0, 10).map(book => ({ id: book.id, title: book.title, author: book.author, category: categoryOf(book), createdAt: Number.isFinite(timestamp(book)) ? book.createdAt : null })),
  };
};
