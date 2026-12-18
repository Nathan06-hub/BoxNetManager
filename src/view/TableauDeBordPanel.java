package view;

import controller.BoxController;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import java.awt.*;

/**
 * Panneau supérieur affichant les paramètres de la box, les compteurs temps réel et le contrôle de simulation.
 */
public class TableauDeBordPanel extends JPanel {

    private final JLabel lblNomBox;
    private final JLabel lblSsid;
    private final JLabel lblPasserelle;
    private final JLabel lblCapacite;

    private final JLabel lblConnectes;
    private final JLabel lblBloques;
    private final JLabel lblConsommation;
    private final JLabel lblBandePassante;
    private final JButton btnSimulation;

    public TableauDeBordPanel(Runnable onToggleSimulation) {
        setLayout(new BorderLayout(12, 8));
        setBorder(new EmptyBorder(8, 10, 8, 10));

        JPanel panelInfos = new JPanel(new GridLayout(2, 2, 16, 4));
        panelInfos.setBorder(new TitledBorder("Paramètres de la Box"));

        lblNomBox = new JLabel();
        lblSsid = new JLabel();
        lblPasserelle = new JLabel();
        lblCapacite = new JLabel();

        panelInfos.add(lblNomBox);
        panelInfos.add(lblSsid);
        panelInfos.add(lblPasserelle);
        panelInfos.add(lblCapacite);

        JPanel panelCompteurs = new JPanel(new GridLayout(2, 2, 16, 4));
        panelCompteurs.setBorder(new TitledBorder("Compteurs temps réel"));

        lblConnectes = new JLabel();
        lblBloques = new JLabel();
        lblConsommation = new JLabel();
        lblBandePassante = new JLabel();

        Font boldFont = lblConnectes.getFont().deriveFont(Font.BOLD);
        lblConnectes.setFont(boldFont);
        lblBloques.setFont(boldFont);
        lblConsommation.setFont(boldFont);
        lblBandePassante.setFont(boldFont);

        panelCompteurs.add(lblConnectes);
        panelCompteurs.add(lblBloques);
        panelCompteurs.add(lblConsommation);
        panelCompteurs.add(lblBandePassante);

        btnSimulation = new JButton("Démarrer la simulation");
        btnSimulation.setPreferredSize(new Dimension(210, 42));
        btnSimulation.setFocusPainted(false);
        btnSimulation.addActionListener(e -> onToggleSimulation.run());

        JPanel panelBouton = new JPanel(new GridBagLayout());
        panelBouton.add(btnSimulation);

        JPanel centre = new JPanel(new GridLayout(1, 2, 12, 0));
        centre.add(panelInfos);
        centre.add(panelCompteurs);

        add(centre, BorderLayout.CENTER);
        add(panelBouton, BorderLayout.EAST);
    }

    public void rafraichir(BoxController controller) {
        lblNomBox.setText("Box : " + controller.getNomBox());
        lblSsid.setText("SSID Wi-Fi : " + controller.getSsidWifi());
        lblPasserelle.setText("Passerelle IP : " + controller.getAdresseIpPasserelle());
        lblCapacite.setText("Capacité max : " + controller.getCapaciteMax() + " appareils");

        long nbConnectes = controller.getNombreConnectes();
        long nbBloques = controller.getNombreBloques();
        double conso = controller.getConsommationCumuleeMo();
        double bandePassante = controller.getBandePassanteGlobaleMbps();

        lblConnectes.setText("Connectés : " + nbConnectes + " / " + controller.getCapaciteMax());
        lblConnectes.setForeground(new Color(0, 110, 30));

        lblBloques.setText("Bloqués : " + nbBloques);
        lblBloques.setForeground(nbBloques > 0 ? new Color(170, 0, 0) : Color.DARK_GRAY);

        lblConsommation.setText(String.format("Consommation cumulée : %.2f Mo", conso));
        lblBandePassante.setText(String.format("Bande passante globale : %.0f Mbps", bandePassante));

        if (controller.isSimulationEnCours()) {
            btnSimulation.setText("Mettre en pause la simulation");
            btnSimulation.setBackground(new Color(255, 224, 178));
        } else {
            btnSimulation.setText("Démarrer la simulation");
            btnSimulation.setBackground(new Color(200, 230, 201));
        }
    }
}
