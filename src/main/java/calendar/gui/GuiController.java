package calendar.gui;

import calendar.cli.Command;
import calendar.cli.CommandBuilder;
import calendar.manager.CalendarManager;
import calendar.model.impl.Event;
import calendar.view.EventDetails;
import calendar.view.EventEditDetails;
import calendar.view.ViewInterface;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

/**
 * Controller for the GUI calendar application.
 */
public class GuiController implements Features {

  private final CalendarManager manager;
  private final ViewInterface view;
  private final CommandBuilder builder;
  private List<Event> eventsForSelectedDate;

  /**
   * Constructs the GUI controller, wiring together the model (CalendarManager)
   * and the view, and initializing the default calendar for first use.
   *
   * @param manager the calendar manager that stores and manages all calendars
   * @param view    the graphical view used to display and interact with the calendar
   */
  public GuiController(CalendarManager manager, ViewInterface view) {
    this.manager = manager;
    this.view = view;
    this.builder = new CommandBuilder();

    initializeDefaultCalendar();
    view.addFeatures(this);
  }

  private void initializeDefaultCalendar() {
    try {
      String defaultTz = ZoneId.systemDefault().toString();
      Command createCmd = builder.buildCreateCalendar("Default", defaultTz);

      ByteArrayOutputStream baos = new ByteArrayOutputStream();
      PrintStream ps = new PrintStream(baos);
      createCmd.execute(manager, ps);

      manager.selectCalendar("Default");
      view.setCurrentCalendar("Default", defaultTz);

    } catch (Exception ex) {
      view.showMessage("Failed to create default calendar: " + ex.getMessage());
    }
  }

  @Override
  public void onDateSelected(LocalDate date) {
    viewEventsOnSelectedDate();
  }

  @Override
  public void viewEventsOnSelectedDate() {
    try {
      LocalDate selected = view.getSelectedDate();
      eventsForSelectedDate = manager.getSelectedCalendar().eventsOn(selected);

      Command printCmd = builder.buildPrintOn(selected.toString());

      ByteArrayOutputStream baos = new ByteArrayOutputStream();
      PrintStream ps = new PrintStream(baos);
      printCmd.execute(manager, ps);
      ps.flush();

      view.setEventsDisplay(baos.toString());

    } catch (Exception ex) {
      view.setEventsDisplay("Error loading events: " + ex.getMessage());
    }
  }

  @Override
  public void createCalendar() {
    try {
      String calendarName = view.promptForCalendarName();
      if (calendarName == null) {
        return;
      }

      if (manager.getAllCalendarNames().contains(calendarName)) {
        view.showMessage("A calendar named '" + calendarName + "' already exists.");
        return;
      }

      String defaultTz = ZoneId.systemDefault().toString();
      String timezone = view.promptForTimezone(defaultTz);
      if (timezone == null) {
        return;
      }

      try {
        ZoneId.of(timezone);
      } catch (Exception e) {
        view.showMessage("Invalid timezone: " + timezone);
        return;
      }

      Command createCmd = builder.buildCreateCalendar(calendarName, timezone);

      ByteArrayOutputStream baos = new ByteArrayOutputStream();
      PrintStream ps = new PrintStream(baos);
      createCmd.execute(manager, ps);
      ps.flush();

      view.showMessage("Calendar '" + calendarName + "' created successfully!");

    } catch (Exception ex) {
      view.showMessage("Failed to create calendar: " + ex.getMessage());
    }
  }

  @Override
  public void selectCalendar() {
    try {
      Set<String> calendarNames = manager.getAllCalendarNames();

      if (calendarNames.isEmpty()) {
        view.showMessage("No calendars available.");
        return;
      }

      String[] calendarsArray = calendarNames.toArray(new String[0]);
      String selectedName = view.promptToSelectCalendar(calendarsArray);

      if (selectedName == null) {
        return;
      }

      Command selectCmd = builder.buildUseCalendar(selectedName);

      ByteArrayOutputStream baos = new ByteArrayOutputStream();
      PrintStream ps = new PrintStream(baos);
      selectCmd.execute(manager, ps);

      String timezone = manager.getSelectedCalendar().getTimezone();
      view.setCurrentCalendar(selectedName, timezone);

      viewEventsOnSelectedDate();
      view.showMessage("Switched to calendar: " + selectedName);

    } catch (Exception ex) {
      view.showMessage("Failed to select calendar: " + ex.getMessage());
    }
  }

