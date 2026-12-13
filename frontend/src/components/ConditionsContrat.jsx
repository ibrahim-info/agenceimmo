import { Link } from 'react-router'
import { date, montant, MODES_PAIEMENT_VENTE, STATUTS } from '../utils/format'

// Parties et conditions d'un contrat, communes au back-office et à l'espace client.
// Sans « lienBien », le bien et le propriétaire ne sont pas cliquables.
function ConditionsContrat({ contrat, lienBien, lienProprietaire }) {
  const location = contrat.type === 'LOCATION'
  const { bien, proprietaire } = contrat
  const personne = (p) => <>{p.nomComplet}{p.email && <small>{p.email}</small>}{p.telephone && <small>{p.telephone}</small>}</>

  return (
    <>
      <section>
        <h2>Parties</h2>
        <dl className="details">
          <div>
            <dt>Bien</dt>
            <dd>{lienBien ? <Link to={lienBien}>{bien.titre}</Link> : bien.titre}<small>{bien.reference} · {bien.ville} · {STATUTS[bien.statut]}</small></dd>
          </div>
          <div>
            <dt>Propriétaire</dt>
            <dd>{lienProprietaire ? <Link to={lienProprietaire}>{proprietaire.nomComplet}</Link> : proprietaire.nomComplet}</dd>
          </div>
          <div><dt>{location ? 'Locataire' : 'Acquéreur'}</dt><dd>{personne(contrat.client)}</dd></div>
          <div><dt>Agent</dt><dd>{personne(contrat.agent)}</dd></div>
        </dl>
      </section>

      <section>
        <h2>Conditions</h2>
        <dl className="details">
          <div><dt>Signature</dt><dd>{contrat.dateSignature ? date(contrat.dateSignature) : 'Non signé'}</dd></div>
          {location ? (
            <>
              <div><dt>Loyer mensuel</dt><dd>{montant(contrat.loyerMensuel)}</dd></div>
              <div><dt>Caution</dt><dd>{montant(contrat.caution)}</dd></div>
              <div><dt>Période</dt><dd>du {date(contrat.dateDebut)} au {date(contrat.dateFin)}</dd></div>
              <div><dt>Durée</dt><dd>{contrat.dureeMois} mois</dd></div>
              <div><dt>Loyer dû le</dt><dd>{contrat.jourEcheance} de chaque mois</dd></div>
              {contrat.dateResiliation && (
                <div><dt>Résiliation</dt><dd>{date(contrat.dateResiliation)}<small>{contrat.motifResiliation}</small></dd></div>
              )}
            </>
          ) : (
            <>
              <div><dt>Prix convenu</dt><dd>{montant(contrat.prixConvenu)}</dd></div>
              <div><dt>Mode de paiement</dt><dd>{MODES_PAIEMENT_VENTE[contrat.modePaiement]}</dd></div>
              <div><dt>Transfert de propriété</dt><dd>{contrat.dateTransfert ? date(contrat.dateTransfert) : '-'}</dd></div>
            </>
          )}
        </dl>
      </section>
    </>
  )
}

export default ConditionsContrat
