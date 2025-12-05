package calendar.view;

import calendar.gui.Features;
import calendar.model.impl.Event;
import java.time.LocalDate;

/**
 * Interface for the calendar application view.
 * Defines all the operations a controller can perform on the view.
 */
public interface ViewInterface {

  /**
   * Display a message to the user (success, error, info, etc.).
   *
   * @param message the message to show
   */
  void showMessage(String message);

  /**
   * Get the date currently selected in the calendar.
   *
   * @return the selected date
   */
  LocalDate getSelectedDate();

  /**
   * Update the display to show which calendar is currently active.
   *
   * @param name     the calendar name
   * @param timezone the calendar's timezone
   */
  void setCurrentCalendar(String name, String timezone);

  /**
   * Display events for the selected date.
   *
   * @param eventsText formatted text showing the events
   */
  void setEventsDisplay(String eventsText);

  /**
   * Update the selected date label.
   *
   * @param date the date to display
   */
  void updateSelectedDateLabel(LocalDate date);

  /**
   * Prompt the user to enter a calendar name.
   * Returns null if the user cancels.
   *
   * @return the calendar name, or null if cancelled
   */
  String promptForCalendarName();

  /**
   * Prompt the user to select a timezone from a list.
   * Returns null if the user cancels.
   *
   * @param defaultTimezone the default timezone to pre-select
   * @return the selected timezone string, or null if cancelled
   */
  String promptForTimezone(String defaultTimezone);

  /**
   * Prompt the user to select a calendar from a list.
   * Returns null if the user cancels.
   *
   * @param availableCalendars array of calendar names to choose from
   * @return the selected calendar name, or null if cancelled
   */
  String promptToSelectCalendar(String[] availableCalendars);

  /**
   * Show a dialog to create a new event.
   * Returns the event details, or null if cancelled.
   *
   * @param defaultDate the date to pre-fill in the form
   * @return EventDetails object with user input, or null if cancelled
   */
  EventDetails promptForEventCreation(LocalDate defaultDate);

  /**
   * Show a dialog to edit an existing event.
   * This is the old method signature - kept for backward compatibility.
   * Returns the edit details, or null if cancelled.
   *
   * @return EventEditDetails object with user input, or null if cancelled
   */
  EventEditDetails promptForEventEdit();

  /**
   * Show a view/edit dialog for a specific event.
   * Opens with fields in read-only mode, user can enable edit mode.
   *
   * @param event the event to view/edit
   * @return EventEditDetails with changes, or null if cancelled
   */
  EventEditDetails showEventEditDialog(Event event);

  /**
   * Register the Features (controller) with this view.
   * This wires up all the buttons and interactions.
   *
   * @param features the controller implementing Features interface
   */
  void addFeatures(Features features);

  /**
   * Make the window visible on screen.
   */
  void makeVisible();
}