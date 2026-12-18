package model;

/**
 * Objet connecté (IoT) à bande passante plafonnée et politique de quota stricte.
 */
public class ObjetConnecte extends AppareilConnecte {
    private static final long serialVersionUID = 1L;
    private static final int PRIORITE_DEFAUT = 2;
    private static final double DEBIT_MAX_MBPS = 50.0;

    private String categorieIot;

    public ObjetConnecte(String nom, String adresseMac, String adresseIp, double quotaMoMax) {
        this(nom, adresseMac, adresseIp, quotaMoMax, "Domotique");
    }

    public ObjetConnecte(String nom, String adresseMac, String adresseIp, double quotaMoMax, String categorieIot) {
        super(nom, adresseMac, adresseIp, quotaMoMax);
        this.categorieIot = categorieIot;
    }

    @Override
    public int calculerPrioriteReseau() {
        if (getPrioriteManuelle() > 0) {
            return getPrioriteManuelle();
        }
        return PRIORITE_DEFAUT;
    }

    @Override
    public void verifierAcces() {
        verifierAccesBase();
        // Politique IoT : bloque la reconnexion au-delà de 95 % du quota pour préserver la bande passante
        if (getConsommationMo() >= getQuotaMoMax() * 0.95) {
            throw new QuotaDepasseException(
                    getAdresseMac(),
                    getConsommationMo(),
                    getQuotaMoMax(),
                    "Accès IoT refusé : seuil de sécurité (95 %) atteint pour '" + getNom() + "'.");
        }
    }

    @Override
    public String getTypeAppareil() {
        return "Objet Connecté (IoT)";
    }

    @Override
    public double getDebitMaxMbps() {
        return isProcheQuota() ? DEBIT_MAX_MBPS * 0.4 : DEBIT_MAX_MBPS;
    }

    public String getCategorieIot() {
        return categorieIot;
    }

    public void setCategorieIot(String categorieIot) {
        this.categorieIot = categorieIot;
    }
}
