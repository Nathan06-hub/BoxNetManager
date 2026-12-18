package service;

import model.*;

import java.io.Serializable;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * Service métier principal gérant les appareils connectés, les sessions, la simulation et les notifications.
 */
public class BoxInternetService implements Surveillable, Exportable, Serializable {
    private static final long serialVersionUID = 1L;

    private String nomBox;
    private String ssidWifi;
    private String adresseIpPasserelle;
    private int capaciteMax;

    private final Map<String, AppareilConnecte> appareils;
    private final List<SessionConnexion> historiqueSessions;
    private final List<BoxEvent> journalEvenements;
    private transient List<BoxEventListener> ecouteurs;
    private int prochainOctetIp;

    public BoxInternetService(String nomBox, String ssidWifi, String adresseIpPasserelle, int capaciteMax) {
        this.nomBox = nomBox;
        this.ssidWifi = ssidWifi;
        this.adresseIpPasserelle = adresseIpPasserelle;
        this.capaciteMax = Math.max(1, capaciteMax);
        this.appareils = new LinkedHashMap<>();
        this.historiqueSessions = new ArrayList<>();
        this.journalEvenements = new ArrayList<>();
        this.ecouteurs = new CopyOnWriteArrayList<>();
        this.prochainOctetIp = 10;
    }

    private List<BoxEventListener> getEcouteurs() {
        if (ecouteurs == null) {
            ecouteurs = new CopyOnWriteArrayList<>();
        }
        return ecouteurs;
    }

    @Override
    public void ajouterEcouteur(BoxEventListener listener) {
        if (listener != null && !getEcouteurs().contains(listener)) {
            getEcouteurs().add(listener);
        }
    }

    @Override
    public void retirerEcouteur(BoxEventListener listener) {
        getEcouteurs().remove(listener);
    }

    @Override
    public void notifierEcouteurs(BoxEvent event) {
        if (event.getType() != TypeEvenementBox.SIMULATION_TICK) {
            journalEvenements.add(event);
        }
        for (BoxEventListener listener : getEcouteurs()) {
            listener.onBoxEvent(event);
        }
    }

    public synchronized void ajouterAppareil(AppareilConnecte appareil) {
        if (appareil == null) {
            throw new IllegalArgumentException("L'appareil ne peut pas être null.");
        }
        String mac = appareil.getAdresseMac();
        if (appareils.containsKey(mac)) {
            throw new IllegalArgumentException("Un appareil avec l'adresse MAC " + mac + " existe déjà.");
        }
        if ("Non attribuée".equals(appareil.getAdresseIp())) {
            appareil.setAdresseIp(genererAdresseIp());
        } else {
            validerIpDansSousReseau(appareil.getAdresseIp());
            if (adresseIpEstUtilisee(appareil.getAdresseIp())) {
                throw new IllegalArgumentException("L'adresse IP " + appareil.getAdresseIp() + " est déjà attribuée.");
            }
        }
        appareils.put(mac, appareil);
        notifierEcouteurs(new BoxEvent(
                TypeEvenementBox.AJOUT_APPAREIL,
                appareil,
                "Appareil ajouté : " + appareil.getNom() + " (" + mac + ")"));
    }

    public synchronized void connecterAppareil(String adresseMac) {
        AppareilConnecte appareil = obtenirAppareil(adresseMac);
        if (appareil.getStatut() == StatutAppareil.CONNECTE) {
            return;
        }
        try {
            appareil.verifierAcces();
        } catch (AppareilBloqueException | QuotaDepasseException ex) {
            notifierEcouteurs(new BoxEvent(TypeEvenementBox.ERREUR, appareil, ex.getMessage()));
            throw ex;
        }
        long nbConnectes = getNombreConnectes();
        if (nbConnectes >= capaciteMax) {
            CapaciteBoxAtteinteException ex = new CapaciteBoxAtteinteException(
                    "Capacité maximale de la box atteinte (" + nbConnectes + "/" + capaciteMax + ").",
                    capaciteMax,
                    (int) nbConnectes);
            notifierEcouteurs(new BoxEvent(TypeEvenementBox.ERREUR, appareil, ex.getMessage()));
            throw ex;
        }
        if ("Non attribuée".equals(appareil.getAdresseIp())) {
            appareil.setAdresseIp(genererAdresseIp());
        }
        appareil.connecter();
        historiqueSessions.add(new SessionConnexion(appareil));
        notifierEcouteurs(new BoxEvent(
                TypeEvenementBox.CONNEXION,
                appareil,
                appareil.getNom() + " connecté (IP: " + appareil.getAdresseIp() + ")"));
    }

