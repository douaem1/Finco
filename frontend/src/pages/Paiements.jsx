import { useEffect, useMemo, useState } from 'react';
import {
  enregistrerPaiement, listerBrouillons, listerPaiements, modifierPaiement,
  soumettrePaiement, supprimerPaiement,
} from '../services/paiementApi';
import { listerFactures } from '../services/factureApi';
import { messageErreur } from '../services/api';
import { dateFr, montant } from '../utils/format';
import PageHeader from '../components/ui/PageHeader';
import AsyncState from '../components/ui/AsyncState';
import DataTable, { MenuActionsLigne } from '../components/ui/DataTable';
import Amount from '../components/ui/Amount';
import StatusBadge from '../components/ui/StatusBadge';
import Field from '../components/ui/Field';
import Combobox from '../components/ui/Combobox';
import Button from '../components/ui/Button';
import CrudModal from '../components/ui/CrudModal';
import ConfirmDialog from '../components/ui/ConfirmDialog';
import ExportButton from '../components/ui/ExportButton';
import Tooltip from '../components/ui/Tooltip';
import MessageErreur from '../components/MessageErreur';
import Icone from '../components/Icone';
import { useToast } from '../components/ui/ToastRegion';

const MODES = [
  ['VIREMENT', 'Virement'], ['CHEQUE', 'Chèque'], ['ESPECES', 'Espèces'], ['EFFET', 'Effet'],
];

const MAX_FACTURES_VISIBLES = 2;

const ONGLETS = [
  ['brouillons', 'À finaliser (brouillons)'],
  ['attente', 'En attente de validation'],
];

/** Factures affectées en puces ; au-delà de deux, une puce « +N » porte l'infobulle. */
function ChipsFactures({ factures, vide = '—' }) {
  if (!factures?.length) return vide;
  const principales = factures.slice(0, MAX_FACTURES_VISIBLES);
  const reste = factures.slice(MAX_FACTURES_VISIBLES);
  return (
    <span className="ui-search-chips">
      {principales.map((f) => <span key={f.id} className="ui-chip">{f.numero}</span>)}
      {reste.length > 0 && (
        <Tooltip label={reste.map((f) => `${f.numero} (${montant(f.montantAffecte)} MAD)`).join(' · ')} side="top">
          <span className="ui-chip">+{reste.length}</span>
        </Tooltip>
      )}
    </span>
  );
}

function aujourdhui() {
  return new Date().toLocaleDateString('sv-SE');
}

