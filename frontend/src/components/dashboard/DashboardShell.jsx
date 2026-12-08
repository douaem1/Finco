import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { useDashboard } from '../../hooks/useDashboard';
import { useTheme } from '../../context/ThemeContext';
import { formatMAD, formatPct } from '../../utils/format';
import MessageErreur from '../MessageErreur';
import KpiCard from './KpiCard';
import ChartCard from './ChartCard';
import Icone from '../Icone';
import { LIBELLES_ROLES } from '../../utils/format';

const MOIS = ['Jan', 'Fév', 'Mar', 'Avr', 'Mai', 'Juin', 'Juil', 'Août', 'Sep', 'Oct', 'Nov', 'Déc'];

/* Thème ECharts reconstruit depuis les variables CSS du thème courant
   (clair / sombre). Appelé au rendu et rejoué quand le thème résolu change. */
function themeGraphique() {
  if (typeof window === 'undefined') return null;
  const styles = getComputedStyle(document.documentElement);
  const lire = (nom, repli = '') => styles.getPropertyValue(nom).trim() || repli;
  const palette = ['--chart-series-1', '--chart-series-2', '--chart-series-3', '--chart-series-4', '--chart-series-5']
    .map((token) => lire(token));
  const texte = lire('--chart-texte', '#6B6455');
  const grille = lire('--chart-grille', 'rgba(34, 29, 22, 0.12)');
  const fond = lire('--surface-inversee', '#221D16');
  const texteInverse = lire('--texte-inverse', '#FBF6EC');
  return {
    color: palette,
    axis: {
      axisLine: { lineStyle: { color: grille } },
      axisTick: { lineStyle: { color: grille } },
      axisLabel: { color: texte },
      splitLine: { lineStyle: { color: grille } },
      nameTextStyle: { color: texte },
    },
    legend: { bottom: 0, textStyle: { color: texte } },
    tooltipSurfaces: {
      backgroundColor: fond,
      borderColor: grille,
      borderWidth: 1,
      textStyle: { color: texteInverse },
    },
  };
}

function optionTendance(monthly, th) {
  return {
    color: th.color.slice(0, 2),
    tooltip: { trigger: 'axis', valueFormatter: (value) => `${formatMAD(value)} MAD`, ...th.tooltipSurfaces },
    legend: th.legend,
    grid: { left: 50, right: 20, top: 20, bottom: 50 },
    xAxis: { type: 'category', data: MOIS, ...th.axis },
    yAxis: { type: 'value', axisLabel: { formatter: (value) => `${Math.round(value / 1000)}k`, color: th.axis.axisLabel.color }, ...th.axis },
    series: [
      { name: 'Produits', type: 'bar', data: monthly.map((m) => Number(m.revenue || 0)), itemStyle: { borderRadius: [5, 5, 0, 0] } },
      { name: 'Charges', type: 'bar', data: monthly.map((m) => Number(m.expenses || 0)), itemStyle: { borderRadius: [5, 5, 0, 0] } },
    ],
  };
}

function optionCentres(centres, th) {
  return {
    color: th.color.slice(0, 2),
    tooltip: { trigger: 'axis', valueFormatter: (value) => `${formatMAD(value)} MAD`, ...th.tooltipSurfaces },
    legend: th.legend,
    grid: { left: 80, right: 20, top: 20, bottom: 50 },
    xAxis: { type: 'value', ...th.axis },
    yAxis: { type: 'category', data: centres.map((c) => c.code).reverse(), ...th.axis },
    series: [
      { name: 'Budget', type: 'bar', data: centres.map((c) => Number(c.budget || 0)).reverse() },
      { name: 'Réel', type: 'bar', data: centres.map((c) => Number(c.actual || 0)).reverse() },
    ],
  };
}

function optionStatuts(statuses, th) {
  return {
    color: th.color,
    tooltip: { trigger: 'item', ...th.tooltipSurfaces },
    legend: th.legend,
    series: [{ type: 'pie', radius: ['48%', '72%'], data: Object.entries(statuses || {}).map(([name, value]) => ({ name, value })) }],
  };
}

