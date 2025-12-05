package calendar.view;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import javax.swing.BorderFactory;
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
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;

/**
 * Dialog for creating a new event.
 * Supports single events, all-day events, and recurring events.
 * Auto-selects the date from the calendar view.
 */
public class EventCreationDialog extends JDialog {

  private final JTextField subjectField;
  private final JTextField descriptionField;
  private final JTextField locationField;

  private final LocalDate selectedDate;

  private final JSpinner startHourSpinner;
  private final JSpinner startMinuteSpinner;
  private final JSpinner endHourSpinner;
  private final JSpinner endMinuteSpinner;

  private final JCheckBox allDayCheckbox;
  private final JCheckBox recurringCheckbox;

  private final JComboBox<String> statusCombo;

  private final JCheckBox mondayCheck;
  private final JCheckBox tuesdayCheck;
  private final JCheckBox wednesdayCheck;
  private final JCheckBox thursdayCheck;
  private final JCheckBox fridayCheck;
  private final JCheckBox saturdayCheck;
  private final JCheckBox sundayCheck;

  private final JRadioButton forNtimesRadio;
  private final JRadioButton untilDateRadio;
  private final JSpinner occurrencesSpinner;

  private final JSpinner untilYearSpinner;
  private final JSpinner untilMonthSpinner;
  private final JSpinner untilDaySpinner;

  private final JPanel recurringPanel;

  private EventDetails result;
  private boolean okPressed;

