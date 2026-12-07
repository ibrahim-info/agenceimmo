function Pagination({ resultat, onChange }) {
  const { page, totalPages, totalElements } = resultat
  if (totalPages <= 1) return null
  return (
    <nav className="pagination" aria-label="Pagination">
      <button type="button" disabled={page === 0} onClick={() => onChange(page - 1)}>Précédent</button>
      <span>Page {page + 1} sur {totalPages} ({totalElements} résultats)</span>
      <button type="button" disabled={page + 1 >= totalPages} onClick={() => onChange(page + 1)}>Suivant</button>
    </nav>
  )
}

export default Pagination
