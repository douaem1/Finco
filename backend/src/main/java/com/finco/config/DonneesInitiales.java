package com.finco.config;

import com.finco.audit.ActionAudit;
import com.finco.audit.AuditEvent;
import com.finco.audit.AuditRepository;
import com.finco.audit.ResultatAudit;
import com.finco.dto.ImputationRequest;
import com.finco.entity.Budget;
import com.finco.entity.CentreCout;
import com.finco.entity.CompteGeneral;
import com.finco.entity.DemandeAugmentationBudget;
import com.finco.entity.Exercice;
import com.finco.entity.LigneEcriture;
import com.finco.entity.PieceComptable;
import com.finco.entity.Reclamation;
import com.finco.entity.Utilisateur;
import com.finco.entity.enums.Role;
import com.finco.entity.enums.Sens;
import com.finco.entity.enums.StatutDemandeBudget;
import com.finco.entity.enums.StatutReclamation;
import com.finco.notification.Notification;
import com.finco.notification.NotificationRepository;
import com.finco.notification.SeveriteNotification;
import com.finco.notification.TypeNotification;
import com.finco.repository.BudgetRepository;
import com.finco.repository.CentreCoutRepository;
import com.finco.repository.CompteGeneralRepository;
import com.finco.repository.DemandeBudgetRepository;
import com.finco.repository.ExerciceRepository;
import com.finco.repository.ImputationRepository;
import com.finco.repository.PieceComptableRepository;
import com.finco.repository.ReclamationRepository;
import com.finco.repository.UtilisateurRepository;
import com.finco.service.ImputationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Données de démonstration ajoutées au démarrage si les éléments ciblés
 * n'existent pas déjà. La création de comptes démo est désactivée par défaut.
 *
 * CommandLineRunner : Spring exécute run() automatiquement une fois que
 * tous les Beans sont créés. Ici encore, tout est injecté par constructeur.
 */
