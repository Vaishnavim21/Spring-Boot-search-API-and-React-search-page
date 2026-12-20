import { useId, useState } from 'react';
import Pager from './components/Pager';
import ResultsTable from './components/ResultsTable';
import { useDebouncedValue } from './hooks/useDebouncedValue';
import { useProductSearch } from './hooks/useProductSearch';

export const DEBOUNCE_MS = 300;
export const PAGE_SIZE = 10;
export const MAX_PAGE_INDEX = 1000; // the API rejects page > 1000

const CATEGORIES = [
  { value: '', label: 'All categories' },
  { value: 'TOOLS', label: 'Tools' },
  { value: 'OFFICE', label: 'Office' },
  { value: 'ELECTRONICS', label: 'Electronics' },
];

export default function App() {
  const nameId = useId();
  const categoryId = useId();

  const [text, setText] = useState('');
  const [category, setCategory] = useState('');
  const query = useDebouncedValue(text, DEBOUNCE_MS);

  // The page number belongs to the (query, category) it was chosen for. When either changes the
  // stored key no longer matches and the page falls back to 0 during the same render, so no
  // request is ever sent for "old page number + new query".
  const searchKey = `${query}\u0000${category}`;
  const [pageState, setPageState] = useState({ key: searchKey, page: 0 });
  const page = pageState.key === searchKey ? pageState.page : 0;

  const { data, loading, error, retry } = useProductSearch({ q: query, category, page, size: PAGE_SIZE });
  const waiting = loading || text !== query;

  const hasResults = data && data.items.length > 0;
  const trimmedQuery = query.trim();

  return (
    <>
      <header className="app-header py-4">
        <div className="container">
          <h1 className="h3 mb-1">Catalog search</h1>
          <p className="subtitle mb-0">Find active products by the start of their name.</p>
        </div>
      </header>

      <main className="container py-4">
        <form className="search-panel p-3 mb-4" role="search" onSubmit={(e) => e.preventDefault()}>
          <div className="row g-3">
            <div className="col-12 col-md-8">
              <label htmlFor={nameId} className="form-label fw-semibold">
                Name starts with
              </label>
              <input
                id={nameId}
                type="search"
                className="form-control"
                value={text}
                maxLength={80}
                autoComplete="off"
                placeholder="For example: alpha"
                onChange={(e) => setText(e.target.value)}
              />
            </div>
            <div className="col-12 col-md-4">
              <label htmlFor={categoryId} className="form-label fw-semibold">
                Category
              </label>
              <select
                id={categoryId}
                className="form-select"
                value={category}
                onChange={(e) => setCategory(e.target.value)}
              >
                {CATEGORIES.map((c) => (
                  <option key={c.value} value={c.value}>
                    {c.label}
                  </option>
                ))}
              </select>
            </div>
          </div>
        </form>

        <section aria-label="Results">
          <p className="text-muted mb-2" aria-live="polite">
            {data ? `${data.total.toLocaleString('en-US')} ${data.total === 1 ? 'product' : 'products'} found` : '\u00a0'}
          </p>

          {error && (
            <div role="alert" className="alert alert-danger d-flex justify-content-between align-items-center">
              <span>Search failed: {error.message}</span>
              <button type="button" className="btn btn-sm btn-outline-danger" onClick={retry}>
                Try again
              </button>
            </div>
          )}

          {loading && !data && !error && (
            <div className="d-flex align-items-center gap-2 py-4" role="status">
              <div className="spinner-border spinner-border-sm" aria-hidden="true" />
              <span>Searching…</span>
            </div>
          )}

          {data && (
            <div className="results-panel" aria-busy={waiting}>
              {hasResults ? (
                <ResultsTable items={data.items} />
              ) : (
                <p className="p-4 mb-0">
                  {trimmedQuery
                    ? `No active products start with “${trimmedQuery}”${category ? ' in this category' : ''}.`
                    : category
                      ? 'No active products in this category.'
                      : 'There are no active products.'}{' '}
                  Try a shorter name or a different category.
                </p>
              )}
            </div>
          )}

          {data && data.totalPages > 1 && (
            <div className="mt-3">
              <Pager
                page={page}
                totalPages={data.totalPages}
                maxPage={MAX_PAGE_INDEX}
                disabled={waiting}
                onChange={(next) => setPageState({ key: searchKey, page: next })}
              />
              {data.totalPages > MAX_PAGE_INDEX + 1 && (
                <p className="text-muted small mt-2 mb-0">
                  Paging stops at page {MAX_PAGE_INDEX + 1}. Narrow the search to see more.
                </p>
              )}
            </div>
          )}
        </section>
      </main>
    </>
  );
}
