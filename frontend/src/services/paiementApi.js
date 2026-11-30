import api from './api';

export async function listerPaiements() {
  const { data } = await api.get('/paiements');
  return data;
}

export async function validerPaiement(id) {
  const { data } = await api.put(`/paiements/${id}/valider`);
  return data;
}

export async function rejeterPaiement(id, motif) {
  const { data } = await api.patch(`/paiements/${id}/rejeter`, { motif });
  return data;
}

export async function enregistrerPaiement(paiement) {
  const { data } = await api.post('/paiements', paiement);
  return data;
}

/** Brouillons non encore soumis à la direction (dateSoumission == null). */
export async function listerBrouillons() {
  const { data } = await api.get('/paiements/brouillons');
  return data;
}

/** Modifie la date, le mode et les affectations d'un brouillon. */
export async function modifierPaiement(id, paiement) {
  const { data } = await api.put(`/paiements/${id}`, paiement);
  return data;
}

/** Soumet un brouillon à la validation du directeur. */
export async function soumettrePaiement(id) {
  const { data } = await api.post(`/paiements/${id}/soumettre`);
  return data;
}

export async function supprimerPaiement(id) {
  await api.delete(`/paiements/${id}`);
}
