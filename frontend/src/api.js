export class ApiError extends Error {
  constructor(message, status) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

/**
 * Calls GET /api/products/search. Pass an AbortSignal so superseded requests can be cancelled.
 * Rejects with the original AbortError when aborted, otherwise with an ApiError.
 */
export async function searchProducts({ q, category, page, size }, signal) {
  const params = new URLSearchParams();
  if (q) params.set('q', q);
  if (category) params.set('category', category);
  params.set('page', String(page));
  params.set('size', String(size));

  let response;
  try {
    response = await fetch(`/api/products/search?${params}`, {
      signal,
      headers: { Accept: 'application/json' },
    });
  } catch (err) {
    if (err?.name === 'AbortError') throw err;
    throw new ApiError('Could not reach the server.', 0);
  }

  if (!response.ok) {
    let detail;
    try {
      detail = (await response.json()).detail;
    } catch {
      // body was not JSON; fall back to the generic message below
    }
    throw new ApiError(detail || `The server returned an error (${response.status}).`, response.status);
  }

  return response.json();
}
