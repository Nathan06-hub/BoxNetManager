package view;

import controller.BoxController;
import model.AppareilConnecte;
import model.BoxEvent;
import model.TypeEvenementBox;
import service.BoxInternetService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Fenêtre principale Swing de l'application BoxNetManager.
 */
public class BoxNetManagerFrame extends JFrame {

    private final BoxController controller;

    private final TableauDeBordPanel tableauDeBordPanel;
    private final AppareilTableModel appareilTableModel;
    private final JTable tableAppareils;
    private final TableRowSorter<AppareilTableModel> rowSorter;

    private final SessionTableModel sessionTableModel;
    private final JTable tableSessions;

    private final JTextField txtRecherche;
    private final JComboBox<String> cmbFiltreType;
    private final JComboBox<String> cmbFiltreStatut;
    private final JTextArea txtJournal;

    public BoxNetManagerFrame(BoxController controller) {
        super("BoxNetManager - Gestion des connexions à une box internet");
        this.controller = controller;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1180, 760);
        setMinimumSize(new Dimension(960, 620));
        setLayout(new BorderLayout(8, 8));

        tableauDeBordPanel = new TableauDeBordPanel(() -> {
            controller.basculerSimulation();
            rafraichirVue();
        });
        add(tableauDeBordPanel, BorderLayout.NORTH);

        appareilTableModel = new AppareilTableModel(controller.getTousLesAppareils());
        tableAppareils = new JTable(appareilTableModel);
        tableAppareils.setRowHeight(26);
        tableAppareils.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableAppareils.setDefaultRenderer(Object.class, new AppareilCellRenderer());
        tableAppareils.setDefaultRenderer(Double.class, new AppareilCellRenderer());
        tableAppareils.setDefaultRenderer(Integer.class, new AppareilCellRenderer());

        rowSorter = new TableRowSorter<>(appareilTableModel);
        tableAppareils.setRowSorter(rowSorter);

        txtRecherche = new JTextField(18);
        cmbFiltreType = new JComboBox<>(new String[]{"Tous", "Ordinateur", "Smartphone", "Objet Connecté (IoT)"});
        cmbFiltreStatut = new JComboBox<>(new String[]{"Tous", "Connecté", "Déconnecté", "Bloqué"});

        JPanel barreFiltres = creerBarreFiltres();
        JPanel panneauActions = creerPanneauActions();

        JPanel panneauListe = new JPanel(new BorderLayout(6, 6));
        panneauListe.setBorder(new EmptyBorder(0, 10, 0, 10));
        panneauListe.add(barreFiltres, BorderLayout.NORTH);
        panneauListe.add(new JScrollPane(tableAppareils), BorderLayout.CENTER);
        panneauListe.add(panneauActions, BorderLayout.EAST);

