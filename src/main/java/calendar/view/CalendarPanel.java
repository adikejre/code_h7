package calendar.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/**
 * A calendar panel that displays one month at a time.
 * Users can navigate between months and select dates.
 */
public class CalendarPanel extends JPanel {

  private YearMonth currentMonth;

  private JLabel monthYearLabel;
  private final JPanel daysGrid;

  private final List<DayCell> dayCells;

  private LocalDate selectedDate;

  private DaySelectionListener selectionListener;

  /**
   * Callback interface for when a user clicks a day.
   */
  public interface DaySelectionListener {
    /**
     * Invoked when the user selects a specific date in the calendar view.
     *
     * @param date the date that was clicked or selected by the user
     */
    void onDaySelected(LocalDate date);
  }

  /**
   * Create a calendar panel showing the current month.
   */
  public CalendarPanel() {
    this.currentMonth = YearMonth.now();
    this.selectedDate = LocalDate.now();
    this.dayCells = new ArrayList<>();

    setLayout(new BorderLayout());
    setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

    JPanel header = createHeader();
    add(header, BorderLayout.NORTH);

    JPanel dayLabels = createDayLabels();

    daysGrid = new JPanel(new GridLayout(0, 7, 2, 2)); // 7 columns, gaps of 2px
    daysGrid.setBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0));

    JPanel calendarContent = new JPanel(new BorderLayout());
    calendarContent.add(dayLabels, BorderLayout.NORTH);
    calendarContent.add(daysGrid, BorderLayout.CENTER);
    add(calendarContent, BorderLayout.CENTER);

    updateCalendar();
  }

  /**
   * Creates the header with "< March 2024 >" and navigation.
   */
  private JPanel createHeader() {
    JPanel header = new JPanel(new BorderLayout());
    header.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));

    // Left arrow: go to previous month
    JButton prevButton = new JButton("<");
    prevButton.addActionListener(e -> {
      currentMonth = currentMonth.minusMonths(1);
      updateCalendar();
    });

    // Right arrow: go to next month
    JButton nextButton = new JButton(">");
    nextButton.addActionListener(e -> {
      currentMonth = currentMonth.plusMonths(1);
      updateCalendar();
    });

    // Display "March 2024" in the middle
    monthYearLabel = new JLabel("", SwingConstants.CENTER);
    monthYearLabel.setFont(new Font("Arial", Font.BOLD, 16));

    // "Today" button: jump back to current month
    JButton todayButton = new JButton("Today");
    todayButton.addActionListener(e -> {
      currentMonth = YearMonth.now();
      selectedDate = LocalDate.now();
      updateCalendar();

      // Notify listener that today was selected
      if (selectionListener != null) {
        selectionListener.onDaySelected(selectedDate);
      }
    });

    // Arrange: [<] [March 2024] [>]
    JPanel navPanel = new JPanel(new BorderLayout());
    navPanel.add(prevButton, BorderLayout.WEST);
    navPanel.add(monthYearLabel, BorderLayout.CENTER);
    navPanel.add(nextButton, BorderLayout.EAST);

    header.add(navPanel, BorderLayout.CENTER);
    header.add(todayButton, BorderLayout.EAST);

    return header;
  }

  /**
   * Creates the row: Sun Mon Tue Wed Thu Fri Sat.
   */
  private JPanel createDayLabels() {
    JPanel panel = new JPanel(new GridLayout(1, 7, 2, 2));
    panel.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));

    String[] days = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
    for (String day : days) {
      JLabel label = new JLabel(day, SwingConstants.CENTER);
      label.setFont(new Font("Arial", Font.BOLD, 12));
      panel.add(label);
    }

    return panel;
  }

  /**
   * Fills the calendar grid with day buttons for the current month.
   * This is called whenever we change months.
   */
  private void updateCalendar() {
    String monthName = currentMonth.getMonth().getDisplayName(
        TextStyle.FULL, Locale.getDefault());
    monthYearLabel.setText(monthName + " " + currentMonth.getYear());
    daysGrid.removeAll();
    dayCells.clear();
    LocalDate firstOfMonth = currentMonth.atDay(1);
    int daysInMonth = currentMonth.lengthOfMonth();
    int firstDayOfWeek = firstOfMonth.getDayOfWeek().getValue() % 7;
    for (int i = 0; i < firstDayOfWeek; i++) {
      daysGrid.add(new JLabel("")); // Empty cell
    }
    for (int day = 1; day <= daysInMonth; day++) {
      LocalDate date = currentMonth.atDay(day);
      DayCell cell = new DayCell(date);

      if (date.equals(selectedDate)) {
        cell.setSelected(true);
      }

      if (date.equals(LocalDate.now())) {
        cell.setToday(true);
      }

      dayCells.add(cell);
      daysGrid.add(cell);

      cell.addActionListener(e -> selectDate(date));
    }

    int totalCells = firstDayOfWeek + daysInMonth;
    int remainingCells = (7 - (totalCells % 7)) % 7;
    for (int i = 0; i < remainingCells; i++) {
      daysGrid.add(new JLabel(""));
    }

    daysGrid.revalidate();
    daysGrid.repaint();
  }

  /**
   * User clicked a day - make it the selected date.
   */
  private void selectDate(LocalDate date) {
    selectedDate = date;

    for (DayCell cell : dayCells) {
      cell.setSelected(cell.getDate().equals(selectedDate));
    }

    if (selectionListener != null) {
      selectionListener.onDaySelected(date);
    }
  }

  /**
   * Register a listener to be notified when dates are selected.
   */
  public void setDaySelectionListener(DaySelectionListener listener) {
    this.selectionListener = listener;
  }

  /**
   * Get the date the user has selected.
   */
  public LocalDate getSelectedDate() {
    return selectedDate;
  }

  /**
   * A single day button in the calendar.
   */
  private static class DayCell extends JButton {
    private final LocalDate date;
    private boolean isSelected;
    private boolean isToday;

    public DayCell(LocalDate date) {
      this.date = date;
      setText(String.valueOf(date.getDayOfMonth()));
      setPreferredSize(new Dimension(50, 50));
      setFont(new Font("Arial", Font.PLAIN, 14));
      setFocusPainted(false);
      updateAppearance();
    }

    public LocalDate getDate() {
      return date;
    }

    public void setSelected(boolean selected) {
      this.isSelected = selected;
      updateAppearance();
    }

    public void setToday(boolean today) {
      this.isToday = today;
      updateAppearance();
    }

    /**
     * Update colors based on state.
     */
    private void updateAppearance() {
      if (isSelected) {
        setBackground(new Color(100, 149, 237));
        setForeground(Color.WHITE);
        setFont(new Font("Arial", Font.BOLD, 14));
      } else if (isToday) {
        // Today: light blue background
        setBackground(new Color(173, 216, 230));
        setForeground(Color.BLACK);
        setFont(new Font("Arial", Font.BOLD, 14));
      } else {
        // Normal day: white background
        setBackground(Color.WHITE);
        setForeground(Color.BLACK);
        setFont(new Font("Arial", Font.PLAIN, 14));
      }
      setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
      setOpaque(true);
    }
  }
}