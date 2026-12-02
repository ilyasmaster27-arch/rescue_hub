package view;

import model.Report;
import model.ReportDraft;
import model.ReportDraft.Color;
import model.ReportDraft.District;
import model.ReportDraft.Size;
import model.ReportDraft.Species;
import model.ReportKind;
import model.ReportPhoto;
import service.ReportImages;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public final class ReportForm extends JDialog {
    private final JComboBox<ReportKind> kind = new JComboBox<>(ReportKind.values());
    private final JComboBox<Species> species = new JComboBox<>(Species.values());
    private final JComboBox<Size> size = new JComboBox<>(Size.values());
    private final JComboBox<Color> color = new JComboBox<>(Color.values());
    private final JComboBox<District> district = new JComboBox<>(District.values());
    private final JTextField date = new JTextField();
    private final JTextArea description = new JTextArea(4, 36);
    private final JTextField contact = new JTextField();
    private final JButton save = Theme.primary("Сохранить");
    private final JButton cancel = Theme.button("Отмена");
    private final JButton choosePhoto = Theme.button("Выбрать фото");
    private final JButton removePhoto = Theme.button("Убрать фото");
    private final JLabel photoPreview = Theme.muted("—");
    private final JLabel feedback = Theme.muted(" ");
    private final Component[] inputs = {kind, species, size, color, district, date, description, contact, choosePhoto};
    private ReportPhoto photo;

    public ReportForm(JFrame owner, Report existing) {
        super(owner, existing == null ? "Новое объявление" : "Редактирование объявления №" + existing.id(),
                Dialog.ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        contact.setToolTipText("Используйте вымышленные контактные данные.");
        description.setLineWrap(true);
        description.setWrapStyleWord(true);

        JPanel form = new JPanel(new BorderLayout(0, 12));
        form.setBorder(BorderFactory.createEmptyBorder(18, 20, 12, 20));
        form.add(Theme.heading(getTitle(), "h2"), BorderLayout.NORTH);
        JPanel fields = Theme.panel(new BorderLayout(0, 12));
        JPanel pairs = Theme.panel(new GridLayout(3, 2, 12, 10));
        pairs.add(field("Тип", kind));
        pairs.add(field("Вид животного", species));
        pairs.add(field("Размер", size));
        pairs.add(field("Окрас", color));
        pairs.add(field("Район", district));
        pairs.add(field("Дата происшествия (ГГГГ-ММ-ДД)", date));
        fields.add(pairs, BorderLayout.NORTH);
        JLabel descriptionLabel = Theme.muted("Описание (10–500 символов)");
        descriptionLabel.setLabelFor(description);
        JPanel descriptionField = Theme.panel(new BorderLayout(0, 5));
        descriptionField.add(descriptionLabel, BorderLayout.NORTH);
        descriptionField.add(new JScrollPane(description), BorderLayout.CENTER);
        fields.add(descriptionField, BorderLayout.CENTER);
        JPanel contactAndPhoto = Theme.panel(new BorderLayout(0, 10));
        contactAndPhoto.add(field("Контакт", contact), BorderLayout.NORTH);
        contactAndPhoto.add(field("Фото (необязательно)", photoField()), BorderLayout.CENTER);
        fields.add(contactAndPhoto, BorderLayout.SOUTH);
        form.add(fields);

        JPanel footer = Theme.panel(new BorderLayout(0, 6));
        footer.add(feedback, BorderLayout.NORTH);
        JPanel actions = Theme.panel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        actions.add(cancel);
        actions.add(save);
        footer.add(actions, BorderLayout.SOUTH);
        form.add(footer, BorderLayout.SOUTH);
        cancel.addActionListener(event -> dispose());
        getRootPane().setDefaultButton(save);
        setContentPane(form);
        fill(existing);
        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(owner);
    }

    public void onSave(Consumer<ReportDraft> action) {
        save.addActionListener(event -> {
            String text = date.getText().strip();
            LocalDate eventDate;
            try {
                if (!text.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
                    throw new DateTimeParseException("Invalid date format", text, 0);
                }
                eventDate = LocalDate.parse(text);
            } catch (DateTimeParseException exception) {
                showError("Укажите корректную дату в формате ГГГГ-ММ-ДД.");
                date.requestFocusInWindow();
                return;
            }
            action.accept(new ReportDraft((ReportKind) kind.getSelectedItem(), (Species) species.getSelectedItem(),
                    (Size) size.getSelectedItem(), (Color) color.getSelectedItem(), (District) district.getSelectedItem(),
                    eventDate, description.getText(), contact.getText(), photo));
        });
    }

    public void setSaving(boolean saving) {
        save.setEnabled(!saving);
        cancel.setEnabled(!saving);
        for (Component input : inputs) {
            input.setEnabled(!saving);
        }
        removePhoto.setEnabled(!saving && photo != null);
        setDefaultCloseOperation(saving ? DO_NOTHING_ON_CLOSE : DISPOSE_ON_CLOSE);
        if (saving) {
            feedback.setForeground(Theme.MUTED);
            feedback.setText("Сохранение…");
        }
    }

    public void showError(String message) {
        feedback.setForeground(Theme.ERROR);
        feedback.setText(message);
        feedback.setToolTipText(message);
    }

    private void fill(Report existing) {
        if (existing == null) {
            date.setText(LocalDate.now().toString());
            return;
        }
        ReportDraft draft = existing.details();
        kind.setSelectedItem(draft.kind());
        species.setSelectedItem(draft.species());
        size.setSelectedItem(draft.size());
        color.setSelectedItem(draft.color());
        district.setSelectedItem(draft.district());
        date.setText(draft.eventDate().toString());
        description.setText(draft.description());
        description.setCaretPosition(0);
        contact.setText(draft.contact());
        setPhoto(draft.photo());
    }

    private JPanel photoField() {
        photoPreview.setHorizontalAlignment(SwingConstants.CENTER);
        photoPreview.setPreferredSize(new Dimension(76, 56));
        photoPreview.setBorder(BorderFactory.createLineBorder(Theme.LINE));
        photoPreview.getAccessibleContext().setAccessibleName("Предпросмотр фото объявления");
        choosePhoto.addActionListener(event -> loadPhoto());
        removePhoto.addActionListener(event -> setPhoto(null));
        removePhoto.setEnabled(false);
        JPanel row = Theme.panel(new BorderLayout());
        row.add(photoPreview, BorderLayout.WEST);
        JPanel buttons = Theme.panel(new FlowLayout(FlowLayout.LEADING, 8, 7));
        buttons.add(choosePhoto);
        buttons.add(removePhoto);
        row.add(buttons, BorderLayout.CENTER);
        return row;
    }

    private void loadPhoto() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Выбрать фото объявления");
        chooser.setFileFilter(new FileNameExtensionFilter("Изображения JPG и PNG", "jpg", "jpeg", "png"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        var path = chooser.getSelectedFile().toPath();
        setSaving(true);
        feedback.setText("Загрузка фото…");
        new SwingWorker<ReportPhoto, Void>() {
            @Override
            protected ReportPhoto doInBackground() throws Exception {
                return ReportImages.read(path);
            }

            @Override
            protected void done() {
                setSaving(false);
                try {
                    setPhoto(get());
                    feedback.setText(" ");
                    feedback.setToolTipText(null);
                } catch (ExecutionException exception) {
                    showError(exception.getCause() instanceof IllegalArgumentException invalid
                            ? invalid.getMessage() : "Не удалось прочитать фото. Выберите другой файл.");
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    showError("Загрузка фото прервана.");
                }
            }
        }.execute();
    }

    private void setPhoto(ReportPhoto photo) {
        this.photo = photo;
        var icon = PhotoIcons.preview(photo, 72, 52);
        photoPreview.setIcon(icon);
        photoPreview.setText(icon == null ? "—" : null);
        removePhoto.setEnabled(photo != null);
    }

    private static JPanel field(String text, Component input) {
        JPanel field = Theme.panel(new BorderLayout(0, 5));
        JLabel label = Theme.muted(text);
        label.setLabelFor(input);
        field.add(label, BorderLayout.NORTH);
        field.add(input, BorderLayout.CENTER);
        return field;
    }
}