  /**
   * Create an event creation dialog.
   * Date is automatically selected from the calendar.
   *
   * @param parent      the parent frame
   * @param defaultDate the date clicked in the calendar (auto-selected)
   */
  public EventCreationDialog(JFrame parent, LocalDate defaultDate) {
    super(parent, "Create Event", true);

    this.selectedDate = defaultDate;

    setLayout(new BorderLayout(10, 10));

    // Main form panel
    JPanel formPanel = new JPanel(new GridLayout(0, 2, 10, 10));
    formPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

    // Subject
    formPanel.add(new JLabel("Event Subject:*"));
    subjectField = new JTextField(20);
    formPanel.add(subjectField);

    // Description
    formPanel.add(new JLabel("Description:"));
    descriptionField = new JTextField(20);
    formPanel.add(descriptionField);

    // Location (text input - optional)
    formPanel.add(new JLabel("Location:"));
    locationField = new JTextField(20);
    formPanel.add(locationField);

    // Status dropdown
    formPanel.add(new JLabel("Status:"));
    statusCombo = new JComboBox<>(new String[] {"PUBLIC", "PRIVATE"});
    statusCombo.setSelectedIndex(0);
    formPanel.add(statusCombo);

    // Start Time spinners
    formPanel.add(new JLabel("Start Time:*"));
    JPanel startTimePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));

    startHourSpinner = new JSpinner(new SpinnerNumberModel(9, 0, 23, 1));
    startHourSpinner.setPreferredSize(new Dimension(60, 25));
    startTimePanel.add(new JLabel("Hour:"));
    startTimePanel.add(startHourSpinner);

    startMinuteSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 59, 1));
    startMinuteSpinner.setPreferredSize(new Dimension(60, 25));
    startTimePanel.add(new JLabel("  Min:"));
    startTimePanel.add(startMinuteSpinner);

    formPanel.add(startTimePanel);

    // End Time spinners
    formPanel.add(new JLabel("End Time:"));
    JPanel endTimePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));

    endHourSpinner = new JSpinner(new SpinnerNumberModel(10, 0, 23, 1));
    endHourSpinner.setPreferredSize(new Dimension(60, 25));
    endTimePanel.add(new JLabel("Hour:"));
    endTimePanel.add(endHourSpinner);

    endMinuteSpinner = new JSpinner(new SpinnerNumberModel(0, 0, 59, 1));
    endMinuteSpinner.setPreferredSize(new Dimension(60, 25));
    endTimePanel.add(new JLabel("  Min:"));
    endTimePanel.add(endMinuteSpinner);

    formPanel.add(endTimePanel);

    // All-day checkbox
    formPanel.add(new JLabel("All-Day Event:"));
    allDayCheckbox = new JCheckBox();
    allDayCheckbox.addActionListener(e -> {
      boolean isAllDay = allDayCheckbox.isSelected();
      startHourSpinner.setEnabled(!isAllDay);
      startMinuteSpinner.setEnabled(!isAllDay);
      endHourSpinner.setEnabled(!isAllDay);
      endMinuteSpinner.setEnabled(!isAllDay);
      if (isAllDay) {
        startHourSpinner.setValue(8);
        startMinuteSpinner.setValue(0);
        endHourSpinner.setValue(17);
        endMinuteSpinner.setValue(0);
      }
    });
    formPanel.add(allDayCheckbox);

    // Recurring checkbox
    formPanel.add(new JLabel("Recurring Event:"));
    recurringCheckbox = new JCheckBox();

    add(formPanel, BorderLayout.NORTH);

    // Initialize recurring components
    mondayCheck = new JCheckBox("Mon");
    tuesdayCheck = new JCheckBox("Tue");
    wednesdayCheck = new JCheckBox("Wed");
    thursdayCheck = new JCheckBox("Thu");
    fridayCheck = new JCheckBox("Fri");
    saturdayCheck = new JCheckBox("Sat");
    sundayCheck = new JCheckBox("Sun");

    forNtimesRadio = new JRadioButton("Repeat for");
    untilDateRadio = new JRadioButton("Repeat until");
    occurrencesSpinner = new JSpinner(new SpinnerNumberModel(10, 1, 100, 1));
    occurrencesSpinner.setPreferredSize(new Dimension(60, 25));

    // Until date spinners
    LocalDate futureDate = defaultDate.plusMonths(1);
    untilYearSpinner = new JSpinner(new SpinnerNumberModel(futureDate.getYear(), 2020, 2100, 1));
    untilYearSpinner.setPreferredSize(new Dimension(70, 25));

    untilMonthSpinner = new JSpinner(new SpinnerNumberModel(futureDate.getMonthValue(), 1, 12, 1));
    untilMonthSpinner.setPreferredSize(new Dimension(60, 25));

    untilDaySpinner = new JSpinner(new SpinnerNumberModel(futureDate.getDayOfMonth(), 1, 31, 1));
    untilDaySpinner.setPreferredSize(new Dimension(60, 25));

    // Create recurring panel
    recurringPanel = createRecurringPanel();
    recurringPanel.setVisible(false);

    recurringCheckbox.addActionListener(e -> {
      recurringPanel.setVisible(recurringCheckbox.isSelected());
      pack();
    });
    formPanel.add(recurringCheckbox);

    add(recurringPanel, BorderLayout.CENTER);

    // Bottom buttons
    add(createButtonPanel(), BorderLayout.SOUTH);

    pack();
    setLocationRelativeTo(parent);
    setDefaultCloseOperation(DISPOSE_ON_CLOSE);
  }

  /**
   * Creates the panel for recurring event options.
   */
  private JPanel createRecurringPanel() {
    JPanel panel = new JPanel();
    panel.setLayout(new GridLayout(0, 1, 5, 5));
    panel.setBorder(BorderFactory.createCompoundBorder(
        BorderFactory.createTitledBorder("Recurring Event Options"),
        BorderFactory.createEmptyBorder(10, 10, 10, 10)
    ));

    // Weekdays selection
    JPanel weekdaysPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
    weekdaysPanel.add(new JLabel("Repeat on:"));
    weekdaysPanel.add(sundayCheck);
    weekdaysPanel.add(mondayCheck);
    weekdaysPanel.add(tuesdayCheck);
    weekdaysPanel.add(wednesdayCheck);
    weekdaysPanel.add(thursdayCheck);
    weekdaysPanel.add(fridayCheck);
    weekdaysPanel.add(saturdayCheck);
    panel.add(weekdaysPanel);

    // Quick select buttons
    JPanel quickSelectPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
    quickSelectPanel.add(new JLabel("Quick select:"));

    JButton weekdaysButton = new JButton("Weekdays");
    weekdaysButton.addActionListener(e -> {
      mondayCheck.setSelected(true);
      tuesdayCheck.setSelected(true);
      wednesdayCheck.setSelected(true);
      thursdayCheck.setSelected(true);
      fridayCheck.setSelected(true);
      saturdayCheck.setSelected(false);
      sundayCheck.setSelected(false);
    });
    quickSelectPanel.add(weekdaysButton);

    JButton weekendButton = new JButton("Weekend");
    weekendButton.addActionListener(e -> {
      mondayCheck.setSelected(false);
      tuesdayCheck.setSelected(false);
      wednesdayCheck.setSelected(false);
      thursdayCheck.setSelected(false);
      fridayCheck.setSelected(false);
      saturdayCheck.setSelected(true);
      sundayCheck.setSelected(true);
    });
    quickSelectPanel.add(weekendButton);

    JButton allDaysButton = new JButton("Every Day");
    allDaysButton.addActionListener(e -> {
      mondayCheck.setSelected(true);
      tuesdayCheck.setSelected(true);
      wednesdayCheck.setSelected(true);
      thursdayCheck.setSelected(true);
      fridayCheck.setSelected(true);
      saturdayCheck.setSelected(true);
      sundayCheck.setSelected(true);
    });
    quickSelectPanel.add(allDaysButton);

    panel.add(quickSelectPanel);

    // For N times option
    JPanel forNpanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
    forNtimesRadio.setSelected(true);
    forNpanel.add(forNtimesRadio);
    forNpanel.add(occurrencesSpinner);
    forNpanel.add(new JLabel("times"));
    panel.add(forNpanel);

    // Until date option
    JPanel untilPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
    untilPanel.add(untilDateRadio);
    untilPanel.add(new JLabel("Month:"));
    untilPanel.add(untilMonthSpinner);
    untilPanel.add(new JLabel("Day:"));
    untilPanel.add(untilDaySpinner);
    untilPanel.add(new JLabel("Year:"));
    untilPanel.add(untilYearSpinner);
    panel.add(untilPanel);

    // Group radio buttons
    ButtonGroup group = new ButtonGroup();
    group.add(forNtimesRadio);
    group.add(untilDateRadio);

    // Enable/disable fields based on radio selection
    forNtimesRadio.addActionListener(e -> {
      occurrencesSpinner.setEnabled(true);
      untilMonthSpinner.setEnabled(false);
      untilDaySpinner.setEnabled(false);
      untilYearSpinner.setEnabled(false);
    });
    untilDateRadio.addActionListener(e -> {
      occurrencesSpinner.setEnabled(false);
      untilMonthSpinner.setEnabled(true);
      untilDaySpinner.setEnabled(true);
      untilYearSpinner.setEnabled(true);
    });

    untilMonthSpinner.setEnabled(false);
    untilDaySpinner.setEnabled(false);
    untilYearSpinner.setEnabled(false);

    return panel;
  }

  /**
   * Creates the OK/Cancel button panel.
   */
  private JPanel createButtonPanel() {
    JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

    JButton okButton = new JButton("Create Event");
    JButton cancelButton = new JButton("Cancel");

    okButton.addActionListener(e -> {
      if (validateAndCreateResult()) {
        okPressed = true;
        dispose();
      }
    });

    cancelButton.addActionListener(e -> {
      okPressed = false;
      dispose();
    });

    panel.add(okButton);
    panel.add(cancelButton);

    return panel;
  }

  /**
   * Validates user input and creates the EventDetails result.
   */
  private boolean validateAndCreateResult() {
    // Validate subject
    String subject = subjectField.getText().trim();
    if (subject.isEmpty()) {
      showError("Please enter an event subject.");
      return false;
    }

    String description = descriptionField.getText().trim();
    String location = locationField.getText().trim();

    // Get status
    String status = (String) statusCombo.getSelectedItem();

    // Get times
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

    LocalDateTime start = LocalDateTime.of(selectedDate, startTime);
    LocalDateTime end = LocalDateTime.of(selectedDate, endTime);

    boolean isAllDay = allDayCheckbox.isSelected();
    boolean isRecurring = recurringCheckbox.isSelected();

    String weekdays = null;
    Integer occurrences = null;
    LocalDate untilDate = null;

    if (isRecurring) {
      StringBuilder weekdaysBuilder = new StringBuilder();
      if (sundayCheck.isSelected()) {
        weekdaysBuilder.append("U");
      }
      if (mondayCheck.isSelected()) {
        weekdaysBuilder.append("M");
      }
      if (tuesdayCheck.isSelected()) {
        weekdaysBuilder.append("T");
      }
      if (wednesdayCheck.isSelected()) {
        weekdaysBuilder.append("W");
      }
      if (thursdayCheck.isSelected()) {
        weekdaysBuilder.append("R");
      }
      if (fridayCheck.isSelected()) {
        weekdaysBuilder.append("F");
      }
      if (saturdayCheck.isSelected()) {
        weekdaysBuilder.append("S");
      }

      weekdays = weekdaysBuilder.toString();

      if (weekdays.isEmpty()) {
        showError("Please select at least one day for the recurring event.");
        return false;
      }

      if (forNtimesRadio.isSelected()) {
        occurrences = (Integer) occurrencesSpinner.getValue();
      } else {
        int untilYear = (Integer) untilYearSpinner.getValue();
        int untilMonth = (Integer) untilMonthSpinner.getValue();
        int untilDay = (Integer) untilDaySpinner.getValue();

        // Validate the date
        try {
          untilDate = LocalDate.of(untilYear, untilMonth, untilDay);
        } catch (Exception e) {
          showError("Invalid until date: " + e.getMessage());
          return false;
        }

        if (untilDate.isBefore(selectedDate)) {
          showError("Until date must be on or after start date.");
          return false;
        }
      }
    }

    result = new EventDetails(subject, start, end, description, location,
        status, isAllDay, isRecurring,
        weekdays, occurrences, untilDate);
    return true;
  }

  /**
   * Show an error message.
   */
  private void showError(String message) {
    JOptionPane.showMessageDialog(this, message, "Input Error", JOptionPane.ERROR_MESSAGE);
  }

  /**
   * Show the dialog and return the result.
   */
  public EventDetails showDialog() {
    okPressed = false;
    result = null;
    setVisible(true);
    return okPressed ? result : null;
  }
}