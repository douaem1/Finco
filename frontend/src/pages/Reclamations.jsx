import { useEffect, useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { creerReclamation, listerReclamations, traiterReclamation } from '../services/reclamationApi';
import { messageErreur } from '../services/api';
import PageHeader from '../components/ui/PageHeader';
import AsyncState from '../components/ui/AsyncState';
import Button from '../components/ui/Button';
import Field from '../components/ui/Field';
import CrudModal from '../components/ui/CrudModal';
import MessageErreur from '../components/MessageErreur';
import { useToast } from '../components/ui/ToastRegion';

const STATUTS = {
  NOUVELLE: 'Nouvelle',
  EN_COURS: 'En cours',
  RESOLUE: 'Résolue',
  REJETEE: 'Rejetée',
};

function dateFr(date) {
  return date ? new Date(date).toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' }) : '—';
}

export default function Reclamations() {
  const { utilisateur } = useAuth();
  const { showToast } = useToast();
  const estAdmin = utilisateur?.role === 'ADMIN';
  const [reclamations, setReclamations] = useState([]);
  const [chargement, setChargement] = useState(true);
  const [erreur, setErreur] = useState('');
  const [modale, setModale] = useState('');
  const [reclamationActive, setReclamationActive] = useState(null);
  const [formulaire, setFormulaire] = useState({ sujet: '', description: '' });
  const [traitement, setTraitement] = useState({ statut: 'EN_COURS', reponse: '' });
  const [erreurModale, setErreurModale] = useState('');
  const [chargementAction, setChargementAction] = useState(false);

  useEffect(() => { charger(); }, []);

  async function charger() {
    setChargement(true);
    setErreur('');
    try {
      setReclamations(await listerReclamations());
    } catch (e) {
      setErreur(messageErreur(e));
    } finally {
      setChargement(false);
    }
  }

  function ouvrirTraitement(reclamation) {
    setReclamationActive(reclamation);
    setTraitement({
      statut: reclamation.statut === 'NOUVELLE' ? 'EN_COURS' : reclamation.statut,
      reponse: reclamation.reponse || '',
    });
    setErreurModale('');
    setModale('traitement');
  }

  async function enregistrerReclamation(event) {
    event.preventDefault();
    setErreurModale('');
    setChargementAction(true);
    try {
      const creee = await creerReclamation({
        sujet: formulaire.sujet.trim(),
        description: formulaire.description.trim(),
      });
      setReclamations((liste) => [creee, ...liste]);
      setFormulaire({ sujet: '', description: '' });
      setModale('');
      showToast('Votre réclamation a été transmise à l’administration.');
    } catch (e) {
      setErreurModale(messageErreur(e));
    } finally {
      setChargementAction(false);
    }
  }

  async function enregistrerTraitement(event) {
    event.preventDefault();
    if (!reclamationActive) return;
    setErreurModale('');
    setChargementAction(true);
    try {
      const miseAJour = await traiterReclamation(reclamationActive.id, {
        statut: traitement.statut,
        reponse: traitement.reponse.trim() || null,
      });
      setReclamations((liste) => liste.map((r) => r.id === miseAJour.id ? miseAJour : r));
      setModale('');
      showToast('La réclamation a été mise à jour.');
    } catch (e) {
      setErreurModale(messageErreur(e));
    } finally {
      setChargementAction(false);
    }
  }

  return (
    <section>
      <PageHeader
        title="Réclamations"
        description={estAdmin
          ? 'Centralisez les retours et informez chaque demandeur de la suite donnée.'
          : 'Déposez un signalement et suivez le traitement de vos demandes.'}
        actions={!estAdmin && <Button type="button" onClick={() => { setErreurModale(''); setModale('creation'); }}>Déposer une réclamation</Button>}
      />

      <AsyncState
        loading={chargement}
        error={erreur}
        onRetry={charger}
        empty={!chargement && !erreur && reclamations.length === 0}
        emptyTitle="Aucune réclamation enregistrée."
        emptyDescription={estAdmin
          ? 'Les réclamations des utilisateurs apparaîtront ici.'
          : 'Votre historique est vide. Vous pouvez transmettre une nouvelle réclamation.'}
        emptyAction={!estAdmin && <Button type="button" onClick={() => { setErreurModale(''); setModale('creation'); }}>Déposer une réclamation</Button>}
      >
        <div className="gestion-liste">
          {reclamations.map((reclamation) => (
            <article className="gestion-carte reclamation-carte" key={reclamation.id}>
              <header className="gestion-carte-entete">
                <div>
                  {estAdmin && <p className="gestion-sur-titre">{reclamation.auteur} · {reclamation.emailAuteur}</p>}
                  <h2>{reclamation.sujet}</h2>
                </div>
                <span className={`gestion-statut statut-${reclamation.statut.toLowerCase()}`}>{STATUTS[reclamation.statut]}</span>
              </header>
              <p className="reclamation-description">{reclamation.description}</p>
              {reclamation.reponse && (
                <div className="gestion-reponse"><strong>Réponse de l’administration</strong><p>{reclamation.reponse}</p></div>
              )}
              <footer className="gestion-carte-pied">
                <span>{estAdmin ? `Mise à jour le ${dateFr(reclamation.dateMiseAJour)}` : `Déposée le ${dateFr(reclamation.dateCreation)}`}</span>
                {estAdmin && !['RESOLUE', 'REJETEE'].includes(reclamation.statut) && (
                  <Button type="button" variant="secondary" onClick={() => ouvrirTraitement(reclamation)}>Traiter</Button>
                )}
              </footer>
            </article>
          ))}
        </div>
      </AsyncState>

      <CrudModal
        open={modale === 'creation'}
        onOpenChange={(open) => !open && setModale('')}
        title="Déposer une réclamation"
        footer={<>
          <Button variant="secondary" type="button" onClick={() => setModale('')} disabled={chargementAction}>Annuler</Button>
          <Button type="submit" form="form-reclamation" loading={chargementAction}>Transmettre</Button>
        </>}
      >
        <MessageErreur message={erreurModale} onFermer={() => setErreurModale('')} />
        <form id="form-reclamation" className="pile" onSubmit={enregistrerReclamation}>
          <Field id="reclamation-sujet" label="Sujet" required>
            {(props) => <input className="input" type="text" maxLength="150" value={formulaire.sujet}
              onChange={(e) => setFormulaire({ ...formulaire, sujet: e.target.value })} {...props} />}
          </Field>
          <Field id="reclamation-description" label="Description" required hint="Décrivez clairement la situation (10 à 2 000 caractères).">
            {(props) => <textarea className="input" rows="5" maxLength="2000" value={formulaire.description}
              onChange={(e) => setFormulaire({ ...formulaire, description: e.target.value })} {...props} />}
          </Field>
        </form>
      </CrudModal>

      <CrudModal
        open={modale === 'traitement'}
        onOpenChange={(open) => !open && setModale('')}
        title="Traiter la réclamation"
        footer={<>
          <Button variant="secondary" type="button" onClick={() => setModale('')} disabled={chargementAction}>Annuler</Button>
          <Button type="submit" form="form-traitement-reclamation" loading={chargementAction}>Enregistrer</Button>
        </>}
      >
        <MessageErreur message={erreurModale} onFermer={() => setErreurModale('')} />
        <form id="form-traitement-reclamation" className="pile" onSubmit={enregistrerTraitement}>
          <Field id="reclamation-statut" label="Statut" required>
            {(props) => <select className="input" value={traitement.statut}
              onChange={(e) => setTraitement({ ...traitement, statut: e.target.value })} {...props}>
              <option value="EN_COURS">En cours</option>
              <option value="RESOLUE">Résolue</option>
              <option value="REJETEE">Rejetée</option>
            </select>}
          </Field>
          <Field id="reclamation-reponse" label="Réponse à l’utilisateur" hint="Obligatoire pour clôturer la réclamation.">
            {(props) => <textarea className="input" rows="4" maxLength="2000" value={traitement.reponse}
              onChange={(e) => setTraitement({ ...traitement, reponse: e.target.value })} {...props} />}
          </Field>
        </form>
      </CrudModal>
    </section>
  );
}
