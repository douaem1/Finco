import api from './api';

export async function listerReclamations() {
  const { data } = await api.get('/reclamations');
  return data;
}

export async function creerReclamation(reclamation) {
  const { data } = await api.post('/reclamations', reclamation);
  return data;
}

export async function traiterReclamation(id, traitement) {
  const { data } = await api.patch(`/reclamations/${id}`, traitement);
  return data;
}
