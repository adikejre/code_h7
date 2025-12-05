package calendar.view;

import calendar.gui.Features;
import calendar.model.impl.Event;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/**
 * Main window for the calendar application.
 * Uses Swing to display a calendar and event information.
 */
public class JframeView extends JFrame implements ViewInterface {

  private static final DateTimeFormatter DATE_FORMATTER =
      DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy");

  private final CalendarPanel calendarPanel;
  private final JLabel currentCalendarLabel;
  private final JLabel currentTimezoneLabel;
  private JLabel selectedDateLabel;
  private final DefaultListModel<String> eventListModel;
  private final JList<String> eventList;

  private final JButton createCalendarButton;
  private final JButton selectCalendarButton;
  private final JButton createEventButton;
  private final JButton editEventButton;

  /**
   * Construct the main window.
   */
  public JframeView() {
    super("Calendar Application");

    setLayout(new BorderLayout(10, 10));
    setPreferredSize(new Dimension(900, 650));

    currentCalendarLabel = new JLabel("Default");
    currentTimezoneLabel = new JLabel(java.time.ZoneId.systemDefault().toString());

    createCalendarButton = new JButton("Create Calendar");
    selectCalendarButton = new JButton("Select Calendar");
    createEventButton = new JButton("Create Event");
    editEventButton = new JButton("Edit Event");

    JPanel topPanel = createTopPanel();
    add(topPanel, BorderLayout.NORTH);

    calendarPanel = new CalendarPanel();
    calendarPanel.setBorder(BorderFactory.createTitledBorder("Calendar View"));
    add(calendarPanel, BorderLayout.CENTER);

    eventListModel = new DefaultListModel<>();
    eventList = new JList<>(eventListModel);
    eventList.setFont(new Font("Monospaced", Font.PLAIN, 12));

    JPanel rightPanel = createRightPanel();
    add(rightPanel, BorderLayout.EAST);

    setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    pack();
  }

