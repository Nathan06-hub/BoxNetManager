package model;

import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

/**
 * Représente une session historique de connexion pour un appareil donné.
 */
public class SessionConnexion implements Serializable, Exportable {
    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final String idSession;
    private final String adresseMac;
    private final String nomAppareil;
    private final String typeAppareil;
    private final String adresseIp;
    private final LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private double consommationMo;
    private String motifFin;

    public SessionConnexion(AppareilConnecte appareil) {
        this.idSession = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.adresseMac = appareil.getAdresseMac();
        this.nomAppareil = appareil.getNom();
        this.typeAppareil = appareil.getTypeAppareil();
        this.adresseIp = appareil.getAdresseIp();
        this.dateDebut = LocalDateTime.now();
        this.consommationMo = 0.0;
        this.motifFin = "En cours";
    }

    public void cloturer(String motifFin) {
        this.dateFin = LocalDateTime.now();
        this.motifFin = motifFin != null ? motifFin : "Déconnexion";
    }

    public boolean isActive() {
        return dateFin == null;
    }

    public long getDureeSecondes() {
        LocalDateTime fin = (dateFin != null) ? dateFin : LocalDateTime.now();
        return Math.max(0, Duration.between(dateDebut, fin).getSeconds());
    }

    public String getIdSession() {
        return idSession;
    }

    public String getAdresseMac() {
        return adresseMac;
    }

    public String getNomAppareil() {
        return nomAppareil;
    }

    public String getTypeAppareil() {
        return typeAppareil;
    }

    public String getAdresseIp() {
        return adresseIp;
    }

    public LocalDateTime getDateDebut() {
        return dateDebut;
    }

    public LocalDateTime getDateFin() {
        return dateFin;
    }

    public double getConsommationMo() {
        return consommationMo;
    }

    public void ajouterConsommation(double deltaMo) {
        if (deltaMo > 0) {
            this.consommationMo += deltaMo;
        }
    }

    public String getMotifFin() {
        return motifFin;
    }

    @Override
    public String exporterCsv() {
        return String.format(Locale.US, "%s;%s;%s;%s;%s;%s;%s;%.2f;%s",
                idSession,
                nomAppareil,
                typeAppareil,
                adresseMac,
                adresseIp,
                dateDebut.format(FORMATTER),
                dateFin != null ? dateFin.format(FORMATTER) : "En cours",
                consommationMo,
                motifFin);
    }

    @Override
    public String exporterJson() {
        return String.format(Locale.US,
                "{\"idSession\":\"%s\",\"nomAppareil\":\"%s\",\"type\":\"%s\",\"mac\":\"%s\",\"ip\":\"%s\",\"debut\":\"%s\",\"fin\":\"%s\",\"consommationMo\":%.2f,\"motif\":\"%s\"}",
                idSession,
                echapperJson(nomAppareil),
                echapperJson(typeAppareil),
                adresseMac,
                adresseIp,
                dateDebut.format(FORMATTER),
                dateFin != null ? dateFin.format(FORMATTER) : "En cours",
                consommationMo,
                echapperJson(motifFin));
    }

    private String echapperJson(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
