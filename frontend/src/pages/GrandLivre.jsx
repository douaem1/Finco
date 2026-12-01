import { useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { listerPieces, listerComptes } from '../services/ecritureApi';
import { messageErreur } from '../services/api';
import { dateFr } from '../utils/format';
import PageHeader from '../components/ui/PageHeader';
import AsyncState from '../components/ui/AsyncState';
import DataTable, { BasculeDensite, MenuColonnes } from '../components/ui/DataTable';
import Field from '../components/ui/Field';
import Combobox from '../components/ui/Combobox';
import Amount from '../components/ui/Amount';
import { ExportMenu } from '../components/ui/ExportButton';
import { useToast } from '../components/ui/ToastRegion';

export default function GrandLivre() {
  const { showToast } = useToast();
  const [pieces, setPieces] = useState([]);
  const [comptes, setComptes] = useState([]);
  const [compteNumero, setCompteNumero] = useState('');
  const [dateDebut, setDateDebut] = useState('');
  const [dateFin, setDateFin] = useState('');
  const [chargement, setChargement] = useState(true);
  const [erreur, setErreur] = useState('');

  async function chargerDonnees() {
    setChargement(true);
    setErreur('');
    try {
      const [piecesRecues, comptesRecus] = await Promise.all([listerPieces(), listerComptes()]);
      setPieces(piecesRecues);
      setComptes(comptesRecus);
    } catch (e) {
      const message = messageErreur(e);
      setErreur(message);
      showToast(message, 'error');
    } finally {
      setChargement(false);
    }
  }

  useEffect(() => { chargerDonnees(); }, []);

  const lignes = useMemo(() => pieces
    .filter((piece) => piece.validee)
    .flatMap((piece) => (piece.lignes || []).map((ligne) => ({
      ...ligne,
      pieceId: piece.id,
      pieceNumero: piece.numero,
      pieceLibelle: piece.libelle,
      dateEcriture: piece.dateEcriture,
    })))
    .filter((ligne) => !compteNumero || ligne.compteNumero === compteNumero)
    .filter((ligne) => (!dateDebut || ligne.dateEcriture >= dateDebut) && (!dateFin || ligne.dateEcriture <= dateFin))
    .sort((a, b) => a.dateEcriture.localeCompare(b.dateEcriture)
      || a.compteNumero.localeCompare(b.compteNumero)
      || a.pieceNumero.localeCompare(b.pieceNumero)),
  [pieces, compteNumero, dateDebut, dateFin]);

  const comptesParNumero = useMemo(
    () => new Map(comptes.map((compte) => [compte.numero, compte])),
    [comptes],
  );

  const grouperCompte = (ligne) => {
    const compte = comptesParNumero.get(ligne.compteNumero);
    if (!compte) return null;
    return {
      cle: ligne.compteNumero,
      contenu: <strong>{compte.numero} — {compte.libelle}</strong>,
    };
  };

  const colonnes = [
    { key: 'dateEcriture', label: 'Date', nowrap: true, render: (l) => <span className="chiffres">{dateFr(l.dateEcriture)}</span> },
    {
      key: 'compteNumero',
      label: 'Compte',
      sortable: true,
      render: (l) => <><strong className="numero-compte">{l.compteNumero}</strong> {l.compteLibelle}</>,
    },
    { key: 'pieceNumero', label: 'Pièce', cell: (l) => ({ principal: <Link to={`/pieces/${l.pieceId}`}>{l.pieceNumero}</Link>, secondaire: l.pieceLibelle }) },
    { key: 'debit', label: 'Débit', numeric: true, render: (l) => l.sens === 'DEBIT' ? <Amount value={l.montant} /> : '—' },
    { key: 'credit', label: 'Crédit', numeric: true, render: (l) => l.sens === 'CREDIT' ? <Amount value={l.montant} /> : '—' },
    { key: 'centreCoutCode', label: 'Centre de coûts', priorite: 3, render: (l) => l.centreCoutCode || '—' },
  ];

  const menuExport = <ExportMenu options={[
    { format: 'pdf', endpoint: '/grand-livre/export/pdf', params: { compteNumero: compteNumero || undefined, dateFrom: dateDebut || undefined, dateTo: dateFin || undefined } },
    { format: 'csv', endpoint: '/grand-livre/export/csv', params: { compteNumero: compteNumero || undefined, dateFrom: dateDebut || undefined, dateTo: dateFin || undefined } },
  ]} />;

  return (
    <section>
      <PageHeader
        title="Grand livre"
        description="Consultez les mouvements validés par compte et par période."
        actions={menuExport}
      />
      <AsyncState loading={chargement} error={erreur} onRetry={chargerDonnees}>
        <div className="panneau filtre-rapport">
          <Combobox
            id="grand-livre-compte"
            label="Compte"
            options={comptes.map((c) => ({ value: c.numero, label: `${c.numero} — ${c.libelle}` }))}
            value={compteNumero}
            onChange={setCompteNumero}
            placeholder="Rechercher un compte…"
            vide="Tous les comptes"
          />
          <Field id="grand-livre-du" label="Du">
            {(p) => <input className="input" type="date" value={dateDebut} onChange={(e) => setDateDebut(e.target.value)} {...p} />}
          </Field>
          <Field id="grand-livre-au" label="Au">
            {(p) => <input className="input" type="date" value={dateFin} onChange={(e) => setDateFin(e.target.value)} {...p} />}
          </Field>
          <div className="ui-search-toolbar-actions" style={{ gridColumn: '1 / -1', justifyContent: 'flex-end' }}>
            <BasculeDensite />
            <MenuColonnes storageKey="grand-livre" colonnes={colonnes} />
          </div>
        </div>
        <div className="panneau">
          <DataTable
            columns={colonnes}
            rows={lignes}
            storageKey="grand-livre"
            grouper={grouperCompte}
            empty="Aucun mouvement validé pour les filtres sélectionnés."
          />
        </div>
      </AsyncState>
    </section>
  );
}