    public synchronized void deconnecterAppareil(String adresseMac, String motif) {
        AppareilConnecte appareil = obtenirAppareil(adresseMac);
        if (appareil.getStatut() != StatutAppareil.CONNECTE) {
            return;
        }
        appareil.deconnecter();
        cloturerSessionActive(adresseMac, motif != null ? motif : "Déconnexion manuelle");
        notifierEcouteurs(new BoxEvent(
                TypeEvenementBox.DECONNEXION,
                appareil,
                appareil.getNom() + " déconnecté (" + (motif != null ? motif : "manuel") + ")"));
    }

    public synchronized void bloquerAppareil(String adresseMac) {
        AppareilConnecte appareil = obtenirAppareil(adresseMac);
        if (appareil.getStatut() == StatutAppareil.CONNECTE) {
            cloturerSessionActive(adresseMac, "Blocage administrateur");
        }
        appareil.bloquer();
        notifierEcouteurs(new BoxEvent(
                TypeEvenementBox.BLOCAGE,
                appareil,
                "Appareil bloqué : " + appareil.getNom() + " (" + adresseMac + ")"));
    }

    public synchronized void debloquerAppareil(String adresseMac) {
        AppareilConnecte appareil = obtenirAppareil(adresseMac);
        if (appareil.getStatut() == StatutAppareil.BLOQUE) {
            appareil.debloquer();
            notifierEcouteurs(new BoxEvent(
                    TypeEvenementBox.DEBLOCAGE,
                    appareil,
                    "Appareil débloqué : " + appareil.getNom() + " (" + adresseMac + ")"));
        }
    }

    public synchronized void reinitialiserQuota(String adresseMac) {
        AppareilConnecte appareil = obtenirAppareil(adresseMac);
        appareil.reinitialiserQuota();
        notifierEcouteurs(new BoxEvent(
                TypeEvenementBox.REINITIALISATION_QUOTA,
                appareil,
                "Quota réinitialisé pour " + appareil.getNom()));
    }

    public synchronized void modifierPriorite(String adresseMac, int nouvellePriorite) {
        AppareilConnecte appareil = obtenirAppareil(adresseMac);
        appareil.setPrioriteManuelle(nouvellePriorite);
        notifierEcouteurs(new BoxEvent(
                TypeEvenementBox.PRIORITE_MODIFIEE,
                appareil,
                "Priorité de " + appareil.getNom() + " définie à " + appareil.calculerPrioriteReseau()));
    }

    public synchronized void modifierAppareil(String adresseMac, String nouveauNom, String nouvelleIp,
                                                double nouveauQuota, boolean economieDonnees) {
        AppareilConnecte appareil = obtenirAppareil(adresseMac);
        if (nouveauNom == null || nouveauNom.isBlank()) {
            throw new IllegalArgumentException("Le nom de l'appareil ne peut pas être vide.");
        }
        if (nouveauQuota <= 0) {
            throw new IllegalArgumentException("Le quota maximal doit être strictement positif.");
        }
        if (nouvelleIp != null && !nouvelleIp.isBlank() && !"Non attribuée".equals(nouvelleIp.trim())) {
            String ip = nouvelleIp.trim();
            AppareilConnecte.validerAdresseIp(ip);
            validerIpDansSousReseau(ip);
            boolean utiliseeParAutre = appareils.values().stream()
                    .anyMatch(a -> !a.getAdresseMac().equals(appareil.getAdresseMac()) && ip.equals(a.getAdresseIp()));
            if (utiliseeParAutre) {
                throw new IllegalArgumentException("L'adresse IP " + ip + " est déjà attribuée à un autre appareil.");
            }
            appareil.setAdresseIp(ip);
        }
        appareil.setNom(nouveauNom.trim());
        appareil.setQuotaMoMax(nouveauQuota);
        if (appareil instanceof Smartphone smartphone) {
            smartphone.setModeEconomieDonnees(economieDonnees);
        }
    }

