package view;

import model.AppareilConnecte;
import model.StatutAppareil;

import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;

/**
 * Renderer personnalisé appliquant un code couleur selon le statut et le quota de l'appareil.
 */
public class AppareilCellRenderer extends DefaultTableCellRenderer {

    private static final Color COULEUR_BLOQUE = new Color(255, 214, 214);
    private static final Color COULEUR_QUOTA_DEPASSE = new Color(255, 190, 190);
    private static final Color COULEUR_PROCHE_QUOTA = new Color(255, 240, 200);
    private static final Color COULEUR_CONNECTE = new Color(224, 248, 228);

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value,
                                                   boolean isSelected, boolean hasFocus,
                                                   int row, int column) {
        Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

        AppareilTableModel model = (AppareilTableModel) table.getModel();
        int modelRow = table.convertRowIndexToModel(row);
        AppareilConnecte appareil = model.getAppareilAt(modelRow);

        if (appareil != null && column == 5) {
            setText(String.format("%.1f / %.1f (%.0f%%)",
                    appareil.getConsommationMo(), appareil.getQuotaMoMax(), appareil.getPourcentageQuota()));
        }

        if (isSelected) {
            return c;
        }

        if (appareil == null) {
            c.setBackground(Color.WHITE);
            c.setForeground(Color.BLACK);
            return c;
        }

        if (appareil.getStatut() == StatutAppareil.BLOQUE) {
            c.setBackground(COULEUR_BLOQUE);
            c.setForeground(new Color(140, 0, 0));
        } else if (appareil.isQuotaDepasse()) {
            c.setBackground(COULEUR_QUOTA_DEPASSE);
            c.setForeground(new Color(140, 0, 0));
        } else if (appareil.isProcheQuota()) {
            c.setBackground(COULEUR_PROCHE_QUOTA);
            c.setForeground(new Color(130, 80, 0));
        } else if (appareil.getStatut() == StatutAppareil.CONNECTE) {
            c.setBackground(COULEUR_CONNECTE);
            c.setForeground(new Color(0, 90, 20));
        } else {
            c.setBackground(Color.WHITE);
            c.setForeground(Color.DARK_GRAY);
        }

        return c;
    }
}
