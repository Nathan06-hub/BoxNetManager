package model;

public enum TypeEvenementBox {
    AJOUT_APPAREIL("Ajout d'appareil"),
    CONNEXION("Connexion"),
    DECONNEXION("Déconnexion"),
    BLOCAGE("Blocage"),
    DEBLOCAGE("Déblocage"),
    ALERTE_QUOTA("Alerte quota"),
    QUOTA_DEPASSE("Quota dépassé"),
    REINITIALISATION_QUOTA("Réinitialisation quota"),
    PRIORITE_MODIFIEE("Priorité modifiée"),
    SIMULATION_TICK("Mise à jour trafic"),
    ERREUR("Erreur métier");

    private final String libelle;

    TypeEvenementBox(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }
}
