package view;

import com.formdev.flatlaf.util.UIScale;
import model.ReportPhoto;
import model.ReportStatus;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;

final class RecordList<T> extends JPanel {
    record PhotoCell(ReportPhoto photo, String label) {}

    private final CardLayout cards = new CardLayout();
    private final JTable table;
    private final JLabel empty = Theme.muted("");
    private final AbstractTableModel model;
    private List<T> rows = List.of();

    RecordList(String[] columns, BiFunction<T, Integer, Object> value, Runnable open) {
        setLayout(cards);
        setOpaque(false);
        model = new AbstractTableModel() {
            @Override public int getRowCount() { return rows.size(); }
            @Override public int getColumnCount() { return columns.length; }
            @Override public String getColumnName(int column) { return columns[column]; }
            @Override public Object getValueAt(int row, int column) { return value.apply(rows.get(row), column); }
        };
        table = new JTable(model);
        table.setRowHeight(UIScale.scale(42));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setFont(header.getFont().deriveFont(Font.BOLD));
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, UIScale.scale(34)));
        table.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke("ENTER"), "openRecord");
        table.getActionMap().put("openRecord", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                open.run();
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getButton() == MouseEvent.BUTTON1 && event.getClickCount() == 2
                        && table.rowAtPoint(event.getPoint()) >= 0) {
                    open.run();
                }
            }
        });
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.LINE));
        add(scroll, "rows");
        JPanel emptyCard = Theme.card(new BorderLayout(), 18);
        empty.setHorizontalAlignment(SwingConstants.CENTER);
        emptyCard.add(empty);
        add(emptyCard, "empty");
        showRows(List.of(), "Загрузка данных…");
    }

    void showRows(List<T> newRows, String emptyMessage) {
        rows = newRows;
        table.clearSelection();
        model.fireTableDataChanged();
        empty.setText(emptyMessage);
        cards.show(this, rows.isEmpty() ? "empty" : "rows");
    }

    Optional<T> selected() {
        int index = table.getSelectedRow();
        return index >= 0 ? Optional.of(rows.get(table.convertRowIndexToModel(index))) : Optional.empty();
    }

    void setColumnWidths(int... widths) {
        for (int column = 0; column < widths.length; column++) {
            table.getColumnModel().getColumn(column).setPreferredWidth(widths[column]);
        }
    }

    void styleStatusColumn(int index) {
        var renderer = new DefaultTableCellRenderer();
        table.getColumnModel().getColumn(index).setCellRenderer((source, value, selected, focused, row, column) -> {
            var cell = renderer.getTableCellRendererComponent(source, value, selected, focused, row, column);
            cell.setFont(table.getFont().deriveFont(Font.BOLD));
            cell.setForeground(value == ReportStatus.ARCHIVED ? Theme.MUTED : Theme.ACCENT);
            return cell;
        });
    }

    void stylePhotoColumn(int index, boolean centered) {
        var renderer = new DefaultTableCellRenderer();
        renderer.setHorizontalAlignment(centered ? SwingConstants.CENTER : SwingConstants.LEADING);
        renderer.setIconTextGap(8);
        table.getColumnModel().getColumn(index).setCellRenderer((source, value, selected, focused, row, column) -> {
            PhotoCell photoCell = (PhotoCell) value;
            var icon = PhotoIcons.thumbnail(photoCell.photo());
            String text = centered && icon == null ? "—" : photoCell.label();
            renderer.getTableCellRendererComponent(source, text, selected, focused, row, column);
            renderer.setIcon(icon);
            return renderer;
        });
    }

    void onSelection(ListSelectionListener listener) {
        table.getSelectionModel().addListSelectionListener(listener);
    }
}