export default function Paiements() {
  const { showToast } = useToast();
  const [paiements, setPaiements] = useState([]); // tous les paiements (calcul des montants déjà affectés)
  const [brouillons, setBrouillons] = useState([]);
  const [factures, setFactures] = useState([]);
  const [chargement, setChargement] = useState(true);
  const [action, setAction] = useState(null);
  const [erreur, setErreur] = useState('');
  const [onglet, setOnglet] = useState('brouillons');
  const [modaleOuverte, setModaleOuverte] = useState(false);
  const [paiementEnCours, setPaiementEnCours] = useState(null); // null = création
  const [datePaiement, setDatePaiement] = useState(aujourdhui());
  const [mode, setMode] = useState('VIREMENT');
  const [allocations, setAllocations] = useState([{ factureId: '', montantAffecte: '' }]);
  const [erreurModale, setErreurModale] = useState('');
  const [paiementASupprimer, setPaiementASupprimer] = useState(null);

  async function chargerDonnees() {
    setChargement(true);
    setErreur('');
    try {
      const [tous, brouillonsRecus, facturesRecues] = await Promise.all([
        listerPaiements(), listerBrouillons(), listerFactures(),
      ]);
      setPaiements(tous);
      setBrouillons(brouillonsRecus);
      setFactures(facturesRecues);
    } catch (e) {
      setErreur(messageErreur(e));
    } finally {
      setChargement(false);
    }
  }

  useEffect(() => { chargerDonnees(); }, []);

  // Paiements soumis à la direction, non encore tranchés.
  const enAttente = useMemo(
    () => paiements.filter((p) => !p.valide && !p.rejete && p.dateSoumission != null),
    [paiements],
  );

  function montantDejaAffecte(factureId, exclureId = null) {
    return paiements.reduce((total, paiement) => {
      if (exclureId != null && paiement.id === exclureId) return total;
      return total + (paiement.factures || [])
        .filter((f) => String(f.id) === String(factureId))
        .reduce((sousTotal, f) => sousTotal + Number(f.montantAffecte), 0);
    }, 0);
  }

  // RG11 : un brouillon ne regroupe que des factures d'achat validées et échues.
  const facturesReglables = useMemo(
    () => factures.filter((f) => f.type === 'ACHAT' && f.statut === 'VALIDEE'
      && (!f.dateEcheance || f.dateEcheance <= aujourdhui())),
    [factures],
  );

  // Options proposées : le périmètre RG11 + les factures déjà affectées au brouillon édité.
  const facturesProposees = useMemo(() => {
    const dejaLa = new Set(facturesReglables.map((f) => String(f.id)));
    const referencees = (paiementEnCours?.factures || [])
      .map((a) => factures.find((f) => String(f.id) === String(a.id)))
      .filter((f) => f && !dejaLa.has(String(f.id)));
    return [...facturesReglables, ...referencees];
  }, [facturesReglables, factures, paiementEnCours]);

  const totalSaisi = allocations.reduce((total, a) => total + (Number(a.montantAffecte) || 0), 0);

  function modifierAllocation(index, champ, valeur) {
    setAllocations((precedentes) => precedentes.map((a, i) => i === index ? { ...a, [champ]: valeur } : a));
  }

  function ouvrirCreation() {
    setPaiementEnCours(null);
    setDatePaiement(aujourdhui());
    setMode('VIREMENT');
    setAllocations([{ factureId: '', montantAffecte: '' }]);
    setErreurModale('');
    setModaleOuverte(true);
  }

  function ouvrirModification(paiement) {
    setPaiementEnCours(paiement);
    setDatePaiement(paiement.datePaiement || aujourdhui());
    setMode(paiement.mode || 'VIREMENT');
    const lignes = (paiement.factures || []).map((f) => ({
      factureId: String(f.id), montantAffecte: String(f.montantAffecte),
    }));
    setAllocations(lignes.length ? lignes : [{ factureId: '', montantAffecte: '' }]);
    setErreurModale('');
    setModaleOuverte(true);
  }

  async function enregistrer(e) {
    e.preventDefault();
    const lignes = allocations.filter((a) => a.factureId && a.montantAffecte);
    if (!datePaiement || lignes.length === 0 || lignes.some((a) => Number(a.montantAffecte) <= 0)) {
      setErreurModale('Saisissez une date et au moins une affectation avec un montant positif.');
      return;
    }
    if (new Set(lignes.map((a) => a.factureId)).size !== lignes.length) {
      setErreurModale('Chaque facture ne peut être sélectionnée qu’une fois.');
      return;
    }
    setAction(paiementEnCours ? paiementEnCours.id : 'creation');
    setErreurModale('');
    try {
      const payload = {
        datePaiement,
        mode,
        allocations: lignes.map((a) => ({ factureId: Number(a.factureId), montantAffecte: Number(a.montantAffecte) })),
      };
      if (paiementEnCours) {
        const maj = await modifierPaiement(paiementEnCours.id, payload);
        setBrouillons((precedents) => precedents.map((p) => (p.id === maj.id ? maj : p)));
        setPaiements((precedents) => precedents.map((p) => (p.id === maj.id ? maj : p)));
        showToast(`Brouillon de ${montant(maj.montant)} MAD mis à jour.`);
      } else {
        const cree = await enregistrerPaiement(payload);
        setBrouillons((precedents) => [cree, ...precedents]);
        setPaiements((precedents) => [cree, ...precedents]);
        showToast(`Paiement de ${montant(cree.montant)} MAD enregistré en brouillon.`);
      }
      setModaleOuverte(false);
    } catch (e2) {
      setErreurModale(messageErreur(e2));
    } finally {
      setAction(null);
    }
  }

  async function soumettre(paiement) {
    setAction(paiement.id);
    try {
      const maj = await soumettrePaiement(paiement.id);
      setBrouillons((precedents) => precedents.filter((p) => p.id !== paiement.id));
      setPaiements((precedents) => precedents.map((p) => (p.id === maj.id ? maj : p)));
      showToast(`Paiement de ${montant(maj.montant)} MAD soumis au directeur.`);
    } catch (e) {
      showToast(messageErreur(e), 'error');
    } finally {
      setAction(null);
    }
  }

  function confirmerSuppression() {
    if (!paiementASupprimer) return;
    setAction(paiementASupprimer.id);
    supprimerPaiement(paiementASupprimer.id)
      .then(() => {
        setBrouillons((precedents) => precedents.filter((p) => p.id !== paiementASupprimer.id));
        setPaiements((precedents) => precedents.filter((p) => p.id !== paiementASupprimer.id));
        showToast(`Brouillon de ${montant(paiementASupprimer.montant)} MAD supprimé.`);
        setPaiementASupprimer(null);
      })
      .catch((e) => { showToast(messageErreur(e), 'error'); setPaiementASupprimer(null); })
      .finally(() => setAction(null));
  }

  const colonneDate = {
    key: 'datePaiement',
    label: 'Date',
    sortable: true,
    nowrap: true,
    cell: (p) => ({ principal: dateFr(p.datePaiement), secondaire: MODES.find(([code]) => code === p.mode)?.[1] || p.mode }),
  };
  const colonneMontant = { key: 'montant', label: 'Montant', numeric: true, nowrap: true, sortable: true, render: (p) => <strong><Amount value={p.montant} /></strong> };
  const colonneFactures = { key: 'factures', label: 'Factures concernées', render: (p) => <ChipsFactures factures={p.factures} /> };

  const colonnesBrouillons = [
    colonneDate,
    colonneMontant,
    colonneFactures,
    {
      key: 'actions',
      label: 'Actions',
      actions: true,
      masquable: false,
      render: (p) => (
        <MenuActionsLigne
          actions={[
            { label: 'Modifier', icone: 'editer', principale: true, desactive: action === p.id, onSelect: () => ouvrirModification(p) },
            { label: 'Soumettre au directeur', icone: 'valide', desactive: action === p.id, onSelect: () => soumettre(p) },
            { label: 'Supprimer', icone: 'supprimer', danger: true, separateurAvant: true, desactive: action === p.id, onSelect: () => setPaiementASupprimer(p) },
          ]}
        />
      ),
    },
  ];

  const colonnesAttente = [
    colonneDate,
    colonneMontant,
    colonneFactures,
    { key: 'statut', label: 'Statut', render: () => <StatusBadge status="BROUILLON" label="En attente de validation" /> },
  ];

  const lignesActives = onglet === 'brouillons' ? brouillons : enAttente;
  const exclureId = paiementEnCours?.id ?? null;

  return (
    <section>
      <PageHeader
        title="Paiements"
        description="Préparez les règlements en brouillon, puis soumettez-les à la direction."
        actions={(
          <div className="ui-page-actions">
            <ExportButton endpoint="/paiements/export/pdf" format="pdf" />
            <Button type="button" onClick={ouvrirCreation} disabled={facturesReglables.length === 0}>
              <Icone nom="plus" taille={18} /> Enregistrer un paiement
            </Button>
          </div>
        )}
      />

      <AsyncState
        loading={chargement}
        error={erreur}
        onRetry={chargerDonnees}
        empty={!chargement && !erreur && paiements.length === 0}
        emptyTitle="Aucun paiement enregistré."
        emptyDescription="Enregistrez un règlement pour le rattacher aux factures d’achat validées."
      >
        <div className="carte-resume">
          <div className="carte-resume-item"><small>Brouillons à finaliser</small>{brouillons.length}</div>
          <div className="carte-resume-item"><small>En attente de validation</small>{enAttente.length}</div>
          <div className="carte-resume-item accent"><small>Total saisi</small><Amount value={paiements.reduce((s, p) => s + Number(p.montant), 0)} /></div>
        </div>

        <div className="panneau">
          <div className="onglets-statut" role="tablist" aria-label="Statut des paiements">
            {ONGLETS.map(([code, libelle]) => (
              <button
                key={code}
                type="button"
                role="tab"
                aria-selected={onglet === code}
                className={`onglet-statut ${onglet === code ? 'actif' : ''}`}
                onClick={() => setOnglet(code)}
              >
                {libelle}<span className="onglet-compte">{code === 'brouillons' ? brouillons.length : enAttente.length}</span>
              </button>
            ))}
          </div>
          <DataTable
            columns={onglet === 'brouillons' ? colonnesBrouillons : colonnesAttente}
            rows={lignesActives}
            storageKey={onglet === 'brouillons' ? 'paiements-brouillons' : 'paiements-attente'}
            empty={onglet === 'brouillons' ? 'Aucun brouillon à finaliser.' : 'Aucun paiement en attente de validation.'}
          />
        </div>
      </AsyncState>

      <CrudModal
        open={modaleOuverte}
        onOpenChange={setModaleOuverte}
        title={paiementEnCours ? 'Modifier le brouillon' : 'Enregistrer un paiement'}
        footer={(
          <>
            <Button variant="secondary" type="button" onClick={() => setModaleOuverte(false)}>Annuler</Button>
            <Button type="submit" form="formulaire-paiement" loading={action !== null} disabled={facturesProposees.length === 0}>
              {action !== null ? 'Enregistrement…' : 'Enregistrer'}
            </Button>
          </>
        )}
      >
        <MessageErreur message={erreurModale} />
        <form id="formulaire-paiement" className="pile" onSubmit={enregistrer}>
          <Field id="paiement-date" label="Date du paiement" required>
            {(p) => (
              <input
                className="input"
                type="date"
                max={aujourdhui()}
                value={datePaiement}
                onChange={(e) => setDatePaiement(e.target.value)}
                {...p}
              />
            )}
          </Field>

          <Field id="paiement-mode" label="Mode">
            {(p) => (
              <select className="input" value={mode} onChange={(e) => setMode(e.target.value)} {...p}>
                {MODES.map(([code, label]) => <option key={code} value={code}>{label}</option>)}
              </select>
            )}
          </Field>

          <div className="champ">
            <span className="champ-label">Affectation(s) aux factures d’achat validées échues</span>
            {allocations.map((allocation, index) => {
              const facture = factures.find((f) => String(f.id) === allocation.factureId);
              const reste = facture ? Number(facture.montantTTC) - montantDejaAffecte(facture.id, exclureId) : 0;
              return (
                <div className="ligne-allocation" key={index}>
                  <Combobox
                    id={`paiement-facture-${index}`}
                    options={facturesProposees.map((f) => ({
                      value: String(f.id),
                      label: `${f.numero || '—'} — ${f.tiersNom} (solde ${montant(Number(f.montantTTC) - montantDejaAffecte(f.id, exclureId))} MAD)`,
                    }))}
                    value={allocation.factureId}
                    onChange={(v) => modifierAllocation(index, 'factureId', v)}
                    placeholder="Choisir une facture"
                    vide="Choisir une facture"
                  />
                  <input
                    className="input"
                    aria-label={`Montant affecté ${index + 1}`}
                    type="number"
                    min="0.01"
                    step="0.01"
                    max={reste || undefined}
                    placeholder="Montant MAD"
                    value={allocation.montantAffecte}
                    onChange={(e) => modifierAllocation(index, 'montantAffecte', e.target.value)}
                  />
                  {allocations.length > 1 && (
                    <button
                      type="button"
                      className="btn-action btn-action-supprimer"
                      onClick={() => setAllocations((precedentes) => precedentes.filter((_, i) => i !== index))}
                      aria-label="Retirer cette facture"
                    >
                      <Icone nom="supprimer" taille={16} />
                    </button>
                  )}
                </div>
              );
            })}
            <Button
              variant="secondary"
              type="button"
              onClick={() => setAllocations((precedentes) => [...precedentes, { factureId: '', montantAffecte: '' }])}
            >
              Ajouter une facture
            </Button>
          </div>

          <p className="texte-secondaire">
            Total du paiement : <strong><Amount value={totalSaisi} /></strong>. Vous pourrez le soumettre à la direction pour validation.
          </p>
        </form>
      </CrudModal>

      <ConfirmDialog
        open={Boolean(paiementASupprimer)}
        onOpenChange={(o) => !o && setPaiementASupprimer(null)}
        title="Supprimer le brouillon"
        description={paiementASupprimer
          ? `Supprimer le brouillon de ${montant(paiementASupprimer.montant)} MAD ? Cette action est irréversible.`
          : ''}
        confirmLabel="Supprimer"
        danger
        loading={action === paiementASupprimer?.id}
        onConfirm={confirmerSuppression}
      />
    </section>
  );
}
