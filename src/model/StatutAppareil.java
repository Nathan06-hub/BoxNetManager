package model;

import java.io.Serializable;

public enum StatutAppareil implements Serializable {
    CONNECTE("Connecté"),
    DECONNECTE("Déconnecté"),
    BLOQUE("Bloqué");

    private final String libelle;
    StatutAppareil(String libelle){
        this.libelle = libelle;
    }
    public String GetLibelle(){
        return libelle;
    }

}
