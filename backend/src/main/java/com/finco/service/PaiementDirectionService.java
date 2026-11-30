package com.finco.service;

import com.finco.audit.ActionAudit;
import com.finco.audit.AuditService;
import com.finco.audit.DiffAudit;
import com.finco.dto.PaiementDirectionResponse;
import com.finco.dto.PaiementRequest;
import com.finco.dto.AllocationPaiementRequest;
import com.finco.entity.AllocationPaiement;
import com.finco.entity.Facture;
import com.finco.entity.Paiement;
import com.finco.entity.Utilisateur;
import com.finco.entity.enums.ModePaiement;
import com.finco.entity.enums.Role;
import com.finco.entity.enums.StatutFacture;
import com.finco.exception.ConflitMetierException;
import com.finco.exception.RegleMetierException;
import com.finco.exception.RessourceIntrouvableException;
import com.finco.notification.NotificationEvenement;
import com.finco.notification.SeveriteNotification;
import com.finco.notification.TypeNotification;
import com.finco.repository.AllocationPaiementRepository;
import com.finco.repository.FactureRepository;
import com.finco.repository.PaiementRepository;
import com.finco.repository.UtilisateurRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

import java.util.List;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Set;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.LinkedHashMap;

@Service
@Transactional
public class PaiementDirectionService {
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final PaiementRepository paiementRepository;
    private final AllocationPaiementRepository allocationRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final FactureRepository factureRepository;
    private final ApplicationEventPublisher evenementPublisher;
    private final AuditService auditService;

