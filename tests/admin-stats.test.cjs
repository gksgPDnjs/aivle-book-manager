const { test } = require('node:test');
const assert = require('node:assert/strict');
const stats = require('../admin-stats.cjs');

test('category fallback, KST midnight, date ranges and safe recent records', () => {
  const now = Date.parse('2026-11-23T03:00:00Z');
  const books = [
    { id: 1, category: ' 소설 ', coverImageUrl: 'image', isFavorite: true, createdAt: '2026-11-22T15:00:00Z', passwordHash: 'hidden' },
    { id: 2, category: '', createdAt: '2026-11-16T15:00:00Z' },
    { id: 3, category: '소설', createdAt: '2026-11-16T14:59:59Z' },
    { id: 4, createdAt: 'invalid' },
    { id: 5, createdAt: '2026-10-24T15:00:00Z' },
    { id: 6, createdAt: '2026-10-24T14:59:59Z' },
  ];
  const all = stats(books, {}, now);
  assert.equal(all.total, 6);
  assert.equal(all.withCover, 1);
  assert.equal(all.withoutCover, 5);
  assert.equal(all.favorites, 1);
  assert.equal(all.undated, 1);
  assert.equal(all.weekdays.find(day => day.label === '월').count, 2);
  assert.deepEqual(all.byCategory, [{ label: '미분류', count: 4 }, { label: '소설', count: 2 }]);
  assert.equal(stats(books, { period: '7' }, now).total, 2);
  assert.equal(stats(books, { period: '30' }, now).total, 4);
  assert.equal(stats(books, { category: '미분류' }, now).total, 4);
  assert.equal(stats(books, { category: '소설', period: '7' }, now).total, 1);
  assert.equal(all.recentBooks[0].passwordHash, undefined);
  assert.equal(stats([], {}, now).total, 0);
});
