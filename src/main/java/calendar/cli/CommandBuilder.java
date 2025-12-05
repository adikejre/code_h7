package calendar.cli;

import calendar.copy.CopyService;
import calendar.copy.CopyServiceImpl;
import calendar.model.CalendarModel;
import calendar.model.EditScope;
import calendar.model.EventSelector;
import calendar.model.EventSpec;
import calendar.model.PropertyChange;
import calendar.model.impl.Event;
import calendar.model.impl.EventId;
import calendar.model.impl.SeriesRule;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;


/**
 * Builds the commands and calls the implementation of the Calendar.
 */
public class CommandBuilder {

  private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
  private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

  /**
   * Build select calendar command.
   */
  public Command buildUseCalendar(String name) {
    return (manager, out) -> {
      try {
        manager.selectCalendar(name);
        out.println("[using calendar] " + name);
      } catch (Exception e) {
        out.println("Failed to use calendar: " + e.getMessage());
      }
    };
  }

  /**
   * Build calendar creation command.
   */
  public Command buildCreateCalendar(String name, String timezone) {
    return (manager, out) -> {
      try {
        String tz = timezone.trim();
        java.time.ZoneId.of(tz);
        manager.createCalendar(name, new calendar.model.impl.CalendarModelImpl(tz));
        out.println("[created calendar] " + name + " with timezone " + tz);
      } catch (Exception e) {
        out.println("Failed to create calendar: " + e.getMessage());
      }
    };
  }

  /**
   * Build calendar edit command.
   */
  public Command buildEditCalendar(String name, String property, String value) {
    return (manager, out) -> {
      try {
        if (property.equalsIgnoreCase("name")) {
          String newName = value.trim();
          manager.renameCalendar(name, newName);
          out.println("[calendar renamed] " + newName);
        } else if (property.equalsIgnoreCase("timezone")) {
          String tz = value.trim();
          java.time.ZoneId.of(tz);
          manager.getCalendar(name).setTimezone(tz);
          out.println("[timezone updated] " + tz);
        }
      } catch (Exception e) {
        out.println("Failed to edit calendar: " + e.getMessage());
      }
    };
  }

  /**
   * Builds a command to create a single non-all-day event.
   *
   * @param subject  the event subject or title.
   * @param startStr the start datetime string.
   * @param endStr   the end datetime string.
   * @return a Command that creates the event when executed
   */
  public Command buildCreateSingle(final String subject, final String startStr,
                                   final String endStr) {
    return (manager, out) -> {
      CalendarModel model = manager.getSelectedCalendar();
      LocalDateTime start = parseDateTime(startStr);
      LocalDateTime end = parseDateTime(endStr);
      EventSpec spec = new EventSpec(subject, start, end, "", "",
          EventSpec.Status.PUBLIC, false);
      EventId id = model.createSingle(spec);
      out.println("[created single] id=" + id);
    };
  }

  /**
   * Builds a command to create an all-day event on a given date.
   *
   * @param subject the event subject or title.
   * @param dateStr the date string.
   * @return a Command that creates the all-day event when executed.
   */
  public Command buildCreateAllDay(final String subject, final String dateStr) {
    return (manager, out) -> {
      CalendarModel model = manager.getSelectedCalendar();
      LocalDate date = parseDate(dateStr);
      LocalDateTime start = date.atTime(8, 0);
      LocalDateTime end = date.atTime(17, 0);
      EventSpec spec = new EventSpec(subject, start, end, "", "",
          EventSpec.Status.PUBLIC, true);
      EventId id = model.createSingle(spec);
      out.println("[created all-day] id=" + id);
    };
  }

