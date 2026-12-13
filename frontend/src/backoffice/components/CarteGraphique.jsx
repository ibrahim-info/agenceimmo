// Encadré blanc d'un graphique : titre, sous-titre, action à droite (lien « Voir… »)
function CarteGraphique({ titre, sousTitre, action, className = '', children }) {
  return (
    <section className={`carte-graph ${className}`}>
      <header>
        <div>
          <h2>{titre}</h2>
          {sousTitre && <p>{sousTitre}</p>}
        </div>
        {action}
      </header>
      {children}
    </section>
  )
}

export default CarteGraphique
