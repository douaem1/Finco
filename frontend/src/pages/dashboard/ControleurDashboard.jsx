import DashboardShell from '../../components/dashboard/DashboardShell';

export default function ControleurDashboard() {
  return (
    <DashboardShell
      role="CONTROLEUR"
      title="Contrôle de gestion"
      intro="Suivez les budgets, les coûts et les centres qui nécessitent votre attention."
      kpiConfig={[
        { key: 'budgetTotal', label: 'Budget total', tone: 'neutral' },
        { key: 'reelTotal', label: 'Réel consommé', tone: 'neutral' },
        { key: 'ecartGlobal', label: 'Écart global', tone: 'negative' },
        { key: 'centresEnDepassement', label: 'Centres en dépassement', tone: 'negative' },
      ]}
      links={[
        { to: '/centres-cout', label: 'Centres de coûts', icon: 'centres', description: 'Organisez les unités d’imputation.' },
        { to: '/budgets', label: 'Budgets', icon: 'balance', description: 'Suivez les enveloppes par exercice.' },
        { to: '/demandes-budget', label: 'Demandes de budget', icon: 'demandesBudget', description: 'Examinez les demandes en attente.' },
        { to: '/repartition-couts', label: 'Répartition des coûts', icon: 'repartition', description: 'Lancez les répartitions mensuelles.' },
        { to: '/rapports-analytiques', label: 'Rapports analytiques', icon: 'rapport', description: 'Analysez charges, produits et écarts.' },
      ]}
    />
  );
}