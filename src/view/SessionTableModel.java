package view;

import model.SessionConnexion;

import javax.swing.table.AbstractTableModel;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class SessionTableModel extends AbstractTableModel {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String[] COLONNES = {
            "ID", "Nom", "Type", "Adresse MAC", "Adresse IP", "Début", "Fin", "Consommation (Mo)", "Motif"
    };

    private List<SessionConnexion> sessions;

    public SessionTableModel(List<SessionConnexion> sessions) {
        this.sessions = new ArrayList<>(sessions);
    }

    public void setSessions(List<SessionConnexion> sessions) {
        this.sessions = new ArrayList<>(sessions);
        fireTableDataChanged();
    }

    public int getRowCount() {
        return sessions.size();
    }

    public int getColumnCount() {
        return COLONNES.length;
    }

    public String getColumnName(int column) {
        return COLONNES[column];
    }

    public Object getValueAt(int rowIndex, int columnIndex) {
        SessionConnexion s = sessions.get(rowIndex);
        return switch (columnIndex) {
            case 0 -> s.getIdSession();
            case 1 -> s.getNomAppareil();
            case 2 -> s.getTypeAppareil();
            case 3 -> s.getAdresseMac();
            case 4 -> s.getAdresseIp();
            case 5 -> s.getDateDebut().format(FORMATTER);
            case 6 -> s.getDateFin() != null ? s.getDateFin().format(FORMATTER) : "En cours";
            case 7 -> String.format("%.2f", s.getConsommationMo());
            case 8 -> s.getMotifFin();
            default -> "";
        };
    }
}
