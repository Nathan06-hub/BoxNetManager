package model;

/**
 * Ordinateur client bénéficiant d'une priorité QoS élevée et d'un débit maximal de 1000 Mbps.
 */
public class Ordinateur extends AppareilConnecte {
    private static final long serialVersionUID = 1L;
    private static final int PRIORITE_DEFAUT = 8;
    private static final double DEBIT_MAX_MBPS = 1000.0;

    private String systemeExploitation;

    public Ordinateur(String nom, String adresseMac, String adresseIp, double quotaMoMax) {
        this(nom, adresseMac, adresseIp, quotaMoMax, "Windows / Linux");
    }

    public Ordinateur(String nom, String adresseMac, String adresseIp, double quotaMoMax, String systemeExploitation) {
        super(nom, adresseMac, adresseIp, quotaMoMax);
        this.systemeExploitation = systemeExploitation;
    }

    @Override
    public int calculerPrioriteReseau() {
        if (getPrioriteManuelle() > 0) {
            return getPrioriteManuelle();
        }
        return isProcheQuota() ? Math.max(1, PRIORITE_DEFAUT - 2) : PRIORITE_DEFAUT;
    }

    @Override
    public void verifierAcces() {
        verifierAccesBase();
    }

    @Override
    public String getTypeAppareil() {
        return "Ordinateur";
    }

    @Override
    public double getDebitMaxMbps() {
        return isProcheQuota() ? DEBIT_MAX_MBPS * 0.5 : DEBIT_MAX_MBPS;
    }

    public String getSystemeExploitation() {
        return systemeExploitation;
    }

    public void setSystemeExploitation(String systemeExploitation) {
        this.systemeExploitation = systemeExploitation;
    }
}
