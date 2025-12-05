package calendar.cli;

import java.util.regex.Matcher;
import java.util.regex.Pattern;


/**
 * Parses user input lines into Command objects that can execute on the model.
 */
public class CommandParser {

  private final CommandBuilder cb;

  /**
   * A CommandParser constructor which initializes the Command Builder.
   */
  public CommandParser() {
    this.cb = new CommandBuilder();
  }

  private static final Pattern CREATE_SINGLE =
      Pattern.compile(
          "^create event\\s+\"?(.*?)\"?\\s+from\\s+(\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2})"
              + "\\s+to\\s+(\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2})$",
          Pattern.CASE_INSENSITIVE);


  private static final Pattern CREATE_ALLDAY =
      Pattern.compile("^create event\\s+\"?(.*?)\"?\\s+on\\s+(\\d{4}-\\d{2}-\\d{2})$",
          Pattern.CASE_INSENSITIVE);

  private static final Pattern CREATE_ALLDAY_SERIES_FOR =
      Pattern.compile(
          "^create event\\s+\"?(.*?)\"?\\s+on\\s+(\\d{4}-\\d{2}-\\d{2})\\s+repeats"
              + "\\s+([MTWRFSU]+)\\s+for\\s+(\\d+)\\s+times$",
          Pattern.CASE_INSENSITIVE);

  private static final Pattern CREATE_ALLDAY_SERIES_UNTIL =
      Pattern.compile(
          "^create event\\s+\"?(.*?)\"?\\s+on\\s+(\\d{4}-\\d{2}-\\d{2})\\s+repeats"
              + "\\s+([MTWRFSU]+)\\s+until\\s+(\\d{4}-\\d{2}-\\d{2})$",
          Pattern.CASE_INSENSITIVE);

  private static final Pattern CREATE_SERIES_FOR =
      Pattern.compile(
          "^create event\\s+\"?(.*?)\"?\\s+from\\s+(\\S+)\\s+to\\s+(\\S+)\\s+repeats"
              + "\\s+([MTWRFSU]+)\\s+for\\s+(\\d+)\\s+times$",
          Pattern.CASE_INSENSITIVE);

  private static final Pattern CREATE_SERIES_UNTIL =
      Pattern.compile(
          "^create event\\s+\"?(.*?)\"?\\s+from\\s+(\\S+)\\s+to\\s+(\\S+)\\s+repeats"
              + "\\s+([MTWRFSU]+)\\s+until\\s+(\\d{4}-\\d{2}-\\d{2})$",
          Pattern.CASE_INSENSITIVE);

  // NEW: queries + status + export
  private static final Pattern PRINT_ON =
      Pattern.compile("^print\\s+events\\s+on\\s+(\\d{4}-\\d{2}-\\d{2})$",
          Pattern.CASE_INSENSITIVE);

  private static final Pattern PRINT_BETWEEN =
      Pattern.compile("^print\\s+events\\s+from\\s+(\\S+)\\s+to\\s+(\\S+)$",
          Pattern.CASE_INSENSITIVE);

  private static final Pattern STATUS_ON =
      Pattern.compile("^show\\s+status\\s+on\\s+(\\S+)$", Pattern.CASE_INSENSITIVE);

  private static final Pattern EXPORT_CAL =
      Pattern.compile("^export\\s+cal\\s+(.+\\.(csv|ics|ical))$", Pattern.CASE_INSENSITIVE);

  private static final Pattern EDIT_EVENT =
      Pattern.compile(
          "^edit\\s+event\\s+(subject|start|end|description|location|status)"
              + "\\s+\"(.*?)\"\\s+from\\s+(\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2})\\s+to"
              + "\\s+(\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2})\\s+with\\s+(.+)$",
          Pattern.CASE_INSENSITIVE);

  private static final Pattern EDIT_EVENTS =
      Pattern.compile(
          "^edit\\s+events\\s+(subject|start|end|description|location|status)"
              + "\\s+\"(.*?)\"\\s+from\\s+(\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2})\\s+with"
              + "\\s+\"?(.*?)\"?$",
          Pattern.CASE_INSENSITIVE);

  private static final Pattern EDIT_SERIES =
      Pattern.compile(
          "^edit\\s+series\\s+(subject|start|end|description|location|status)"
              + "\\s+\"(.*?)\"\\s+from\\s+(\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2})\\s+with\\s+(.+)$",
          Pattern.CASE_INSENSITIVE);

  private static final Pattern CREATE_CALENDAR =
      Pattern.compile("^create\\s+calendar\\s+--name\\s+(\\S+)\\s+--timezone\\s+(.+)$",
          Pattern.CASE_INSENSITIVE);

  private static final Pattern USE_CALENDAR =
      Pattern.compile("^use\\s+calendar\\s+--name\\s+(\\S+)$",
          Pattern.CASE_INSENSITIVE);

  private static final Pattern EDIT_CALENDAR =
      Pattern.compile(
          "^edit\\s+calendar\\s+--name\\s+(\\S+)\\s+--property\\s+(name|timezone)\\s+(.+)$",
          Pattern.CASE_INSENSITIVE);

  private static final Pattern COPY_EVENT =
      Pattern.compile(
          "^copy\\s+event\\s+\"?(.*?)\"?\\s+on\\s+(\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2})\\s+"
              + "--target\\s+(\\S+)\\s+to\\s+(\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2})$",
          Pattern.CASE_INSENSITIVE);

