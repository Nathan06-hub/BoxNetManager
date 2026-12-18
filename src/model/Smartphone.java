package model;

/**
 * Smartphone client avec priorité intermédiaire et gestion optionnelle du mode économie de données.
 */
public class Smartphone extends AppareilConnecte {
    private static final long serialVersionUID = 1L;
    private static final int PRIORITE_DEFAUT = 5;
    private static final double DEBIT_MAX_MBPS = 300.0;

    private boolean modeEconomieDonnees;

    public Smartphone(String nom, String adresseMac, String adresseIp, double quotaMoMax) {
        this(nom, adresseMac, adresseIp, quotaMoMax, false);
    }

    public Smartphone(String nom, String adresseMac, String adresseIp, double quotaMoMax, boolean modeEconomieDonnees) {
        super(nom, adresseMac, adresseIp, quotaMoMax);
        this.modeEconomieDonnees = modeEconomieDonnees;
    }

    @Override
    public int calculerPrioriteReseau() {
        if (getPrioriteManuelle() > 0) {
            return getPrioriteManuelle();
        }
        return modeEconomieDonnees ? Math.max(1, PRIORITE_DEFAUT - 1) : PRIORITE_DEFAUT;
    }

    @Override
    public void verifierAcces() {
        verifierAccesBase();
        // En mode économie de données, la reconnexion est bloquée dès 90 % du quota
        if (modeEconomieDonnees && getConsommationMo() >= getQuotaMoMax() * 0.90) {
            throw new QuotaDepasseException(
                    getAdresseMac(),
                    getConsommationMo(),
                    getQuotaMoMax(),
                    "Accès restreint (mode économie de données) : >= 90 % du quota atteint pour '" + getNom() + "'.");
        }
    }

    @Override
    public String getTypeAppareil() {
        return "Smartphone";
    }

    @Override
    public double getDebitMaxMbps() {
        double base = modeEconomieDonnees ? DEBIT_MAX_MBPS * 0.4 : DEBIT_MAX_MBPS;
        return isProcheQuota() ? base * 0.5 : base;
    }

    public boolean isModeEconomieDonnees() {
        return modeEconomieDonnees;
    }

    public void setModeEconomieDonnees(boolean modeEconomieDonnees) {
        this.modeEconomieDonnees = modeEconomieDonnees;
    }
}
