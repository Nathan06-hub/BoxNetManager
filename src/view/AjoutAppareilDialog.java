package view;

import controller.BoxController;
import model.AdresseMacInvalideException;
import model.AppareilConnecte;
import model.Smartphone;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Dialogue modal d'ajout ou d'édition d'un appareil avec validation MAC, IPv4 et quota.
 */
public class AjoutAppareilDialog extends JDialog {

    private final JComboBox<String> cmbType;
    private final JTextField txtNom;
    private final JTextField txtMac;
    private final JTextField txtIp;
    private final JTextField txtQuota;
    private final JCheckBox chkEconomieDonnees;
    private boolean valide;

    public AjoutAppareilDialog(Frame parent, BoxController controller) {
        this(parent, controller, null);
    }

    public AjoutAppareilDialog(Frame parent, BoxController controller, AppareilConnecte appareilAEditer) {
        super(parent, appareilAEditer == null ? "Ajouter un nouvel appareil" : "Éditer l'appareil", true);
        this.valide = false;
        boolean modeEdition = (appareilAEditer != null);

        setLayout(new BorderLayout(10, 10));
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(new EmptyBorder(12, 16, 8, 16));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        cmbType = new JComboBox<>(new String[]{"Ordinateur", "Smartphone", "Objet Connecté (IoT)"});
        txtNom = new JTextField(18);
        txtMac = new JTextField(18);
        txtMac.setToolTipText("Format attendu : XX:XX:XX:XX:XX:XX (ex: AA:BB:CC:DD:EE:FF)");
        txtIp = new JTextField("", 18);
        txtQuota = new JTextField("250", 18);
        chkEconomieDonnees = new JCheckBox("Mode économie de données");
        chkEconomieDonnees.setEnabled(false);

        if (modeEdition) {
            cmbType.setSelectedItem(appareilAEditer.getTypeAppareil());
            cmbType.setEnabled(false);
            txtNom.setText(appareilAEditer.getNom());
            txtMac.setText(appareilAEditer.getAdresseMac());
            txtMac.setEditable(false);
            txtIp.setText("Non attribuée".equals(appareilAEditer.getAdresseIp()) ? "" : appareilAEditer.getAdresseIp());
            txtQuota.setText(String.valueOf(appareilAEditer.getQuotaMoMax()));
            if (appareilAEditer instanceof Smartphone smartphone) {
                chkEconomieDonnees.setEnabled(true);
                chkEconomieDonnees.setSelected(smartphone.isModeEconomieDonnees());
            }
        }

        cmbType.addActionListener(e -> {
            boolean estSmartphone = "Smartphone".equals(cmbType.getSelectedItem());
            chkEconomieDonnees.setEnabled(estSmartphone);
            if (!estSmartphone) {
                chkEconomieDonnees.setSelected(false);
            }
        });

        ajouterLigne(form, gbc, 0, "Type d'appareil :", cmbType);
        ajouterLigne(form, gbc, 1, "Nom :", txtNom);
        ajouterLigne(form, gbc, 2, "Adresse MAC (XX:XX:XX:XX:XX:XX) :", txtMac);
        ajouterLigne(form, gbc, 3, "Adresse IP (optionnel) :", txtIp);
        ajouterLigne(form, gbc, 4, "Quota max (Mo) :", txtQuota);
        ajouterLigne(form, gbc, 5, "Option Smartphone :", chkEconomieDonnees);

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnAnnuler = new JButton("Annuler");
        JButton btnValider = new JButton(modeEdition ? "Enregistrer" : "Ajouter");

        btnAnnuler.addActionListener(e -> dispose());
        btnValider.addActionListener(e -> {
            try {
                String type = (String) cmbType.getSelectedItem();
                String nom = txtNom.getText().trim();
                String mac = txtMac.getText().trim();
                String ip = txtIp.getText().trim();
                double quota = Double.parseDouble(txtQuota.getText().trim());

                AppareilConnecte.validerAdresseMac(mac);
                if (!ip.isEmpty()) {
                    AppareilConnecte.validerAdresseIp(ip);
                }
                if (quota <= 0) {
                    throw new IllegalArgumentException("Le quota doit être supérieur à 0 Mo.");
                }

                if (modeEdition) {
                    controller.modifierAppareil(mac, nom, ip, quota, chkEconomieDonnees.isSelected());
                } else {
                    controller.ajouterAppareil(type, nom, mac, ip, quota, chkEconomieDonnees.isSelected());
                }
                valide = true;
                dispose();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this,
                        "Veuillez saisir un quota numérique valide (ex: 250).",
                        "Quota invalide",
                        JOptionPane.ERROR_MESSAGE);
            } catch (AdresseMacInvalideException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this,
                        ex.getMessage(),
                        "Validation impossible",
                        JOptionPane.ERROR_MESSAGE);
            }
        });

        boutons.add(btnAnnuler);
        boutons.add(btnValider);

        add(form, BorderLayout.CENTER);
        add(boutons, BorderLayout.SOUTH);

        pack();
        setResizable(false);
        setLocationRelativeTo(parent);
    }

    private void ajouterLigne(JPanel panel, GridBagConstraints gbc, int y, String label, JComponent champ) {
        gbc.gridx = 0;
        gbc.gridy = y;
        gbc.weightx = 0.0;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1.0;
        panel.add(champ, gbc);
    }

    public boolean isValide() {
        return valide;
    }
}
