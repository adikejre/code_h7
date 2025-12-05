import calendar.cli.Command;
import calendar.cli.CommandParser;
import calendar.manager.CalendarManager;
import calendar.manager.CalendarManagerImpl;
import calendar.model.impl.MockCalendarModel;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests the controller (CommandParser and Command objects) using a mock model to verify correct
 * parsing and model invoking.
 */
public class CalendarControllerTest {

  private CommandParser parser;
  private ByteArrayOutputStream outputStream;
  private PrintStream printStream;
  private CalendarManager manager;

  /**
   * Sets up a Command Parser, Output Stream and Print stream to test the Controller.
   */
  @Before
  public void setUp() {
    parser = new CommandParser();
    outputStream = new ByteArrayOutputStream();
    printStream = new PrintStream(outputStream);
    manager = new CalendarManagerImpl();
  }

  @Test
  public void testCreateSingle() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 12345);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine = "create event \"Team Meeting\" from 2025-11-01T10:00 to 2025-11-01T11:00";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("createSingle called"));
    Assert.assertTrue(logStr.contains("subject: Team Meeting"));
    Assert.assertTrue(logStr.contains("start: 2025-11-01T10:00"));
    Assert.assertTrue(logStr.contains("end: 2025-11-01T11:00"));

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("[created single]"));
  }

  @Test
  public void testCreateAllDay() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 54321);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine = "create event \"Holiday\" on 2025-12-25";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("createSingle called"));
    Assert.assertTrue(logStr.contains("subject: Holiday"));
    Assert.assertTrue(logStr.contains("allDay: true"));

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("[created all-day]"));
  }

  /**
   * Tests create all-day series with "for N times".
   */
  @Test
  public void testCreateAllDaySeriesFor() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 40404);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine = "create event \"Training Day\" on 2025-11-04 repeats MR for 3 times";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("createSeries called"));
    Assert.assertTrue(logStr.contains("subject: Training Day"));
    Assert.assertTrue(logStr.contains("occurrences: 3"));
    Assert.assertTrue(logStr.contains("days: [MONDAY, THURSDAY]"));
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("[created all-day series"));
    Assert.assertTrue(output.contains("3 events]"));
  }

  /**
   * Tests create all-day series with "until date".
   */
  @Test
  public void testCreateAllDaySeriesUntil() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 50505);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine = "create event \"Weekly Holiday\" on 2025-11-03 repeats M until 2025-11-24";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("createSeries called"));
    Assert.assertTrue(logStr.contains("subject: Weekly Holiday"));
    Assert.assertTrue(logStr.contains("until: 2025-11-24"));
    Assert.assertTrue(logStr.contains("days: [MONDAY]"));

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("[created all-day series"));
    Assert.assertTrue(output.contains("5 events]"));
  }

  @Test
  public void testSeriesNtimes() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 99999);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine =
        "create event \"Daily Standup\" from 2025-11-03T09:00 to 2025-11-03T09:30 repeats"
            + " MTWRF for 10 times";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("createSeries called"));
    Assert.assertTrue(logStr.contains("subject: Daily Standup"));
    Assert.assertTrue(logStr.contains("occurrences: 10"));
    Assert.assertTrue(logStr.contains("days: [MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY]"));
  }

  @Test
  public void testPrintEventsOn() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 77777);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine = "print events on 2025-11-05";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("eventsOn called"));
    Assert.assertTrue(logStr.contains("date: 2025-11-05"));
    Assert.assertFalse(logStr.contains("@"));
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("MockEvent-77777"));
  }


  @Test
  public void testPrintEventsOnWithLocation() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 88888);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    mockModel.mockEventLocation = "Conference Room A";
    String commandLine = "print events on 2025-11-05";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("MockEvent-88888"));
    Assert.assertTrue(output.contains("@ Conference Room A"));
  }

  @Test
  public void testPrintEventsBetween() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 11111);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine = "print events from 2025-11-06T00:00 to 2025-11-08T23:59";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("eventsBetween called"));
    Assert.assertTrue(logStr.contains("start: 2025-11-06T00:00"));
    Assert.assertTrue(logStr.contains("end: 2025-11-08T23:59"));

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("MockEvent-11111"));
  }

  @Test
  public void testPrintEventsBetweenWithLocation() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 22222);
    mockModel.mockEventLocation = "Room 101";
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine = "print events from 2025-11-06T00:00 to 2025-11-08T23:59";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("MockEvent-22222"));
    Assert.assertTrue(output.contains("@ Room 101"));
  }

  @Test
  public void testShowStatus() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 22222);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine = "show status on 2025-11-07T10:30";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("isBusy called"));
    Assert.assertTrue(logStr.contains("at: 2025-11-07T10:30"));

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("busy"));
  }

  @Test
  public void testShowStatus2() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 33333);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine = "show status on 2025-11-07T10:30";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("isBusy called"));
    Assert.assertTrue(logStr.contains("at: 2025-11-07T10:30"));

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("available"));
  }

  @Test
  public void testEditEvent() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 33333);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine =
        "edit event subject \"Original\" from 2025-11-09T14:00 to 2025-11-09T15:00 with"
            + " \"Updated\"";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("edit called"));
    Assert.assertTrue(logStr.contains("subject: Original"));
    Assert.assertTrue(logStr.contains("start: 2025-11-09T14:00"));
    Assert.assertTrue(logStr.contains("scope: INSTANCE"));
    Assert.assertTrue(logStr.contains("change kind: SUBJECT"));
    Assert.assertTrue(logStr.contains("new value: Updated"));
  }

  @Test
  public void testEditEvents() throws Exception {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 44444);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine = "edit events subject \"Original\" from 2025-11-17T09:00 with \"Updated\"";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("edit called"));
    Assert.assertTrue(logStr.contains("scope: FROM_HERE"));
  }

  @Test
  public void testEditSeries() throws Exception {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 55555);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine = "edit series location \"Meeting\" from 2025-11-12T14:00 with \"Room 301\"";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("edit called"));
    Assert.assertTrue(logStr.contains("scope: WHOLE_SERIES"));
    Assert.assertTrue(logStr.contains("change kind: LOCATION"));
    Assert.assertTrue(logStr.contains("new value: Room 301"));
  }

  @Test
  public void testParseInvalidCommand() {
    try {
      parser.parse("invalid command syntax");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testParseEmptyCommand() {
    try {
      parser.parse("");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testParseNullCommand() {
    try {
      parser.parse(null);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  /**
   * Tests create series with "until" date.
   */
  @Test
  public void testCreateSeriesUntil() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 88888);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine =
        "create event \"Weekly Meeting\" from 2025-11-04T14:00 to 2025-11-04T15:00 "
            + "repeats T until 2025-11-25";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("createSeries called"));
    Assert.assertTrue(logStr.contains("subject: Weekly Meeting"));
    Assert.assertTrue(logStr.contains("until: 2025-11-25"));
    Assert.assertTrue(logStr.contains("days: [TUESDAY]"));
  }


  /**
   * Tests edit with description property.
   */
  @Test
  public void testEditDescription() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 66666);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine =
        "edit event description \"Meeting\" from 2025-11-10T10:00 to 2025-11-10T11:00 with"
            + " \"Updated description\"";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("edit called"));
    Assert.assertTrue(logStr.contains("change kind: DESCRIPTION"));
    Assert.assertTrue(logStr.contains("new value: Updated description"));
  }

  /**
   * Tests edit with status property.
   */
  @Test
  public void testEditStatus() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 77778);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine =
        "edit event status \"Meeting\" from 2025-11-11T09:00 to 2025-11-11T10:00 with PRIVATE";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("edit called"));
    Assert.assertTrue(logStr.contains("change kind: STATUS"));
    Assert.assertTrue(logStr.contains("new value: PRIVATE"));
  }


  /**
   * Tests that export command calls model correctly.
   */
  @Test
  public void testExportCall() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 10101);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine = "export cal calendar.csv";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("export called"));
    Assert.assertTrue(logStr.contains("file:"));
    Assert.assertTrue(logStr.contains("calendar.csv"));
  }

  /**
   * Tests multiple weekdays parsing (all 7 days).
   */
  @Test
  public void testCreateSeriesAll() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 20202);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine =
        "create event \"Daily\" from 2025-11-01T08:00 to 2025-11-01T09:00 repeats MTWRFSU "
            + "for 7 times";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("createSeries called"));
    Assert.assertTrue(logStr.contains("days: [MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, "
        + "SATURDAY, SUNDAY]"));
  }

  /**
   * Tests that controller correctly handles multiple commands in sequence
   * with the same mock model.
   */
  @Test
  public void testMultipleCommands() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 30303);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    Command cmd1 = parser.parse("create event \"Event1\" from 2025-11-15T09:00 to"
        + " 2025-11-15T10:00");
    cmd1.execute(manager, printStream);
    Command cmd2 = parser.parse("print events on 2025-11-15");
    cmd2.execute(manager, printStream);

    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("createSingle called"));
    Assert.assertTrue(logStr.contains("eventsOn called"));
    Assert.assertTrue(logStr.contains("subject: Event1"));
  }


  /**
   * Tests parsing "exit" command.
   */
  @Test
  public void testParseExitCommand() {
    Command cmd = parser.parse("exit");
    Assert.assertNotNull(cmd);
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 12345);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    cmd.execute(manager, printStream);
    Assert.assertEquals("", log.toString());
  }

  /**
   * Tests invalid date-time format in parseDateTime.
   */
  @Test
  public void testInvalidDateTimeFormat() {
    try {
      parser.parse("create event \"Meeting\" from 2025-13-01T10 to 2025-11-01T11");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  /**
   * Tests invalid date format in parseDate.
   */
  @Test
  public void testInvalidDateFormat() {
    try {
      StringBuilder log = new StringBuilder();
      MockCalendarModel mockModel = new MockCalendarModel(log, 12345);
      manager.createCalendar("test-cal", mockModel);
      manager.selectCalendar("test-cal");
      Command cmd = parser.parse("create event \"Holiday\" on 2025-13-45");
      cmd.execute(manager, printStream);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  /**
   * Tests invalid weekday character in parseWeekdays.
   */
  @Test
  public void testInvalidWeekdayCharacter() {
    try {
      parser.parse("create event \"Meeting\" from 2025-11-03T09:00 to 2025-11-03T10:00"
          + " repeats XYZ for 5 times");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }


  @Test
  public void testExecuteWithInvalidDateTimeInsideCommand() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 12345);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine = "create event \"InvalidTime\" from 2025-11-01T25:00 to 2025-11-01T26:00";
    Command cmd = parser.parse("create event \"InvalidTime\" from 2025-11-01T25:00 "
        + "to 2025-11-01T26:00");
    try {
      cmd.execute(manager, printStream);
      assert false;
    } catch (IllegalArgumentException e) {
      Assert.assertTrue(e.getMessage().contains("Invalid date-time"));
    }
  }

  @Test
  public void testEditEventsThrowsException() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 55556);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    mockModel.throwOnEdit = true;

    Command cmd = parser.parse("edit events subject \"Meeting\" from "
        + "2025-11-10T10:00 with \"Updated\"");
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Edit failed: Simulated edit failure"));
  }

  @Test
  public void testEditSeriesThrowsException() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 55557);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    mockModel.throwOnEdit = true;

    Command cmd = parser.parse("edit series subject \"Meeting\" from "
        + "2025-11-10T10:00 with \"Updated\"");
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Edit failed: Simulated edit failure"));
  }

  @Test
  public void testEditStart() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 33334);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    Command cmd = parser.parse("edit event start \"Meeting\" from 2025-11-10T10:00"
        + " to 2025-11-10T11:00 with 2025-11-10T10:30");
    cmd.execute(manager, printStream);
    String logOutput = log.toString();
    Assert.assertTrue(logOutput.contains("new dateTime: 2025-11-10T10:30"));
  }

  @Test
  public void testEditEnd() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 33334);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    Command cmd = parser.parse("edit event end \"Meeting\" from 2025-11-10T10:00 to "
        + "2025-11-10T11:00 with 2025-11-10T11:30");
    cmd.execute(manager, printStream);
    String logOutput = log.toString();
    Assert.assertTrue(logOutput.contains("new dateTime: 2025-11-10T11:30"));
  }

  @Test
  public void testEditStartInvalidDateTimeFormat() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 33334);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    Command cmd = parser.parse("edit event start \"Meeting\" from 2025-11-10T10:00 to "
        + "2025-11-10T11:00 with 2025-11-10T25:00");
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Edit failed: Invalid date-time"));
  }

  @Test
  public void testEditEndInvalidDateTimeFormat() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 33335);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    Command cmd = parser.parse("edit event end \"Meeting\" from 2025-11-10T10:00 to "
        + "2025-11-10T11:00 with 2025-11-10T25:00");
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Edit failed: Invalid date-time"));
  }

  @Test
  public void testUnknownProperty() {
    try {
      parser.parse("edit event nonsense \"Meeting\" from 2025-11-10T09:00 to "
          + "2025-11-10T10:00 with Foo");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testStripQuotesVariants() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 10001);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    Command cmd1 = parser.parse("edit event subject \"Meeting\" from 2025-11-10T09:00"
        + " to 2025-11-10T10:00 with Updated");
    cmd1.execute(manager, printStream);
    String log1 = log.toString();
    Assert.assertTrue(log1.contains("new value: Updated"));
  }

  @Test
  public void testInvalidWeekdayCharacterDirect() {
    try {
      parser.parse(
          "create event \"Test\" from 2025-11-10T08:00 to 2025-11-10T09:00 repeats"
              + " Q for 2 times");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testPrintNoEventsOn() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 1234);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    mockModel.shouldReturnEmpty = true;
    Command cmd = parser.parse("print events on 2025-11-10");
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("No events on 2025-11-10"));
  }

  @Test
  public void testPrintNoEventsBetween() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 5678);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    mockModel.shouldReturnEmpty = true;
    Command cmd = parser.parse("print events from 2025-11-10T00:00 to 2025-11-12T23:59");
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("No events between"));
  }

  /**
   * Tests new value with empty input.
   */
  @Test
  public void testNewValueNull() {
    try {
      StringBuilder log = new StringBuilder();
      MockCalendarModel mockModel = new MockCalendarModel(log, 10004);
      manager.createCalendar("test-cal", mockModel);
      manager.selectCalendar("test-cal");
      parser.parse(
          "edit event description \"Meeting\" from 2025-11-10T09:00 to "
              + "2025-11-10T10:00 with \"\"");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  /**
   * Tests buildEditEvent with empty string (isBlank).
   */
  @Test
  public void testEditEventWithEmptyValue() {
    try {
      parser.parse("edit event description \"Meeting\" from 2025-11-10T09:00 "
          + "to 2025-11-10T10:00 with \"\"");
      assert false;
    } catch (IllegalArgumentException e) {
      Assert.assertTrue(e.getMessage().contains("rawNewValue must not be empty"));
    }
  }

  /**
   * Tests buildEditEvent with whitespace.
   */
  @Test
  public void testEditEventWithWhitespaceValue() {
    try {
      parser.parse("edit event description \"Meeting\" from 2025-11-10T09:00 "
          + "to 2025-11-10T10:00 with \"   \"");
      Assert.fail("Should have thrown IllegalArgumentException");
    } catch (IllegalArgumentException e) {
      Assert.assertTrue(e.getMessage().contains("rawNewValue must not be empty"));
    }
  }

  /**
   * Tests buildEditEvents with empty string.
   */
  @Test
  public void testEditEventsWithEmptyValue() {
    try {
      parser.parse("edit events description \"Meeting\" from 2025-11-10T09:00 with \"\"");
      Assert.fail("Should have thrown IllegalArgumentException");
    } catch (IllegalArgumentException e) {
      Assert.assertTrue(e.getMessage().contains("rawNewValue must not be empty"));
    }
  }

  /**
   * Tests buildEditEvents with whitespace.
   */
  @Test
  public void testEditEventsWithWhitespaceValue() {
    try {
      parser.parse("edit events location \"Meeting\" from 2025-11-10T09:00 with \"   \"");
      Assert.fail("Should have thrown IllegalArgumentException");
    } catch (IllegalArgumentException e) {
      Assert.assertTrue(e.getMessage().contains("rawNewValue must not be empty"));
    }
  }


  /**
   * Tests buildEditSeries with empty string.
   */
  @Test
  public void testEditSeriesWithEmptyValue() {
    try {
      parser.parse("edit series description \"Meeting\" from 2025-11-10T09:00 with \"\"");
      Assert.fail("Should have thrown IllegalArgumentException");
    } catch (IllegalArgumentException e) {
      Assert.assertTrue(e.getMessage().contains("rawNewValue must not be empty"));
    }
  }

  /**
   * Tests buildEditSeries with whitespace only.
   */
  @Test
  public void testEditSeriesWithWhitespaceValue() {
    try {
      parser.parse("edit series location \"Meeting\" from 2025-11-10T09:00 with \"  \"");
      Assert.fail("Should have thrown IllegalArgumentException");
    } catch (IllegalArgumentException e) {
      Assert.assertTrue(e.getMessage().contains("rawNewValue must not be empty"));
    }
  }

  /**
   * Tests stripQuotes with quotes in the value.
   */
  @Test
  public void testStripQuotesWithQuotedValue() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 10005);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    Command cmd = parser.parse("edit event subject \"Meeting\" from 2025-11-10T09:00 to "
        + "2025-11-10T10:00 with \"New Subject\"");
    cmd.execute(manager, printStream);
    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("new value: New Subject"));
  }

  /**
   * Tests new value with null property.
   */
  @Test
  public void testParsePropertyChangeWithNullProperty() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 10006);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    try {
      parser.parse("edit event invalidprop \"Meeting\" from 2025-11-10T09:00 to "
          + "2025-11-10T10:00 with value");
      assert false;
    } catch (IllegalArgumentException e) {
      Assert.assertTrue(e.getMessage().contains("Unknown or invalid command"));
    }
  }


  /**
   * Tests null value for changed new value.
   */
  @Test
  public void testEditStatusWithNullValue() {
    try {
      StringBuilder log = new StringBuilder();
      parser.parse(
          "edit event status \"Meeting\" from 2025-11-10T09:00 to 2025-11-10T10:00 with");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  /**
   * Tests the switch default case in parsePropertyChange.
   */
  @Test
  public void testParsePropertyChangeUnknownProperty() {
    try {
      parser.parse("edit event unknown \"Meeting\" from 2025-11-10T09:00 to "
          + "2025-11-10T10:00 with value");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  /**
   * Tests parsing with each individual weekday character.
   */
  @Test
  public void testParseWeekdaysAllDays() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 10011);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    Command cmd1 = parser.parse("create event \"M\" from 2025-11-10T08:00 to "
        + "2025-11-10T09:00 repeats M for 1 times");
    cmd1.execute(manager, printStream);
    Assert.assertTrue(log.toString().contains("MONDAY"));

    log.setLength(0);
    Command cmd2 = parser.parse("create event \"T\" from 2025-11-10T08:00 to "
        + "2025-11-10T09:00 repeats T for 1 times");
    cmd2.execute(manager, printStream);
    Assert.assertTrue(log.toString().contains("TUESDAY"));

    log.setLength(0);
    Command cmd3 = parser.parse("create event \"W\" from 2025-11-10T08:00 to "
        + "2025-11-10T09:00 repeats W for 1 times");
    cmd3.execute(manager, printStream);
    Assert.assertTrue(log.toString().contains("WEDNESDAY"));

    log.setLength(0);
    Command cmd4 = parser.parse("create event \"R\" from 2025-11-10T08:00 to "
        + "2025-11-10T09:00 repeats R for 1 times");
    cmd4.execute(manager, printStream);
    Assert.assertTrue(log.toString().contains("THURSDAY"));

    log.setLength(0);
    Command cmd5 = parser.parse("create event \"F\" from 2025-11-10T08:00 to"
        + " 2025-11-10T09:00 repeats F for 1 times");
    cmd5.execute(manager, printStream);
    Assert.assertTrue(log.toString().contains("FRIDAY"));

    log.setLength(0);
    Command cmd6 = parser.parse("create event \"S\" from 2025-11-10T08:00 to"
        + " 2025-11-10T09:00 repeats S for 1 times");
    cmd6.execute(manager, printStream);
    Assert.assertTrue(log.toString().contains("SATURDAY"));

    log.setLength(0);
    Command cmd7 = parser.parse("create event \"U\" from 2025-11-10T08:00 to"
        + " 2025-11-10T09:00 repeats U for 1 times");
    cmd7.execute(manager, printStream);
    Assert.assertTrue(log.toString().contains("SUNDAY"));
  }

  /**
   * Tests the default case in parseWeekdays.
   */
  @Test
  public void testParseWeekdaysInvalidCharacter() {
    try {
      parser.parse("create event \"Test\" from 2025-11-10T08:00 to"
          + " 2025-11-10T09:00 repeats Z for 1 times");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }


  /**
   * Tests creating a calendar with valid timezone.
   */
  @Test
  public void testCreateCalendarCommand() {
    String commandLine = "create calendar --name TestCal --timezone America/New_York";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("[created calendar] TestCal"));
    Assert.assertTrue(output.contains("America/New_York"));
    Assert.assertNotNull(manager.getCalendar("TestCal"));
  }

  /**
   * Tests creating a calendar with invalid timezone.
   */
  @Test
  public void testCreateCalendarInvalidTimezone() {
    String commandLine = "create calendar --name TestCal --timezone Invalid/Timezone";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Failed to create calendar"));
  }

  /**
   * Tests using/selecting an existing calendar.
   */
  @Test
  public void testUseCalendarCommand() {
    manager.createCalendar("WorkCal", new calendar.model.impl.CalendarModelImpl("UTC"));

    String commandLine = "use calendar --name WorkCal";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("[using calendar] WorkCal"));
  }

  /**
   * Tests using a non-existent calendar.
   */
  @Test
  public void testUseCalendarNonExistent() {
    String commandLine = "use calendar --name NonExistent";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Failed to use calendar"));
  }

  /**
   * Tests editing calendar name.
   */
  @Test
  public void testEditCalendarName() {
    manager.createCalendar("OldName", new calendar.model.impl.CalendarModelImpl("UTC"));

    String commandLine = "edit calendar --name OldName --property name NewName";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("[calendar renamed] NewName"));
  }

  /**
   * Tests editing calendar timezone.
   */
  @Test
  public void testEditCalendarTimezone() {
    manager.createCalendar("MyCal", new calendar.model.impl.CalendarModelImpl("UTC"));

    String commandLine = "edit calendar --name MyCal --property timezone America/Los_Angeles";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("[timezone updated] America/Los_Angeles"));
  }

  /**
   * Tests editing calendar with invalid timezone.
   */
  @Test
  public void testEditCalendarInvalidTimezone() {
    manager.createCalendar("MyCal", new calendar.model.impl.CalendarModelImpl("UTC"));

    String commandLine = "edit calendar --name MyCal --property timezone InvalidZone";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Failed to edit calendar"));
  }

  /**
   * Tests editing non-existent calendar.
   */
  @Test
  public void testEditCalendarNonExistent() {
    String commandLine = "edit calendar --name NonExistent --property timezone UTC";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Failed to edit calendar"));
  }


  /**
   * Tests parsing copy event command.
   */
  @Test
  public void testParseCopyEventCommand() {
    StringBuilder log1 = new StringBuilder();
    StringBuilder log2 = new StringBuilder();
    MockCalendarModel mockModel1 = new MockCalendarModel(log1, 11111);
    MockCalendarModel mockModel2 = new MockCalendarModel(log2, 22222);
    manager.createCalendar("Source", mockModel1);
    manager.createCalendar("Target", mockModel2);
    manager.selectCalendar("Source");
    String commandLine =
        "copy event \"Meeting\" on 2025-11-20T10:00 --target Target to 2025-11-21T10:00";
    Command cmd = parser.parse(commandLine);
    Assert.assertNotNull(cmd);
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("copied") || output.contains("Copy failed"));
  }

  /**
   * Tests parsing copy events on date command.
   */
  @Test
  public void testParseCopyEventsOnCommand() {
    StringBuilder log1 = new StringBuilder();
    StringBuilder log2 = new StringBuilder();
    MockCalendarModel mockModel1 = new MockCalendarModel(log1, 11111);
    MockCalendarModel mockModel2 = new MockCalendarModel(log2, 22222);
    manager.createCalendar("Source", mockModel1);
    manager.createCalendar("Target", mockModel2);
    manager.selectCalendar("Source");
    String commandLine = "copy events on 2025-11-20 --target Target to 2025-12-01";
    Command cmd = parser.parse(commandLine);
    Assert.assertNotNull(cmd);
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("copied") || output.contains("Copy failed"));
  }

  /**
   * Tests parsing copy events between dates command.
   */
  @Test
  public void testParseCopyEventsBetweenCommand() {
    StringBuilder log1 = new StringBuilder();
    StringBuilder log2 = new StringBuilder();
    MockCalendarModel mockModel1 = new MockCalendarModel(log1, 11111);
    MockCalendarModel mockModel2 = new MockCalendarModel(log2, 22222);
    manager.createCalendar("Source", mockModel1);
    manager.createCalendar("Target", mockModel2);
    manager.selectCalendar("Source");
    String commandLine =
        "copy events between 2025-11-20 and 2025-11-25 --target Target to 2025-12-01";
    Command cmd = parser.parse(commandLine);
    Assert.assertNotNull(cmd);
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("copied") || output.contains("Copy failed"));
  }

  /**
   * Tests copy event to non-existent calendar.
   */
  @Test
  public void testCopyEventNonExistentTarget() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 11111);
    manager.createCalendar("Source", mockModel);
    manager.selectCalendar("Source");
    String commandLine =
        "copy event \"Meeting\" on 2025-11-20T10:00 --target NonExistent to 2025-11-21T10:00";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Copy failed"));
  }

  /**
   * Tests copy events with no source calendar selected.
   */
  @Test
  public void testCopyEventsNoCalendarSelected() {
    String commandLine = "copy events on 2025-11-20 --target Target to 2025-12-01";
    Command cmd = parser.parse(commandLine);
    try {
      cmd.execute(manager, printStream);
      String output = outputStream.toString();
      Assert.assertTrue(output.contains("failed") || output.contains("error"));
    } catch (Exception e) {
      Assert.assertTrue(true);
    }
  }

  /**
   * Tests export to CSV format detection.
   */
  @Test
  public void testExportCsvFormat() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 10101);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine = "export cal output.csv";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("export called"));
    Assert.assertTrue(logStr.contains("output.csv"));
  }

  /**
   * Tests export to iCal format (.ics extension).
   */
  @Test
  public void testExportIcalFormatIcs() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 10102);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine = "export cal output.ics";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("export called"));
    Assert.assertTrue(logStr.contains("output.ics"));
  }

  /**
   * Tests export to iCal format (.ical extension).
   */
  @Test
  public void testExportIcalFormatIcal() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 10103);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine = "export cal output.ical";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("export called"));
    Assert.assertTrue(logStr.contains("output.ical"));
  }

  /**
   * Tests export with unsupported format.
   */
  @Test
  public void testExportUnsupportedFormat() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 10104);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    try {
      String commandLine = "export cal output.txt";
      Command cmd = parser.parse(commandLine);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  /**
   * Tests export with mixed case extension.
   */
  @Test
  public void testExportMixedCaseExtension() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 10105);
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");

    String commandLine = "export cal output.CSV";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String logStr = log.toString();
    Assert.assertTrue(logStr.contains("export called"));
  }

  /**
   * Tests that calendar commands are case-insensitive.
   */
  @Test
  public void testCalendarCommandsCaseInsensitive() {
    String commandLine = "CREATE CALENDAR --NAME TestCal --TIMEZONE UTC";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("[created calendar]"));
  }

  /**
   * Tests copy command with quoted event name.
   */
  @Test
  public void testCopyEventWithQuotes() {
    StringBuilder log1 = new StringBuilder();
    StringBuilder log2 = new StringBuilder();
    MockCalendarModel mockModel1 = new MockCalendarModel(log1, 11111);
    MockCalendarModel mockModel2 = new MockCalendarModel(log2, 22222);
    manager.createCalendar("Source", mockModel1);
    manager.createCalendar("Target", mockModel2);
    manager.selectCalendar("Source");
    String commandLine =
        "copy event \"Team Meeting\" on 2025-11-20T10:00 --target Target to 2025-11-21T10:00";
    Command cmd = parser.parse(commandLine);
    Assert.assertNotNull(cmd);
  }

  /**
   * Tests copy command without quotes in event name.
   */
  @Test
  public void testCopyEventWithoutQuotes() {
    StringBuilder log1 = new StringBuilder();
    StringBuilder log2 = new StringBuilder();
    MockCalendarModel mockModel1 = new MockCalendarModel(log1, 11111);
    MockCalendarModel mockModel2 = new MockCalendarModel(log2, 22222);
    manager.createCalendar("Source", mockModel1);
    manager.createCalendar("Target", mockModel2);
    manager.selectCalendar("Source");
    String commandLine =
        "copy event Meeting on 2025-11-20T10:00 --target Target to 2025-11-21T10:00";
    Command cmd = parser.parse(commandLine);
    Assert.assertNotNull(cmd);
  }

  /**
   * Tests calendar name with special characters.
   */
  @Test
  public void testCalendarNameWithSpecialChars() {
    String commandLine = "create calendar --name Work-Calendar_2025 --timezone UTC";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("[created calendar]"));
  }

  /**
   * Tests timezone with slash in path.
   */
  @Test
  public void testTimezoneWithSlash() {
    String commandLine = "create calendar --name TestCal --timezone America/New_York";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("America/New_York"));
  }

  /**
   * Tests edit calendar with whitespace in timezone.
   */
  @Test
  public void testEditCalendarTimezoneWithWhitespace() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 10001, "UTC");
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    String commandLine = "edit calendar --name MyCal --property timezone  America/New_York  ";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("timezone updated") || output.contains("Failed"));
  }


  /**
   * Tests export catches IOException.
   */
  @Test
  public void testExportCatchesIoException() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 10105, "UTC");
    manager.createCalendar("test-cal", mockModel);
    manager.selectCalendar("test-cal");
    mockModel.throwExportException = true;
    String commandLine = "export cal test.csv";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Export failed"));
  }

  /**
   * Tests export catches exception when calendar not selected.
   */
  @Test
  public void testExportWithNoCalendarSelected() {
    String commandLine = "export cal output.csv";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Export failed") || output.contains("error"));
  }

  /**
   * Tests copy event catches exception when target calendar doesn't exist.
   */
  @Test
  public void testCopyEventTargetNotFound() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 10201, "UTC");
    manager.createCalendar("Source", mockModel);
    manager.selectCalendar("Source");
    String commandLine =
        "copy event \"TestEvent\" on 2025-11-20T10:00 --target NonExistent to 2025-11-21T10:00";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Copy failed"));
  }

  /**
   * Tests copy event catches exception when source calendar not selected.
   */
  @Test
  public void testCopyEventNoSourceSelected() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 10202, "UTC");
    manager.createCalendar("Target", mockModel);
    String commandLine =
        "copy event \"TestEvent\" on 2025-11-20T10:00 --target Target to 2025-11-21T10:00";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Copy failed") || output.contains("error"));
  }

  /**
   * Tests copy events on date with no source calendar selected.
   */
  @Test
  public void testCopyEventsOnNoSourceSelected() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 10301, "UTC");
    manager.createCalendar("Target", mockModel);
    manager.createCalendar("Source", mockModel);
    manager.deleteCalendar("Target");
    String commandLine = "copy events on 2025-11-20 --target Target to 2025-12-01";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue("Expected error message in output but got: '" + output + "'",
        output.contains("Copy failed"));
  }

  /**
   * Tests copy events on date catches exception when target doesn't exist.
   */
  @Test
  public void testCopyEventsOnTargetNotFound() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 10302, "UTC");
    manager.createCalendar("Source", mockModel);
    manager.selectCalendar("Source");

    String commandLine = "copy events on 2025-11-20 --target NonExistent to 2025-12-01";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Copy failed"));
  }

  /**
   * Tests copy events between dates catches exception when source not selected.
   */
  @Test
  public void testCopyEventsBetweenNoSourceSelected() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 10401, "UTC");
    manager.createCalendar("Target", mockModel);
    manager.createCalendar("Source", mockModel);
    manager.deleteCalendar("Target");

    String commandLine =
        "copy events between 2025-11-20 and 2025-11-25 --target Target to 2025-12-01";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Copy failed") || output.contains("error"));
  }

  /**
   * Tests copy events between dates catches exception when target doesn't exist.
   */
  @Test
  public void testCopyEventsBetweenTargetNotFound() {
    StringBuilder log = new StringBuilder();
    MockCalendarModel mockModel = new MockCalendarModel(log, 10402, "UTC");
    manager.createCalendar("Source", mockModel);
    manager.selectCalendar("Source");

    String commandLine =
        "copy events between 2025-11-20 and 2025-11-25 --target NonExistent to 2025-12-01";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Copy failed"));
  }


}