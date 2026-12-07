import api from './api';

export async function listerDemandesBudget() {
  const { data } = await api.get('/demandes-budget');
  return data;
}

export async function creerDemandeBudget(demande) {
  const { data } = await api.post('/demandes-budget', demande);
  return data;
}

export async function deciderDemandeBudget(id, decision) {
  const { data } = await api.put(`/demandes-budget/${id}/decision`, decision);
  return data;
}
