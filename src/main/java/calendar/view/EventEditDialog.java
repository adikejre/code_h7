package calendar.view;

import calendar.model.impl.Event;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/**
 * Dialog for viewing and editing an existing event.
 * Shows event details in read-only mode initially.
 * User can check "Edit Mode" to enable editing.
 */
public class EventEditDialog extends JDialog {

  private static final DateTimeFormatter DATE_FORMATTER =
      DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy");
  private static final DateTimeFormatter TIME_FORMATTER =
      DateTimeFormatter.ofPattern("HH:mm");

  private final JLabel subjectLabel;
  private final JLabel dateLabel;
  private final JLabel timeLabel;
  private final JLabel descriptionLabel;
  private final JLabel locationLabel;
  private final JLabel statusLabel;
  private final JLabel seriesLabel;

  private JCheckBox editModeCheckbox;

  private final JTextField subjectField;
  private final JTextArea descriptionArea;
  private final JTextField locationField;
  private final JComboBox<String> statusCombo;

  private final JSpinner startHourSpinner;
  private final JSpinner startMinuteSpinner;
  private final JSpinner endHourSpinner;
  private final JSpinner endMinuteSpinner;

  private final JCheckBox allDayCheckbox;

  private final JRadioButton instanceRadio;
  private final JRadioButton fromHereRadio;
  private final JRadioButton wholeSeriesRadio;
  private final JPanel scopePanel;

  private final Event originalEvent;
  private EventEditDetails result;
  private boolean savePressed;