  /**
   * Builds a command to create a recurring series of all-day events for a specified number
   * of occurrences.
   *
   * @param subject  the event subject or title
   * @param dateStr  the date string
   * @param weekdays a string of weekdays
   * @param ntimes   the number of times the event should recur
   * @return a Command that creates the all-day event series when executed
   */
  public Command buildCreateAllDaySeriesFor(final String subject, final String dateStr,
                                            final String weekdays, final String ntimes) {
    return (manager, out) -> {
      CalendarModel model = manager.getSelectedCalendar();
      LocalDate date = parseDate(dateStr);
      LocalDateTime start = date.atTime(8, 0);
      LocalDateTime end = date.atTime(17, 0);
      int n = Integer.parseInt(ntimes);
      Set<DayOfWeek> days = parseWeekdays(weekdays);
      SeriesRule rule = new SeriesRule(days, n, null, start.toLocalTime());
      EventSpec base = new EventSpec(subject, start, end, "", "",
          EventSpec.Status.PUBLIC, true);
      List<EventId> ids = model.createSeries(base, rule);
      out.println("[created all-day series " + ids.size() + " events]");
    };
  }

  /**
   * Builds a command to create a recurring series of all-day events that continues until a
   * given date.
   *
   * @param subject   the event subject or title
   * @param dateStr   the date string
   * @param weekdays  a string of weekdays
   * @param untilDate the end date for the series
   * @return a Command that creates the all-day event series when executed
   */
  public Command buildCreateAllDaySeriesUntil(final String subject, final String dateStr,
                                              final String weekdays,
                                              final String untilDate) {
    return (manager, out) -> {
      CalendarModel model = manager.getSelectedCalendar();
      LocalDate date = parseDate(dateStr);
      LocalDateTime start = date.atTime(8, 0);
      LocalDateTime end = date.atTime(17, 0);
      LocalDate until = parseDate(untilDate);
      Set<DayOfWeek> days = parseWeekdays(weekdays);
      SeriesRule rule = new SeriesRule(days, null, until, start.toLocalTime());
      EventSpec base = new EventSpec(subject, start, end, "", "",
          EventSpec.Status.PUBLIC, true);
      List<EventId> ids = model.createSeries(base, rule);
      out.println("[created all-day series " + ids.size() + " events]");
    };
  }

  /**
   * Builds a command to create a recurring series of events for a specified number of occurrences.
   *
   * @param subject  the event subject or title.
   * @param startStr the start datetime string.
   * @param endStr   the end datetime string.
   * @param weekdays a string of weekdays.
   * @param ntimes   the number of times the event should recur.
   * @return a Command that creates the event series when executed
   */
  public Command buildCreateSeriesFor(final String subject, final String startStr,
                                      final String endStr,
                                      final String weekdays, final String ntimes) {
    return (manager, out) -> {
      CalendarModel model = manager.getSelectedCalendar();
      LocalDateTime start = parseDateTime(startStr);
      LocalDateTime end = parseDateTime(endStr);
      int n = Integer.parseInt(ntimes);
      Set<DayOfWeek> days = parseWeekdays(weekdays);
      SeriesRule rule = new SeriesRule(days, n, null, start.toLocalTime());
      EventSpec base = new EventSpec(subject, start, end, "", "",
          EventSpec.Status.PUBLIC, false);
      List<EventId> ids = model.createSeries(base, rule);
      out.println("[created series " + ids.size() + " events]");
    };
  }

  /**
   * Builds a command to create a recurring series of events that continues until a given date.
   *
   * @param subject   the event subject or title
   * @param startStr  the start datetime string
   * @param endStr    the end datetime string
   * @param weekdays  a comma-separated list of weekdays
   * @param untilDate the end date for the series
   * @return a Command that creates the event series when executed
   */
  public Command buildCreateSeriesUntil(final String subject, final String startStr,
                                        final String endStr,
                                        final String weekdays, final String untilDate) {
    return (manager, out) -> {
      CalendarModel model = manager.getSelectedCalendar();
      LocalDateTime start = parseDateTime(startStr);
      LocalDateTime end = parseDateTime(endStr);
      LocalDate until = parseDate(untilDate);
      Set<DayOfWeek> days = parseWeekdays(weekdays);
      SeriesRule rule = new SeriesRule(days, null, until, start.toLocalTime());
      EventSpec base = new EventSpec(subject, start, end, "", "",
          EventSpec.Status.PUBLIC, false);
      List<EventId> ids = model.createSeries(base, rule);
      out.println("[created series " + ids.size() + " events]");
    };
  }

