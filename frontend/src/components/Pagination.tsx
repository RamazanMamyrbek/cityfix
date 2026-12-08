interface PaginationProps {
  page: number;
  totalPages: number;
  totalElements: number;
  onPageChange: (nextPage: number) => void;
}

export function Pagination({ page, totalPages, totalElements, onPageChange }: PaginationProps) {
  if (totalPages <= 1) {
    return (
      <div className="pagination-summary" aria-live="polite">
        Всего записей: {totalElements}
      </div>
    );
  }

  return (
    <nav className="pagination" aria-label="Навигация по страницам">
      <button
        type="button"
        className="btn btn--secondary"
        onClick={() => onPageChange(page - 1)}
        disabled={page <= 0}
      >
        Назад
      </button>
      <span className="pagination__info" aria-live="polite">
        Страница {page + 1} из {totalPages} (всего: {totalElements})
      </span>
      <button
        type="button"
        className="btn btn--secondary"
        onClick={() => onPageChange(page + 1)}
        disabled={page + 1 >= totalPages}
      >
        Вперёд
      </button>
    </nav>
  );
}
