import { useEffect, useMemo, useState } from 'react';
import { obtenirRapportAnalytique } from '../services/imputationApi';
import { messageErreur } from '../services/api';
import { montant } from '../utils/format';
import PageHeader from '../components/ui/PageHeader';
import AsyncState from '../components/ui/AsyncState';
import DataTable, { BasculeDensite, MenuColonnes } from '../components/ui/DataTable';
import Amount from '../components/ui/Amount';
import Button from '../components/ui/Button';
import ExportButton from '../components/ui/ExportButton';
import Icone from '../components/Icone';

const MOIS_COURTS = ['Jan', 'Fév', 'Mar', 'Avr', 'Mai', 'Juin', 'Juil', 'Août', 'Sep', 'Oct', 'Nov', 'Déc'];

export default function RapportsAnalytiques() {
  const [annee, setAnnee] = useState(new Date().getFullYear());
  const [rapport, setRapport] = useState(null);
  const [chargement, setChargement] = useState(true);
  const [erreur, setErreur] = useState('');
  const [rafraichissement, setRafraichissement] = useState(0);
  const [derniereMaj, setDerniereMaj] = useState(null);

  useEffect(() => {
    let actif = true;
    setChargement(true);
    setErreur('');
    obtenirRapportAnalytique(annee)
      .then((data) => { if (actif) { setRapport(data); setDerniereMaj(new Date()); } })
      .catch((e) => { if (actif) setErreur(messageErreur(e)); })
      .finally(() => { if (actif) setChargement(false); });
    return () => { actif = false; };
  }, [annee, rafraichissement]);

  const recharger = () => setRafraichissement((valeur) => valeur + 1);

  const valeurMax = Math.max(1, ...(rapport?.evolution || []).flatMap((m) => [Number(m.charges), Number(m.produits)]));

  const colonnesCentres = useMemo(() => [
    { key: 'code', label: 'Centre de coûts', sortable: true, priorite: 1, cell: (centre) => ({ principal: <span className="code-centre">{centre.code}</span>, secondaire: centre.libelle }) },
    { key: 'budget', label: 'Budget', numeric: true, sortable: true, nowrap: true, priorite: 1, render: (centre) => <Amount value={centre.budget} /> },
    { key: 'reel', label: 'Réel consommé', numeric: true, sortable: true, nowrap: true, priorite: 1, render: (centre) => <Amount value={centre.reel} /> },
    {
      key: 'consommation',
      label: 'Consommation',
      priorite: 2,
      render: (centre) => {
        const budget = Number(centre.budget) || 0;
        const reel = Number(centre.reel) || 0;
        if (budget <= 0) return <span className="rapport-consommation-indisponible">Non budgété</span>;
        const taux = Math.max(0, (reel / budget) * 100);
        const tauxVisuel = Math.min(100, taux);
        return (
          <div className={`rapport-consommation${taux > 100 ? ' depassement' : ''}`}>
            <strong>{taux.toLocaleString('fr-FR', { maximumFractionDigits: 1 })}%</strong>
            <span className="rapport-consommation-barre" role="meter" aria-label={`Consommation du budget pour ${centre.code}`} aria-valuemin={0} aria-valuemax={100} aria-valuenow={tauxVisuel} aria-valuetext={`${taux.toLocaleString('fr-FR', { maximumFractionDigits: 1 })}% du budget`}>
              <span style={{ width: `${tauxVisuel}%` }} />
            </span>
          </div>
        );
      },
    },
    {
      key: 'ecart',
      label: 'Écart réel - budget',
      numeric: true,
      sortable: true,
      nowrap: true,
      priorite: 1,
      render: (centre) => (
        <strong className={`rapport-ecart${Number(centre.ecart) > 0 ? ' depassement' : ' favorable'}`}>
          <Amount value={centre.ecart} />
        </strong>
      ),
    },
  ], []);

  return (
    <section className="pile-large module-controleur module-rapports">
      <PageHeader
        title="Rapports analytiques"
        description="Suivi des charges, produits et budgets à partir des écritures validées."
        actions={(
          <>
            <BasculeDensite />
            <MenuColonnes storageKey="rapports-analytiques" colonnes={colonnesCentres} />
            <label className="champ filtre-annee">
              <span className="champ-label">Exercice</span>
              <input className="input" type="number" min="2000" max="2099" value={annee} onChange={(e) => setAnnee(Number(e.target.value))} />
            </label>
            <Button variant="secondary" type="button" onClick={recharger} loading={chargement}><Icone nom="actualiser" taille={16} /> Actualiser</Button>
            <ExportButton endpoint="/rapports/analytique/export/pdf" format="pdf" params={{ annee }} className="rapport-export-pdf" />
          </>
        )}
      />
      <p className="controleur-maj"><Icone nom="horloge" taille={15} /> Dernière mise à jour : {derniereMaj ? derniereMaj.toLocaleString('fr-FR', { dateStyle: 'short', timeStyle: 'short' }) : '—'}</p>
      <AsyncState
        loading={chargement}
        error={erreur}
        onRetry={recharger}
        empty={!rapport}
        emptyTitle="Aucun rapport disponible"
        emptyDescription="Aucune donnée analytique n’a pu être chargée pour cet exercice."
        emptyAction={<Button variant="secondary" type="button" onClick={recharger}>Réessayer</Button>}
      >
        {rapport && (
          <>
            <div className="kpis">
              <article className="kpi"><span className="controleur-rapport-icone"><Icone nom="factures" taille={18} /></span><p className="kpi-libelle">Charges comptabilisées</p><p className="kpi-valeur"><Amount value={rapport.totalCharges} /></p><p className="kpi-note">Débits des comptes de classe 6</p></article>
              <article className="kpi"><span className="controleur-rapport-icone"><Icone nom="paiements" taille={18} /></span><p className="kpi-libelle">Produits comptabilisés</p><p className="kpi-valeur"><Amount value={rapport.totalProduits} /></p><p className="kpi-note">Crédits des comptes de classe 7</p></article>
              <article className="kpi"><span className="controleur-rapport-icone"><Icone nom="balance" taille={18} /></span><p className="kpi-libelle">Résultat analytique</p><p className="kpi-valeur"><Amount value={Number(rapport.totalProduits) - Number(rapport.totalCharges)} /></p><p className="kpi-note">Produits moins charges</p></article>
            </div>
            <div className="grille-tdb">
              <article className="carte controleur-graphique rapport-graphique">
                <header className="carte-entete rapport-graphique-entete">
                  <div><span className="controleur-sur-titre">TENDANCE ANNUELLE</span><h2>Charges et produits par mois</h2></div>
                  <span className="rapport-unite">MAD</span>
                </header>
                <div className="graphe-barres graphe-rapport" role="img" aria-label={`Charges et produits mensuels en ${annee}`}>
                  {rapport.evolution.map((mois) => {
                    const numeroMois = Number(mois.mois.slice(5));
                    const libelleMois = MOIS_COURTS[numeroMois - 1] || mois.mois.slice(5);
                    const charges = Number(mois.charges) || 0;
                    const produits = Number(mois.produits) || 0;
                    return (
                      <div key={mois.mois} className="graphe-colonne rapport-mois" title={`${libelleMois} : charges ${montant(charges)}, produits ${montant(produits)}`}>
                        <span className="graphe-barre rapport-barre-charge" style={{ '--h': `${charges / valeurMax * 100}%` }} />
                        <span className="graphe-barre graphe-barre-secondaire rapport-barre-produit" style={{ '--h': `${produits / valeurMax * 100}%` }} />
                        <span className="graphe-jour">{libelleMois}</span>
                      </div>
                    );
                  })}
                </div>
                <div className="rapport-legende">
                  <span><i className="charges" /> Charges</span>
                  <span><i className="produits" /> Produits</span>
                </div>
              </article>
              <article className="carte controleur-graphique rapport-tableau">
                <header className="carte-entete rapport-graphique-entete">
                  <div><span className="controleur-sur-titre">ANALYSE PAR UNITÉ</span><h2>Réel par centre et budget</h2></div>
                  <span className="rapport-unite">MAD</span>
                </header>
                <DataTable columns={colonnesCentres} rows={rapport.centres} rowKey="centreId" storageKey="rapports-analytiques" empty="Aucun budget défini pour cet exercice." />
              </article>
            </div>
          </>
        )}
      </AsyncState>
    </section>
  );
}