function optionRoles(usersByRole, th) {
  const roles = Object.entries(usersByRole || {})
    .map(([role, count]) => ({ name: LIBELLES_ROLES[role] || role, value: Number(count) || 0 }))
    .sort((a, b) => b.value - a.value);
  const maximum = Math.max(0, ...roles.map((role) => role.value));
  const formatNombre = (value) => new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 0 }).format(value);
  return {
    color: th.color[1] ? [th.color[1]] : th.color,
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      valueFormatter: (value) => `${formatNombre(value)} utilisateur${Number(value) > 1 ? 's' : ''}`,
      ...th.tooltipSurfaces,
    },
    grid: { left: 156, right: 46, top: 12, bottom: 24 },
    xAxis: {
      type: 'value',
      min: 0,
      max: Math.max(1, Math.ceil(maximum * 1.2)),
      minInterval: 1,
      ...th.axis,
      axisLabel: { ...th.axis.axisLabel, formatter: formatNombre },
    },
    yAxis: {
      type: 'category',
      data: roles.map((role) => role.name),
      inverse: true,
      axisTick: { show: false },
      ...th.axis,
    },
    series: [{
      name: 'Utilisateurs',
      type: 'bar',
      data: roles.map((role) => role.value),
      barMaxWidth: 28,
      showBackground: true,
      backgroundStyle: { color: th.axis.axisLine.lineStyle.color },
      label: { show: true, position: 'right', color: th.axis.axisLabel.color, fontWeight: 600, formatter: ({ value }) => formatNombre(value) },
      itemStyle: { borderRadius: [0, 6, 6, 0] },
    }],
  };
}

function optionAdminStatuses(usersByStatus, th) {
  const active = Number(usersByStatus?.ACTIF) || 0;
  const disabled = Number(usersByStatus?.DESACTIVE) || 0;
  const formatNombre = (value) => new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 0 }).format(value);
  return {
    color: [th.color[1], th.color[0]],
    tooltip: {
      trigger: 'item',
      valueFormatter: (value) => `${formatNombre(value)} compte${Number(value) > 1 ? 's' : ''}`,
      ...th.tooltipSurfaces,
    },
    legend: th.legend,
    series: [{
      type: 'pie',
      radius: ['48%', '72%'],
      avoidLabelOverlap: true,
      label: { formatter: '{b}\n{c}', color: th.axis.axisLabel.color, fontWeight: 600 },
      labelLine: { length: 10, length2: 8 },
      data: [{ name: 'Actifs', value: active }, { name: 'Désactivés', value: disabled }],
    }],
  };
}

function optionAccountsByClass(accountsByClass, th) {
  const classes = Object.entries(accountsByClass || {})
    .map(([classe, nombre]) => ({ classe: Number(classe), nombre: Number(nombre) || 0 }))
    .sort((a, b) => a.classe - b.classe);
  const maximum = Math.max(0, ...classes.map((classe) => classe.nombre));
  const formatNombre = (value) => new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 0 }).format(value);
  return {
    color: th.color[3] ? [th.color[3]] : th.color,
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      valueFormatter: (value) => `${formatNombre(value)} compte${Number(value) > 1 ? 's' : ''}`,
      ...th.tooltipSurfaces,
    },
    grid: { left: 76, right: 42, top: 12, bottom: 20 },
    xAxis: {
      type: 'value',
      min: 0,
      max: Math.max(1, Math.ceil(maximum * 1.2)),
      minInterval: 1,
      ...th.axis,
      axisLabel: { ...th.axis.axisLabel, formatter: formatNombre },
    },
    yAxis: {
      type: 'category',
      data: classes.map((classe) => `Classe ${classe.classe}`),
      inverse: true,
      axisTick: { show: false },
      ...th.axis,
    },
    series: [{
      name: 'Comptes généraux',
      type: 'bar',
      data: classes.map((classe) => classe.nombre),
      barMaxWidth: 22,
      showBackground: true,
      backgroundStyle: { color: th.axis.axisLine.lineStyle.color },
      label: { show: true, position: 'right', color: th.axis.axisLabel.color, fontWeight: 600, formatter: ({ value }) => formatNombre(value) },
      itemStyle: { borderRadius: [0, 6, 6, 0] },
    }],
  };
}

function optionAdminEntries(entriesByMonth, th) {
  const entries = new Map((entriesByMonth || []).map((entry) => [Number(entry.month), entry]));
  const validated = MOIS.map((_, index) => Number(entries.get(index + 1)?.entriesValidated) || 0);
  const drafts = MOIS.map((_, index) => Number(entries.get(index + 1)?.entriesDraft) || 0);
  const formatNombre = (value) => new Intl.NumberFormat('fr-FR', { maximumFractionDigits: 0 }).format(value);
  return {
    color: [th.color[1], th.color[0]],
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      valueFormatter: (value) => `${formatNombre(value)} écriture${Number(value) > 1 ? 's' : ''}`,
      ...th.tooltipSurfaces,
    },
    legend: th.legend,
    grid: { left: 48, right: 16, top: 20, bottom: 50 },
    xAxis: { type: 'category', data: MOIS, ...th.axis },
    yAxis: {
      type: 'value',
      minInterval: 1,
      ...th.axis,
      axisLabel: { ...th.axis.axisLabel, formatter: formatNombre },
    },
    series: [
      { name: 'Validées', type: 'bar', data: validated, barMaxWidth: 24, itemStyle: { borderRadius: [5, 5, 0, 0] } },
      { name: 'Brouillons', type: 'bar', data: drafts, barMaxWidth: 24, itemStyle: { borderRadius: [5, 5, 0, 0] } },
    ],
  };
}