@Component
public class DonneesInitiales implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DonneesInitiales.class);
    private static final String MOT_DE_PASSE_DEMO = "admin123";

    private final UtilisateurRepository utilisateurRepository;
    private final CompteGeneralRepository compteRepository;
    private final ExerciceRepository exerciceRepository;
    private final CentreCoutRepository centreCoutRepository;
    private final ImputationRepository imputationRepository;
    private final ImputationService imputationService;
    private final PieceComptableRepository pieceRepository;
    private final BudgetRepository budgetRepository;
    private final DemandeBudgetRepository demandeRepository;
    private final ReclamationRepository reclamationRepository;
    private final NotificationRepository notificationRepository;
    private final AuditRepository auditRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean creerUtilisateursDemo;

    public DonneesInitiales(UtilisateurRepository utilisateurRepository,
                            CompteGeneralRepository compteRepository,
                            ExerciceRepository exerciceRepository,
                            CentreCoutRepository centreCoutRepository,
                            ImputationRepository imputationRepository,
                            ImputationService imputationService,
                            PieceComptableRepository pieceRepository,
                            BudgetRepository budgetRepository,
                            DemandeBudgetRepository demandeRepository,
                            ReclamationRepository reclamationRepository,
                            NotificationRepository notificationRepository,
                            AuditRepository auditRepository,
                            PasswordEncoder passwordEncoder,
                            @Value("${app.donnees-initiales.creer-utilisateurs-demo:false}")
                            boolean creerUtilisateursDemo) {
        this.utilisateurRepository = utilisateurRepository;
        this.compteRepository = compteRepository;
        this.exerciceRepository = exerciceRepository;
        this.centreCoutRepository = centreCoutRepository;
        this.imputationRepository = imputationRepository;
        this.imputationService = imputationService;
        this.pieceRepository = pieceRepository;
        this.budgetRepository = budgetRepository;
        this.demandeRepository = demandeRepository;
        this.reclamationRepository = reclamationRepository;
        this.notificationRepository = notificationRepository;
        this.auditRepository = auditRepository;
        this.passwordEncoder = passwordEncoder;
        this.creerUtilisateursDemo = creerUtilisateursDemo;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (creerUtilisateursDemo) {
            String hache = passwordEncoder.encode(MOT_DE_PASSE_DEMO);
            garantirUtilisateur("Alami", "Karim", "admin@finco.ma", Role.ADMIN, hache);
            garantirUtilisateur("Bennani", "Sara", "comptable@finco.ma", Role.COMPTABLE, hache);
            garantirUtilisateur("Tazi", "Youssef", "controleur@finco.ma", Role.CONTROLEUR, hache);
            garantirUtilisateur("El Idrissi", "Nadia", "daf@finco.ma", Role.DIRECTEUR_FINANCIER, hache);
        } else {
            log.info("Création automatique des utilisateurs de démonstration désactivée.");
        }

        garantirPlanComptable();
        garantirExercice2026();

        garantirCentre("ADM", "Administration", false, BigDecimal.ZERO);
        garantirCentre("BAT", "Bâtiments (loyer)", false, BigDecimal.ZERO);
        garantirCentre("PROD", "Production", true, new BigDecimal("600.00"));
        garantirCentre("COM", "Commercial", true, new BigDecimal("250.00"));
        garantirCentre("DIR", "Direction", true, new BigDecimal("150.00"));

        creerBudgetsDemonstration();
        creerEcrituresDemonstration();
        creerRepartitionsChargesAuxiliairesDemonstration();
        creerDemandesBudgetDemonstration();
        creerReclamationsDemonstration();
        creerNotificationsDemonstration();
        creerAuditDemonstration();
    }

    private void garantirPlanComptable() {
        List<CompteGeneral> comptes = List.of(
                new CompteGeneral("1111", "Capital social", 1),
                new CompteGeneral("1140", "Réserves légales", 1),
                new CompteGeneral("2111", "Frais de constitution", 2),
                new CompteGeneral("2330", "Installations techniques", 2),
                new CompteGeneral("3111", "Stocks de marchandises", 3),
                new CompteGeneral("3421", "Clients", 3),
                new CompteGeneral("34552", "État - TVA récupérable sur les charges", 3),
                new CompteGeneral("4411", "Fournisseurs", 4),
                new CompteGeneral("4432", "Rémunérations dues au personnel", 4),
                new CompteGeneral("4455", "État - TVA facturée", 4),
                new CompteGeneral("5111", "Chèques à encaisser", 5),
                new CompteGeneral("5141", "Banques", 5),
                new CompteGeneral("5161", "Caisse", 5),
                new CompteGeneral("6111", "Achats de marchandises", 6),
                new CompteGeneral("6121", "Achats de matières premières", 6),
                new CompteGeneral("6131", "Locations et charges locatives", 6),
                new CompteGeneral("6136", "Rémunérations d'intermédiaires et honoraires", 6),
                new CompteGeneral("6171", "Rémunérations du personnel", 6),
                new CompteGeneral("7111", "Ventes de marchandises", 7),
                new CompteGeneral("7121", "Ventes de biens et services produits", 7),
                new CompteGeneral("7182", "Produits financiers", 7),
                new CompteGeneral("8111", "Charges non courantes", 8),
                new CompteGeneral("8171", "Pénalités et pertes sur créances", 8));
        for (CompteGeneral compte : comptes) {
            if (compteRepository.findByNumero(compte.getNumero()).isEmpty()) {
                compteRepository.save(compte);
            }
        }
    }

    private void garantirExercice2026() {
        if (exerciceRepository.findByAnnee(2026).isPresent()) {
            return;
        }
        LocalDate debut = LocalDate.of(2026, 1, 1);
        LocalDate fin = LocalDate.of(2026, 12, 31);
        if (exerciceRepository.chevauche(debut, fin, null)) {
            log.warn("L'exercice 2026 n'a pas été créé car ses dates chevauchent un exercice existant.");
            return;
        }
        exerciceRepository.save(new Exercice(2026, debut, fin));
    }

    private void garantirUtilisateur(String nom, String prenom, String email, Role role, String motDePasseHache) {
        if (!utilisateurRepository.existsByEmail(email)) {
            utilisateurRepository.save(new Utilisateur(nom, prenom, email, motDePasseHache, role));
            log.info("Utilisateur de démonstration « {} » ({}) créé.", email, role);
        }
    }

    private void garantirCentre(String code, String libelle, boolean principal, BigDecimal cle) {
        if (!centreCoutRepository.existsByCode(code)) {
            centreCoutRepository.save(new CentreCout(code, libelle, principal, cle));
            log.info("Centre de coûts de démonstration « {} » créé.", code);
        }
    }

    private void creerEcrituresDemonstration() {
        Exercice exercice = exerciceRepository.findByAnnee(2026).orElse(null);
        Utilisateur comptable = utilisateurRepository.findByRoleAndActifTrue(Role.COMPTABLE)
                .stream().findFirst().orElse(null);
        CompteGeneral banque = compteRepository.findByNumero("5141").orElse(null);
        if (exercice == null || comptable == null || banque == null) {
            log.info("Écritures de démonstration ignorées : des données de référence sont absentes.");
            return;
        }

        String[] centres = {"PROD", "COM", "DIR", "PROD", "COM", "DIR",
                "PROD", "COM", "DIR", "PROD", "COM", "DIR"};
        String[] comptesCharges = {"6111", "6136", "6171", "6111", "6136", "6171",
                "6111", "6136", "6171", "6111", "6136", "6171"};
        String[] montantsCharges = {"18000.00", "19500.00", "21000.00", "18500.00", "22500.00", "24000.00",
                "20500.00", "23800.00", "25000.00", "22000.00", "27000.00", "30000.00"};
        String[] montantsProduits = {"32000.00", "35000.00", "37000.00", "34000.00", "39000.00", "41000.00",
                "38000.00", "42000.00", "44000.00", "40000.00", "46000.00", "50000.00"};
        String[] montantsBrouillons = {"2500.00", "3200.00", "2800.00", "3500.00", "4000.00", "3000.00",
                "4200.00", "3800.00", "4500.00", "5000.00", "4800.00", "5500.00"};

        for (int mois = 1; mois <= 12; mois++) {
            String moisFormate = String.format("%02d", mois);
            String numeroMensuel = "DEMO-CO-2026-" + moisFormate + "-";
            CentreCout centre = centreCoutRepository.findByCode(centres[mois - 1]).orElse(null);
            CompteGeneral charge = compteRepository.findByNumero(comptesCharges[mois - 1]).orElse(null);
            CompteGeneral produit = compteRepository.findByNumero(mois % 2 == 0 ? "7121" : "7111").orElse(null);
            if (centre == null || charge == null || produit == null) {
                log.warn("Écritures du mois {} ignorées : compte ou centre de coûts absent.", moisFormate);
                continue;
            }

            creerChargeSiAbsente(numeroMensuel + "03", "Charges opérationnelles - " + moisFormate,
                    LocalDate.of(2026, mois, 2), exercice, comptable, true, charge, centre, banque,
                    new BigDecimal(montantsCharges[mois - 1]));
            creerProduitSiAbsent(numeroMensuel + "04", "Produits - " + moisFormate,
                    LocalDate.of(2026, mois, 3), exercice, comptable, produit, banque,
                    new BigDecimal(montantsProduits[mois - 1]));
            creerChargeSiAbsente(numeroMensuel + "05", "Charge en brouillon - " + moisFormate,
                    LocalDate.of(2026, mois, 4), exercice, comptable, false, charge, centre, banque,
                    new BigDecimal(montantsBrouillons[mois - 1]));
        }

        String[] loyersAuxiliaires = {"10500.00", "10800.00", "11200.00", "11000.00",
                "11500.00", "11800.00", "12000.00", "12300.00", "11900.00", "12000.00",
                "10000.00", "12500.00"};
        String[] personnelAuxiliaire = {"2200.00", "2300.00", "2400.00", "2250.00",
                "2500.00", "2600.00", "2450.00", "2700.00", "2550.00", "2500.00",
                "4000.00", "2800.00"};
        for (int mois = 1; mois <= 12; mois++) {
            String moisFormate = String.format("%02d", mois);
            creerChargeAuxiliaireSiAbsente("DEMO-CO-2026-" + moisFormate + "-01",
                    "Charge auxiliaire de loyer - " + moisFormate,
                    LocalDate.of(2026, mois, 5), exercice, comptable, "6131", "ADM", banque,
                    loyersAuxiliaires[mois - 1]);
            creerChargeAuxiliaireSiAbsente("DEMO-CO-2026-" + moisFormate + "-02",
                    "Charge auxiliaire de personnel - " + moisFormate,
                    LocalDate.of(2026, mois, 6), exercice, comptable, "6171", "BAT", banque,
                    personnelAuxiliaire[mois - 1]);
        }
    }

    private void creerRepartitionsChargesAuxiliairesDemonstration() {
        for (int mois = 1; mois <= 12; mois++) {
            String moisFormate = String.format("%02d", mois);
            String periode = "2026-" + moisFormate;
            boolean chargesAuxiliairesExistantes = pieceRepository.existsByNumero(
                    "DEMO-CO-2026-" + moisFormate + "-01")
                    || pieceRepository.existsByNumero("DEMO-CO-2026-" + moisFormate + "-02");
            if (!chargesAuxiliairesExistantes
                    || !imputationRepository.findAllByPeriodeOrderByCentreSourceCodeAscCentreCibleCodeAsc(periode)
                            .isEmpty()) {
                continue;
            }
            imputationService.repartir(new ImputationRequest(periode));
            log.info("Répartition des charges auxiliaires de démonstration créée pour {}.", periode);
        }
    }

    private void creerChargeAuxiliaireSiAbsente(String numero, String libelle, LocalDate date,
                                                Exercice exercice, Utilisateur comptable,
                                                String numeroCompte, String codeCentre, CompteGeneral banque,
                                                String montant) {
        CompteGeneral charge = compteRepository.findByNumero(numeroCompte).orElse(null);
        CentreCout centre = centreCoutRepository.findByCode(codeCentre).orElse(null);
        if (charge != null && centre != null) {
            creerChargeSiAbsente(numero, libelle, date, exercice, comptable, true,
                    charge, centre, banque, new BigDecimal(montant));
        }
    }

    private void creerChargeSiAbsente(String numero, String libelle, LocalDate date, Exercice exercice,
                                      Utilisateur comptable, boolean validee, CompteGeneral compteCharge,
                                      CentreCout centre, CompteGeneral banque, BigDecimal montant) {
        if (pieceRepository.existsByNumero(numero)) {
            return;
        }
        PieceComptable piece = piece(numero, libelle, date, exercice, comptable, validee);
        piece.ajouterLigne(new LigneEcriture(compteCharge, centre, Sens.DEBIT, montant));
        piece.ajouterLigne(new LigneEcriture(banque, null, Sens.CREDIT, montant));
        pieceRepository.save(piece);
    }

    private void creerProduitSiAbsent(String numero, String libelle, LocalDate date, Exercice exercice,
                                      Utilisateur comptable, CompteGeneral compteProduit,
                                      CompteGeneral banque, BigDecimal montant) {
        if (pieceRepository.existsByNumero(numero)) {
            return;
        }
        PieceComptable piece = piece(numero, libelle, date, exercice, comptable, true);
        piece.ajouterLigne(new LigneEcriture(banque, null, Sens.DEBIT, montant));
        piece.ajouterLigne(new LigneEcriture(compteProduit, null, Sens.CREDIT, montant));
        pieceRepository.save(piece);
    }

    private PieceComptable piece(String numero, String libelle, LocalDate date,
                                 Exercice exercice, Utilisateur utilisateur, boolean validee) {
        PieceComptable piece = new PieceComptable();
        piece.setNumero(numero);
        piece.setLibelle(libelle);
        piece.setDateEcriture(date);
        piece.setExercice(exercice);
        piece.setUtilisateur(utilisateur);
        piece.setValidee(validee);
        return piece;
    }

    private void creerBudgetsDemonstration() {
        String[][] montants = {
                {"ADM", "100000.00"},
                {"BAT", "30000.00"},
                {"PROD", "80000.00"},
                {"COM", "90000.00"},
                {"DIR", "95000.00"}
        };
        for (String[] donnee : montants) {
            CentreCout centre = centreCoutRepository.findByCode(donnee[0]).orElseThrow();
            if (!budgetRepository.existsByCentreCoutIdAndAnnee(centre.getId(), 2026)) {
                budgetRepository.save(new Budget(2026, new BigDecimal(donnee[1]), centre));
            }
        }
    }

    private void creerDemandesBudgetDemonstration() {
        Utilisateur demandeur = utilisateurRepository.findByRoleAndActifTrue(Role.COMPTABLE)
                .stream().findFirst().orElse(null);
        if (demandeur == null) {
            log.info("Demandes de budget ignorées : aucun comptable actif n'existe.");
            return;
        }
        Utilisateur decideur = utilisateurRepository.findByRoleAndActifTrue(Role.CONTROLEUR)
                .stream().findFirst().orElse(null);

        creerDemandeSiAbsente("PROD", demandeur, decideur, "100000.00",
                StatutDemandeBudget.EN_ATTENTE, "Renouvellement des équipements de production");
        if (decideur == null) {
            creerDemandeSiAbsente("COM", demandeur, null, "110000.00",
                    StatutDemandeBudget.EN_ATTENTE, "Renforcement de la campagne commerciale");
            creerDemandeSiAbsente("DIR", demandeur, null, "120000.00",
                    StatutDemandeBudget.EN_ATTENTE, "Augmentation des frais de représentation");
            return;
        }
        creerDemandeSiAbsente("COM", demandeur, decideur, "110000.00",
                StatutDemandeBudget.APPROUVEE, "Renforcement de la campagne commerciale");
        creerDemandeSiAbsente("DIR", demandeur, decideur, "120000.00",
                StatutDemandeBudget.REFUSEE, "Augmentation des frais de représentation");
    }

    private void creerDemandeSiAbsente(String codeCentre, Utilisateur demandeur, Utilisateur decideur,
                                       String montantDemande, StatutDemandeBudget statut, String motif) {
        Budget budget = budgetRepository.findAllByOrderByCentreCoutCodeAscAnneeDesc().stream()
                .filter(item -> item.getAnnee() == 2026
                        && item.getCentreCout().getCode().equals(codeCentre))
                .findFirst().orElse(null);
        if (budget == null || demandeRepository.existsByBudgetId(budget.getId())) {
            return;
        }

        DemandeAugmentationBudget demande = new DemandeAugmentationBudget(
                budget, demandeur, budget.getMontantPrevu(), new BigDecimal(montantDemande), motif);
        if (statut != StatutDemandeBudget.EN_ATTENTE) {
            demande.setDecideur(decideur);
            demande.setStatut(statut);
            demande.setDateDecision(LocalDateTime.now().minusDays(2));
            demande.setReponseControleur(statut == StatutDemandeBudget.APPROUVEE
                    ? "Augmentation approuvée après examen du budget."
                    : "Demande refusée après examen des priorités.");
        }
        demandeRepository.save(demande);
    }

    private void creerReclamationsDemonstration() {
        Utilisateur controleur = utilisateurRepository.findByEmail("ayaraissouni23@gmail.com").orElse(null);
        if (controleur == null || controleur.getRole() != Role.CONTROLEUR) {
            log.warn("Réclamations de démonstration ignorées : l'utilisateur cible n'est pas un contrôleur existant.");
            return;
        }
        Utilisateur administrateur = utilisateurRepository.findByRoleAndActifTrue(Role.ADMIN)
                .stream().findFirst().orElse(null);

        creerReclamationSiAbsente(controleur, null,
                "[DÉMO] Écart de consommation - mars 2026",
                "Le rapport de mars présente un écart de consommation à vérifier pour le centre Production.",
                StatutReclamation.NOUVELLE, null);
        if (administrateur == null) {
            creerReclamationSiAbsente(controleur, null,
                    "[DÉMO] Budget de production - juin 2026",
                    "Merci de vérifier l'évolution du budget de production et les justificatifs associés.",
                    StatutReclamation.NOUVELLE, null);
            creerReclamationSiAbsente(controleur, null,
                    "[DÉMO] Imputation des charges - octobre 2026",
                    "Les charges auxiliaires d'octobre nécessitent une vérification de leur répartition.",
                    StatutReclamation.NOUVELLE, null);
            return;
        }
        creerReclamationSiAbsente(controleur, administrateur,
                "[DÉMO] Budget de production - juin 2026",
                "Merci de vérifier l'évolution du budget de production et les justificatifs associés.",
                StatutReclamation.EN_COURS, null);
        creerReclamationSiAbsente(controleur, administrateur,
                "[DÉMO] Imputation des charges - octobre 2026",
                "Les charges auxiliaires d'octobre ont été examinées et leur répartition est confirmée.",
                StatutReclamation.RESOLUE, "Répartition vérifiée et confirmée par l'administration.");
    }

    private void creerReclamationSiAbsente(Utilisateur auteur, Utilisateur administrateur,
                                           String sujet, String description, StatutReclamation statut,
                                           String reponse) {
        if (reclamationRepository.existsBySujet(sujet)) {
            return;
        }
        Reclamation reclamation = new Reclamation(auteur, sujet, description);
        reclamation.setStatut(statut);
        if (administrateur != null) {
            reclamation.setAdministrateur(administrateur);
        }
        if (reponse != null) {
            reclamation.setReponse(reponse);
        }
        reclamationRepository.save(reclamation);
    }

    /**
     * Quelques notifications d'exemple par rôle pour que la cloche soit visible
     * dès la démonstration. Insérées une seule fois (table vide).
     */
    private void creerNotificationsDemonstration() {
        if (notificationRepository.count() > 0) {
            return;
        }
        notifier("daf@finco.ma", TypeNotification.PAIEMENT_A_VALIDER, SeveriteNotification.WARNING,
                "Un paiement de 12 500,00 MAD attend votre validation.", "/validation-paiements");
        notifier("comptable@finco.ma", TypeNotification.FACTURE_PAYEE, SeveriteNotification.INFO,
                "La facture FAC-DEMO-001 est payée (12 500,00 MAD).", "/factures");
        notifier("controleur@finco.ma", TypeNotification.EXERCICE_CLOTURE, SeveriteNotification.INFO,
                "L'exercice 2026 est clôturé : plus aucune saisie.", "/exercices");
        notifier("daf@finco.ma", TypeNotification.BUDGET_DEPASSE, SeveriteNotification.CRITICAL,
                "Le centre PROD a dépassé son budget planifié.", "/budgets");
        log.info("Notifications de démonstration créées.");
    }

    private void notifier(String email, TypeNotification type, SeveriteNotification severite,
                          String message, String lien) {
        utilisateurRepository.findByEmail(email).ifPresent(destinataire -> {
            Notification notification = new Notification();
            notification.setDestinataire(destinataire);
            notification.setType(type);
            notification.setSeverite(severite);
            notification.setMessage(message);
            notification.setLien(lien);
            notificationRepository.save(notification);
        });
    }

    /**
     * Quelques événements d'audit d'exemple, un par catégorie (plus un échec de
     * connexion), pour que le journal d'audit soit visible dès la démonstration.
     * Insérés une seule fois (table vide).
     */
    private void creerAuditDemonstration() {
        if (auditRepository.count() > 0) {
            return;
        }
        evenementAudit("admin@finco.ma", ActionAudit.CONNEXION_REUSSIE, "UTILISATEUR", null,
                "admin@finco.ma", null, null, "Connexion validée (OTP vérifié)",
                ResultatAudit.SUCCES, "10.0.0.12");
        evenementAudit("comptable@finco.ma", ActionAudit.PIECE_VALIDEE, "PIECE", null,
                "DEMO-CO-2026-11-01", null, null, "Validation de la pièce de loyer",
                ResultatAudit.SUCCES, "10.0.0.21");
        evenementAudit("comptable@finco.ma", ActionAudit.FACTURE_CREEE, "FACTURE", null,
                "FAC-DEMO-001", null, "{\"statut\":\"BROUILLON\"}", "Création d'une facture de démonstration",
                ResultatAudit.SUCCES, "10.0.0.21");
        evenementAudit("daf@finco.ma", ActionAudit.PAIEMENT_VALIDE, "PAIEMENT", null,
                "PAI-DEMO-001", "{\"statut\":\"EN_ATTENTE\"}", "{\"statut\":\"VALIDE\"}",
                "Validation du paiement de démonstration", ResultatAudit.SUCCES, "10.0.0.31");
        evenementAudit("comptable@finco.ma", ActionAudit.EXERCICE_CLOTURE, "EXERCICE", null,
                "Exercice 2025", "{\"statut\":\"OUVERTE\"}", "{\"statut\":\"CLOTUREE\"}",
                "Clôture de l'exercice 2025", ResultatAudit.SUCCES, "10.0.0.21");
        evenementAudit("controleur@finco.ma", ActionAudit.BUDGET_CREE, "BUDGET", null,
                "Budget 2026 PROD", null, "{\"montant\":72000}", "Création du budget du centre PROD",
                ResultatAudit.SUCCES, "10.0.0.41");
        evenementAudit("admin@finco.ma", ActionAudit.UTILISATEUR_CREE, "UTILISATEUR", null,
                "controleur@finco.ma", null, "{\"role\":\"CONTROLEUR\"}", "Création d'un utilisateur",
                ResultatAudit.SUCCES, "10.0.0.12");
        evenementAudit("comptable@finco.ma", ActionAudit.EXPORT_PDF, "GRAND_LIVRE", null,
                "Grand livre", null, null, "Export PDF du grand livre",
                ResultatAudit.SUCCES, "10.0.0.21");
        evenementAudit(null, ActionAudit.CONNEXION_ECHOUEE, "UTILISATEUR", null,
                "i***a@finco.ma", null, null, "Échec de connexion pour i***a@finco.ma",
                ResultatAudit.ECHEC, "203.0.113.9");
        log.info("Événements d'audit de démonstration créés.");
    }

    private void evenementAudit(String email, ActionAudit action, String entiteType, Long entiteId,
                                String reference, String ancienneValeur, String nouvelleValeur,
                                String details, ResultatAudit resultat, String adresseIp) {
        Utilisateur utilisateur = email == null ? null
                : utilisateurRepository.findByEmail(email).orElse(null);
        AuditEvent evenement = AuditEvent.builder()
                .utilisateur(utilisateur != null ? utilisateur.getId() : null,
                        utilisateur != null ? utilisateur.getNomComplet() : null,
                        utilisateur != null ? utilisateur.getRole().name() : null)
                .action(action)
                .entite(entiteType, entiteId, reference)
                .ancienneValeur(ancienneValeur)
                .nouvelleValeur(nouvelleValeur)
                .details(details)
                .resultat(resultat)
                .adresseIp(adresseIp)
                .build();
        auditRepository.save(evenement);
    }
}