  /**
   * Builds Commands to print events on a specific date.
   *
   * @param dateStr Date string
   * @return returns a command object
   */
  public Command buildPrintOn(final String dateStr) {
    return (manager, out) -> {
      CalendarModel model = manager.getSelectedCalendar();
      LocalDate d = parseDate(dateStr);
      String tz = model.getTimezone();
      List<Event> list = model.eventsOn(d);
      if (list.isEmpty()) {
        out.println("No events on " + DATE_FMT.format(d) + " (" + tz + ")");
        return;
      }
      out.println("Events on " + DATE_FMT.format(d) + " (" + tz + "):");
      for (Event e : list) {
        String loc =
            (e.location().trim().isEmpty()) ? "" : (" @ " + e.location());
        out.println("->" + e.subject() + " "
            + TIME_FMT.format(e.start()) + "-" + TIME_FMT.format(e.end()) + loc);
      }
    };
  }

  /**
   * Builds Commands to print events on a between dates.
   *
   * @param startStr start date string
   * @param endStr   end date sting
   * @return returns a command object
   */
  public Command buildPrintBetween(final String startStr, final String endStr) {
    return (manager, out) -> {
      CalendarModel model = manager.getSelectedCalendar();
      String tz = model.getTimezone();
      LocalDateTime a = parseDateTime(startStr);
      LocalDateTime b = parseDateTime(endStr);
      List<Event> list = model.eventsBetween(a, b);
      if (list.isEmpty()) {
        out.println("No events between " + a + " and " + b + " (" + tz + ")");
        return;
      }
      out.println("Events (" + tz + "):");
      for (Event e : list) {
        String loc =
            (e.location().trim().isEmpty()) ? "" : (" @ " + e.location());
        out.println(e.subject()
            + " starting on " + DATE_FMT.format(e.start()) + " at " + TIME_FMT.format(e.start())
            + ", ending on " + DATE_FMT.format(e.end()) + " at " + TIME_FMT.format(e.end())
            + loc);
      }
    };
  }

  /**
   * Builds a command to check calendar status at a specific datetime.
   *
   * @param dateTimeStr the datetime string
   * @return a Command that checks if the calendar is busy or available
   */
  public Command buildStatusOn(final String dateTimeStr) {
    return (manager, out) -> {
      CalendarModel model = manager.getSelectedCalendar();
      LocalDateTime t = parseDateTime(dateTimeStr);
      boolean busy = model.isBusy(t);
      out.println(busy ? "busy" : "available");
    };
  }

  /**
   * Builds a command to export the calendar to a CSV file.
   *
   * @param filename the name or path of the output CSV file.
   * @return a Command that exports the calendar when executed.
   */
  public Command buildExportCal(final String filename) {
    return (manager, out) -> {
      try {
        var model = manager.getSelectedCalendar();
        Path path = Paths.get(filename).toAbsolutePath().normalize();
        String lower = filename.toLowerCase(Locale.ROOT);


        calendar.model.Exporter exporter;
        if (lower.endsWith(".csv")) {
          exporter = new calendar.export.CsvExporter();
        } else if (lower.endsWith(".ics") || lower.endsWith(".ical")) {
          exporter = new calendar.export.IcalExporter();
        } else {
          throw new IllegalArgumentException("Unsupported export format: " + filename);
        }
        model.export(exporter, path);
        out.println(path);
      } catch (Exception e) {
        out.println("Export failed: " + e.getMessage());
      }

    };
  }