  /**
   * Create an event view/edit dialog.
   *
   * @param parent the parent frame
   * @param event  the event to display/edit
   */
  public EventEditDialog(JFrame parent, Event event) {
    super(parent, "Event Details", true);

    this.originalEvent = event;

    setLayout(new BorderLayout(10, 10));
    setPreferredSize(new Dimension(650, 600));

    // Top panel: Clean event summary
    JPanel summaryPanel = new JPanel();
    summaryPanel.setLayout(new BoxLayout(summaryPanel, BoxLayout.Y_AXIS));
    summaryPanel.setBorder(BorderFactory.createCompoundBorder(
        BorderFactory.createTitledBorder("Event Summary"),
        BorderFactory.createEmptyBorder(10, 15, 10, 15)
    ));
    summaryPanel.setBackground(Color.WHITE);

    subjectLabel = new JLabel(event.subject());
    subjectLabel.setFont(new Font("Arial", Font.BOLD, 16));
    subjectLabel.setForeground(new Color(0, 102, 204));
    summaryPanel.add(subjectLabel);
    summaryPanel.add(Box.createVerticalStrut(8));

    dateLabel = new JLabel(DATE_FORMATTER.format(event.start()) + " from "
        + TIME_FORMATTER.format(event.start()) + " to "
        + (event.end() != null ? TIME_FORMATTER.format(event.end()) : "N/A"));
    if (event.allDay()) {
      dateLabel.setText(DATE_FORMATTER.format(event.start()) + " (All-Day)");
    }
    dateLabel.setFont(new Font("Arial", Font.PLAIN, 13));
    summaryPanel.add(dateLabel);
    summaryPanel.add(Box.createVerticalStrut(5));

    timeLabel = new JLabel("");
    timeLabel.setVisible(false);

    if (!event.location().isEmpty()) {
      locationLabel = new JLabel("@ " + event.location());
      locationLabel.setFont(new Font("Arial", Font.PLAIN, 13));
      summaryPanel.add(locationLabel);
      summaryPanel.add(Box.createVerticalStrut(5));
    } else {
      locationLabel = new JLabel("");
    }

    if (!event.description().isEmpty()) {
      descriptionLabel = new JLabel("<html><body style='width: 500px'>"
          + event.description() + "</body></html>");
      descriptionLabel.setFont(new Font("Arial", Font.PLAIN, 13));
      summaryPanel.add(descriptionLabel);
      summaryPanel.add(Box.createVerticalStrut(5));
    } else {
      descriptionLabel = new JLabel("");
    }

    statusLabel = new JLabel(event.status().toString());
    statusLabel.setFont(new Font("Arial", Font.PLAIN, 12));
    statusLabel.setForeground(Color.GRAY);
    summaryPanel.add(statusLabel);
    summaryPanel.add(Box.createVerticalStrut(5));

    if (event.seriesId() != null) {
      seriesLabel = new JLabel("Part of recurring series");
      seriesLabel.setFont(new Font("Arial", Font.ITALIC, 12));
      seriesLabel.setForeground(new Color(102, 102, 102));
      summaryPanel.add(seriesLabel);
    } else {
      seriesLabel = new JLabel("");
    }

    add(summaryPanel, BorderLayout.NORTH);

    // Center panel: Editable form
    JPanel formPanel = new JPanel(new GridLayout(0, 2, 10, 10));
    formPanel.setBorder(BorderFactory.createCompoundBorder(
        BorderFactory.createTitledBorder("Edit Details"),
        BorderFactory.createEmptyBorder(10, 10, 10, 10)
    ));

    // Subject
    formPanel.add(new JLabel("Subject:*"));
    subjectField = new JTextField(event.subject());
    subjectField.setEnabled(false);
    formPanel.add(subjectField);

    // Description
    formPanel.add(new JLabel("Description:"));

    descriptionArea = new JTextArea(3, 20);
    descriptionArea.setText(event.description());
    descriptionArea.setEnabled(false);
    descriptionArea.setLineWrap(true);
    descriptionArea.setWrapStyleWord(true);
    JScrollPane descScroll = new JScrollPane(descriptionArea);
    JPanel descPanel = new JPanel(new BorderLayout());
    descPanel.add(descScroll);
    formPanel.add(descPanel);

    // Location
    formPanel.add(new JLabel("Location:"));
    locationField = new JTextField(event.location());
    locationField.setEnabled(false);
    formPanel.add(locationField);

    // Status
    formPanel.add(new JLabel("Status:"));
    statusCombo = new JComboBox<>(new String[] {"PUBLIC", "PRIVATE"});
    statusCombo.setSelectedItem(event.status().toString());
    statusCombo.setEnabled(false);
    formPanel.add(statusCombo);

    // Start Time
    formPanel.add(new JLabel("Start Time:*"));


    startHourSpinner = new JSpinner(new SpinnerNumberModel(
        event.start().getHour(), 0, 23, 1));
    startHourSpinner.setPreferredSize(new Dimension(60, 25));
    startHourSpinner.setEnabled(false);
    JPanel startTimePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
    startTimePanel.add(new JLabel("Hour:"));
    startTimePanel.add(startHourSpinner);

    startMinuteSpinner = new JSpinner(new SpinnerNumberModel(
        event.start().getMinute(), 0, 59, 1));
    startMinuteSpinner.setPreferredSize(new Dimension(60, 25));
    startMinuteSpinner.setEnabled(false);
    startTimePanel.add(new JLabel("  Min:"));
    startTimePanel.add(startMinuteSpinner);

    formPanel.add(startTimePanel);

    // End Time
    formPanel.add(new JLabel("End Time:"));


    int endHour = event.end() != null ? event.end().getHour() : event.start().getHour() + 1;


    endHourSpinner = new JSpinner(new SpinnerNumberModel(endHour, 0, 23, 1));
    endHourSpinner.setPreferredSize(new Dimension(60, 25));
    endHourSpinner.setEnabled(false);
    JPanel endTimePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
    endTimePanel.add(new JLabel("Hour:"));
    endTimePanel.add(endHourSpinner);

    int endMin = event.end() != null ? event.end().getMinute() : event.start().getMinute();
    endMinuteSpinner = new JSpinner(new SpinnerNumberModel(endMin, 0, 59, 1));
    endMinuteSpinner.setPreferredSize(new Dimension(60, 25));
    endMinuteSpinner.setEnabled(false);
    endTimePanel.add(new JLabel("  Min:"));
    endTimePanel.add(endMinuteSpinner);

    formPanel.add(endTimePanel);

    // All-day checkbox
    formPanel.add(new JLabel("All-Day Event:"));
    allDayCheckbox = new JCheckBox();
    allDayCheckbox.setSelected(event.allDay());
    allDayCheckbox.setEnabled(false);
    allDayCheckbox.addActionListener(e -> {
      boolean isAllDay = allDayCheckbox.isSelected();
      boolean editMode = editModeCheckbox.isSelected();
      startHourSpinner.setEnabled(!isAllDay && editMode);
      startMinuteSpinner.setEnabled(!isAllDay && editMode);
      endHourSpinner.setEnabled(!isAllDay && editMode);
      endMinuteSpinner.setEnabled(!isAllDay && editMode);
      if (isAllDay) {
        startHourSpinner.setValue(8);
        startMinuteSpinner.setValue(0);
        endHourSpinner.setValue(17);
        endMinuteSpinner.setValue(0);
      }
    });
    formPanel.add(allDayCheckbox);

    // Edit mode checkbox
    formPanel.add(new JLabel("Edit Mode:"));
    editModeCheckbox = new JCheckBox("Enable Editing");
    editModeCheckbox.addActionListener(e -> toggleEditMode());
    formPanel.add(editModeCheckbox);

    add(formPanel, BorderLayout.CENTER);

    // Scope panel
    scopePanel = createScopePanel();

    scopePanel.setVisible(false);

    instanceRadio = (JRadioButton) ((JPanel) scopePanel.getComponent(0)).getComponent(0);
    fromHereRadio = (JRadioButton) ((JPanel) scopePanel.getComponent(1)).getComponent(0);
    wholeSeriesRadio = (JRadioButton) ((JPanel) scopePanel.getComponent(2)).getComponent(0);

    boolean isRecurring = event.seriesId() != null;
    if (isRecurring) {
      add(scopePanel, BorderLayout.EAST);
    }

    // Bottom buttons
    add(createButtonPanel(), BorderLayout.SOUTH);

    pack();
    setLocationRelativeTo(parent);
    setDefaultCloseOperation(DISPOSE_ON_CLOSE);
  }