        txtJournal = new JTextArea();
        txtJournal.setEditable(false);
        txtJournal.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));

        sessionTableModel = new SessionTableModel(controller.getHistoriqueSessions());
        tableSessions = new JTable(sessionTableModel);
        tableSessions.setRowHeight(24);

        JTabbedPane ongletsBas = new JTabbedPane();
        ongletsBas.addTab("Journal d'événements", new JScrollPane(txtJournal));
        ongletsBas.addTab("Historique des sessions", new JScrollPane(tableSessions));

        JPanel panneauBas = new JPanel(new BorderLayout(6, 6));
        panneauBas.setBorder(new EmptyBorder(0, 10, 10, 10));
        panneauBas.add(ongletsBas, BorderLayout.CENTER);
        panneauBas.add(creerBarreExport(), BorderLayout.SOUTH);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, panneauListe, panneauBas);
        splitPane.setResizeWeight(0.60);
        splitPane.setDividerLocation(370);
        add(splitPane, BorderLayout.CENTER);

        configurerFiltres();
        attacherEcouteurBox();
        chargerJournalInitial();
        rafraichirVue();
        setLocationRelativeTo(null);
    }

    private JPanel creerBarreFiltres() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        panel.setBorder(new TitledBorder("Recherche et filtres"));
        panel.add(new JLabel("Rechercher (Nom / MAC / IP) :"));
        panel.add(txtRecherche);
        panel.add(new JLabel("Type :"));
        panel.add(cmbFiltreType);
        panel.add(new JLabel("Statut :"));
        panel.add(cmbFiltreStatut);
        JButton btnTopConso = new JButton("Top consommation");
        btnTopConso.addActionListener(e -> afficherTopConsommation());
        panel.add(btnTopConso);
        return panel;
    }

    private void afficherTopConsommation() {
        List<AppareilConnecte> tries = controller.getAppareilsTriesParConsommation();
        StringBuilder sb = new StringBuilder("Classement par consommation (Mo) :\n\n");
        int rang = 1;
        for (AppareilConnecte a : tries) {
            sb.append(String.format("%d. %s (%s) — %.2f / %.1f Mo\n",
                    rang++, a.getNom(), a.getTypeAppareil(), a.getConsommationMo(), a.getQuotaMoMax()));
        }
        JOptionPane.showMessageDialog(this, sb.toString(), "Top consommation", JOptionPane.INFORMATION_MESSAGE);
    }

    private JPanel creerPanneauActions() {
        JPanel panel = new JPanel(new GridLayout(9, 1, 6, 6));
        panel.setBorder(new TitledBorder("Contrôle"));
        panel.setPreferredSize(new Dimension(190, 0));

        JButton btnAjouter = new JButton("Ajouter un appareil");
        JButton btnEditer = new JButton("Éditer l'appareil");
        JButton btnConnecter = new JButton("Connecter");
        JButton btnDeconnecter = new JButton("Déconnecter");
        JButton btnBloquer = new JButton("Bloquer");
        JButton btnDebloquer = new JButton("Débloquer");
        JButton btnResetQuota = new JButton("Réinitialiser quota");
        JButton btnPriorite = new JButton("Modifier priorité");
        JButton btnEcoDonnees = new JButton("Économie données");

        btnAjouter.addActionListener(e -> {
            AjoutAppareilDialog dialog = new AjoutAppareilDialog(this, controller);
            dialog.setVisible(true);
            if (dialog.isValide()) {
                rafraichirVue();
            }
        });

        btnEditer.addActionListener(e -> executerSurSelection(a -> {
            AjoutAppareilDialog dialog = new AjoutAppareilDialog(this, controller, a);
            dialog.setVisible(true);
            if (dialog.isValide()) {
                rafraichirVue();
            }
        }));

        btnConnecter.addActionListener(e -> executerSurSelection(a -> controller.connecterAppareil(a.getAdresseMac())));
        btnDeconnecter.addActionListener(e -> executerSurSelection(a -> controller.deconnecterAppareil(a.getAdresseMac())));
        btnBloquer.addActionListener(e -> executerSurSelection(a -> controller.bloquerAppareil(a.getAdresseMac())));
        btnDebloquer.addActionListener(e -> executerSurSelection(a -> controller.debloquerAppareil(a.getAdresseMac())));
        btnResetQuota.addActionListener(e -> executerSurSelection(a -> controller.reinitialiserQuota(a.getAdresseMac())));

        btnPriorite.addActionListener(e -> executerSurSelection(a -> {
            String saisie = JOptionPane.showInputDialog(
                    this,
                    "Nouvelle priorité QoS pour " + a.getNom() + " (1 à 10, ou 0 pour auto) :",
                    a.calculerPrioriteReseau());
            if (saisie != null && !saisie.isBlank()) {
                try {
                    int priorite = Integer.parseInt(saisie.trim());
                    controller.modifierPriorite(a.getAdresseMac(), priorite);
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("Veuillez saisir un nombre entier valide entre 0 et 10.");
                }
            }
        }));

        btnEcoDonnees.addActionListener(e -> executerSurSelection(a -> controller.basculerEconomieDonnees(a.getAdresseMac())));

        panel.add(btnAjouter);
        panel.add(btnEditer);
        panel.add(btnConnecter);
        panel.add(btnDeconnecter);
        panel.add(btnBloquer);
        panel.add(btnDebloquer);
        panel.add(btnResetQuota);
        panel.add(btnPriorite);
        panel.add(btnEcoDonnees);

        return panel;
    }

    private JPanel creerBarreExport() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));

        JButton btnExporterJournal = new JButton("Exporter Journal (.txt)");
        JButton btnExporterCsv = new JButton("Exporter Sessions (.csv)");
        JButton btnExporterJson = new JButton("Exporter État (.json)");
        JButton btnSauvegarder = new JButton("Sauvegarder Box (.dat)");
        JButton btnCharger = new JButton("Charger Box (.dat)");

        btnExporterJournal.addActionListener(e -> choisirEtExecuter("journal_box.txt", f -> controller.exporterJournal(f, txtJournal.getText())));
        btnExporterCsv.addActionListener(e -> choisirEtExecuter("sessions_box.csv", controller::exporterCsv));
        btnExporterJson.addActionListener(e -> choisirEtExecuter("etat_box.json", controller::exporterJson));
        btnSauvegarder.addActionListener(e -> choisirEtExecuter("box_etat.dat", controller::sauvegarderEtat));

        btnCharger.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    controller.chargerEtat(chooser.getSelectedFile(), this::gererEvenementBox);
                    txtJournal.setText("");
                    chargerJournalInitial();
                    rafraichirVue();
                    JOptionPane.showMessageDialog(this, "État de la box rechargé avec succès.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Erreur lors du chargement : " + ex.getMessage(),
                            "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        panel.add(btnExporterJournal);
        panel.add(btnExporterCsv);
        panel.add(btnExporterJson);
        panel.add(btnSauvegarder);
        panel.add(btnCharger);
        return panel;
    }

    private void configurerFiltres() {
        DocumentListener dl = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { appliquerFiltres(); }
            @Override
            public void removeUpdate(DocumentEvent e) { appliquerFiltres(); }
            @Override
            public void changedUpdate(DocumentEvent e) { appliquerFiltres(); }
        };
        txtRecherche.getDocument().addDocumentListener(dl);
        cmbFiltreType.addActionListener(e -> appliquerFiltres());
        cmbFiltreStatut.addActionListener(e -> appliquerFiltres());
    }

    private void appliquerFiltres() {
        List<RowFilter<Object, Object>> filtres = new ArrayList<>();
        String texte = txtRecherche.getText().trim();
        if (!texte.isEmpty()) {
            filtres.add(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(texte), 0, 2, 3));
        }
        String type = (String) cmbFiltreType.getSelectedItem();
        if (type != null && !"Tous".equals(type)) {
            filtres.add(RowFilter.regexFilter("^" + java.util.regex.Pattern.quote(type) + "$", 1));
        }
        String statut = (String) cmbFiltreStatut.getSelectedItem();
        if (statut != null && !"Tous".equals(statut)) {
            filtres.add(RowFilter.regexFilter("^" + java.util.regex.Pattern.quote(statut) + "$", 4));
        }
        rowSorter.setRowFilter(filtres.isEmpty() ? null : RowFilter.andFilter(filtres));
    }

    private void attacherEcouteurBox() {
        controller.ajouterEcouteur(this::gererEvenementBox);
    }

    private void gererEvenementBox(BoxEvent event) {
        if (event.getType() != TypeEvenementBox.SIMULATION_TICK) {
            txtJournal.append(event.formaterLigneJournal() + "\n");
            txtJournal.setCaretPosition(txtJournal.getDocument().getLength());
        }
        rafraichirVue();
    }

    private void chargerJournalInitial() {
        for (BoxEvent ev : controller.getJournalEvenements()) {
            txtJournal.append(ev.formaterLigneJournal() + "\n");
        }
    }

    private void rafraichirVue() {
        tableauDeBordPanel.rafraichir(controller);
        int selectedViewRow = tableAppareils.getSelectedRow();
        String selectedMac = null;
        if (selectedViewRow >= 0) {
            int modelRow = tableAppareils.convertRowIndexToModel(selectedViewRow);
            AppareilConnecte sel = appareilTableModel.getAppareilAt(modelRow);
            if (sel != null) {
                selectedMac = sel.getAdresseMac();
            }
        }
        appareilTableModel.setAppareils(controller.getTousLesAppareils());
        sessionTableModel.setSessions(controller.getHistoriqueSessions());
        if (selectedMac != null) {
            for (int i = 0; i < appareilTableModel.getRowCount(); i++) {
                if (selectedMac.equals(appareilTableModel.getAppareilAt(i).getAdresseMac())) {
                    int viewRow = tableAppareils.convertRowIndexToView(i);
                    if (viewRow >= 0) {
                        tableAppareils.setRowSelectionInterval(viewRow, viewRow);
                    }
                    break;
                }
            }
        }
    }

    private void executerSurSelection(ActionAppareil action) {
        int viewRow = tableAppareils.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this,
                    "Veuillez sélectionner un appareil dans le tableau.",
                    "Aucune sélection",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = tableAppareils.convertRowIndexToModel(viewRow);
        AppareilConnecte appareil = appareilTableModel.getAppareilAt(modelRow);
        if (appareil == null) {
            return;
        }
        try {
            action.executer(appareil);
            rafraichirVue();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this,
                    ex.getMessage(),
                    "Action impossible",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void choisirEtExecuter(String nomParDefaut, ActionFichier action) {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(nomParDefaut));
        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                action.executer(chooser.getSelectedFile());
                JOptionPane.showMessageDialog(this, "Opération réussie : " + chooser.getSelectedFile().getName());
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Erreur : " + ex.getMessage(),
                        "Erreur", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    @FunctionalInterface
    private interface ActionAppareil {
        void executer(AppareilConnecte appareil);
    }

    @FunctionalInterface
    private interface ActionFichier {
        void executer(File fichier) throws Exception;
    }

    public static void main(String[] args) {
        EventQueue.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
            }
            BoxInternetService service = new BoxInternetService("Livebox Fibre Pro", "BoxNet_5G", "192.168.1.1", 5);
            BoxController controller = new BoxController(service);
            controller.initialiserDonneesDemonstration();
            BoxNetManagerFrame frame = new BoxNetManagerFrame(controller);
            frame.setVisible(true);
        });
    }
}
