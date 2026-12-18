package controller;

import model.*;
import service.BoxInternetService;
import service.PersistanceService;

import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * Contrôleur MVC assurant la coordination entre l'interface Swing et les services métier.
 */
public class BoxController {

    private BoxInternetService service;
    private final PersistanceService persistanceService;
    private Timer simulationTimer;
    private boolean simulationEnCours;

    public BoxController(BoxInternetService service) {
        this.service = service;
        this.persistanceService = new PersistanceService();
        this.simulationEnCours = false;
        this.simulationTimer = new Timer(1000, e -> service.simulerTraficTick(1));
    }

    public void ajouterEcouteur(BoxEventListener listener) {
        service.ajouterEcouteur(event -> {
            if (SwingUtilities.isEventDispatchThread()) {
                listener.onBoxEvent(event);
            } else {
                SwingUtilities.invokeLater(() -> listener.onBoxEvent(event));
            }
        });
    }

    public void basculerSimulation() {
        if (simulationEnCours) {
            arreterSimulation();
        } else {
            demarrerSimulation();
        }
    }

    public void demarrerSimulation() {
        if (!simulationEnCours) {
            simulationEnCours = true;
            simulationTimer.start();
        }
    }

    public void arreterSimulation() {
        if (simulationEnCours) {
            simulationEnCours = false;
            simulationTimer.stop();
        }
    }

    public boolean isSimulationEnCours() {
        return simulationEnCours;
    }

    public void ajouterAppareil(String type, String nom, String mac, String ip, double quotaMo) {
        ajouterAppareil(type, nom, mac, ip, quotaMo, false);
    }

    public void ajouterAppareil(String type, String nom, String mac, String ip, double quotaMo, boolean economieDonnees) {
        AppareilConnecte appareil;
        switch (type) {
            case "Ordinateur" -> appareil = new Ordinateur(nom, mac, ip, quotaMo);
            case "Smartphone" -> appareil = new Smartphone(nom, mac, ip, quotaMo, economieDonnees);
            case "Objet Connecté (IoT)" -> appareil = new ObjetConnecte(nom, mac, ip, quotaMo);
            default -> throw new IllegalArgumentException("Type d'appareil inconnu : " + type);
        }
        service.ajouterAppareil(appareil);
    }

    public void basculerEconomieDonnees(String mac) {
        AppareilConnecte appareil = service.obtenirAppareil(mac);
        if (appareil instanceof Smartphone smartphone) {
            smartphone.setModeEconomieDonnees(!smartphone.isModeEconomieDonnees());
        } else {
            throw new IllegalArgumentException("Le mode économie de données s'applique uniquement aux smartphones.");
        }
    }

    public void connecterAppareil(String mac) {
        service.connecterAppareil(mac);
    }

    public void deconnecterAppareil(String mac) {
        service.deconnecterAppareil(mac, "Déconnexion manuelle");
    }

    public void bloquerAppareil(String mac) {
        service.bloquerAppareil(mac);
    }

    public void debloquerAppareil(String mac) {
        service.debloquerAppareil(mac);
    }

    public void reinitialiserQuota(String mac) {
        service.reinitialiserQuota(mac);
    }

    public void modifierPriorite(String mac, int priorite) {
        service.modifierPriorite(mac, priorite);
    }

    public void modifierAppareil(String mac, String nom, String ip, double quota, boolean economieDonnees) {
        service.modifierAppareil(mac, nom, ip, quota, economieDonnees);
    }

    public List<AppareilConnecte> rechercherAppareils(String critere, String typeFiltre, StatutAppareil statutFiltre) {
        return service.rechercherAppareils(critere, typeFiltre, statutFiltre);
    }

    public List<AppareilConnecte> getTousLesAppareils() {
        return service.getListeAppareils();
    }

    public List<AppareilConnecte> getAppareilsTriesParConsommation() {
        return service.getAppareilsTriesParConsommation();
    }

    public List<SessionConnexion> getHistoriqueSessions() {
        return service.getHistoriqueSessions();
    }

    public List<BoxEvent> getJournalEvenements() {
        return service.getJournalEvenements();
    }

    public String getNomBox() {
        return service.getNomBox();
    }

    public String getSsidWifi() {
        return service.getSsidWifi();
    }

    public String getAdresseIpPasserelle() {
        return service.getAdresseIpPasserelle();
    }

    public int getCapaciteMax() {
        return service.getCapaciteMax();
    }

    public long getNombreConnectes() {
        return service.getNombreConnectes();
    }

    public long getNombreBloques() {
        return service.getNombreBloques();
    }

    public double getConsommationCumuleeMo() {
        return service.getConsommationCumuleeMo();
    }

    public double getBandePassanteGlobaleMbps() {
        return service.calculerBandePassanteGlobaleMbps();
    }

    public void sauvegarderEtat(File fichier) throws IOException {
        persistanceService.sauvegarderEtat(service, fichier);
    }

    public void chargerEtat(File fichier, BoxEventListener listener) throws IOException, ClassNotFoundException {
        arreterSimulation();
        this.service = persistanceService.chargerEtat(fichier);
        this.simulationTimer = new Timer(1000, e -> service.simulerTraficTick(1));
        if (listener != null) {
            ajouterEcouteur(listener);
        }
    }

    public void exporterCsv(File fichier) throws IOException {
        persistanceService.exporterTexte(service.exporterCsv(), fichier);
    }

    public void exporterJson(File fichier) throws IOException {
        persistanceService.exporterTexte(service.exporterJson(), fichier);
    }

    public void exporterJournal(File fichier, String contenuJournal) throws IOException {
        persistanceService.exporterTexte(contenuJournal, fichier);
    }

    public void initialiserDonneesDemonstration() {
        Ordinateur pc = new Ordinateur("PC Bureau", "AA:BB:CC:11:22:33", "192.168.1.10", 500.0);
        Smartphone tel = new Smartphone("iPhone 15", "DD:EE:FF:44:55:66", "192.168.1.11", 200.0);
        ObjetConnecte cam = new ObjetConnecte("Caméra Entrée", "11:22:33:AA:BB:CC", "192.168.1.12", 100.0);

        service.ajouterAppareil(pc);
        service.ajouterAppareil(tel);
        service.ajouterAppareil(cam);

        service.connecterAppareil(pc.getAdresseMac());
        service.connecterAppareil(tel.getAdresseMac());
    }
}