  private static final Pattern COPY_EVENTS_ON =
      Pattern.compile(
          "^copy\\s+events\\s+on\\s+(\\d{4}-\\d{2}-\\d{2})\\s+--target\\s+(\\S+)\\s+to\\s+"
              + "(\\d{4}-\\d{2}-\\d{2})$",
          Pattern.CASE_INSENSITIVE);

  private static final Pattern COPY_EVENTS_BETWEEN =
      Pattern.compile(
          "^copy\\s+events\\s+between\\s+(\\d{4}-\\d{2}-\\d{2})\\s+and\\s+(\\d{4}-\\d{2}-\\d"
              + "{2})\\s+--target\\s+(\\S+)\\s+to\\s+(\\d{4}-\\d{2}-\\d{2})$",
          Pattern.CASE_INSENSITIVE);


  /**
   * Parses a line of user input into an executable Command.
   *
   * @param line the raw user input string.
   * @return a Command representing the parsed operation
   */
  public Command parse(String line) {
    if (line == null) {
      throw new IllegalArgumentException("Command cannot be null");
    }
    String trimmed = line.trim();
    if (trimmed.isEmpty()) {
      throw new IllegalArgumentException("Empty command");
    }

    if (trimmed.equalsIgnoreCase("exit")) {
      return (model, out) -> {
      };
    }

    Matcher m;
    m = CREATE_SINGLE.matcher(trimmed);
    if (m.matches()) {
      return cb.buildCreateSingle(m.group(1), m.group(2), m.group(3));
    }
    m = CREATE_ALLDAY.matcher(trimmed);
    if (m.matches()) {
      return cb.buildCreateAllDay(m.group(1), m.group(2));
    }
    m = CREATE_SERIES_FOR.matcher(trimmed);
    if (m.matches()) {
      return cb.buildCreateSeriesFor(m.group(1), m.group(2), m.group(3), m.group(4), m.group(5));
    }
    m = CREATE_SERIES_UNTIL.matcher(trimmed);
    if (m.matches()) {
      return cb.buildCreateSeriesUntil(m.group(1), m.group(2), m.group(3), m.group(4), m.group(5));
    }
    m = CREATE_ALLDAY_SERIES_FOR.matcher(trimmed);
    if (m.matches()) {
      return cb.buildCreateAllDaySeriesFor(m.group(1), m.group(2), m.group(3), m.group(4));
    }

    m = CREATE_ALLDAY_SERIES_UNTIL.matcher(trimmed);
    if (m.matches()) {
      return cb.buildCreateAllDaySeriesUntil(m.group(1), m.group(2), m.group(3), m.group(4));
    }
    m = PRINT_ON.matcher(trimmed);
    if (m.matches()) {
      return cb.buildPrintOn(m.group(1));
    }
    m = PRINT_BETWEEN.matcher(trimmed);
    if (m.matches()) {
      return cb.buildPrintBetween(m.group(1), m.group(2));
    }
    m = STATUS_ON.matcher(trimmed);
    if (m.matches()) {
      return cb.buildStatusOn(m.group(1));
    }
    m = EXPORT_CAL.matcher(trimmed);
    if (m.matches()) {
      return cb.buildExportCal(m.group(1));
    }

    m = EDIT_EVENT.matcher(trimmed);
    if (m.matches()) {
      String property = m.group(1);
      String subject = m.group(2);
      String startStr = m.group(3);
      String endStr = m.group(4);
      String newValue = m.group(5);
      return cb.buildEditEvent(property, subject, startStr, endStr, newValue);
    }

    m = EDIT_EVENTS.matcher(trimmed);
    if (m.matches()) {
      String property = m.group(1);
      String subject = m.group(2);
      String startStr = m.group(3);
      String newValue = m.group(4);
      return cb.buildEditEvents(property, subject, startStr, newValue);
    }

    m = EDIT_SERIES.matcher(trimmed);
    if (m.matches()) {
      String property = m.group(1);
      String subject = m.group(2);
      String startStr = m.group(3);
      String newValue = m.group(4);
      return cb.buildEditSeries(property, subject, startStr, newValue);
    }


    m = CREATE_CALENDAR.matcher(trimmed);
    if (m.matches()) {
      String name = m.group(1);
      String timezone = m.group(2);
      return cb.buildCreateCalendar(name, timezone);
    }

    m = USE_CALENDAR.matcher(trimmed);
    if (m.matches()) {
      String name = m.group(1);
      return cb.buildUseCalendar(name);
    }

    m = EDIT_CALENDAR.matcher(trimmed);
    if (m.matches()) {
      String name = m.group(1);
      String prop = m.group(2);
      String newVal = m.group(3);
      return cb.buildEditCalendar(name, prop, newVal);
    }

    m = COPY_EVENT.matcher(trimmed);
    if (m.matches()) {
      return cb.buildCopyEvent(m.group(1), m.group(2), m.group(3), m.group(4));
    }
    m = COPY_EVENTS_ON.matcher(trimmed);
    if (m.matches()) {
      return cb.buildCopyEventsOn(m.group(1), m.group(2), m.group(3));
    }
    m = COPY_EVENTS_BETWEEN.matcher(trimmed);
    if (m.matches()) {
      return cb.buildCopyEventsBetween(m.group(1), m.group(2), m.group(3), m.group(4));
    }


    throw new IllegalArgumentException("Unknown or invalid command: " + trimmed);
  }
}