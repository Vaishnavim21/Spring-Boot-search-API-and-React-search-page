export default function Pager({ page, totalPages, maxPage, disabled, onChange }) {
  const lastReachable = Math.min(totalPages - 1, maxPage);
  const hasPrevious = page > 0;
  const hasNext = page < lastReachable;

  return (
    <nav aria-label="Pagination" className="d-flex align-items-center justify-content-between gap-3">
      <button
        type="button"
        className="btn btn-pager"
        disabled={disabled || !hasPrevious}
        onClick={() => onChange(page - 1)}
      >
        Previous
      </button>
      <span aria-live="polite">
        Page {page + 1} of {totalPages}
      </span>
      <button
        type="button"
        className="btn btn-pager"
        disabled={disabled || !hasNext}
        onClick={() => onChange(page + 1)}
      >
        Next
      </button>
    </nav>
  );
}
