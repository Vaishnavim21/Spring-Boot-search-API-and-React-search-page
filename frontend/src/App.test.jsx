import { act, cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import App, { DEBOUNCE_MS } from './App';

const item = (id, name, category = 'TOOLS', priceCents = 10000) => ({ id, name, category, priceCents });

const result = (items, overrides = {}) => ({
  items,
  page: 0,
  size: 10,
  total: items.length,
  totalPages: items.length ? 1 : 0,
  ...overrides,
});

const jsonResponse = (body, status = 200) => ({
  ok: status >= 200 && status < 300,
  status,
  json: async () => body,
});

function deferred() {
  let resolve;
  const promise = new Promise((res) => {
    resolve = res;
  });
  return { promise, resolve };
}

const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
const settleDebounce = () => act(async () => sleep(DEBOUNCE_MS + 100));

const nameInput = () => screen.getByLabelText(/name starts with/i);
const categorySelect = () => screen.getByLabelText(/category/i);
const requestedUrls = (fetchMock) => fetchMock.mock.calls.map(([url]) => new URL(url, 'http://localhost'));

describe('catalog search page', () => {
  let fetchMock;

  beforeEach(() => {
    fetchMock = vi.fn();
    vi.stubGlobal('fetch', fetchMock);
  });

  afterEach(() => {
    cleanup();
    vi.unstubAllGlobals();
  });

  it('loads the first page on mount and shows prices in USD with the total', async () => {
    fetchMock.mockImplementation(async () =>
      jsonResponse(result([item('FIX-001', 'Alpha Drill', 'TOOLS', 10000), item('FIX-005', 'A+B Adapter', 'ELECTRONICS', 2599)]))
    );

    render(<App />);

    expect(await screen.findByText('Alpha Drill')).toBeInTheDocument();
    expect(screen.getByText('$100.00')).toBeInTheDocument();
    expect(screen.getByText('$25.99')).toBeInTheDocument();
    expect(screen.getByText('2 products found')).toBeInTheDocument();

    const url = requestedUrls(fetchMock)[0];
    expect(url.pathname).toBe('/api/products/search');
    expect(url.searchParams.get('page')).toBe('0');
    expect(url.searchParams.get('size')).toBe('10');
  });

  it('debounces rapid typing into a single request for the final text', async () => {
    fetchMock.mockImplementation(async () => jsonResponse(result([item('FIX-001', 'Alpha Drill')])));
    render(<App />);
    await screen.findByText('Alpha Drill');
    expect(fetchMock).toHaveBeenCalledTimes(1);

    fireEvent.change(nameInput(), { target: { value: 'a' } });
    fireEvent.change(nameInput(), { target: { value: 'al' } });
    fireEvent.change(nameInput(), { target: { value: 'alpha' } });
    expect(fetchMock).toHaveBeenCalledTimes(1); // nothing sent while still typing

    await settleDebounce();

    expect(fetchMock).toHaveBeenCalledTimes(2);
    expect(requestedUrls(fetchMock)[1].searchParams.get('q')).toBe('alpha');
  });

  it('ignores a slow, superseded response (latest request wins)', async () => {
    const slowTools = deferred();
    fetchMock
      .mockImplementationOnce(async () => jsonResponse(result([item('GEN-00001', 'Bolt Set 00001')])))
      .mockImplementationOnce(() => slowTools.promise) // category=TOOLS, will resolve last
      .mockImplementationOnce(async () => jsonResponse(result([item('FIX-007', 'Alpha Notebook', 'OFFICE', 4500)])));

    render(<App />);
    await screen.findByText('Bolt Set 00001');

    fireEvent.change(categorySelect(), { target: { value: 'TOOLS' } });
    fireEvent.change(categorySelect(), { target: { value: 'OFFICE' } });
    expect(await screen.findByText('Alpha Notebook')).toBeInTheDocument();

    // The older TOOLS response arrives late and must not replace the OFFICE results.
    await act(async () => {
      slowTools.resolve(jsonResponse(result([item('FIX-001', 'Alpha Drill')])));
      await sleep(20);
    });

    expect(screen.getByText('Alpha Notebook')).toBeInTheDocument();
    expect(screen.queryByText('Alpha Drill')).not.toBeInTheDocument();
    expect(document.querySelector('[aria-busy="true"]')).toBeNull(); // loading flag was not reset by the stale response
  });

  it('pages with Previous/Next and resets to page 0 when the query changes', async () => {
    fetchMock.mockImplementation(async (url) => {
      const page = Number(new URL(url, 'http://localhost').searchParams.get('page'));
      return jsonResponse(result([item(`GEN-${page}`, `Hammer ${page}`)], { page, total: 25, totalPages: 3 }));
    });

    render(<App />);
    await screen.findByText('Hammer 0');
    expect(screen.getByRole('button', { name: 'Previous' })).toBeDisabled();

    fireEvent.click(screen.getByRole('button', { name: 'Next' }));
    await screen.findByText('Hammer 1');
    expect(screen.getByText('Page 2 of 3')).toBeInTheDocument();
    expect(requestedUrls(fetchMock).at(-1).searchParams.get('page')).toBe('1');

    fireEvent.change(nameInput(), { target: { value: 'ham' } });
    await settleDebounce();

    const last = requestedUrls(fetchMock).at(-1);
    expect(last.searchParams.get('q')).toBe('ham');
    expect(last.searchParams.get('page')).toBe('0');
    // No request was ever sent for "new query + old page number".
    expect(requestedUrls(fetchMock).some((u) => u.searchParams.get('q') === 'ham' && u.searchParams.get('page') === '1')).toBe(false);
  });

  it('resets to page 0 when the category changes', async () => {
    fetchMock.mockImplementation(async (url) => {
      const page = Number(new URL(url, 'http://localhost').searchParams.get('page'));
      return jsonResponse(result([item(`GEN-${page}`, `Hammer ${page}`)], { page, total: 25, totalPages: 3 }));
    });

    render(<App />);
    await screen.findByText('Hammer 0');
    fireEvent.click(screen.getByRole('button', { name: 'Next' }));
    await screen.findByText('Hammer 1');

    fireEvent.change(categorySelect(), { target: { value: 'OFFICE' } });
    await screen.findByText('Hammer 0');

    const last = requestedUrls(fetchMock).at(-1);
    expect(last.searchParams.get('category')).toBe('OFFICE');
    expect(last.searchParams.get('page')).toBe('0');
  });

  it('shows an empty state when nothing matches', async () => {
    fetchMock.mockImplementation(async () => jsonResponse(result([])));
    render(<App />);

    fireEvent.change(nameInput(), { target: { value: 'zzz' } });
    await settleDebounce();

    expect(await screen.findByText(/No active products start with “zzz”/)).toBeInTheDocument();
    expect(screen.getByText('0 products found')).toBeInTheDocument();
    expect(screen.queryByRole('navigation', { name: 'Pagination' })).not.toBeInTheDocument();
  });

  it('shows the server message when the API rejects the request, and can retry', async () => {
    fetchMock
      .mockImplementationOnce(async () => jsonResponse({ detail: 'category must be one of: TOOLS, OFFICE, ELECTRONICS.' }, 400))
      .mockImplementationOnce(async () => jsonResponse(result([item('FIX-001', 'Alpha Drill')])));

    render(<App />);

    const alert = await screen.findByRole('alert');
    expect(within(alert).getByText(/category must be one of/)).toBeInTheDocument();

    fireEvent.click(within(alert).getByRole('button', { name: 'Try again' }));
    expect(await screen.findByText('Alpha Drill')).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('shows a readable error when the server cannot be reached', async () => {
    fetchMock.mockRejectedValue(new TypeError('Failed to fetch'));
    render(<App />);

    expect(await screen.findByRole('alert')).toHaveTextContent('Could not reach the server.');
    await waitFor(() => expect(screen.queryByRole('status')).not.toBeInTheDocument());
  });
});