    /**
     * Simule un tick de trafic réseau proportionnel au débit effectif (influencé par la priorité QoS).
     */
    public synchronized void simulerTraficTick(long secondesEcoulees) {
        Random random = new Random();
        List<AppareilConnecte> actifs = getAppareilsActifs();
        for (AppareilConnecte appareil : actifs) {
            boolean etaitProcheAvant = appareil.isProcheQuota();
            appareil.incrementerDuree(secondesEcoulees);
            double facteur = 0.2 + random.nextDouble() * 0.8;
            double deltaMo = (appareil.getDebitEffectifMbps() / 80.0) * facteur * Math.max(1, secondesEcoulees);
            try {
                appareil.ajouterConsommation(deltaMo);
                mettreAJourSessionActive(appareil.getAdresseMac(), deltaMo);
                if (!etaitProcheAvant && appareil.isProcheQuota()) {
                    notifierEcouteurs(new BoxEvent(
                            TypeEvenementBox.ALERTE_QUOTA,
                            appareil,
                            String.format("Alerte quota (>80%%) pour %s : %.1f / %.1f Mo",
                                    appareil.getNom(), appareil.getConsommationMo(), appareil.getQuotaMoMax())));
                }
            } catch (QuotaDepasseException ex) {
                mettreAJourSessionActive(appareil.getAdresseMac(), deltaMo);
                appareil.deconnecter();
                cloturerSessionActive(appareil.getAdresseMac(), "Quota dépassé");
                notifierEcouteurs(new BoxEvent(TypeEvenementBox.QUOTA_DEPASSE, appareil, ex.getMessage()));
            }
        }
        notifierEcouteurs(new BoxEvent(
                TypeEvenementBox.SIMULATION_TICK,
                null,
                "Tick simulation (" + actifs.size() + " actif(s))"));
    }

    public List<AppareilConnecte> getAppareilsActifs() {
        return appareils.values().stream()
                .filter(a -> a.getStatut() == StatutAppareil.CONNECTE)
                .collect(Collectors.toList());
    }

    public List<AppareilConnecte> getAppareilsTriesParConsommation() {
        return appareils.values().stream()
                .sorted(Comparator.comparingDouble(AppareilConnecte::getConsommationMo).reversed())
                .collect(Collectors.toList());
    }

    public double calculerBandePassanteGlobaleMbps() {
        return appareils.values().stream()
                .filter(a -> a.getStatut() == StatutAppareil.CONNECTE)
                .mapToDouble(AppareilConnecte::getDebitEffectifMbps)
                .sum();
    }

    public List<AppareilConnecte> rechercherAppareils(String critere, String typeFiltre, StatutAppareil statutFiltre) {
        return appareils.values().stream()
                .filter(a -> a.correspondCritere(critere, statutFiltre))
                .filter(a -> typeFiltre == null || typeFiltre.equals("Tous") || a.getTypeAppareil().equals(typeFiltre))
                .collect(Collectors.toList());
    }

    public long getNombreConnectes() {
        return appareils.values().stream()
                .filter(a -> a.getStatut() == StatutAppareil.CONNECTE)
                .count();
    }

    public long getNombreBloques() {
        return appareils.values().stream()
                .filter(a -> a.getStatut() == StatutAppareil.BLOQUE)
                .count();
    }

    public double getConsommationCumuleeMo() {
        return appareils.values().stream()
                .mapToDouble(AppareilConnecte::getConsommationMo)
                .sum();
    }

    public AppareilConnecte obtenirAppareil(String adresseMac) {
        if (adresseMac == null) {
            throw new IllegalArgumentException("Adresse MAC requise.");
        }
        AppareilConnecte appareil = appareils.get(adresseMac.trim().toUpperCase());
        if (appareil == null) {
            throw new IllegalArgumentException("Aucun appareil trouvé pour l'adresse MAC : " + adresseMac);
        }
        return appareil;
    }

    private void mettreAJourSessionActive(String adresseMac, double deltaMo) {
        for (int i = historiqueSessions.size() - 1; i >= 0; i--) {
            SessionConnexion session = historiqueSessions.get(i);
            if (session.isActive() && session.getAdresseMac().equals(adresseMac)) {
                session.ajouterConsommation(deltaMo);
                return;
            }
        }
    }

    private void cloturerSessionActive(String adresseMac, String motif) {
        for (int i = historiqueSessions.size() - 1; i >= 0; i--) {
            SessionConnexion session = historiqueSessions.get(i);
            if (session.isActive() && session.getAdresseMac().equals(adresseMac)) {
                session.cloturer(motif);
                return;
            }
        }
    }

    private void validerIpDansSousReseau(String ip) {
        if (ip.equals(adresseIpPasserelle)) {
            throw new IllegalArgumentException(
                    "L'adresse IP " + ip + " est réservée à la passerelle de la box.");
        }
        if (adresseIpPasserelle != null && adresseIpPasserelle.contains(".")) {
            String prefixeBox = adresseIpPasserelle.substring(0, adresseIpPasserelle.lastIndexOf('.') + 1);
            if (!ip.startsWith(prefixeBox)) {
                throw new IllegalArgumentException(
                        "L'adresse IP " + ip + " est hors du sous-réseau de la box (" + prefixeBox + "x).");
            }
            int dernierOctet = Integer.parseInt(ip.substring(ip.lastIndexOf('.') + 1));
            if (dernierOctet == 0 || dernierOctet == 255) {
                throw new IllegalArgumentException(
                        "L'adresse IP " + ip + " est une adresse réseau ou de diffusion invalide.");
            }
        }
    }

