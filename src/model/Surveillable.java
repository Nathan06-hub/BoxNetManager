package model;

public interface Surveillable {

    void ajouterEcouteur(BoxEventListener listener);

    void retirerEcouteur(BoxEventListener listener);

    void notifierEcouteurs(BoxEvent event);
}
