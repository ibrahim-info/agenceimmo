import { useId } from 'react'

// Champ de formulaire avec étiquette et message d'erreur.
// « options » ({ valeur: libellé }) affiche une liste, « lignes » une zone de texte.
function Champ({ label, erreur, options, vide, lignes, large, ...props }) {
  const id = useId()
  const attributs = { id, 'aria-invalid': Boolean(erreur), 'aria-describedby': erreur ? `${id}-erreur` : undefined, ...props }
  return (
    <div className={large ? 'champ champ-large' : 'champ'}>
      <label htmlFor={id}>{label}{props.required && <span aria-hidden="true"> *</span>}</label>
      {options ? (
        <select {...attributs}>
          {vide !== undefined && <option value="">{vide}</option>}
          {Object.entries(options).map(([valeur, libelle]) => <option key={valeur} value={valeur}>{libelle}</option>)}
        </select>
      ) : lignes ? <textarea rows={lignes} {...attributs} /> : <input {...attributs} />}
      {erreur && <span className="champ-erreur" id={`${id}-erreur`}>{erreur}</span>}
    </div>
  )
}

export default Champ
