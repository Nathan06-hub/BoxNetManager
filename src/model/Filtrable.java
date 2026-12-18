package model;

public interface Filtrable {

    boolean correspondFiltre(String critere);

    boolean correspondStatut(StatutAppareil statut);

    default boolean correspondCritere(String critere, StatutAppareil statut) {
        return correspondFiltre(critere) && correspondStatut(statut);
    }
}
