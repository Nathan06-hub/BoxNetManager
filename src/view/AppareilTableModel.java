package view;

import model.AppareilConnecte;

import javax.swing.table.AbstractTableModel;
import java.util.ArrayList;
import java.util.List;

/**
 * Modèle de données Swing pour la table des appareils connectés.
 */
public class AppareilTableModel extends AbstractTableModel {

    private static final String[] COLONNES = {
            "Nom", "Type", "Adresse MAC", "Adresse IP", "Statut", "Consommation (Mo)", "Durée", "Priorité"
    };

    private List<AppareilConnecte> appareils;

    public AppareilTableModel(List<AppareilConnecte> appareils) {
        this.appareils = new ArrayList<>(appareils);
    }

    public void setAppareils(List<AppareilConnecte> appareils) {
        this.appareils = new ArrayList<>(appareils);
        fireTableDataChanged();
    }

    public AppareilConnecte getAppareilAt(int rowIndex) {
        if (rowIndex >= 0 && rowIndex < appareils.size()) {
            return appareils.get(rowIndex);
        }
        return null;
    }

    @Override
    public int getRowCount() {
        return appareils.size();
    }

    @Override
    public int getColumnCount() {
        return COLONNES.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLONNES[column];
    }

    @Override
    public Class<?> getColumnClass(int columnIndex) {
        if (columnIndex == 5) {
            return Double.class;
        }
        if (columnIndex == 7) {
            return Integer.class;
        }
        return String.class;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        AppareilConnecte a = appareils.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> a.getNom();
            case 1 -> a.getTypeAppareil();
            case 2 -> a.getAdresseMac();
            case 3 -> a.getAdresseIp();
            case 4 -> a.getStatut().GetLibelle();
            case 5 -> a.getConsommationMo();
            case 6 -> a.getDureeFormatee();
            case 7 -> a.calculerPrioriteReseau();
            default -> "";
        };
    }
}