  /**
   * Creates the scope selection panel for recurring events.
   */
  private JPanel createScopePanel() {
    JPanel panel = new JPanel();
    panel.setLayout(new GridLayout(0, 1, 5, 5));
    panel.setBorder(BorderFactory.createCompoundBorder(
        BorderFactory.createTitledBorder("Edit Scope"),
        BorderFactory.createEmptyBorder(10, 10, 10, 10)
    ));

    JPanel instancePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
    JRadioButton instanceRadio = new JRadioButton("This instance only");
    instanceRadio.setSelected(true);
    instancePanel.add(instanceRadio);
    panel.add(instancePanel);

    JPanel fromHerePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
    JRadioButton fromHereRadio = new JRadioButton("This and future");
    fromHerePanel.add(fromHereRadio);
    panel.add(fromHerePanel);

    JPanel wholeSeriesPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
    JRadioButton wholeSeriesRadio = new JRadioButton("All instances");
    wholeSeriesPanel.add(wholeSeriesRadio);
    panel.add(wholeSeriesPanel);

    ButtonGroup group = new ButtonGroup();
    group.add(instanceRadio);
    group.add(fromHereRadio);
    group.add(wholeSeriesRadio);

    return panel;
  }

  /**
   * Toggle between view and edit mode.
   */
  private void toggleEditMode() {
    boolean editMode = editModeCheckbox.isSelected();

    subjectField.setEnabled(editMode);
    descriptionArea.setEnabled(editMode);
    locationField.setEnabled(editMode);
    statusCombo.setEnabled(editMode);
    allDayCheckbox.setEnabled(editMode);

    boolean enableTime = editMode && !allDayCheckbox.isSelected();
    startHourSpinner.setEnabled(enableTime);
    startMinuteSpinner.setEnabled(enableTime);
    endHourSpinner.setEnabled(enableTime);
    endMinuteSpinner.setEnabled(enableTime);

    if (originalEvent.seriesId() != null) {
      scopePanel.setVisible(editMode);
      pack();
    }
  }

