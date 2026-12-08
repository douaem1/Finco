import { useEffect, useState } from 'react';
import { useAuth } from '../context/AuthContext';
import { listerBudgets } from '../services/budgetApi';
import { creerDemandeBudget, deciderDemandeBudget, listerDemandesBudget } from '../services/demandesBudgetApi';
import { messageErreur } from '../services/api';
import PageHeader from '../components/ui/PageHeader';
import AsyncState from '../components/ui/AsyncState';
import Button from '../components/ui/Button';
import Field from '../components/ui/Field';
import Combobox from '../components/ui/Combobox';
import CrudModal from '../components/ui/CrudModal';
import MessageErreur from '../components/MessageErreur';
import Amount from '../components/ui/Amount';
import Icone from '../components/Icone';
import { useToast } from '../components/ui/ToastRegion';

const STATUTS = {
  EN_ATTENTE: 'En attente',
  APPROUVEE: 'Approuvée',
  REFUSEE: 'Refusée',
};

function dateFr(date) {
  return date ? new Date(date).toLocaleDateString('fr-FR') : '—';
}

export default function DemandesBudget() {
  const { utilisateur } = useAuth();
  const { showToast } = useToast();
  const estControleur = utilisateur?.role === 'CONTROLEUR';
  const [demandes, setDemandes] = useState([]);
  const [budgets, setBudgets] = useState([]);
  const [chargement, setChargement] = useState(true);
  const [erreur, setErreur] = useState('');
  const [modale, setModale] = useState('');
  const [demandeActive, setDemandeActive] = useState(null);
  const [formulaire, setFormulaire] = useState({ budgetId: '', montantDemande: '', motif: '' });
  const [decision, setDecision] = useState({ statut: 'APPROUVEE', reponse: '' });
  const [erreurModale, setErreurModale] = useState('');
  const [chargementAction, setChargementAction] = useState(false);

  useEffect(() => { charger(); }, []);

  async function charger() {
    setChargement(true);
    setErreur('');
    try {
      const [listeDemandes, listeBudgets] = await Promise.all([listerDemandesBudget(), listerBudgets()]);
      setDemandes(listeDemandes);
      setBudgets(listeBudgets);
    } catch (e) {
      setErreur(messageErreur(e));
    } finally {
      setChargement(false);
    }
  }

  function ouvrirCreation() {
    const disponibles = budgets.filter((budget) => !demandes.some(
      (demande) => demande.budgetId === budget.id && demande.statut === 'EN_ATTENTE',
    ));
    setFormulaire({ budgetId: disponibles[0] ? String(disponibles[0].id) : '', montantDemande: '', motif: '' });
    setErreurModale('');
    setModale('creation');
  }

  function ouvrirDecision(demande) {
    setDemandeActive(demande);
    setDecision({ statut: 'APPROUVEE', reponse: '' });
    setErreurModale('');
    setModale('decision');
  }

  async function enregistrerDemande(event) {
    event.preventDefault();
    setErreurModale('');
    setChargementAction(true);
    try {
      const nouvelle = await creerDemandeBudget({
        budgetId: Number(formulaire.budgetId),
        montantDemande: Number(formulaire.montantDemande),
        motif: formulaire.motif.trim(),
      });
      setDemandes((actuelles) => [nouvelle, ...actuelles]);
      setModale('');
      showToast('Votre demande d’augmentation a été transmise au contrôleur.');
    } catch (e) {
      setErreurModale(messageErreur(e));
    } finally {
      setChargementAction(false);
    }
  }

  async function enregistrerDecision(event) {
    event.preventDefault();
    if (!demandeActive) return;
    setErreurModale('');
    setChargementAction(true);
    try {
      const miseAJour = await deciderDemandeBudget(demandeActive.id, {
        statut: decision.statut,
        reponse: decision.reponse.trim() || null,
      });
      setDemandes((actuelles) => actuelles.map((d) => d.id === miseAJour.id ? miseAJour : d));
      setModale('');
      showToast(`La demande a été ${decision.statut === 'APPROUVEE' ? 'approuvée' : 'refusée'}.`);
    } catch (e) {
      setErreurModale(messageErreur(e));
    } finally {
      setChargementAction(false);
    }
  }

  const budgetsDisponibles = budgets.filter((budget) => !demandes.some(
    (demande) => demande.budgetId === budget.id && demande.statut === 'EN_ATTENTE',
  ));
  const nombreEnAttente = demandes.filter((demande) => demande.statut === 'EN_ATTENTE').length;
  const nombreApprouvees = demandes.filter((demande) => demande.statut === 'APPROUVEE').length;
  const nombreRefusees = demandes.filter((demande) => demande.statut === 'REFUSEE').length;

  return (
    <section className={estControleur ? 'module-controleur module-demandes-budget' : undefined}>
      <PageHeader
        title="Demandes d’augmentation"
        description={estControleur
          ? 'Examinez les demandes des comptables et communiquez votre décision.'
          : 'Soumettez un nouveau montant cible accompagné de son motif.'}
        actions={!estControleur && (
          <Button type="button" onClick={ouvrirCreation} disabled={!budgetsDisponibles.length}>
            Nouvelle demande
          </Button>
        )}
      />

      <AsyncState
        loading={chargement}
        error={erreur}
        onRetry={charger}
        empty={!chargement && !erreur && demandes.length === 0}
        emptyTitle="Aucune demande pour le moment."
        emptyDescription={estControleur
          ? 'Les demandes transmises par les comptables apparaîtront ici.'
          : budgets.length === 0
            ? 'Aucun budget existant ne peut faire l’objet d’une demande.'
            : 'Présentez le nouveau montant souhaité et expliquez votre besoin.'}
        emptyAction={!estControleur && budgetsDisponibles.length > 0
          ? <Button type="button" onClick={ouvrirCreation}>Créer une demande</Button>
          : undefined}
      >
        {estControleur && (
          <div className="controleur-metrics">
            <article className="controleur-metric warning">
              <span className="controleur-metric-icon"><Icone nom="horloge" taille={19} /></span>
              <div><small>À examiner</small><strong>{nombreEnAttente}</strong></div>
            </article>
            <article className="controleur-metric">
              <span className="controleur-metric-icon"><Icone nom="valide" taille={19} /></span>
              <div><small>Approuvées</small><strong>{nombreApprouvees}</strong></div>
            </article>
            <article className="controleur-metric danger">
              <span className="controleur-metric-icon"><Icone nom="croix" taille={19} /></span>
              <div><small>Refusées</small><strong>{nombreRefusees}</strong></div>
            </article>
          </div>
        )}
        <div className="gestion-liste">
          {demandes.map((demande) => (
            <article className="gestion-carte" key={demande.id}>
              <header className="gestion-carte-entete">
                <div>
                  <p className="gestion-sur-titre">{demande.codeCentre} · Exercice {demande.annee}</p>
                  <h2>{demande.libelleCentre}</h2>
                </div>
                <span className={`gestion-statut statut-${demande.statut.toLowerCase()}`}>{STATUTS[demande.statut]}</span>
              </header>
              <div className="gestion-montants">
                <div><small>Budget actuel</small><strong><Amount value={demande.montantActuel} /></strong></div>
                <span aria-hidden="true">→</span>
                <div><small>Montant demandé</small><strong><Amount value={demande.montantDemande} /></strong></div>
              </div>
              <p className="gestion-motif">{demande.motif}</p>
              <footer className="gestion-carte-pied">
                <span>{estControleur ? `Demandé par ${demande.demandeur}` : `Transmise le ${dateFr(demande.dateCreation)}`}</span>
                {demande.reponseControleur && <p className="gestion-reponse"><strong>Réponse :</strong> {demande.reponseControleur}</p>}
                {estControleur && demande.statut === 'EN_ATTENTE' && (
                  <Button type="button" variant="secondary" onClick={() => ouvrirDecision(demande)}>Examiner</Button>
                )}
                {!estControleur && demande.statut === 'APPROUVEE' && (
                  <span className="texte-secondaire">Le budget doit ensuite être modifié dans la gestion des budgets.</span>
                )}
              </footer>
            </article>
          ))}
        </div>
      </AsyncState>

      <CrudModal
        open={modale === 'creation'}
        onOpenChange={(open) => !open && setModale('')}
        title="Nouvelle demande d’augmentation"
        footer={<>
          <Button variant="secondary" type="button" onClick={() => setModale('')} disabled={chargementAction}>Annuler</Button>
          <Button type="submit" form="form-demande-budget" loading={chargementAction}>Transmettre</Button>
        </>}
      >
        <MessageErreur message={erreurModale} onFermer={() => setErreurModale('')} />
        <form id="form-demande-budget" className="pile" onSubmit={enregistrerDemande}>
          <Combobox
            id="demande-budget-centre"
            label="Budget concerné"
            options={budgetsDisponibles.map((b) => ({
              value: String(b.id),
              label: `${b.codeCenter} — ${b.libelleCenter} (${b.annee})`,
            }))}
            value={formulaire.budgetId}
            onChange={(budgetId) => setFormulaire({ ...formulaire, budgetId })}
            placeholder="Sélectionner un budget"
            required
          />
          <Field id="demande-budget-montant" label="Nouveau montant souhaité (MAD)" required>
            {(props) => <input className="input" type="number" step="0.01" min="0.01" value={formulaire.montantDemande}
              onChange={(e) => setFormulaire({ ...formulaire, montantDemande: e.target.value })} {...props} />}
          </Field>
          <Field id="demande-budget-motif" label="Motif de la demande" required hint="Expliquez le besoin, jusqu’à 500 caractères.">
            {(props) => <textarea className="input" rows="4" maxLength="500" value={formulaire.motif}
              onChange={(e) => setFormulaire({ ...formulaire, motif: e.target.value })} {...props} />}
          </Field>
        </form>
      </CrudModal>

      <CrudModal
        open={modale === 'decision'}
        onOpenChange={(open) => !open && setModale('')}
        title="Décision du contrôleur"
        footer={<>
          <Button variant="secondary" type="button" onClick={() => setModale('')} disabled={chargementAction}>Annuler</Button>
          <Button type="submit" form="form-decision-budget" loading={chargementAction}>Enregistrer la décision</Button>
        </>}
      >
        <MessageErreur message={erreurModale} onFermer={() => setErreurModale('')} />
        <form id="form-decision-budget" className="pile" onSubmit={enregistrerDecision}>
          <p>La décision n’applique pas le nouveau montant. Après approbation, le budget reste à modifier séparément.</p>
          <Field id="decision-budget-statut" label="Décision" required>
            {(props) => <select className="input" value={decision.statut}
              onChange={(e) => setDecision({ ...decision, statut: e.target.value })} {...props}>
              <option value="APPROUVEE">Approuver</option>
              <option value="REFUSEE">Refuser</option>
            </select>}
          </Field>
          <Field id="decision-budget-reponse" label="Commentaire">
            {(props) => <textarea className="input" rows="3" maxLength="1000" value={decision.reponse}
              onChange={(e) => setDecision({ ...decision, reponse: e.target.value })} {...props} />}
          </Field>
        </form>
      </CrudModal>
    </section>
  );
}
