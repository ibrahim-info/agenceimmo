// Lit les champs nommés d'un formulaire : champ vide → null, champ numérique → nombre.
export function lireFormulaire(formulaire) {
  const valeurs = {}
  for (const champ of formulaire.elements) {
    if (!champ.name) continue
    const texte = champ.type === 'password' ? champ.value : champ.value.trim()
    if (texte === '') valeurs[champ.name] = null
    else valeurs[champ.name] = champ.type === 'number' ? champ.valueAsNumber : texte
  }
  return valeurs
}