    private boolean adresseIpEstUtilisee(String ip) {
        return appareils.values().stream()
                .anyMatch(a -> ip.equals(a.getAdresseIp()));
    }

    private String genererAdresseIp() {
        String prefixe = "192.168.1.";
        if (adresseIpPasserelle != null && adresseIpPasserelle.contains(".")) {
            int dernierPoint = adresseIpPasserelle.lastIndexOf('.');
            prefixe = adresseIpPasserelle.substring(0, dernierPoint + 1);
        }
        for (int essais = 0; essais < 241; essais++) {
            String ip = prefixe + prochainOctetIp;
            prochainOctetIp++;
            if (prochainOctetIp > 250) {
                prochainOctetIp = 10;
            }
            if (!adresseIpEstUtilisee(ip) && !ip.equals(adresseIpPasserelle)) {
                return ip;
            }
        }
        throw new IllegalStateException("Plage d'adresses IP DHCP saturée.");
    }

    @Override
    public String exporterCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("ID_SESSION;NOM;TYPE;MAC;IP;DEBUT;FIN;CONSOMMATION_MO;MOTIF\n");
        for (SessionConnexion s : historiqueSessions) {
            sb.append(s.exporterCsv()).append("\n");
        }
        return sb.toString();
    }

    @Override
    public String exporterJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n");
        sb.append(String.format("  \"nomBox\": \"%s\",\n", nomBox));
        sb.append(String.format("  \"ssidWifi\": \"%s\",\n", ssidWifi));
        sb.append(String.format("  \"passerelle\": \"%s\",\n", adresseIpPasserelle));
        sb.append(String.format("  \"capaciteMax\": %d,\n", capaciteMax));
        sb.append("  \"appareils\": [\n");
        List<AppareilConnecte> listeAppareils = getListeAppareils();
        for (int i = 0; i < listeAppareils.size(); i++) {
            AppareilConnecte a = listeAppareils.get(i);
            sb.append(String.format(Locale.US,
                    "    {\"id\":\"%s\",\"nom\":\"%s\",\"type\":\"%s\",\"mac\":\"%s\",\"ip\":\"%s\",\"statut\":\"%s\",\"consommationMo\":%.2f,\"quotaMoMax\":%.2f,\"priorite\":%d,\"debitEffectifMbps\":%.2f}",
                    a.getId(),
                    a.getNom().replace("\"", "\\\""),
                    a.getTypeAppareil().replace("\"", "\\\""),
                    a.getAdresseMac(),
                    a.getAdresseIp(),
                    a.getStatut().GetLibelle(),
                    a.getConsommationMo(),
                    a.getQuotaMoMax(),
                    a.calculerPrioriteReseau(),
                    a.getDebitEffectifMbps()));
            if (i < listeAppareils.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("  ],\n");
        sb.append("  \"sessions\": [\n");
        for (int i = 0; i < historiqueSessions.size(); i++) {
            sb.append("    ").append(historiqueSessions.get(i).exporterJson());
            if (i < historiqueSessions.size() - 1) {
                sb.append(",");
            }
            sb.append("\n");
        }
        sb.append("  ]\n}");
        return sb.toString();
    }

    public Map<String, AppareilConnecte> getAppareils() {
        return Collections.unmodifiableMap(appareils);
    }

    public List<AppareilConnecte> getListeAppareils() {
        return new ArrayList<>(appareils.values());
    }

    public List<SessionConnexion> getHistoriqueSessions() {
        return Collections.unmodifiableList(historiqueSessions);
    }

    public List<BoxEvent> getJournalEvenements() {
        return Collections.unmodifiableList(journalEvenements);
    }

    public String getNomBox() {
        return nomBox;
    }

    public void setNomBox(String nomBox) {
        this.nomBox = nomBox;
    }

    public String getSsidWifi() {
        return ssidWifi;
    }

    public void setSsidWifi(String ssidWifi) {
        this.ssidWifi = ssidWifi;
    }

    public String getAdresseIpPasserelle() {
        return adresseIpPasserelle;
    }

    public void setAdresseIpPasserelle(String adresseIpPasserelle) {
        this.adresseIpPasserelle = adresseIpPasserelle;
    }

    public int getCapaciteMax() {
        return capaciteMax;
    }

    public void setCapaciteMax(int capaciteMax) {
        this.capaciteMax = Math.max(1, capaciteMax);
    }
}