  /**
   * Builds a command to edit a single event instance’s property.
   *
   * @param property    the property name to edit.
   * @param subject     the event subject
   * @param startStr    the event start datetime
   * @param endStr      the event end datetime
   * @param rawNewValue the new value
   * @return Command that applies the edit when executed
   */
  public Command buildEditEvent(final String property, final String subject,
                                final String startStr, final String endStr,
                                final String rawNewValue) {
    String val = stripQuotes(rawNewValue);
    if (val.isBlank()) {
      throw new IllegalArgumentException("rawNewValue must not be empty");
    }
    return (manager, out) -> {
      CalendarModel model = manager.getSelectedCalendar();
      try {
        LocalDateTime start = parseDateTime(startStr);
        LocalDateTime end = parseDateTime(endStr);
        EventSelector selector = new EventSelector(subject, start, end);
        PropertyChange change = parsePropertyChange(property, val);
        model.edit(selector, EditScope.INSTANCE, change);
      } catch (Exception e) {
        out.println("Edit failed: " + e.getMessage());
      }
    };
  }

  /**
   * Builds a command to edit all instances of an event starting at the specified time.
   *
   * @param property    the property name to edit
   * @param subject     the event subject
   * @param startStr    the start datetime string
   * @param rawNewValue the new value to apply
   * @return a Command that applies the edit when executed
   */
  public Command buildEditEvents(final String property, final String subject,
                                 final String startStr, final String rawNewValue) {
    String val = stripQuotes(rawNewValue);
    if (val.isBlank()) {
      throw new IllegalArgumentException("rawNewValue must not be empty");
    }
    return (manager, out) -> {
      CalendarModel model = manager.getSelectedCalendar();
      try {
        LocalDateTime start = parseDateTime(startStr);
        EventSelector selector = new EventSelector(subject, start, null);
        PropertyChange change = parsePropertyChange(property, val);
        model.edit(selector, EditScope.FROM_HERE, change);
        // no output on success
      } catch (Exception e) {
        out.println("Edit failed: " + e.getMessage());
      }
    };
  }

  /**
   * Builds a command to edit all instances of a series.
   *
   * @param property    the property name to edit
   * @param subject     the event subject
   * @param startStr    the start datetime string
   * @param rawNewValue the new value to apply
   * @return a Command that applies the edit when executed
   */
  public Command buildEditSeries(final String property, final String subject,
                                 final String startStr, final String rawNewValue) {
    String val = stripQuotes(rawNewValue);
    if (val.isBlank()) {
      throw new IllegalArgumentException("rawNewValue must not be empty");
    }
    return (manager, out) -> {
      CalendarModel model = manager.getSelectedCalendar();
      try {
        LocalDateTime start = parseDateTime(startStr);
        EventSelector selector = new EventSelector(subject, start, null);
        PropertyChange change = parsePropertyChange(property, val);
        model.edit(selector, EditScope.WHOLE_SERIES, change);
      } catch (Exception e) {
        out.println("Edit failed: " + e.getMessage());
      }
    };
  }

  /**
   * Removes surrounding quotes from a string, if present.
   *
   * @param s the input string
   * @return the unquoted and trimmed string
   */
  private static String stripQuotes(String s) {
    String t = s.trim();
    if (t.length() >= 2 && t.startsWith("\"") && t.endsWith("\"")) {
      return t.substring(1, t.length() - 1);
    }
    return t;
  }


  /**
   * Builds a command to copy a single event from the selected calendar to a target calendar.
   *
   * @param subject       the subject/title of the event to copy
   * @param srcStartStr   the start datetime string of the source event in ISO format
   * @param targetCalName the name of the target calendar to copy the event to
   * @param dstStartStr   the start datetime string for the copied event in the target calendar
   * @return a Command that performs the copy operation
   */
  public Command buildCopyEvent(String subject, String srcStartStr,
                                String targetCalName, String dstStartStr) {
    return (manager, out) -> {
      try {
        CopyService svc = new CopyServiceImpl();
        var src = manager.getSelectedCalendar();
        var dst = manager.getCalendar(targetCalName);
        var srcStart = parseDateTime(srcStartStr);
        var dstStart = parseDateTime(dstStartStr);
        svc.copyEvent(src, subject, srcStart, dst, dstStart);
        out.println(
            "[copied] \"" + subject + "\" to " + targetCalName + " at " + dstStart);
      } catch (Exception e) {
        out.println("Copy failed: " + e.getMessage());
      }
    };
  }

