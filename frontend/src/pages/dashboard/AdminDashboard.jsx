import DashboardShell from '../../components/dashboard/DashboardShell';

export default function AdminDashboard() {
  return (
    <DashboardShell
      role="ADMIN"
      title="Gouvernance du système"
      intro="Suivez les accès, le référentiel comptable et l’activité de la plateforme."
      kpiConfig={[
        { key: 'utilisateurs', label: 'Utilisateurs', caption: 'Tous les comptes', icon: 'utilisateurs', format: 'number', showVariation: false },
        { key: 'utilisateursActifs', label: 'Accès actifs', caption: 'Comptes autorisés', icon: 'valide', format: 'number', showVariation: false, tone: 'positive' },
        { key: 'utilisateursDesactives', label: 'Accès désactivés', caption: 'Comptes suspendus', icon: 'verrou', format: 'number', showVariation: false, tone: 'warning' },
        { key: 'comptesGeneraux', label: 'Comptes généraux', caption: 'Référentiel CGNC', icon: 'comptes', format: 'number', showVariation: false },
        { key: 'ecritures', label: 'Écritures validées', caption: 'Sur la période sélectionnée', icon: 'pieces', format: 'number', showVariation: false },
        { key: 'ecrituresBrouillon', label: 'Écritures brouillon', caption: 'Sur la période sélectionnée', icon: 'horloge', format: 'number', showVariation: false, tone: 'warning' },
      ]}
      links={[
        { to: '/utilisateurs', label: 'Gérer les utilisateurs', description: 'Créer et administrer les accès.', icon: 'utilisateurs' },
        { to: '/comptes', label: 'Plan comptable', description: 'Consulter le référentiel des comptes.', icon: 'comptes' },
        { to: '/reclamations', label: 'Traiter les réclamations', description: 'Suivre les demandes en attente.', icon: 'reclamations' },
      ]}
    />
  );
}