export default function DashboardShell({ role, title, intro, kpiConfig, links = [], children }) {
  const { resolved } = useTheme();
  const [filtres, setFiltres] = useState({});
  const { donnees, chargement, erreur, actualiseLe, actualiser } = useDashboard(role, filtres);
  const monthly = donnees?.monthly || [];
  const centres = donnees?.centres || [];
  const isControleur = role === 'CONTROLEUR';
  const isAdmin = role === 'ADMIN';
  const statuses = donnees?.invoiceStatuses || {};
  const usersByStatus = donnees?.usersByStatus || {};
  const accountsByClass = donnees?.accountsByClass || {};
  const entriesByMonth = donnees?.entriesByMonth || [];
  const theme = useMemo(() => themeGraphique(), [resolved]);
  const chartTendance = useMemo(() => (theme ? optionTendance(monthly, theme) : null), [monthly, theme]);
  const chartCentres = useMemo(() => (theme ? optionCentres(donnees?.centres || [], theme) : null), [donnees?.centres, theme]);
  const chartStatuts = useMemo(() => (theme ? optionStatuts(statuses, theme) : null), [statuses, theme]);
  const chartRoles = useMemo(() => (theme ? optionRoles(donnees?.usersByRole, theme) : null), [donnees?.usersByRole, theme]);
  const chartAdminStatuses = useMemo(() => (theme ? optionAdminStatuses(usersByStatus, theme) : null), [usersByStatus, theme]);
  const chartAccountsByClass = useMemo(() => (theme ? optionAccountsByClass(accountsByClass, theme) : null), [accountsByClass, theme]);
  const chartAdminEntries = useMemo(() => (theme ? optionAdminEntries(entriesByMonth, theme) : null), [entriesByMonth, theme]);

  function modifierFiltre(event) {
    setFiltres((current) => ({ ...current, [event.target.name]: event.target.value }));
  }

  return (
    <section className={`dashboard-page dashboard-page-${role.toLowerCase()}`}>
      <header className="entete-page dashboard-header">
        <div><p className="date-du-jour">{isAdmin ? 'Administration' : 'Analyse financière'}</p><h1>{title}</h1><p className="dashboard-intro">{intro}</p></div>
        <div className="dashboard-actions"><button type="button" className="btn btn-secondaire" onClick={actualiser}>Actualiser</button><span className="texte-secondaire">{actualiseLe ? `Mis à jour à ${actualiseLe.toLocaleTimeString('fr-FR', { hour: '2-digit', minute: '2-digit' })}` : 'Chargement...'}</span></div>
      </header>

      <div className="dashboard-filtres" aria-label="Filtres du tableau de bord">
        <label className="champ"><span className="champ-label">Du</span><input className="input" type="date" name="dateFrom" onChange={modifierFiltre} /></label>
        <label className="champ"><span className="champ-label">Au</span><input className="input" type="date" name="dateTo" onChange={modifierFiltre} /></label>
      </div>

      <MessageErreur message={erreur} onRetry={actualiser} />
      {chargement && !donnees ? <div className="dashboard-skeleton dashboard-skeleton-large" /> : donnees && (
        <>
          <div className="dashboard-kpi-grid">
            {kpiConfig.map(({ key, label, tone, caption, icon, format, showVariation }) => (
              <KpiCard
                key={key}
                label={label}
                caption={caption}
                icon={icon}
                format={format}
                showVariation={showVariation}
                tone={tone}
                kpi={donnees.kpis?.[key]}
              />
            ))}
          </div>
          <div className={`dashboard-chart-grid${isAdmin ? ' dashboard-admin-chart-grid' : ''}`}>
            {isAdmin ? (
              <>
                <ChartCard title="Utilisateurs par rôle" subtitle="Répartition des accès au système" option={chartRoles} empty={!Object.values(donnees.usersByRole || {}).some((count) => Number(count) > 0)} />
                <ChartCard title="État des accès" subtitle="Comptes actifs et désactivés" option={chartAdminStatuses} empty={!Object.values(usersByStatus).some((count) => Number(count) > 0)} />
                <ChartCard title="Comptes par classe" subtitle="Répartition du référentiel CGNC" option={chartAccountsByClass} empty={!Object.values(accountsByClass).some((count) => Number(count) > 0)} />
                <ChartCard title="Activité comptable" subtitle="Écritures validées et brouillons par mois" option={chartAdminEntries} empty={!entriesByMonth.some((entry) => Number(entry.entriesValidated) > 0 || Number(entry.entriesDraft) > 0)} />
              </>
            ) : (
              <>
                {!isControleur && <ChartCard title="Tendance mensuelle" subtitle="Produits et charges validés" option={chartTendance} />}
                {!isControleur && <ChartCard title="Répartition des factures" subtitle="Tous statuts confondus" option={chartStatuts} empty={!Object.keys(statuses).length} />}
                {isControleur && <ChartCard title="Budget par centre de coûts" subtitle="Comparaison du prévu et du réel" option={chartCentres} empty={!donnees.centres?.length} />}
              </>
            )}
          </div>
          {isAdmin && links.length > 0 && (
            <nav className="dashboard-admin-quicklinks carte" aria-label="Actions administratives">
              <header className="dashboard-admin-quicklinks-header">
                <h2>Actions rapides</h2>
                <p className="texte-secondaire">Accédez directement aux outils d’administration.</p>
              </header>
              <div className="dashboard-admin-link-list">
                {links.map((link) => (
                  <Link className="dashboard-admin-link" to={link.to} key={link.to}>
                    <span className="dashboard-admin-link-icon"><Icone nom={link.icon} taille={19} /></span>
                    <span className="dashboard-admin-link-copy">
                      <strong>{link.label}</strong>
                      <small>{link.description}</small>
                    </span>
                    <Icone nom="fleche" taille={18} className="dashboard-admin-link-arrow" />
                  </Link>
                ))}
              </div>
            </nav>
          )}
          {isControleur && (
            <nav className="dashboard-controleur-quicklinks carte" aria-label="Outils de contrôle de gestion">
              <header>
                <div>
                  <h2>Outils de pilotage</h2>
                  <p className="texte-secondaire">Accédez rapidement aux principaux espaces de gestion.</p>
                </div>
              </header>
              <div className="dashboard-controleur-link-list">
                {links.map((link) => (
                  <Link className="dashboard-controleur-link" to={link.to} key={link.to}>
                    <span className="dashboard-controleur-link-icon"><Icone nom={link.icon} taille={19} /></span>
                    <span className="dashboard-controleur-link-copy">
                      <strong>{link.label}</strong>
                      <small>{link.description}</small>
                    </span>
                    <Icone nom="fleche" taille={17} className="dashboard-controleur-link-arrow" />
                  </Link>
                ))}
              </div>
            </nav>
          )}
          {isControleur && (
            <section className="dashboard-centres-panel carte" aria-label="Situation par centre de coûts">
              <header className="dashboard-centres-header">
                <div>
                  <h2>Suivi des centres de coûts</h2>
                  <p className="texte-secondaire">{centres.length} centre{centres.length > 1 ? 's' : ''} suivi{centres.length > 1 ? 's' : ''}</p>
                </div>
                <Link to="/centres-cout">Tous les centres <Icone nom="fleche" taille={16} /></Link>
              </header>
              {centres.length > 0 ? (
                <div className="dashboard-centre-list">
                  {centres.map((centre) => (
                    <Link className="dashboard-centre-row" key={centre.id} to="/centres-cout">
                      <span><b>{centre.code}</b> {centre.label}</span>
                      <span>{formatMAD(centre.actual)} / {formatMAD(centre.budget)} MAD</span>
                      <strong className={centre.variance > 0 ? 'trend-defavorable' : 'trend-favorable'}>{formatPct(centre.consumptionPct)}%</strong>
                    </Link>
                  ))}
                </div>
              ) : <p className="dashboard-centres-empty">Aucun centre de coûts disponible pour cette période.</p>}
            </section>
          )}
          {links.length > 0 && !isAdmin && !isControleur && <nav className="dashboard-quick-links" aria-label="Accès rapides">{links.map((link) => <Link className="btn btn-secondaire" to={link.to} key={link.to}>{link.label}</Link>)}</nav>}
          {children}
        </>
      )}
    </section>
  );
}