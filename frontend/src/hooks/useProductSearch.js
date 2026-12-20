import { useCallback, useEffect, useState } from 'react';
import { searchProducts } from '../api';

/**
 * Fetches one page of results whenever the parameters change.
 *
 * Each request gets its own AbortController. When the parameters change (or the component
 * unmounts) the previous request is aborted, and a response that arrives after that is ignored,
 * so a slow old response can never overwrite newer results or the loading flag.
 */
export function useProductSearch({ q, category, page, size }) {
  const [state, setState] = useState({ data: null, loading: true, error: null });
  const [reloadCount, setReloadCount] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    setState((prev) => ({ ...prev, loading: true, error: null }));

    searchProducts({ q, category, page, size }, controller.signal)
      .then((data) => {
        if (controller.signal.aborted) return;
        setState({ data, loading: false, error: null });
      })
      .catch((error) => {
        if (controller.signal.aborted || error?.name === 'AbortError') return;
        setState({ data: null, loading: false, error });
      });

    return () => controller.abort();
  }, [q, category, page, size, reloadCount]);

  const retry = useCallback(() => setReloadCount((n) => n + 1), []);

  return { ...state, retry };
}