  /**
   * Creates the button panel.
   */
  private JPanel createButtonPanel() {
    JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

    JButton saveButton = new JButton("Save Changes");
    JButton closeButton = new JButton("Close");

    saveButton.addActionListener(e -> {
      if (!editModeCheckbox.isSelected()) {
        showError("Please enable Edit Mode to save changes.");
        return;
      }
      if (validateAndSave()) {
        savePressed = true;
        dispose();
      }
    });

    closeButton.addActionListener(e -> {
      savePressed = false;
      dispose();
    });

    panel.add(saveButton);
    panel.add(closeButton);

    return panel;
  }

  /**
   * Validate and save changes.
   */
  private boolean validateAndSave() {
    String newSubject = subjectField.getText().trim();
    if (newSubject.isEmpty()) {
      showError("Subject cannot be empty.");
      return false;
    }

    String newDescription = descriptionArea.getText().trim();
    String newLocation = locationField.getText().trim();
    String newStatus = (String) statusCombo.getSelectedItem();

    int startHour = (Integer) startHourSpinner.getValue();
    int startMin = (Integer) startMinuteSpinner.getValue();
    int endHour = (Integer) endHourSpinner.getValue();
    int endMin = (Integer) endMinuteSpinner.getValue();

    LocalTime startTime = LocalTime.of(startHour, startMin);
    LocalTime endTime = LocalTime.of(endHour, endMin);

    if (endTime.isBefore(startTime) || endTime.equals(startTime)) {
      showError("End time must be after start time.");
      return false;
    }

    String scope = "INSTANCE";
    if (originalEvent.seriesId() != null) {
      if (fromHereRadio.isSelected()) {
        scope = "FROM_HERE";
      } else if (wholeSeriesRadio.isSelected()) {
        scope = "WHOLE_SERIES";
      }
    }

    String property = null;
    String newValue = null;

    if (!newSubject.equals(originalEvent.subject())) {
      property = "subject";
      newValue = newSubject;
    } else if (!newDescription.equals(originalEvent.description())) {
      property = "description";
      newValue = newDescription;
    } else if (!newLocation.equals(originalEvent.location())) {
      property = "location";
      newValue = newLocation;
    } else if (!newStatus.equals(originalEvent.status().toString())) {
      property = "status";
      newValue = newStatus;
    } else if (startTime.getHour() != originalEvent.start().getHour()
        || startTime.getMinute() != originalEvent.start().getMinute()) {
      property = "start";
      newValue = originalEvent.start().toLocalDate().atTime(startTime).toString();
    } else if (originalEvent.end() != null
        && (endTime.getHour() != originalEvent.end().getHour()
        || endTime.getMinute() != originalEvent.end().getMinute())) {
      property = "end";
      newValue = originalEvent.end().toLocalDate().atTime(endTime).toString();
    }

    if (property == null) {
      showError("No changes detected.");
      return false;
    }

    result = new EventEditDetails(
        originalEvent.subject(),
        originalEvent.start(),
        originalEvent.end(),
        property,
        newValue,
        scope
    );

    return true;
  }

  /**
   * Displays an error dialog with the given message.
   *
   * @param message the error message to show to the user
   */
  private void showError(String message) {
    JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
  }

  /**
   * Displays the edit dialog and waits for the user to take an action.
   *
   * @return the edited event details if saved, or  null if canceled
   */
  public EventEditDetails showDialog() {
    savePressed = false;
    result = null;
    setVisible(true);
    return savePressed ? result : null;
  }
}