  /**
   * Builds a command to copy all events occurring on a specific date from the selected
   * calendar to a target calendar.
   *
   * @param srcDateStr    the date of the source in ISO format
   * @param dstDateStr    the date of dst calendar in ISO format (
   * @param targetCalName the name of the target calendar to copy events.
   * @return a Command that performs the operation
   */
  public Command buildCopyEventsOn(String srcDateStr,
                                   String targetCalName, String dstDateStr) {
    return (manager, out) -> {
      try {
        CopyService svc = new CopyServiceImpl();
        var src = manager.getSelectedCalendar();
        var dst = manager.getCalendar(targetCalName);
        var srcDate = parseDate(srcDateStr);
        var dstDate = parseDate(dstDateStr);
        svc.copyEventsOnDate(src, srcDate, dst, dstDate);
        out.println("[copied events on] " + srcDate + " → " + targetCalName + "@" + dstDate);
      } catch (Exception e) {
        out.println("Copy failed: " + e.getMessage());
      }
    };
  }

  /**
   * Builds a command to copy all events occurring within a date range from the selected
   * calendar to a target calendar.
   *
   * @param fromStr       the start date of the source range in ISO format
   * @param toStr         the end date of the source range in ISO format
   * @param targetCalName the name of the target calendar to copy events to
   * @param dstStartStr   the destination start date
   * @return a Command that performs the operation
   */
  public Command buildCopyEventsBetween(String fromStr, String toStr,
                                        String targetCalName, String dstStartStr) {
    return (manager, out) -> {
      try {
        CopyService svc = new CopyServiceImpl();
        var src = manager.getSelectedCalendar();
        var dst = manager.getCalendar(targetCalName);
        var fromDate = parseDate(fromStr);
        var toDate = parseDate(toStr);
        var dstStartDate = parseDate(dstStartStr);
        svc.copyEventsBetween(src, fromDate, toDate, dst, dstStartDate);
        out.println("[copied events between] " + fromDate + ".." + toDate
            + " → " + targetCalName + "@" + dstStartDate);
      } catch (Exception e) {
        out.println("Copy failed: " + e.getMessage());
      }
    };
  }

  /**
   * Parses a date  string.
   *
   * @param s the string to parse
   * @return the parsed LocalDateTime
   */
  private static LocalDate parseDate(String s) {
    try {
      return LocalDate.parse(s);
    } catch (DateTimeParseException e) {
      throw new IllegalArgumentException("Invalid date: " + s);
    }
  }

  /**
   * Parses a date-time string.
   *
   * @param s the string to parse
   * @return the parsed LocalDateTime
   */
  private static LocalDateTime parseDateTime(String s) {
    try {
      return LocalDateTime.parse(s);
    } catch (DateTimeParseException e) {
      throw new IllegalArgumentException("Invalid date-time: " + s);
    }
  }


  /**
   * Converts weekday abbreviations (MTWRF) into a Set of DayOfWeek.
   *
   * @param s string of weekday initials
   * @return set of corresponding days
   */
  private static Set<DayOfWeek> parseWeekdays(String s) {
    Set<DayOfWeek> set = new LinkedHashSet<>();
    char[] arr = s.toUpperCase().toCharArray();
    for (char c : arr) {
      switch (c) {
        case 'M':
          set.add(DayOfWeek.MONDAY);
          break;
        case 'T':
          set.add(DayOfWeek.TUESDAY);
          break;
        case 'W':
          set.add(DayOfWeek.WEDNESDAY);
          break;
        case 'R':
          set.add(DayOfWeek.THURSDAY);
          break;
        case 'F':
          set.add(DayOfWeek.FRIDAY);
          break;
        case 'S':
          set.add(DayOfWeek.SATURDAY);
          break;
        default:
          set.add(DayOfWeek.SUNDAY);
          break;
      }
    }
    return set;
  }

