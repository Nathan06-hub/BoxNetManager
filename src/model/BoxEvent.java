package model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class BoxEvent implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final TypeEvenementBox type;
    private final LocalDateTime horodatage;
    private final AppareilConnecte appareil;
    private final String message;

    public BoxEvent(TypeEvenementBox type, AppareilConnecte appareil, String message) {
        this.type = type;
        this.horodatage = LocalDateTime.now();
        this.appareil = appareil;
        this.message = message;
    }

    public TypeEvenementBox getType() {
        return type;
    }

    public LocalDateTime getHorodatage() {
        return horodatage;
    }

    public AppareilConnecte getAppareil() {
        return appareil;
    }

    public String getMessage() {
        return message;
    }

    public String formaterLigneJournal() {
        return String.format("[%s] [%s] %s",
                horodatage.format(FORMATTER),
                type.getLibelle(),
                message);
    }
}
