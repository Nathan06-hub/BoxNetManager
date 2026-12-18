package service;

import model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class BoxInternetServiceTest {

    private BoxInternetService service;

    @BeforeEach
    void setUp() {
        service = new BoxInternetService("BoxTest", "WiFi_Test", "192.168.1.1", 2);
    }

    @Test
    void testValidationAdresseMacEtIp() {
        assertDoesNotThrow(() -> AppareilConnecte.validerAdresseMac("AA:BB:CC:11:22:33"));
        assertDoesNotThrow(() -> AppareilConnecte.validerAdresseIp("192.168.1.50"));

        assertThrows(AdresseMacInvalideException.class,
                () -> new Ordinateur("PC", "AA-BB-CC-11-22-33", "192.168.1.10", 100));

        assertThrows(IllegalArgumentException.class,
                () -> new Smartphone("Tel", "AA:BB:CC:11:22:34", "abc", 100));

        assertThrows(IllegalArgumentException.class,
                () -> service.ajouterAppareil(new Ordinateur("PCGW", "AA:BB:CC:11:22:35", "192.168.1.1", 100)));

        assertThrows(IllegalArgumentException.class,
                () -> service.ajouterAppareil(new Ordinateur("PCExt", "AA:BB:CC:11:22:36", "8.8.8.8", 100)));

        assertTrue(new AdresseMacInvalideException("x", "msg") instanceof BoxNetException);
    }

    @Test
    void testRefusConnexionAuDelaCapaciteMaximale() {
        Ordinateur pc1 = new Ordinateur("PC1", "AA:BB:CC:00:00:01", "", 500);
        Smartphone tel1 = new Smartphone("Tel1", "AA:BB:CC:00:00:02", "", 500);
        ObjetConnecte iot1 = new ObjetConnecte("IoT1", "AA:BB:CC:00:00:03", "", 500);

        service.ajouterAppareil(pc1);
        service.ajouterAppareil(tel1);
        service.ajouterAppareil(iot1);

        assertNotEquals(pc1.getAdresseIp(), tel1.getAdresseIp());

        service.connecterAppareil(pc1.getAdresseMac());
        service.connecterAppareil(tel1.getAdresseMac());

        assertEquals(2, service.getNombreConnectes());

        assertThrows(CapaciteBoxAtteinteException.class,
                () -> service.connecterAppareil(iot1.getAdresseMac()));
    }

    @Test
    void testBlocageEtDeblocageAppareil() {
        Ordinateur pc = new Ordinateur("PC Bureau", "11:22:33:44:55:66", "192.168.1.20", 500);
        service.ajouterAppareil(pc);
        service.connecterAppareil(pc.getAdresseMac());

        service.bloquerAppareil(pc.getAdresseMac());
        assertEquals(StatutAppareil.BLOQUE, pc.getStatut());
        assertEquals(1, service.getNombreBloques());

        assertThrows(AppareilBloqueException.class,
                () -> service.connecterAppareil(pc.getAdresseMac()));

        service.debloquerAppareil(pc.getAdresseMac());
        assertEquals(StatutAppareil.DECONNECTE, pc.getStatut());
        assertDoesNotThrow(() -> service.connecterAppareil(pc.getAdresseMac()));
    }

    @Test
    void testAlerteEtDepassementQuota() {
        List<BoxEvent> evenementsRecus = new ArrayList<>();
        service.ajouterEcouteur(evenementsRecus::add);

        Smartphone tel = new Smartphone("Mobile", "AA:11:BB:22:CC:33", "192.168.1.30", 10.0);
        service.ajouterAppareil(tel);
        service.connecterAppareil(tel.getAdresseMac());

        // Simulation jusqu'à déclenchement de l'alerte 80% et/ou du dépassement
        for (int i = 0; i < 15 && tel.getStatut() == StatutAppareil.CONNECTE; i++) {
            service.simulerTraficTick(1);
        }

        boolean alerteOuDepassement = evenementsRecus.stream()
                .anyMatch(e -> e.getType() == TypeEvenementBox.ALERTE_QUOTA
                        || e.getType() == TypeEvenementBox.QUOTA_DEPASSE);
        assertTrue(alerteOuDepassement);

        assertThrows(QuotaDepasseException.class, () -> tel.ajouterConsommation(20.0));
        assertTrue(tel.isQuotaDepasse());
    }

    @Test
    void testExportJsonValideEtHistoriqueSession() {
        Ordinateur pc = new Ordinateur("PC", "AA:BB:CC:11:22:44", "192.168.1.40", 500);
        service.ajouterAppareil(pc);
        service.connecterAppareil(pc.getAdresseMac());
        service.simulerTraficTick(1);
        service.deconnecterAppareil(pc.getAdresseMac(), "Test");

        service.connecterAppareil(pc.getAdresseMac());
        List<SessionConnexion> sessions = service.getHistoriqueSessions();
        assertEquals(2, sessions.size());
        assertEquals(0.0, sessions.get(1).getConsommationMo(), 0.001);

        String json = service.exporterJson();
        assertTrue(json.contains("\"appareils\""), "Le JSON doit contenir la liste des appareils.");
        assertTrue(json.contains("\"sessions\""), "Le JSON doit contenir la liste des sessions.");
        assertFalse(json.contains(",00"), "Le JSON ne doit pas contenir de virgule décimale.");
    }
}