  /**
   * Parses a property name and new value into a PropertyChange instance.
   *
   * @param property the name of the property to change
   * @param val      the new value as a string
   * @return a PropertyChange representing the requested edit
   */
  private static PropertyChange parsePropertyChange(String property, String val) {
    String prop = property.trim().toLowerCase(Locale.ROOT);
    switch (prop) {
      case "description":
        return PropertyChange.description(val);
      case "location":
        return PropertyChange.location(val);
      case "status":
        return PropertyChange.status(val);
      case "start":
        return PropertyChange.start(parseDateTime(val));
      case "end":
        return PropertyChange.end(parseDateTime(val));
      default:
        return PropertyChange.subject(val);
    }
  }

  /**
   * Builds a command to create a single non-all-day event with full details.
   */
  public Command buildCreateSingleFull(final String subject, final String startStr,
                                       final String endStr, final String description,
                                       final String location, final String status) {
    return (manager, out) -> {
      CalendarModel model = manager.getSelectedCalendar();
      LocalDateTime start = parseDateTime(startStr);
      LocalDateTime end = parseDateTime(endStr);
      EventSpec.Status statusEnum = status.equalsIgnoreCase("PRIVATE")
          ? EventSpec.Status.PRIVATE : EventSpec.Status.PUBLIC;
      EventSpec spec = new EventSpec(subject, start, end, description, location,
          statusEnum, false);
      EventId id = model.createSingle(spec);
      out.println("[created single] id=" + id);
    };
  }

  /**
   * Builds a command to create an all-day event with full details.
   */
  public Command buildCreateAllDayFull(final String subject, final String dateStr,
                                       final String description, final String location,
                                       final String status) {
    return (manager, out) -> {
      CalendarModel model = manager.getSelectedCalendar();
      LocalDate date = parseDate(dateStr);
      LocalDateTime start = date.atTime(8, 0);
      LocalDateTime end = date.atTime(17, 0);
      EventSpec.Status statusEnum = status.equalsIgnoreCase("PRIVATE")
          ? EventSpec.Status.PRIVATE : EventSpec.Status.PUBLIC;
      EventSpec spec = new EventSpec(subject, start, end, description, location,
          statusEnum, true);
      EventId id = model.createSingle(spec);
      out.println("[created all-day] id=" + id);
    };
  }

  /**
   * Builds a command to create a recurring series with full details (for N times).
   */
  public Command buildCreateSeriesForFull(final String subject, final String startStr,
                                          final String endStr, final String weekdays,
                                          final String ntimes, final String description,
                                          final String location, final String status) {
    return (manager, out) -> {
      CalendarModel model = manager.getSelectedCalendar();
      LocalDateTime start = parseDateTime(startStr);
      LocalDateTime end = parseDateTime(endStr);
      int n = Integer.parseInt(ntimes);
      Set<DayOfWeek> days = parseWeekdays(weekdays);
      SeriesRule rule = new SeriesRule(days, n, null, start.toLocalTime());
      EventSpec.Status statusEnum = status.equalsIgnoreCase("PRIVATE")
          ? EventSpec.Status.PRIVATE : EventSpec.Status.PUBLIC;
      EventSpec base = new EventSpec(subject, start, end, description, location,
          statusEnum, false);
      List<EventId> ids = model.createSeries(base, rule);
      out.println("[created series " + ids.size() + " events]");
    };
  }

