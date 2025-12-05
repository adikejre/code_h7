package calendar.gui;

import java.time.LocalDate;

/**
 * Represents high-level features/actions that the user can perform.
 * The controller implements this interface.
 * This keeps the view decoupled from implementation details.
 */
public interface Features {

  /**
   * Called when the user selects a different date on the calendar.
   *
   * @param date the newly selected date
   */
  void onDateSelected(LocalDate date);

  /**
   * Called when the user wants to view events on the currently selected date.
   */
  void viewEventsOnSelectedDate();

  /**
   * Called when the user wants to create a new calendar.
   */
  void createCalendar();

  /**
   * Called when the user wants to switch to a different calendar.
   */
  void selectCalendar();

  /**
   * Called when the user wants to create a new event on the selected date.
   */
  void createEvent();

  /**
   * Called when the user wants to edit events on the selected date.
   */
  void editEvent();

  /**
   * Handles a user clicking on an event in the GUI. The controller interprets the
   * selected event text, locates the corresponding event in the model, and opens
   * the event-editing dialog.
   *
   * @param selected the text representation of the event selected from the list
   */
  void onEventClicked(String selected);
}