    public PaiementDirectionService(PaiementRepository paiementRepository,
                                    AllocationPaiementRepository allocationRepository,
                                    UtilisateurRepository utilisateurRepository,
                                    FactureRepository factureRepository,
                                    ApplicationEventPublisher evenementPublisher,
                                    AuditService auditService) {
        this.paiementRepository = paiementRepository;
        this.allocationRepository = allocationRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.factureRepository = factureRepository;
        this.evenementPublisher = evenementPublisher;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<PaiementDirectionResponse> lister() {
        return paiementRepository.findAllByOrderByDatePaiementDescIdDesc().stream()
                .map(p -> PaiementDirectionResponse.depuis(p, allocations(p)))
                .toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PaiementDirectionResponse creer(PaiementRequest request) {
        if (request == null || request.datePaiement() == null) {
            throw new RegleMetierException("datePaiement", "La date du paiement est obligatoire.");
        }
        if (request.datePaiement().isAfter(LocalDate.now())) {
            throw new RegleMetierException("datePaiement", "La date du paiement ne peut pas être dans le futur.");
        }
        ModePaiement mode = modeDepuis(request.mode());
        AllocationsCalculees calcule = preparerAllocations(request.allocations());

        Paiement paiement = new Paiement(request.datePaiement(), calcule.total(), mode);
        // La création vaut soumission : le paiement part immédiatement en validation.
        paiement.setDateSoumission(LocalDateTime.now());
        paiementRepository.save(paiement);
        List<AllocationPaiement> allocations = construireAllocations(paiement, calcule);
        allocationRepository.saveAll(allocations);
        evenementPublisher.publishEvent(new NotificationEvenement(
                TypeNotification.PAIEMENT_A_VALIDER,
                SeveriteNotification.WARNING,
                "Un paiement de " + montant(calcule.total()) + " MAD attend votre validation.",
                "/validation-paiements",
                "PAIEMENT",
                paiement.getId(),
                null,
                List.of(NotificationEvenement.Cible.role(Role.DIRECTEUR_FINANCIER))));
        auditService.enregistrer(ActionAudit.PAIEMENT_CREE, "PAIEMENT", paiement.getId(),
                "Paiement du " + paiement.getDatePaiement().format(FORMAT_DATE),
                null,
                DiffAudit.json(Map.of(
                        "montant", paiement.getMontant(),
                        "mode", paiement.getMode().name(),
                        "datePaiement", paiement.getDatePaiement().toString(),
                        "nombreFactures", allocations.size())),
                "Création d'un paiement de " + montant(calcule.total()) + " MAD");
        return PaiementDirectionResponse.depuis(paiement, allocations);
    }

    /**
     * Crée une proposition de paiement (brouillon non soumis) au débit d'une facture
     * d'achat validée. Aucun événement n'est publié : la direction n'est prévenue
     * qu'à la soumission explicite du comptable (RG13).
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PaiementDirectionResponse proposerPaiement(Facture facture) {
        LocalDate datePaiement = facture.getDateEcheance() != null ? facture.getDateEcheance() : LocalDate.now();
        BigDecimal montantTtc = facture.calculerTTC();
        Paiement paiement = paiementRepository.save(new Paiement(datePaiement, montantTtc, ModePaiement.VIREMENT));
        AllocationPaiement allocation = new AllocationPaiement(
                montantTtc.setScale(2, RoundingMode.HALF_UP), paiement, facture);
        allocationRepository.save(allocation);
        auditService.enregistrer(ActionAudit.PAIEMENT_CREE, "PAIEMENT", paiement.getId(),
                "Proposition de paiement du " + paiement.getDatePaiement().format(FORMAT_DATE),
                null,
                DiffAudit.json(Map.of(
                        "montant", paiement.getMontant(),
                        "mode", paiement.getMode().name(),
                        "datePaiement", paiement.getDatePaiement().toString(),
                        "nombreFactures", 1)),
                "Proposition de paiement de " + montant(montantTtc) + " MAD");
        return PaiementDirectionResponse.depuis(paiement, List.of(allocation));
    }

    @Transactional(readOnly = true)
    public List<PaiementDirectionResponse> listerBrouillons() {
        return paiementRepository
                .findByDateSoumissionIsNullAndValideParIsNullAndRejeteParIsNullOrderByDatePaiementDescIdDesc()
                .stream()
                .map(p -> PaiementDirectionResponse.depuis(p, allocations(p)))
                .toList();
    }

    /** Modifie un brouillon non soumis : date, mode et rapprochement de plusieurs factures (RG11). */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PaiementDirectionResponse modifierBrouillon(Long id, PaiementRequest request) {
        Paiement paiement = paiementRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Paiement introuvable (id = " + id + ")."));
        verifierBrouillonNonSoumis(paiement);
        if (request == null || request.datePaiement() == null) {
            throw new RegleMetierException("datePaiement", "La date du paiement est obligatoire.");
        }
        if (request.datePaiement().isAfter(LocalDate.now())) {
            throw new RegleMetierException("datePaiement", "La date du paiement ne peut pas être dans le futur.");
        }
        ModePaiement mode = modeDepuis(request.mode());
        // Les allocations du brouillon sont reconstruites : on supprime les anciennes avant re-calcul.
        allocationRepository.deleteAll(allocationRepository.findAllByPaiementId(id));
        AllocationsCalculees calcule = preparerAllocations(request.allocations());
        paiement.setDatePaiement(request.datePaiement());
        paiement.setMode(mode);
        paiement.setMontant(calcule.total());
        paiementRepository.save(paiement);
        List<AllocationPaiement> allocations = construireAllocations(paiement, calcule);
        allocationRepository.saveAll(allocations);
        return PaiementDirectionResponse.depuis(paiement, allocations);
    }

    /** Soumet un brouillon à la direction financière (déclenche la notification PAIEMENT_A_VALIDER). */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PaiementDirectionResponse soumettre(Long id) {
        Paiement paiement = paiementRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Paiement introuvable (id = " + id + ")."));
        verifierBrouillonNonSoumis(paiement);
        paiement.setDateSoumission(LocalDateTime.now());
        paiementRepository.save(paiement);
        List<AllocationPaiement> allocations = allocations(paiement);
        evenementPublisher.publishEvent(new NotificationEvenement(
                TypeNotification.PAIEMENT_A_VALIDER,
                SeveriteNotification.WARNING,
                "Un paiement de " + montant(paiement.getMontant()) + " MAD attend votre validation.",
                "/validation-paiements",
                "PAIEMENT",
                paiement.getId(),
                null,
                List.of(NotificationEvenement.Cible.role(Role.DIRECTEUR_FINANCIER))));
        return PaiementDirectionResponse.depuis(paiement, allocations);
    }

    /** Supprime un brouillon non soumis et ses allocations. */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void supprimerBrouillon(Long id) {
        Paiement paiement = paiementRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Paiement introuvable (id = " + id + ")."));
        verifierBrouillonNonSoumis(paiement);
        allocationRepository.deleteAll(allocationRepository.findAllByPaiementId(id));
        paiementRepository.delete(paiement);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PaiementDirectionResponse valider(Long id, String email) {
        Paiement paiement = paiementRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Paiement introuvable (id = " + id + ")."));
        if (paiement.getValidePar() == null) {
            List<AllocationPaiement> allocations = allocations(paiement);
            Map<Long, Facture> facturesVerrouillees = new LinkedHashMap<>();
            allocations.stream()
                    .map(a -> a.getFacture().getId())
                    .sorted()
                    .forEach(factureId -> factureRepository.findByIdForUpdate(factureId)
                            .ifPresent(f -> facturesVerrouillees.put(factureId, f)));
            List<BigDecimal> montantsDejaPayes = allocations.stream()
                    .map(a -> allocationRepository.totalAffecteValide(a.getFacture().getId()))
                    .toList();
            Utilisateur valideur = utilisateurRepository.findByEmail(email)
                    .orElseThrow(() -> new RessourceIntrouvableException("Valideur introuvable."));
            paiement.setValidePar(valideur);
            paiementRepository.save(paiement);
            List<Facture> facturesPayees = new ArrayList<>();
            for (int i = 0; i < allocations.size(); i++) {
                AllocationPaiement allocation = allocations.get(i);
                Facture facture = facturesVerrouillees.get(allocation.getFacture().getId());
                if (facture == null) {
                    throw new RessourceIntrouvableException("Une facture affectée au paiement est introuvable.");
                }
                BigDecimal totalPaye = montantsDejaPayes.get(i).add(allocation.getMontantAffecte());
                facture.setStatut(totalPaye.compareTo(facture.calculerTTC()) >= 0
                        ? StatutFacture.PAYEE : StatutFacture.VALIDEE);
                if (facture.getStatut() == StatutFacture.PAYEE) {
                    facturesPayees.add(facture);
                }
            }
            evenementPublisher.publishEvent(new NotificationEvenement(
                    TypeNotification.PAIEMENT_VALIDE,
                    SeveriteNotification.INFO,
                    "Votre paiement du " + paiement.getDatePaiement().format(FORMAT_DATE)
                            + " (" + montant(paiement.getMontant()) + " MAD) a été validé.",
                    "/paiements",
                    "PAIEMENT",
                    paiement.getId(),
                    valideur.getId(),
                    List.of(NotificationEvenement.Cible.role(Role.COMPTABLE))));
            for (Facture facture : facturesPayees) {
                evenementPublisher.publishEvent(new NotificationEvenement(
                        TypeNotification.FACTURE_PAYEE,
                        SeveriteNotification.INFO,
                        "La facture " + facture.getNumero() + " est payée ("
                                + montant(facture.calculerTTC()) + " MAD).",
                        "/factures",
                        "FACTURE",
                        facture.getId(),
                        valideur.getId(),
                        List.of(NotificationEvenement.Cible.role(Role.COMPTABLE))));
                auditService.enregistrer(ActionAudit.FACTURE_PAYEE, "FACTURE", facture.getId(), facture.getNumero(),
                        null, DiffAudit.json(Map.of("statut", StatutFacture.PAYEE.name())),
                        "Facture " + facture.getNumero() + " soldée par le paiement #" + paiement.getId());
            }
            DiffAudit.Diff diff = DiffAudit.comparer(
                    Map.of("valide", false),
                    Map.of("valide", true, "validePar", valideur.getNomComplet()));
            auditService.enregistrer(ActionAudit.PAIEMENT_VALIDE, "PAIEMENT", paiement.getId(),
                    "Paiement du " + paiement.getDatePaiement().format(FORMAT_DATE),
                    diff.ancienneValeur(), diff.nouvelleValeur(),
                    "Validation d'un paiement de " + montant(paiement.getMontant()) + " MAD");
        }
        return PaiementDirectionResponse.depuis(paiement, allocations(paiement));
    }

    /**
     * Rejet d'un paiement par la direction financière. Aucune écriture comptable n'est
     * générée : les factures liées conservent leur statut précédent.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public PaiementDirectionResponse rejeter(Long id, String motif, String email) {
        Paiement paiement = paiementRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Paiement introuvable (id = " + id + ")."));
        if (paiement.getValidePar() != null) {
            throw new ConflitMetierException("Ce paiement est déjà validé : il ne peut plus être rejeté.");
        }
        if (paiement.getRejetePar() != null) {
            throw new ConflitMetierException("Ce paiement a déjà été rejeté.");
        }
        Utilisateur rejeteur = utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new RessourceIntrouvableException("Rejeteur introuvable."));
        paiement.setMotifRejet(motif);
        paiement.setDateRejet(LocalDateTime.now());
        paiement.setRejetePar(rejeteur);
        paiementRepository.save(paiement);
        evenementPublisher.publishEvent(new NotificationEvenement(
                TypeNotification.PAIEMENT_REJETE,
                SeveriteNotification.CRITICAL,
                "Paiement rejeté : " + motif + ".",
                "/paiements",
                "PAIEMENT",
                paiement.getId(),
                rejeteur.getId(),
                List.of(NotificationEvenement.Cible.role(Role.COMPTABLE))));
        DiffAudit.Diff diff = DiffAudit.comparer(
                Map.of("rejete", false),
                Map.of("rejete", true, "motifRejet", motif, "rejetePar", rejeteur.getNomComplet()));
        auditService.enregistrer(ActionAudit.PAIEMENT_REJETE, "PAIEMENT", paiement.getId(),
                "Paiement du " + paiement.getDatePaiement().format(FORMAT_DATE),
                diff.ancienneValeur(), diff.nouvelleValeur(),
                "Rejet du paiement : " + motif);
        return PaiementDirectionResponse.depuis(paiement, allocations(paiement));
    }

    private ModePaiement modeDepuis(String valeur) {
        if (valeur != null) {
            for (ModePaiement mode : ModePaiement.values()) {
                if (mode.name().equals(valeur)) return mode;
            }
        }
        throw new RegleMetierException("mode", "Le mode de paiement est invalide.");
    }

    private BigDecimal verifierMontantAffecte(BigDecimal montant) {
        if (montant.signum() <= 0 || montant.scale() > 2 || montant.precision() - montant.scale() > 13) {
            throw new RegleMetierException("allocations", "Le montant affecté doit être positif, avec deux décimales maximum.");
        }
        return montant.setScale(2, RoundingMode.UNNECESSARY);
    }

    private List<AllocationPaiement> allocations(Paiement paiement) {
        return allocationRepository.findAllByPaiementIdWithFacture(paiement.getId());
    }

    /**
     * Valide et prépare les allocations demandées (contrôles communs à la création
     * et à la modification d'un brouillon) : au moins une facture, factures validées,
     * montant affecté positif ne dépassant pas le solde restant.
     */
    private AllocationsCalculees preparerAllocations(List<AllocationPaiementRequest> allocationsDemandees) {
        if (allocationsDemandees == null || allocationsDemandees.isEmpty()) {
            throw new RegleMetierException("allocations", "Un paiement doit être affecté à au moins une facture.");
        }
        List<AllocationPaiementRequest> demandes = new ArrayList<>(allocationsDemandees);
        if (demandes.stream().anyMatch(a -> a == null || a.factureId() == null || a.montantAffecte() == null)) {
            throw new RegleMetierException("allocations", "Chaque affectation doit préciser une facture et un montant.");
        }
        demandes.sort(Comparator.comparing(AllocationPaiementRequest::factureId));

        BigDecimal total = BigDecimal.ZERO.setScale(2);
        Set<Long> facturesDejaVues = new HashSet<>();
        Map<Long, Facture> facturesSelectionnees = new HashMap<>();
        for (AllocationPaiementRequest allocation : demandes) {
            if (!facturesDejaVues.add(allocation.factureId())) {
                throw new RegleMetierException("allocations", "Une facture ne peut apparaître qu'une seule fois dans un paiement.");
            }
            BigDecimal montant = verifierMontantAffecte(allocation.montantAffecte());
            Facture facture = factureRepository.findByIdForUpdate(allocation.factureId())
                    .orElseThrow(() -> new RegleMetierException("allocations", "Une facture sélectionnée est introuvable."));
            facturesSelectionnees.put(facture.getId(), facture);
            if (facture.getStatut() == StatutFacture.BROUILLON) {
                throw new RegleMetierException("allocations", "Seules les factures validées peuvent être réglées.");
            }
            BigDecimal dejaAffecte = allocationRepository.totalAffecte(facture.getId());
            BigDecimal plafond = facture.calculerTTC();
            if (dejaAffecte.add(montant).compareTo(plafond) > 0) {
                throw new RegleMetierException("allocations",
                        "Le montant affecté dépasse le solde de la facture " + facture.getNumero() + ".");
            }
            total = total.add(montant);
        }
        if (total.precision() - total.scale() > 13) {
            throw new RegleMetierException("allocations", "Le total du paiement dépasse le montant maximal autorisé.");
        }
        return new AllocationsCalculees(total, facturesSelectionnees, demandes);
    }

    private List<AllocationPaiement> construireAllocations(Paiement paiement, AllocationsCalculees calcule) {
        return calcule.demandes().stream()
                .map(a -> new AllocationPaiement(a.montantAffecte().setScale(2), paiement,
                        calcule.factures().get(a.factureId())))
                .toList();
    }

    /** Un brouillon non soumis : ni validé, ni rejeté, jamais soumis à la direction. */
    private void verifierBrouillonNonSoumis(Paiement paiement) {
        if (paiement.getValidePar() != null || paiement.getRejetePar() != null || paiement.getDateSoumission() != null) {
            throw new ConflitMetierException(
                    "Seul un paiement en brouillon non soumis peut être modifié, soumis ou supprimé.");
        }
    }

    /** Résultat du calcul des allocations : total, factures verrouillées et demandes triées. */
    private record AllocationsCalculees(BigDecimal total, Map<Long, Facture> factures,
                                        List<AllocationPaiementRequest> demandes) {
    }

    /** Montant lisible pour un message de notification, ex. "1000.00". */
    private String montant(BigDecimal valeur) {
        return valeur == null ? "0" : valeur.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