  /**
   * Creates the top bar showing current calendar name and timezone.
   */
  private JPanel createTopPanel() {
    JPanel panel = new JPanel(new BorderLayout());
    panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

    JPanel infoPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));

    infoPanel.add(new JLabel("Current Calendar: "));
    currentCalendarLabel.setFont(new Font("Arial", Font.BOLD, 14));
    currentCalendarLabel.setForeground(new Color(0, 100, 0));
    infoPanel.add(currentCalendarLabel);

    infoPanel.add(new JLabel("  |  Timezone: "));
    currentTimezoneLabel.setFont(new Font("Arial", Font.PLAIN, 12));
    infoPanel.add(currentTimezoneLabel);

    panel.add(infoPanel, BorderLayout.WEST);

    JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
    buttonPanel.add(createCalendarButton);
    buttonPanel.add(selectCalendarButton);

    panel.add(buttonPanel, BorderLayout.EAST);

    return panel;
  }

  /**
   * Creates the right side panel showing selected date info and events.
   */
  private JPanel createRightPanel() {
    JPanel panel = new JPanel();
    panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
    panel.setPreferredSize(new Dimension(350, 0));
    panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

    JPanel datePanel = new JPanel(new BorderLayout());
    datePanel.setBorder(BorderFactory.createTitledBorder("Selected Date"));

    selectedDateLabel = new JLabel(DATE_FORMATTER.format(LocalDate.now()));
    selectedDateLabel.setFont(new Font("Arial", Font.BOLD, 14));
    selectedDateLabel.setHorizontalAlignment(JLabel.CENTER);
    selectedDateLabel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

    datePanel.add(selectedDateLabel, BorderLayout.CENTER);
    panel.add(datePanel);

    JPanel eventButtonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 5));
    eventButtonPanel.add(createEventButton);
    eventButtonPanel.add(editEventButton);
    panel.add(eventButtonPanel);

    JPanel eventsPanel = new JPanel(new BorderLayout());
    eventsPanel.setBorder(BorderFactory.createTitledBorder(
        "Events (Double-click to View/Edit)"));

    JScrollPane scrollPane = new JScrollPane(eventList);
    eventsPanel.add(scrollPane, BorderLayout.CENTER);
    panel.add(eventsPanel);

    return panel;
  }

  @Override
  public void showMessage(String message) {
    JOptionPane.showMessageDialog(this, message);
  }

  @Override
  public LocalDate getSelectedDate() {
    return calendarPanel.getSelectedDate();
  }

  @Override
  public void setCurrentCalendar(String name, String timezone) {
    currentCalendarLabel.setText(name);
    currentTimezoneLabel.setText(timezone);
  }

  @Override
  public void setEventsDisplay(String eventsText) {
    eventListModel.clear();

    if (eventsText == null || eventsText.trim().isEmpty()) {
      eventListModel.addElement("No events on this date.");
      return;
    }

    String[] blocks = eventsText.split("\\r?\\n\\s*\\r?\\n");
    if (blocks.length == 1) {
      blocks = eventsText.split("\\r?\\n");
    }

    boolean added = false;
    for (String b : blocks) {
      String item = b.trim();
      if (!item.isEmpty()) {
        eventListModel.addElement(item);
        added = true;
      }
    }

    if (!added) {
      eventListModel.addElement("No events on this date.");
    }
  }

  @Override
  public void updateSelectedDateLabel(LocalDate date) {
    selectedDateLabel.setText(DATE_FORMATTER.format(date));
  }

  @Override
  public String promptForCalendarName() {
    String name = JOptionPane.showInputDialog(
        this,
        "Enter a name for the new calendar:",
        "Create Calendar",
        JOptionPane.PLAIN_MESSAGE
    );
    return (name != null && !name.trim().isEmpty()) ? name.trim() : null;
  }

  @Override
  public String promptForTimezone(String defaultTimezone) {
    List<String> timezones = new ArrayList<>(ZoneId.getAvailableZoneIds());
    Collections.sort(timezones);

    JComboBox<String> timezoneCombo = new JComboBox<>(timezones.toArray(new String[0]));

    if (defaultTimezone != null && timezones.contains(defaultTimezone)) {
      timezoneCombo.setSelectedItem(defaultTimezone);
    }

    int result = JOptionPane.showConfirmDialog(
        this,
        timezoneCombo,
        "Select Timezone",
        JOptionPane.OK_CANCEL_OPTION,
        JOptionPane.PLAIN_MESSAGE
    );

    if (result == JOptionPane.OK_OPTION) {
      return (String) timezoneCombo.getSelectedItem();
    }
    return null;
  }

  @Override
  public String promptToSelectCalendar(String[] availableCalendars) {
    if (availableCalendars == null || availableCalendars.length == 0) {
      showMessage("No calendars available.");
      return null;
    }

    String selected = (String) JOptionPane.showInputDialog(
        this,
        "Select a calendar:",
        "Switch Calendar",
        JOptionPane.PLAIN_MESSAGE,
        null,
        availableCalendars,
        availableCalendars[0]
    );
    return selected;
  }

  @Override
  public EventDetails promptForEventCreation(LocalDate defaultDate) {
    EventCreationDialog dialog = new EventCreationDialog(this, defaultDate);
    return dialog.showDialog();
  }

  @Override
  public EventEditDetails promptForEventEdit() {
    showMessage("Please double-click on an event in the list to edit it.");
    return null;
  }

  @Override
  public EventEditDetails showEventEditDialog(Event event) {
    EventEditDialog dialog = new EventEditDialog(this, event);
    return dialog.showDialog();
  }

  @Override
  public void addFeatures(Features features) {
    createCalendarButton.addActionListener(e -> features.createCalendar());
    selectCalendarButton.addActionListener(e -> features.selectCalendar());
    createEventButton.addActionListener(e -> features.createEvent());
    editEventButton.addActionListener(e -> features.editEvent());

    calendarPanel.setDaySelectionListener(date -> {
      updateSelectedDateLabel(date);
      features.onDateSelected(date);
    });

    eventList.addMouseListener(new MouseAdapter() {
      @Override
      public void mouseClicked(MouseEvent e) {
        if (e.getClickCount() == 2) {
          String selected = eventList.getSelectedValue();
          if (selected != null && !selected.trim().isEmpty()
              && !"No events on this date.".equals(selected)) {
            features.onEventClicked(selected);
          }
        }
      }
    });

    features.viewEventsOnSelectedDate();
  }

  @Override
  public void makeVisible() {
    this.setVisible(true);
  }
}