  /**
   * Builds a command to create a recurring series with full details (until date).
   */
  public Command buildCreateSeriesUntilFull(final String subject, final String startStr,
                                            final String endStr, final String weekdays,
                                            final String untilDate, final String description,
                                            final String location, final String status) {
    return (manager, out) -> {
      CalendarModel model = manager.getSelectedCalendar();
      LocalDateTime start = parseDateTime(startStr);
      LocalDateTime end = parseDateTime(endStr);
      LocalDate until = parseDate(untilDate);
      Set<DayOfWeek> days = parseWeekdays(weekdays);
      SeriesRule rule = new SeriesRule(days, null, until, start.toLocalTime());
      EventSpec.Status statusEnum = status.equalsIgnoreCase("PRIVATE")
          ? EventSpec.Status.PRIVATE : EventSpec.Status.PUBLIC;
      EventSpec base = new EventSpec(subject, start, end, description, location,
          statusEnum, false);
      List<EventId> ids = model.createSeries(base, rule);
      out.println("[created series " + ids.size() + " events]");
    };
  }

  /**
   * Builds a command to create an all-day recurring event series for a fixed number
   * of occurrences, including full event details (description, location, status).
   *
   * @param subject     the title of the event
   * @param dateStr     the start date of the first occurrence (yyyy-MM-dd)
   * @param weekdays    the weekday pattern (e.g., "MWF")
   * @param ntimes      the total number of occurrences
   * @param description the event description text
   * @param location    the event location
   * @param status      the event visibility status ("PUBLIC" or "PRIVATE")
   * @return a Command that creates the series when executed
   */
  public Command buildCreateAllDaySeriesForFull(final String subject, final String dateStr,
                                                final String weekdays, final String ntimes,
                                                final String description, final String location,
                                                final String status) {
    return (manager, out) -> {
      CalendarModel model = manager.getSelectedCalendar();
      LocalDate date = parseDate(dateStr);
      LocalDateTime start = date.atTime(8, 0);
      LocalDateTime end = date.atTime(17, 0);
      int n = Integer.parseInt(ntimes);
      Set<DayOfWeek> days = parseWeekdays(weekdays);
      SeriesRule rule = new SeriesRule(days, n, null, start.toLocalTime());
      EventSpec.Status statusEnum = status.equalsIgnoreCase("PRIVATE")
          ? EventSpec.Status.PRIVATE : EventSpec.Status.PUBLIC;
      EventSpec base = new EventSpec(subject, start, end, description, location,
          statusEnum, true);
      List<EventId> ids = model.createSeries(base, rule);
      out.println("[created all-day series " + ids.size() + " events]");
    };
  }

  /**
   * Builds a command to create an all-day recurring event series that repeats
   * until a specified end date, including full event details (description,
   * location, status).
   *
   * @param subject     the title of the event
   * @param dateStr     the start date of the first occurrence (yyyy-MM-dd)
   * @param weekdays    the weekday pattern (e.g., "TR")
   * @param untilDate   the date the series should stop repeating (yyyy-MM-dd)
   * @param description the event description text
   * @param location    the event location
   * @param status      the event visibility status ("PUBLIC" or "PRIVATE")
   * @return a Command that creates the series when executed
   */
  public Command buildCreateAllDaySeriesUntilFull(final String subject, final String dateStr,
                                                  final String weekdays, final String untilDate,
                                                  final String description, final String location,
                                                  final String status) {
    return (manager, out) -> {
      CalendarModel model = manager.getSelectedCalendar();
      LocalDate date = parseDate(dateStr);
      LocalDateTime start = date.atTime(8, 0);
      LocalDateTime end = date.atTime(17, 0);
      LocalDate until = parseDate(untilDate);
      Set<DayOfWeek> days = parseWeekdays(weekdays);
      SeriesRule rule = new SeriesRule(days, null, until, start.toLocalTime());
      EventSpec.Status statusEnum = status.equalsIgnoreCase("PRIVATE")
          ? EventSpec.Status.PRIVATE : EventSpec.Status.PUBLIC;
      EventSpec base = new EventSpec(subject, start, end, description, location,
          statusEnum, true);
      List<EventId> ids = model.createSeries(base, rule);
      out.println("[created all-day series " + ids.size() + " events]");
    };
  }
}