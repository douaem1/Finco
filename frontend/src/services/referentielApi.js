import api from './api';

/* Référentiels métier (données stables, chargées une fois à l'ouverture des écrans). */

export async function listerBanques() {
  const { data } = await api.get('/referentiel/banques');
  return data;
}
