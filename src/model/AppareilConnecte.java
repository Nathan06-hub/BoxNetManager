package model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Classe abstraite représentant un appareil client connecté ou enregistré sur la box internet.
 */
public abstract class AppareilConnecte implements Serializable, Filtrable {
    private static final long serialVersionUID = 1L;

    public static final Pattern MAC_PATTERN = Pattern.compile("^([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}$");
    public static final Pattern IPV4_PATTERN = Pattern.compile(
            "^((25[0-5]|2[0-4]\\d|[01]?\\d\\d?)\\.){3}(25[0-5]|2[0-4]\\d|[01]?\\d\\d?)$");
    public static final double SEUIL_ALERTE_QUOTA = 0.80;

    private final String id;
    private String nom;
    private final String adresseMac;
    private String adresseIp;
    private LocalDateTime dateConnexion;
    private double quotaMoMax;
    private double consommationMo;
    private StatutAppareil statut;
    private int prioriteManuelle;
    private long dureeConnexionSecondes;

    protected AppareilConnecte(String nom, String adresseMac, String adresseIp, double quotaMoMax) {
        validerAdresseMac(adresseMac);
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom de l'appareil ne peut pas être vide.");
        }
        if (quotaMoMax <= 0) {
            throw new IllegalArgumentException("Le quota maximal doit être strictement positif.");
        }
        if (adresseIp != null && !adresseIp.isBlank() && !"Non attribuée".equals(adresseIp.trim())) {
            validerAdresseIp(adresseIp);
        }
        this.id = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.nom = nom.trim();
        this.adresseMac = adresseMac.trim().toUpperCase();
        this.adresseIp = (adresseIp == null || adresseIp.isBlank()) ? "Non attribuée" : adresseIp.trim();
        this.quotaMoMax = quotaMoMax;
        this.consommationMo = 0.0;
        this.statut = StatutAppareil.DECONNECTE;
        this.prioriteManuelle = 0;
        this.dureeConnexionSecondes = 0;
    }

    public static void validerAdresseMac(String adresseMac) {
        if (adresseMac == null || !MAC_PATTERN.matcher(adresseMac.trim()).matches()) {
            throw new AdresseMacInvalideException(
                    adresseMac,
                    "Adresse MAC invalide : '" + adresseMac + "'. Format attendu : XX:XX:XX:XX:XX:XX");
        }
    }

    public static void validerAdresseIp(String adresseIp) {
        if (adresseIp == null || !IPV4_PATTERN.matcher(adresseIp.trim()).matches()) {
            throw new IllegalArgumentException(
                    "Adresse IPv4 invalide : '" + adresseIp + "'. Format attendu : ex. 192.168.1.10");
        }
    }

    public abstract int calculerPrioriteReseau();

    public abstract void verifierAcces() throws AppareilBloqueException, QuotaDepasseException;

    public abstract String getTypeAppareil();

    public abstract double getDebitMaxMbps();

    /**
     * Vérification commune à tous les appareils (blocage et dépassement de quota).
     */
    protected void verifierAccesBase() {
        if (statut == StatutAppareil.BLOQUE) {
            throw new AppareilBloqueException(
                    adresseMac,
                    nom,
                    "Accès refusé : l'appareil '" + nom + "' (" + getTypeAppareil() + ") est bloqué.");
        }
        if (isQuotaDepasse()) {
            throw new QuotaDepasseException(
                    adresseMac,
                    consommationMo,
                    quotaMoMax,
                    "Accès refusé : quota dépassé pour '" + nom + "'.");
        }
    }

    /**
     * Calcule le débit effectif en tenant compte de la priorité réseau QoS (1 à 10).
     */
    public double getDebitEffectifMbps() {
        double facteurPriorite = 0.5 + (calculerPrioriteReseau() * 0.05);
        return getDebitMaxMbps() * facteurPriorite;
    }

    public void connecter() {
        verifierAcces();
        this.statut = StatutAppareil.CONNECTE;
        this.dateConnexion = LocalDateTime.now();
    }

    public void deconnecter() {
        if (this.statut != StatutAppareil.BLOQUE) {
            this.statut = StatutAppareil.DECONNECTE;
        }
    }

    public void bloquer() {
        this.statut = StatutAppareil.BLOQUE;
    }

    public void debloquer() {
        if (this.statut == StatutAppareil.BLOQUE) {
            this.statut = StatutAppareil.DECONNECTE;
        }
    }

    public void reinitialiserQuota() {
        this.consommationMo = 0.0;
    }

    public void ajouterConsommation(double deltaMo) {
        if (deltaMo < 0) {
            return;
        }
        this.consommationMo += deltaMo;
        if (this.consommationMo > this.quotaMoMax) {
            throw new QuotaDepasseException(
                    adresseMac,
                    consommationMo,
                    quotaMoMax,
                    "Quota dépassé pour " + nom + " (" + String.format("%.1f", consommationMo)
                            + " / " + String.format("%.1f", quotaMoMax) + " Mo)");
        }
    }

    public void incrementerDuree(long secondes) {
        if (secondes > 0) {
            this.dureeConnexionSecondes += secondes;
        }
    }

    public boolean isQuotaDepasse() {
        return consommationMo >= quotaMoMax;
    }

    public boolean isProcheQuota() {
        return quotaMoMax > 0 && (consommationMo / quotaMoMax) >= SEUIL_ALERTE_QUOTA;
    }

    public double getPourcentageQuota() {
        return quotaMoMax > 0 ? (consommationMo / quotaMoMax) * 100.0 : 0.0;
    }

    public String getDureeFormatee() {
        long heures = dureeConnexionSecondes / 3600;
        long minutes = (dureeConnexionSecondes % 3600) / 60;
        long secondes = dureeConnexionSecondes % 60;
        return String.format("%02d:%02d:%02d", heures, minutes, secondes);
    }

    @Override
    public boolean correspondFiltre(String critere) {
        if (critere == null || critere.isBlank()) {
            return true;
        }
        String q = critere.trim().toLowerCase();
        return nom.toLowerCase().contains(q)
                || adresseMac.toLowerCase().contains(q)
                || adresseIp.toLowerCase().contains(q)
                || getTypeAppareil().toLowerCase().contains(q);
    }

    @Override
    public boolean correspondStatut(StatutAppareil statutFiltre) {
        return statutFiltre == null || this.statut == statutFiltre;
    }

    public String getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        if (nom != null && !nom.isBlank()) {
            this.nom = nom.trim();
        }
    }

    public String getAdresseMac() {
        return adresseMac;
    }

    public String getAdresseIp() {
        return adresseIp;
    }

    public void setAdresseIp(String adresseIp) {
        if (adresseIp != null && !adresseIp.isBlank() && !"Non attribuée".equals(adresseIp.trim())) {
            validerAdresseIp(adresseIp);
            this.adresseIp = adresseIp.trim();
        }
    }

    public LocalDateTime getDateConnexion() {
        return dateConnexion;
    }

    public void setDateConnexion(LocalDateTime dateConnexion) {
        this.dateConnexion = dateConnexion;
    }

    public double getQuotaMoMax() {
        return quotaMoMax;
    }

    public void setQuotaMoMax(double quotaMoMax) {
        if (quotaMoMax > 0) {
            this.quotaMoMax = quotaMoMax;
        }
    }

    public double getConsommationMo() {
        return consommationMo;
    }

    public StatutAppareil getStatut() {
        return statut;
    }

    protected void setStatut(StatutAppareil statut) {
        this.statut = statut;
    }

    public int getPrioriteManuelle() {
        return prioriteManuelle;
    }

    public void setPrioriteManuelle(int prioriteManuelle) {
        if (prioriteManuelle < 0 || prioriteManuelle > 10) {
            throw new IllegalArgumentException("La priorité doit être comprise entre 1 et 10 (ou 0 pour auto).");
        }
        this.prioriteManuelle = prioriteManuelle;
    }

    public long getDureeConnexionSecondes() {
        return dureeConnexionSecondes;
    }

    public void setDureeConnexionSecondes(long dureeConnexionSecondes) {
        this.dureeConnexionSecondes = Math.max(0, dureeConnexionSecondes);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AppareilConnecte that)) return false;
        return Objects.equals(adresseMac, that.adresseMac);
    }

    @Override
    public int hashCode() {
        return Objects.hash(adresseMac);
    }

    @Override
    public String toString() {
        return String.format("%s [%s] (%s) - %s", nom, getTypeAppareil(), adresseMac, statut.GetLibelle());
    }
}