  @Override
  public void createEvent() {
    try {
      LocalDate selectedDate = view.getSelectedDate();
      EventDetails details = view.promptForEventCreation(selectedDate);

      if (details == null) {
        return;
      }

      Command cmd;

      // Use the new "Full" methods that include description, location, and status
      String desc = details.description != null ? details.description : "";
      String loc = details.location != null ? details.location : "";
      String status = details.status != null ? details.status : "PUBLIC";

      if (!details.isRecurring) {
        if (details.isAllDay) {
          cmd = builder.buildCreateAllDayFull(
              details.subject,
              details.start.toLocalDate().toString(),
              desc, loc, status
          );
        } else {
          cmd = builder.buildCreateSingleFull(
              details.subject,
              details.start.toString(),
              details.end.toString(),
              desc, loc, status
          );
        }
      } else {
        if (details.isAllDay) {
          if (details.occurrences != null) {
            cmd = builder.buildCreateAllDaySeriesForFull(
                details.subject,
                details.start.toLocalDate().toString(),
                details.weekdays,
                details.occurrences.toString(),
                desc, loc, status
            );
          } else {
            cmd = builder.buildCreateAllDaySeriesUntilFull(
                details.subject,
                details.start.toLocalDate().toString(),
                details.weekdays,
                details.untilDate.toString(),
                desc, loc, status
            );
          }
        } else {
          if (details.occurrences != null) {
            cmd = builder.buildCreateSeriesForFull(
                details.subject,
                details.start.toString(),
                details.end.toString(),
                details.weekdays,
                details.occurrences.toString(),
                desc, loc, status
            );
          } else {
            cmd = builder.buildCreateSeriesUntilFull(
                details.subject,
                details.start.toString(),
                details.end.toString(),
                details.weekdays,
                details.untilDate.toString(),
                desc, loc, status
            );
          }
        }
      }

      ByteArrayOutputStream baos = new ByteArrayOutputStream();
      PrintStream ps = new PrintStream(baos);
      cmd.execute(manager, ps);
      ps.flush();

      viewEventsOnSelectedDate();

      String eventType = details.isRecurring ? "recurring event" : "event";
      view.showMessage("Successfully created " + eventType + ": " + details.subject);

    } catch (Exception ex) {
      view.showMessage("Failed to create event: " + ex.getMessage());
    }
  }

  @Override
  public void editEvent() {
    try {
      EventEditDetails details = view.promptForEventEdit();
      Command cmd;
      switch (details.scope) {
        case "INSTANCE":
          cmd = builder.buildEditEvent(
              details.property,
              details.subject,
              details.start.toString(),
              details.end != null ? details.end.toString() : details.start.toString(),
              details.newValue
          );
          break;

        case "FROM_HERE":
          cmd = builder.buildEditEvents(
              details.property,
              details.subject,
              details.start.toString(),
              details.newValue
          );
          break;

        case "WHOLE_SERIES":
          cmd = builder.buildEditSeries(
              details.property,
              details.subject,
              details.start.toString(),
              details.newValue
          );
          break;

        default:
          view.showMessage("Unknown edit scope: " + details.scope);
          return;
      }

      ByteArrayOutputStream baos = new ByteArrayOutputStream();
      PrintStream ps = new PrintStream(baos);
      cmd.execute(manager, ps);
      ps.flush();

      viewEventsOnSelectedDate();

      String scopeMsg;
      switch (details.scope) {
        case "INSTANCE":
          scopeMsg = "instance";
          break;
        case "FROM_HERE":
          scopeMsg = "this and future instances";
          break;
        case "WHOLE_SERIES":
          scopeMsg = "entire series";
          break;
        default:
          scopeMsg = "event";
      }

      view.showMessage("Successfully updated " + scopeMsg + " of: " + details.subject);

    } catch (Exception ex) {
      view.showMessage("Failed to edit event: " + ex.getMessage());
    }
  }

  @Override
  public void onEventClicked(String selectedText) {
    if (eventsForSelectedDate == null || eventsForSelectedDate.isEmpty()) {
      view.showMessage("No events available.");
      return;
    }

    Event selectedEvent = null;
    for (Event e : eventsForSelectedDate) {
      if (selectedText.contains(e.subject())) {
        selectedEvent = e;
        break;
      }
    }

    if (selectedEvent == null) {
      view.showMessage("Could not find the selected event.");
      return;
    }

    EventEditDetails editDetails = view.showEventEditDialog(selectedEvent);

    if (editDetails == null) {
      return;
    }

    try {
      Command cmd;

      switch (editDetails.scope) {
        case "INSTANCE":
          cmd = builder.buildEditEvent(
              editDetails.property,
              editDetails.subject,
              editDetails.start.toString(),
              editDetails.end != null ? editDetails.end.toString() : editDetails.start.toString(),
              editDetails.newValue
          );
          break;

        case "FROM_HERE":
          cmd = builder.buildEditEvents(
              editDetails.property,
              editDetails.subject,
              editDetails.start.toString(),
              editDetails.newValue
          );
          break;

        case "WHOLE_SERIES":
          cmd = builder.buildEditSeries(
              editDetails.property,
              editDetails.subject,
              editDetails.start.toString(),
              editDetails.newValue
          );
          break;

        default:
          view.showMessage("Unknown edit scope: " + editDetails.scope);
          return;
      }

      ByteArrayOutputStream baos = new ByteArrayOutputStream();
      PrintStream ps = new PrintStream(baos);
      cmd.execute(manager, ps);
      ps.flush();

      viewEventsOnSelectedDate();
      view.showMessage("Event updated successfully!");

    } catch (Exception ex) {
      view.showMessage("Failed to update event: " + ex.getMessage());
    }
  }
}