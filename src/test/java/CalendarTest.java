import calendar.cli.Command;
import calendar.cli.CommandParser;
import calendar.cli.HeadlessRunner;
import calendar.cli.InteractiveRunner;
import calendar.manager.CalendarManager;
import calendar.manager.CalendarManagerImpl;
import calendar.model.CalendarModel;
import calendar.model.EventSpec;
import calendar.model.impl.CalendarModelImpl;
import calendar.model.impl.Event;
import calendar.model.impl.SeriesRule;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;


/**
 * A test class to test the events functionality in Calendar, this tests the integration of both
 * Command Parser and Calendar Model.
 */
public class CalendarTest {

  private CalendarModel model;
  private CommandParser parser;
  private OutputStream outputStream;
  private PrintStream printStream;
  private CalendarManager manager;

  /**
   * Sets up command parser and output capture for command tests.
   */
  @Before
  public void setUp() {
    manager = new CalendarManagerImpl();
    model = new CalendarModelImpl("UTC");
    manager.createCalendar("default", model);
    manager.selectCalendar("default");
    parser = new CommandParser();
    outputStream = new ByteArrayOutputStream();
    printStream = new PrintStream(outputStream);
  }

  /**
   * Tests parsing and executing a create single event command.
   */
  @Test
  public void testCommandCreateSingleEvent() {
    String commandLine = "create event \"Team Meeting\" from 2025-11-01T10:00 to 2025-11-01T11:00";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    List<Event> events = model.eventsOn(LocalDate.parse("2025-11-01"));
    Assert.assertEquals(1, events.size());
    Assert.assertEquals("Team Meeting", events.get(0).subject());
    Assert.assertTrue(outputStream.toString().contains("[created single]"));
  }

  /**
   * Tests parsing and executing a create all-day event command.
   */
  @Test
  public void testCommandCreateAllDayEvent() {
    String commandLine = "create event \"Holiday\" on 2025-12-25";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    List<Event> events = model.eventsOn(LocalDate.parse("2025-12-25"));
    Assert.assertEquals(1, events.size());
    Assert.assertTrue(events.get(0).allDay());
    Assert.assertTrue(outputStream.toString().contains("[created all-day]"));
  }

  /**
   * Tests parsing and executing a create series command with "for N times".
   */
  @Test
  public void testCommandCreateSeriesForNtimes() {
    String commandLine = "create event \"Daily Standup\" from 2025-11-03T09:00 to "
        + "2025-11-03T09:30 repeats MTWRF for 10 times";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("[created series"));
    Assert.assertTrue(output.contains("10 events]"));
  }

  /**
   * Tests parsing and executing a create series command with "until date".
   */
  @Test
  public void testCommandCreateSeriesUntilDate() {
    String commandLine = "create event \"Weekly Meeting\" from 2025-11-04T14:00 to"
        + " 2025-11-04T15:00 repeats T until 2025-11-25";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("[created series"));

    Assert.assertEquals(1, model.eventsOn(LocalDate.parse("2025-11-04")).size());
    Assert.assertEquals(1, model.eventsOn(LocalDate.parse("2025-11-25")).size());
  }

  /**
   * Tests parsing and executing a print events on date command.
   */
  @Test
  public void testCommandPrintEventsOn() {
    LocalDateTime start = LocalDateTime.parse("2025-11-05T10:00");
    LocalDateTime end = LocalDateTime.parse("2025-11-05T11:00");
    model.createSingle(new EventSpec("Test Event", start, end, "",
        "Room 101", EventSpec.Status.PUBLIC, false));

    String commandLine = "print events on 2025-11-05";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Test Event"));
    Assert.assertTrue(output.contains("10:00"));
    Assert.assertTrue(output.contains("Room 101"));
  }

  /**
   * Tests parsing and executing a print events between command.
   */
  @Test
  public void testCommandPrintEventsBetween() {
    LocalDateTime start1 = LocalDateTime.parse("2025-11-06T09:00");
    LocalDateTime end1 = LocalDateTime.parse("2025-11-06T10:00");
    LocalDateTime start2 = LocalDateTime.parse("2025-11-08T14:00");
    LocalDateTime end2 = LocalDateTime.parse("2025-11-08T15:00");

    model.createSingle(new EventSpec("Event 1", start1, end1, "", "",
        EventSpec.Status.PUBLIC, false));
    model.createSingle(new EventSpec("Event 2", start2, end2, "", "",
        EventSpec.Status.PUBLIC, false));

    String commandLine = "print events from 2025-11-06T00:00 to 2025-11-08T23:59";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Event 1"));
    Assert.assertTrue(output.contains("Event 2"));
  }

  /**
   * Tests parsing and executing a show status command (busy).
   */
  @Test
  public void testCommandShowStatusBusy() {
    LocalDateTime start = LocalDateTime.parse("2025-11-07T10:00");
    LocalDateTime end = LocalDateTime.parse("2025-11-07T11:00");
    model.createSingle(new EventSpec("Meeting", start, end, "", "",
        EventSpec.Status.PUBLIC, false));

    String commandLine = "show status on 2025-11-07T10:30";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("busy"));
  }

  /**
   * Tests parsing and executing a show status command (available).
   */
  @Test
  public void testCommandShowStatusAvailable() {
    String commandLine = "show status on 2025-11-08T10:30";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("available"));
  }

  /**
   * Tests parsing and executing an edit event command (INSTANCE scope).
   */
  @Test
  public void testCommandEditEventInstance() {
    LocalDateTime start = LocalDateTime.parse("2025-11-09T14:00");
    LocalDateTime end = LocalDateTime.parse("2025-11-09T15:00");
    model.createSingle(new EventSpec("Original", start, end, "",
        "", EventSpec.Status.PUBLIC, false));

    String commandLine = "edit event subject \"Original\" from 2025-11-09T14:00 "
        + "to 2025-11-09T15:00 with \"Updated\"";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    List<Event> events = model.eventsOn(LocalDate.parse("2025-11-09"));
    Assert.assertEquals("Updated", events.get(0).subject());
  }

  /**
   * Tests parsing and executing an edit events command (FROM_HERE scope).
   */
  @Test
  public void testCommandEditEventsFromHere() {
    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.MONDAY);
    LocalDateTime start = LocalDateTime.parse("2025-11-10T09:00");
    LocalDateTime end = LocalDateTime.parse("2025-11-10T10:00");
    SeriesRule rule = new SeriesRule(days, 4, null, start.toLocalTime());
    model.createSeries(new EventSpec("Original", start, end, "",
        "", EventSpec.Status.PUBLIC, false), rule);

    String commandLine = "edit events subject \"Original\" from 2025-11-17T09:00 with \"Updated\"";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    Assert.assertEquals("Original", model.eventsOn(LocalDate
        .parse("2025-11-10")).get(0).subject());
    Assert.assertEquals("Updated", model.eventsOn(LocalDate
        .parse("2025-11-17")).get(0).subject());
  }

  /**
   * Tests parsing and executing an edit series command (WHOLE_SERIES scope).
   */
  @Test
  public void testCommandEditWholeSeries() {
    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.WEDNESDAY);
    LocalDateTime start = LocalDateTime.parse("2025-11-12T14:00");
    LocalDateTime end = LocalDateTime.parse("2025-11-12T15:00");
    SeriesRule rule = new SeriesRule(days, 3, null, start.toLocalTime());
    model.createSeries(new EventSpec("Original", start, end, "", "",
        EventSpec.Status.PUBLIC, false), rule);

    String commandLine = "edit series subject \"Original\" from 2025-11-12T14:00 with \"Updated\"";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    Assert.assertEquals("Updated", model.eventsOn(LocalDate
        .parse("2025-11-12")).get(0).subject());
    Assert.assertEquals("Updated", model.eventsOn(LocalDate
        .parse("2025-11-19")).get(0).subject());
    Assert.assertEquals("Updated", model.eventsOn(LocalDate
        .parse("2025-11-26")).get(0).subject());
  }

  /**
   * Tests parsing and executing edit location command.
   */
  @Test
  public void testCommandEditLocation() {
    LocalDateTime start = LocalDateTime.parse("2025-11-13T10:00");
    LocalDateTime end = LocalDateTime.parse("2025-11-13T11:00");
    model.createSingle(new EventSpec("Meeting", start, end, "", "",
        EventSpec.Status.PUBLIC, false));

    String commandLine = "edit event location \"Meeting\" from 2025-11-13T10:00 to "
        + "2025-11-13T11:00 with \"Conference Room A\"";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    List<Event> events = model.eventsOn(LocalDate.parse("2025-11-13"));
    Assert.assertEquals("Conference Room A", events.get(0).location());
  }

  /**
   * Tests that parsing an invalid command throws an exception.
   */
  @Test
  public void testCommandParseInvalidCommand() {
    try {
      parser.parse("invalid command syntax");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  /**
   * Tests that parsing an empty command throws an exception.
   */
  @Test
  public void testCommandParseEmptyCommand() {
    try {
      parser.parse("");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  /**
   * Tests that parsing a null command throws an exception.
   */
  @Test
  public void testCommandParseNullCommand() {
    try {
      parser.parse(null);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  /**
   * Tests command with quotes in event subject.
   */
  @Test
  public void testCommandWithQuotedSubject() {
    String commandLine = "create event \"Team Meeting: Q4 Review\" from 2025-11-14T10:00"
        + " to 2025-11-14T11:00";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    List<Event> events = model.eventsOn(LocalDate.parse("2025-11-14"));
    Assert.assertEquals("Team Meeting: Q4 Review", events.get(0).subject());
  }

  /**
   * Tests multiple commands in sequence.
   */
  @Test
  public void testCommandSequence() throws Exception {
    Command cmd1 = parser.parse("create event \"Workshop\" from 2025-11-15T09:00 "
        + "to 2025-11-15T12:00");
    cmd1.execute(manager, printStream);
    Command cmd2 = parser.parse("edit event subject \"Workshop\" from 2025-11-15T09:00 "
        + "to 2025-11-15T12:00 with \"Advanced Workshop\"");
    cmd2.execute(manager, printStream);
    Command cmd3 = parser.parse("show status on 2025-11-15T10:00");
    outputStream.close();
    cmd3.execute(manager, printStream);
    Assert.assertTrue(outputStream.toString().contains("busy"));
    List<Event> events = model.eventsOn(LocalDate.parse("2025-11-15"));
    Assert.assertEquals("Advanced Workshop", events.get(0).subject());
  }

  /**
   * Tests HeadlessRunner with a valid command file.
   */
  @Test
  public void testHeadlessRunnerWithValidFile() throws Exception {
    File tempFile = File.createTempFile("commands", ".txt");
    tempFile.deleteOnExit();
    try (PrintWriter writer = new PrintWriter(tempFile)) {
      writer.println("create event \"Meeting\" from 2025-11-10T10:00 to 2025-11-10T11:00");
      writer.println("print events on 2025-11-10");
      writer.println("exit");
    }
    CalendarModel testModel = new CalendarModelImpl("UTC");
    ByteArrayOutputStream headlessOutput = new ByteArrayOutputStream();
    PrintStream headlessPrint = new PrintStream(headlessOutput);
    HeadlessRunner runner = new HeadlessRunner(manager, tempFile.getAbsolutePath(),
        headlessPrint);
    runner.run();
    String output = headlessOutput.toString();
    Assert.assertTrue(output.contains("Meeting"));
  }

  /**
   * Tests HeadlessRunner with missing exit command.
   */
  @Test
  public void testHeadlessRunnerMissingExitCommand() throws Exception {
    File tempFile = File.createTempFile("commands", ".txt");
    tempFile.deleteOnExit();
    try (PrintWriter writer = new PrintWriter(tempFile)) {
      writer.println("create event \"Meeting\" from 2025-11-10T10:00 to 2025-11-10T11:00");
    }
    CalendarModel testModel = new CalendarModelImpl("UTC");
    ByteArrayOutputStream headlessOutput = new ByteArrayOutputStream();
    PrintStream headlessPrint = new PrintStream(headlessOutput);
    HeadlessRunner runner = new HeadlessRunner(manager, tempFile.getAbsolutePath(),
        headlessPrint);
    runner.run();
    String output = headlessOutput.toString();
    Assert.assertTrue(output.contains("Error: headless file ended without an 'exit' command"));
  }

  /**
   * Tests HeadlessRunner with invalid file path.
   */
  @Test
  public void testHeadlessRunnerInvalidFile() {
    CalendarModel testModel = new CalendarModelImpl("UTC");
    ByteArrayOutputStream headlessOutput = new ByteArrayOutputStream();
    PrintStream headlessPrint = new PrintStream(headlessOutput);
    HeadlessRunner runner = new HeadlessRunner(manager, "nonexistent_file.txt",
        headlessPrint);
    runner.run();
    String output = headlessOutput.toString();
    Assert.assertTrue(output.contains("Error reading file"));
  }

  /**
   * Tests HeadlessRunner handles command errors.
   */
  @Test
  public void testHeadlessRunnerHandlesCommandError() throws Exception {
    File tempFile = File.createTempFile("commands", ".txt");
    tempFile.deleteOnExit();
    try (PrintWriter writer = new PrintWriter(tempFile)) {
      writer.println("invalid command syntax");
      writer.println("exit");
    }
    CalendarModel testModel = new CalendarModelImpl("UTC");
    ByteArrayOutputStream headlessOutput = new ByteArrayOutputStream();
    PrintStream headlessPrint = new PrintStream(headlessOutput);
    HeadlessRunner runner = new HeadlessRunner(manager, tempFile.getAbsolutePath(),
        headlessPrint);
    runner.run();
    String output = headlessOutput.toString();
    Assert.assertTrue(output.contains("Error"));
  }

  /**
   * Tests HeadlessRunner executes multiple commands correctly.
   */
  @Test
  public void testHeadlessRunnerMultipleCommands() throws Exception {
    File tempFile = File.createTempFile("commands", ".txt");
    tempFile.deleteOnExit();
    try (PrintWriter writer = new PrintWriter(tempFile)) {
      writer.println("create event \"Event1\" from 2025-11-10T10:00 to 2025-11-10T11:00");
      writer.println("create event \"Event2\" from 2025-11-11T14:00 to 2025-11-11T15:00");
      writer.println("print events on 2025-11-10");
      writer.println("print events on 2025-11-11");
      writer.println("exit");
    }
    CalendarModel testModel = new CalendarModelImpl("UTC");
    ByteArrayOutputStream headlessOutput = new ByteArrayOutputStream();
    PrintStream headlessPrint = new PrintStream(headlessOutput);
    HeadlessRunner runner = new HeadlessRunner(manager, tempFile.getAbsolutePath(),
        headlessPrint);
    runner.run();
    String output = headlessOutput.toString();
    Assert.assertTrue(output.contains("Event1"));
    Assert.assertTrue(output.contains("Event2"));
  }

  /**
   * Tests InteractiveRunner executes commands correctly.
   */
  @Test
  public void testInteractiveRunnerExecutesCommands() {
    CalendarModel testModel = new CalendarModelImpl("UTC");
    String input = "create event \"Meeting\" from 2025-11-10T10:00 to 2025-11-10T11:00\n"
        + "print events on 2025-11-10\n"
        + "exit\n";
    InputStream inputStream = new ByteArrayInputStream(input.getBytes());
    ByteArrayOutputStream interactiveOutput = new ByteArrayOutputStream();
    PrintStream interactivePrint = new PrintStream(interactiveOutput);
    InteractiveRunner runner = new InteractiveRunner(manager, inputStream, interactivePrint);
    runner.run();
    String output = interactiveOutput.toString();
    Assert.assertTrue(output.contains(">"));
    Assert.assertTrue(output.contains("Meeting"));
  }

  /**
   * Tests InteractiveRunner handles exit command.
   */
  @Test
  public void testInteractiveRunnerExitCommand() {
    CalendarModel testModel = new CalendarModelImpl("UTC");
    String input = "exit\n";
    InputStream inputStream = new ByteArrayInputStream(input.getBytes());
    ByteArrayOutputStream interactiveOutput = new ByteArrayOutputStream();
    PrintStream interactivePrint = new PrintStream(interactiveOutput);
    InteractiveRunner runner = new InteractiveRunner(manager, inputStream, interactivePrint);
    runner.run();
    String output = interactiveOutput.toString();
    Assert.assertTrue(output.contains(">"));
  }

  /**
   * Tests InteractiveRunner with case-insensitive exit.
   */
  @Test
  public void testInteractiveRunnerExitCaseInsensitive() {
    CalendarModel testModel = new CalendarModelImpl("UTC");
    String input = "EXIT\n";
    InputStream inputStream = new ByteArrayInputStream(input.getBytes());
    ByteArrayOutputStream interactiveOutput = new ByteArrayOutputStream();
    PrintStream interactivePrint = new PrintStream(interactiveOutput);
    InteractiveRunner runner = new InteractiveRunner(manager, inputStream, interactivePrint);
    runner.run();
    String output = interactiveOutput.toString();
    Assert.assertTrue(output.contains(">"));
  }

  /**
   * Tests InteractiveRunner handles EOF (null input).
   */
  @Test
  public void testInteractiveRunnerNullInput() {
    CalendarModel testModel = new CalendarModelImpl("UTC");
    String input = "";
    InputStream inputStream = new ByteArrayInputStream(input.getBytes());
    ByteArrayOutputStream interactiveOutput = new ByteArrayOutputStream();
    PrintStream interactivePrint = new PrintStream(interactiveOutput);
    InteractiveRunner runner = new InteractiveRunner(manager, inputStream, interactivePrint);
    runner.run();
    String output = interactiveOutput.toString();
    Assert.assertTrue(output.contains(">"));
  }

  /**
   * Tests InteractiveRunner handles command errors.
   */
  @Test
  public void testInteractiveRunnerHandlesCommandError() {
    CalendarModel testModel = new CalendarModelImpl("UTC");
    String input = "invalid command\n"
        + "exit\n";
    InputStream inputStream = new ByteArrayInputStream(input.getBytes());

    ByteArrayOutputStream interactiveOutput = new ByteArrayOutputStream();
    PrintStream interactivePrint = new PrintStream(interactiveOutput);

    InteractiveRunner runner = new InteractiveRunner(manager, inputStream, interactivePrint);
    runner.run();
    String output = interactiveOutput.toString();
    Assert.assertTrue(output.contains("Error: Unknown or invalid command"));
    Assert.assertTrue(output.contains(">"));
  }

  /**
   * Tests InteractiveRunner with multiple commands.
   */
  @Test
  public void testInteractiveRunnerMultipleCommands() {
    CalendarModel testModel = new CalendarModelImpl("UTC");
    String input = "create event \"Event1\" from 2025-11-10T10:00 to 2025-11-10T11:00\n"
        + "create event \"Event2\" from 2025-11-11T14:00 to 2025-11-11T15:00\n"
        + "print events on 2025-11-10\n"
        + "exit\n";
    InputStream inputStream = new ByteArrayInputStream(input.getBytes());
    ByteArrayOutputStream interactiveOutput = new ByteArrayOutputStream();
    PrintStream interactivePrint = new PrintStream(interactiveOutput);
    InteractiveRunner runner = new InteractiveRunner(manager, inputStream, interactivePrint);
    runner.run();
    String output = interactiveOutput.toString();
    Assert.assertTrue(output.contains("Event1"));
  }

  /**
   * Tests CalendarRunner with no arguments.
   */
  @Test
  public void testCalendarRunnerNoArguments() {
    ByteArrayOutputStream errOutput = new ByteArrayOutputStream();
    PrintStream originalErr = System.err;
    System.setErr(new PrintStream(errOutput));
    int exitCode = CalendarRunner.run(new String[] {});
    System.setErr(originalErr);
    Assert.assertEquals(1, exitCode);
    String output = errOutput.toString();
    Assert.assertTrue(output.contains("Error: Missing arguments"));
    Assert.assertTrue(output.contains("--mode interactive"));
  }

  /**
   * Tests CalendarRunner with null arguments.
   */
  @Test
  public void testCalendarRunnerNullArguments() {
    ByteArrayOutputStream errOutput = new ByteArrayOutputStream();
    PrintStream originalErr = System.err;
    System.setErr(new PrintStream(errOutput));
    int exitCode = CalendarRunner.run(null);
    System.setErr(originalErr);
    Assert.assertEquals(1, exitCode);
    String output = errOutput.toString();
    Assert.assertTrue(output.contains("Error: Missing arguments"));
  }

  /**
   * Tests CalendarRunner with invalid first argument (not --mode).
   */
  @Test
  public void testCalendarRunnerInvalidFirstArgument() {
    ByteArrayOutputStream errOutput = new ByteArrayOutputStream();
    PrintStream originalErr = System.err;
    System.setErr(new PrintStream(errOutput));
    int exitCode = CalendarRunner.run(new String[] {"invalid", "interactive"});
    System.setErr(originalErr);
    Assert.assertEquals(1, exitCode);
    String output = errOutput.toString();
    Assert.assertTrue(output.contains("Error: first arg must be --mode"));
  }

  /**
   * Tests CalendarRunner with only --mode argument (missing mode type).
   */
  @Test
  public void testCalendarRunnerMissingModeType() {
    ByteArrayOutputStream errOutput = new ByteArrayOutputStream();
    PrintStream originalErr = System.err;
    System.setErr(new PrintStream(errOutput));
    int exitCode = CalendarRunner.run(new String[] {"--mode"});
    System.setErr(originalErr);
    Assert.assertEquals(1, exitCode);
    String output = errOutput.toString();
    Assert.assertTrue(output.contains("Error: first arg must be --mode"));
  }

  /**
   * Tests CalendarRunner with unknown mode type.
   */
  @Test
  public void testCalendarRunnerUnknownMode() {
    ByteArrayOutputStream errOutput = new ByteArrayOutputStream();
    PrintStream originalErr = System.err;
    System.setErr(new PrintStream(errOutput));
    int exitCode = CalendarRunner.run(new String[] {"--mode", "unknown"});
    System.setErr(originalErr);
    Assert.assertEquals(1, exitCode);
    String output = errOutput.toString();
    Assert.assertTrue(output.contains("Error: unknown mode 'unknown'"));
    Assert.assertTrue(output.contains("Use interactive | headless"));
  }

  /**
   * Tests CalendarRunner with headless mode but missing file argument.
   */
  @Test
  public void testCalendarRunnerHeadlessMissingFile() {
    ByteArrayOutputStream errOutput = new ByteArrayOutputStream();
    PrintStream originalErr = System.err;
    System.setErr(new PrintStream(errOutput));
    int exitCode = CalendarRunner.run(new String[] {"--mode", "headless"});
    System.setErr(originalErr);
    Assert.assertEquals(1, exitCode);
    String output = errOutput.toString();
    Assert.assertTrue(output.contains("Error: headless mode requires a path"));
  }

  /**
   * Tests CalendarRunner with interactive mode (valid case).
   */
  @Test
  public void testCalendarRunnerInteractiveModeValid() {
    String input = "exit\n";
    InputStream originalIn = System.in;
    PrintStream originalOut = System.out;
    System.setIn(new ByteArrayInputStream(input.getBytes()));
    ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    System.setOut(new PrintStream(outContent));
    int exitCode = CalendarRunner.run(new String[] {"--mode", "interactive"});
    System.setIn(originalIn);
    System.setOut(originalOut);
    Assert.assertEquals(0, exitCode);
    String output = outContent.toString();
    Assert.assertTrue(output.contains(">"));
  }

  /**
   * Tests CalendarRunner with headless mode and valid file.
   */
  @Test
  public void testCalendarRunnerHeadlessModeValid() throws Exception {
    File tempFile = File.createTempFile("commands", ".txt");
    tempFile.deleteOnExit();
    PrintWriter writer = new PrintWriter(tempFile);
    writer.println("create calendar --name default --timezone UTC");
    writer.println("use calendar --name default");
    writer.println("create event \"Test\" from 2025-11-10T10:00 to 2025-11-10T11:00");
    writer.println("exit");
    writer.close();
    PrintStream originalOut = System.out;
    ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    System.setOut(new PrintStream(outContent));
    int exitCode = CalendarRunner.run(
        new String[] {"--mode", "headless", tempFile.getAbsolutePath()});
    System.setOut(originalOut);
    Assert.assertEquals(0, exitCode);
    String output = outContent.toString();
    Assert.assertTrue(output.contains("[created single]"));
  }

  /**
   * Tests CalendarRunner with --MODE in uppercase (case insensitivity).
   */
  @Test
  public void testCalendarRunnerModeArgumentCaseInsensitive() {
    String input = "exit\n";
    InputStream originalIn = System.in;
    PrintStream originalOut = System.out;
    System.setIn(new ByteArrayInputStream(input.getBytes()));
    ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    System.setOut(new PrintStream(outContent));
    int exitCode = CalendarRunner.run(new String[] {"--MODE", "INTERACTIVE"});
    System.setIn(originalIn);
    System.setOut(originalOut);
    Assert.assertEquals(0, exitCode);
    String output = outContent.toString();
    Assert.assertTrue(output.contains(">"));
  }

  /**
   * Tests CalendarRunner with mixed case mode type.
   */
  @Test
  public void testCalendarRunnerModeMixedCase() {
    String input = "exit\n";
    InputStream originalIn = System.in;
    PrintStream originalOut = System.out;
    System.setIn(new ByteArrayInputStream(input.getBytes()));
    ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    System.setOut(new PrintStream(outContent));
    int exitCode = CalendarRunner.run(new String[] {"--mode", "InTeRaCtIvE"});
    System.setIn(originalIn);
    System.setOut(originalOut);
    Assert.assertEquals(0, exitCode);
    String output = outContent.toString();
    Assert.assertTrue(output.contains(">"));
  }

  /**
   * Tests CalendarRunner returns 0 on successful headless execution.
   */
  @Test
  public void testCalendarRunnerHeadlessReturnsZeroOnSuccess() throws Exception {
    File tempFile = File.createTempFile("commands", ".txt");
    tempFile.deleteOnExit();
    PrintWriter writer = new PrintWriter(tempFile);
    writer.println("exit");
    writer.close();
    PrintStream originalOut = System.out;
    ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    System.setOut(new PrintStream(outContent));
    int exitCode = CalendarRunner.run(
        new String[] {"--mode", "headless", tempFile.getAbsolutePath()});
    System.setOut(originalOut);
    Assert.assertEquals(0, exitCode);
  }

  /**
   * Tests CalendarRunner with headless mode and nonexistent file.
   */
  @Test
  public void testCalendarRunnerHeadlessNonexistentFile() {
    PrintStream originalOut = System.out;
    ByteArrayOutputStream outContent = new ByteArrayOutputStream();
    System.setOut(new PrintStream(outContent));

    int exitCode = CalendarRunner.run(
        new String[] {"--mode", "headless", "nonexistent_file.txt"});

    System.setOut(originalOut);
    Assert.assertEquals(0, exitCode);
    String output = outContent.toString();
    Assert.assertTrue(output.contains("Error reading file"));
  }

  /**
   * Tests copy event success path prints success message.
   */
  @Test
  public void testCopyEventSuccessMessage() {
    CalendarModel sourceModel = new CalendarModelImpl("UTC");
    CalendarModel targetModel = new CalendarModelImpl("UTC");
    manager.createCalendar("Source", sourceModel);
    manager.createCalendar("Target", targetModel);
    manager.selectCalendar("Source");
    sourceModel.createSingle(new EventSpec(
        "TestEvent",
        java.time.LocalDateTime.parse("2025-11-20T10:00"),
        java.time.LocalDateTime.parse("2025-11-20T11:00"),
        "", "", EventSpec.Status.PUBLIC, false
    ));
    String commandLine =
        "copy event \"TestEvent\" on 2025-11-20T10:00 --target Target to 2025-11-21T10:00";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("[copied]"));
    Assert.assertTrue(output.contains("TestEvent"));
    Assert.assertTrue(output.contains("Target"));
  }

  /**
   * Tests copy event catches exception when event not found.
   */
  @Test
  public void testCopyEventNotFound() {
    CalendarModel sourceModel = new CalendarModelImpl("UTC");
    CalendarModel targetModel = new CalendarModelImpl("UTC");

    manager.createCalendar("Source", sourceModel);
    manager.createCalendar("Target", targetModel);
    manager.selectCalendar("Source");

    String commandLine =
        "copy event \"NonExistent\" on 2025-11-20T10:00 --target Target to 2025-11-21T10:00";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("Copy failed"));
  }

  /**
   * Tests copy events on date success path.
   */
  @Test
  public void testCopyEventsOnSuccess() {
    CalendarModel sourceModel = new CalendarModelImpl("UTC");
    CalendarModel targetModel = new CalendarModelImpl("UTC");

    manager.createCalendar("Source", sourceModel);
    manager.createCalendar("Target", targetModel);
    manager.selectCalendar("Source");

    sourceModel.createSingle(new EventSpec(
        "Event1",
        LocalDateTime.parse("2025-11-20T10:00"),
        LocalDateTime.parse("2025-11-20T11:00"),
        "", "", EventSpec.Status.PUBLIC, false
    ));

    String commandLine = "copy events on 2025-11-20 --target Target to 2025-12-01";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);

    String output = outputStream.toString();
    Assert.assertTrue(output.contains("[copied events on]"));
  }

  /**
   * Tests copy events between dates success path.
   */
  @Test
  public void testCopyEventsBetweenSuccess() {
    CalendarModel sourceModel = new CalendarModelImpl("UTC");
    CalendarModel targetModel = new CalendarModelImpl("UTC");
    manager.createCalendar("Source", sourceModel);
    manager.createCalendar("Target", targetModel);
    manager.selectCalendar("Source");
    sourceModel.createSingle(new EventSpec(
        "Event1",
        LocalDateTime.parse("2025-11-20T10:00"),
        LocalDateTime.parse("2025-11-20T11:00"),
        "", "", calendar.model.EventSpec.Status.PUBLIC, false
    ));
    sourceModel.createSingle(new calendar.model.EventSpec(
        "Event2",
        LocalDateTime.parse("2025-11-22T14:00"),
        LocalDateTime.parse("2025-11-22T15:00"),
        "", "", calendar.model.EventSpec.Status.PUBLIC, false
    ));
    String commandLine =
        "copy events between 2025-11-20 and 2025-11-25 --target Target to 2025-12-01";
    Command cmd = parser.parse(commandLine);
    cmd.execute(manager, printStream);
    String output = outputStream.toString();
    Assert.assertTrue(output.contains("[copied events between]"));
  }

  /**
   * Tests copyEvent successfully duplicates a single event.
   */
  @Test
  public void testCopyEventFound() {
    CalendarModel src = new CalendarModelImpl("UTC");
    CalendarModel dst = new CalendarModelImpl("UTC");
    manager.createCalendar("SRC", src);
    manager.createCalendar("DST", dst);
    manager.selectCalendar("SRC");
    src.createSingle(new EventSpec("Meeting",
        LocalDateTime.parse("2025-11-20T10:00"),
        LocalDateTime.parse("2025-11-20T11:00"),
        "desc", "loc", EventSpec.Status.PUBLIC, false));
    String cmdLine = "copy event \"Meeting\" on 2025-11-20T10:00 --target DST to 2025-11-21T09:00";
    Command cmd = parser.parse(cmdLine);
    cmd.execute(manager, printStream);
    String out = outputStream.toString();
    Assert.assertTrue(out.contains("[copied]"));
  }

  /**
   * Tests copyEvent throws "Copy failed" when event is not found.
   */
  @Test
  public void testCopyEventNotFoundCoversException() {
    CalendarModel src = new CalendarModelImpl("UTC");
    CalendarModel dst = new CalendarModelImpl("UTC");
    manager.createCalendar("SRC2", src);
    manager.createCalendar("DST2", dst);
    manager.selectCalendar("SRC2");
    String cmdLine =
        "copy event \"MissingEvent\" on 2025-11-20T10:00 --target DST2 to 2025-11-21T10:00";
    Command cmd = parser.parse(cmdLine);
    cmd.execute(manager, printStream);
    String out = outputStream.toString();
    Assert.assertTrue(out.contains("Copy failed"));
  }

  /**
   * Tests copyEventsBetween does nothing when no events exist.
   */
  @Test
  public void testCopyEventsBetweenEmpty() {
    CalendarModel src = new CalendarModelImpl("UTC");
    CalendarModel dst = new CalendarModelImpl("UTC");
    manager.createCalendar("SRC3", src);
    manager.createCalendar("DST3", dst);
    manager.selectCalendar("SRC3");
    String cmdLine = "copy events between 2025-11-01 and 2025-11-10 --target DST3 to 2025-12-01";
    Command cmd = parser.parse(cmdLine);
    cmd.execute(manager, printStream);
    String out = outputStream.toString();
    Assert.assertTrue(out.contains("[copied events between]") || out.isEmpty());
  }

  /**
   * Tests copyEventsBetween actually copies multiple events.
   */
  @Test
  public void testCopyEventsBetweenWithEvents() {
    CalendarModel src = new CalendarModelImpl("UTC");
    CalendarModel dst = new CalendarModelImpl("UTC");
    manager.createCalendar("SRC4", src);
    manager.createCalendar("DST4", dst);
    manager.selectCalendar("SRC4");
    src.createSingle(new EventSpec("E1",
        LocalDateTime.parse("2025-11-20T09:00"),
        LocalDateTime.parse("2025-11-20T10:00"),
        "", "", EventSpec.Status.PUBLIC, false));
    src.createSingle(new EventSpec("E2",
        LocalDateTime.parse("2025-11-22T15:00"),
        LocalDateTime.parse("2025-11-22T16:00"),
        "", "", EventSpec.Status.PUBLIC, false));
    String cmdLine = "copy events between 2025-11-20 and 2025-11-25 --target DST4 to 2025-12-01";
    Command cmd = parser.parse(cmdLine);
    cmd.execute(manager, printStream);
    String out = outputStream.toString();
    Assert.assertTrue(out.contains("[copied events between]"));
  }

  /**
   * Tests copyEventsOn copies all events of a day.
   */
  @Test
  public void testCopyEventsOnDate() {
    CalendarModel src = new CalendarModelImpl("UTC");
    CalendarModel dst = new CalendarModelImpl("UTC");
    manager.createCalendar("SRC5", src);
    manager.createCalendar("DST5", dst);
    manager.selectCalendar("SRC5");
    src.createSingle(new EventSpec("Daily",
        LocalDateTime.parse("2025-11-20T08:00"),
        LocalDateTime.parse("2025-11-20T09:00"),
        "", "", EventSpec.Status.PUBLIC, false));
    String cmdLine = "copy events on 2025-11-20 --target DST5 to 2025-11-21";
    Command cmd = parser.parse(cmdLine);
    cmd.execute(manager, printStream);
    String out = outputStream.toString();
    Assert.assertTrue(out.contains("[copied events on]"));
  }

  /**
   * Tests that copy events on date adjusts times correctly across timezones.
   * 10:00 in New York should become 07:00 in Los Angeles on the same day.
   */
  @Test
  public void testCopyEventsOnAdjustsForTimezone() {
    CalendarModel src = new CalendarModelImpl("America/New_York");
    CalendarModel dst = new CalendarModelImpl("America/Los_Angeles");

    manager.createCalendar("SRC_TZ", src);
    manager.createCalendar("DST_TZ", dst);
    manager.selectCalendar("SRC_TZ");

    src.createSingle(new EventSpec(
        "TzEvent",
        LocalDateTime.parse("2025-11-20T10:00"),
        LocalDateTime.parse("2025-11-20T11:00"),
        "", "", EventSpec.Status.PUBLIC, false
    ));

    String cmdLine = "copy events on 2025-11-20 --target DST_TZ to 2025-11-20";
    Command cmd = parser.parse(cmdLine);
    cmd.execute(manager, printStream);

    List<Event> copied = dst.eventsOn(LocalDate.parse("2025-11-20"));
    Assert.assertEquals(1, copied.size());
    Assert.assertEquals(LocalDateTime.parse("2025-11-20T07:00"), copied.get(0).start());
    Assert.assertEquals("TzEvent", copied.get(0).subject());
  }


  /**
   * Tests that copy events between preserves relative offsets for non-series events.
   */
  @Test
  public void testCopyEventsBetweenPreservesOffsetsForSingles() {
    CalendarModel src = new CalendarModelImpl("UTC");
    CalendarModel dst = new CalendarModelImpl("UTC");

    manager.createCalendar("SRC_OFF", src);
    manager.createCalendar("DST_OFF", dst);
    manager.selectCalendar("SRC_OFF");

    src.createSingle(new EventSpec(
        "E1",
        LocalDateTime.parse("2025-02-01T09:00"),
        LocalDateTime.parse("2025-02-01T10:00"),
        "", "", EventSpec.Status.PUBLIC, false
    ));
    src.createSingle(new EventSpec(
        "E2",
        LocalDateTime.parse("2025-02-03T15:00"),
        LocalDateTime.parse("2025-02-03T16:00"),
        "", "", EventSpec.Status.PUBLIC, false
    ));

    String cmdLine =
        "copy events between 2025-02-01 and 2025-02-10 --target DST_OFF to 2025-03-01";
    Command cmd = parser.parse(cmdLine);
    cmd.execute(manager, printStream);

    List<Event> day1 = dst.eventsOn(LocalDate.parse("2025-03-01"));
    Assert.assertEquals(1, day1.size());
    Assert.assertEquals("E1", day1.get(0).subject());
    Assert.assertEquals(LocalDateTime.parse("2025-03-01T09:00"), day1.get(0).start());

    List<Event> day2 = dst.eventsOn(LocalDate.parse("2025-03-03"));
    Assert.assertEquals(1, day2.size());
    Assert.assertEquals("E2", day2.get(0).subject());
    Assert.assertEquals(LocalDateTime.parse("2025-03-03T15:00"), day2.get(0).start());
  }

  /**
   * Tests that copy events between with an invalid date range is reported as a copy failure.
   */
  @Test
  public void testCopyEventsBetweenInvalidRangeReportsError() {
    CalendarModel src = new CalendarModelImpl("UTC");
    CalendarModel dst = new CalendarModelImpl("UTC");

    manager.createCalendar("SRC_BAD", src);
    manager.createCalendar("DST_BAD", dst);
    manager.selectCalendar("SRC_BAD");

    String cmdLine =
        "copy events between 2025-11-25 and 2025-11-20 --target DST_BAD to 2025-12-01";
    Command cmd = parser.parse(cmdLine);
    cmd.execute(manager, printStream);

    String out = outputStream.toString();
    Assert.assertTrue(out.contains("Copy failed"));
  }

  /**
   * Tests that copying to a non-existent target calendar reports an error.
   */
  @Test
  public void testCopyEventsToMissingTargetCalendar() {
    CalendarModel src = new CalendarModelImpl("UTC");
    manager.createCalendar("SRC_ONLY", src);
    manager.selectCalendar("SRC_ONLY");

    src.createSingle(new EventSpec(
        "SoloEvent",
        LocalDateTime.parse("2025-11-20T10:00"),
        LocalDateTime.parse("2025-11-20T11:00"),
        "", "",
        EventSpec.Status.PUBLIC,
        false
    ));

    String cmdLine =
        "copy event \"SoloEvent\" on 2025-11-20T10:00 --target NO_SUCH_CAL to 2025-11-21T10:00";
    Command cmd = parser.parse(cmdLine);
    cmd.execute(manager, printStream);

    String out = outputStream.toString();
    Assert.assertTrue(out.contains("Copy failed"));
  }

  /**
   * Tests that copying a single instance of a series event works.
   */
  @Test
  public void testCopySingleInstanceFromSeries() {
    CalendarModel src = new CalendarModelImpl("UTC");
    CalendarModel dst = new CalendarModelImpl("UTC");

    manager.createCalendar("SRC_SERIES", src);
    manager.createCalendar("DST_SERIES", dst);
    manager.selectCalendar("SRC_SERIES");

    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.MONDAY);
    days.add(DayOfWeek.WEDNESDAY);

    LocalDateTime start = LocalDateTime.parse("2025-03-03T09:00");
    LocalDateTime end = LocalDateTime.parse("2025-03-03T10:00");

    SeriesRule rule = new SeriesRule(days, 6, null, start.toLocalTime());
    src.createSeries(new EventSpec(
            "SeriesMeeting",
            start,
            end,
            "",
            "",
            EventSpec.Status.PUBLIC,
            false),
        rule
    );

    String cmdLine =
        "copy event \"SeriesMeeting\" on 2025-03-10T09:00 --target DST_SERIES to 2025-03-20T09:00";
    Command cmd = parser.parse(cmdLine);
    cmd.execute(manager, printStream);

    List<Event> copiedDay = dst.eventsOn(LocalDate.parse("2025-03-20"));
    Assert.assertEquals(1, copiedDay.size());
    Assert.assertEquals("SeriesMeeting", copiedDay.get(0).subject());
    Assert.assertEquals(LocalDateTime.parse("2025-03-20T09:00"), copiedDay.get(0).start());
  }

  /**
   * Tests that copy events on a date copies series occurrences as well as singles.
   */
  @Test
  public void testCopyEventsOnDateWithSeriesOccurrences() {
    CalendarModel src = new CalendarModelImpl("UTC");
    CalendarModel dst = new CalendarModelImpl("UTC");

    manager.createCalendar("SRC_SER_ON", src);
    manager.createCalendar("DST_SER_ON", dst);
    manager.selectCalendar("SRC_SER_ON");

    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.MONDAY);

    LocalDateTime seriesStart = LocalDateTime.parse("2025-03-03T09:00");
    LocalDateTime seriesEnd = LocalDateTime.parse("2025-03-03T10:00");
    SeriesRule rule = new SeriesRule(days, 4, null, seriesStart.toLocalTime());
    src.createSeries(new EventSpec(
            "SeriesEvent",
            seriesStart,
            seriesEnd,
            "",
            "",
            EventSpec.Status.PUBLIC,
            false),
        rule
    );

    src.createSingle(new EventSpec(
        "SingleEvent",
        LocalDateTime.parse("2025-03-03T11:00"),
        LocalDateTime.parse("2025-03-03T12:00"),
        "",
        "",
        EventSpec.Status.PUBLIC,
        false
    ));

    String cmdLine =
        "copy events on 2025-03-03 --target DST_SER_ON to 2025-04-01";
    Command cmd = parser.parse(cmdLine);
    cmd.execute(manager, printStream);

    List<Event> copied = dst.eventsOn(LocalDate.parse("2025-04-01"));
    boolean hasSeries = false;
    boolean hasSingle = false;
    for (Event e : copied) {
      if (e.subject().equals("SeriesEvent")) {
        hasSeries = true;
      }
      if (e.subject().equals("SingleEvent")) {
        hasSingle = true;
      }
    }
    Assert.assertTrue(hasSeries);
    Assert.assertTrue(hasSingle);
  }

  /**
   * Tests that copy events between with a series only copies occurrences in range
   * and preserves their relative offset to the target start date.
   */
  @Test
  public void testCopyEventsBetweenWithSeriesOccurrences() {
    CalendarModel src = new CalendarModelImpl("UTC");
    CalendarModel dst = new CalendarModelImpl("UTC");

    manager.createCalendar("SRC_SER_RANGE", src);
    manager.createCalendar("DST_SER_RANGE", dst);
    manager.selectCalendar("SRC_SER_RANGE");

    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.MONDAY);
    days.add(DayOfWeek.WEDNESDAY);

    LocalDateTime start = LocalDateTime.parse("2025-03-03T09:00");
    LocalDateTime end = LocalDateTime.parse("2025-03-03T10:00");
    SeriesRule rule = new SeriesRule(days, 10, null, start.toLocalTime());
    src.createSeries(new EventSpec(
            "RangeSeries",
            start,
            end,
            "",
            "",
            EventSpec.Status.PUBLIC,
            false),
        rule
    );

    String cmdLine =
        "copy events between 2025-03-10 and 2025-03-17 --target DST_SER_RANGE to 2025-04-01";
    Command cmd = parser.parse(cmdLine);
    cmd.execute(manager, printStream);

    LocalDate[] expectedDates = new LocalDate[] {
        LocalDate.parse("2025-04-01"),
        LocalDate.parse("2025-04-03"),
        LocalDate.parse("2025-04-08")
    };

    for (LocalDate d : expectedDates) {
      List<Event> dayEvents = dst.eventsOn(d);
      boolean found = false;
      for (Event e : dayEvents) {
        if (e.subject().equals("RangeSeries")) {
          found = true;
          break;
        }
      }
      Assert.assertTrue("Expected RangeSeries occurrence on " + d, found);
    }
  }

  /**
   * Tests that copy events between with a series does not copy occurrences outside the range.
   */
  @Test
  public void testCopyEventsBetweenWithSeriesDoesNotCopyOutsideRange() {
    CalendarModel src = new CalendarModelImpl("UTC");
    CalendarModel dst = new CalendarModelImpl("UTC");

    manager.createCalendar("SRC_SER_OUT", src);
    manager.createCalendar("DST_SER_OUT", dst);
    manager.selectCalendar("SRC_SER_OUT");

    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.MONDAY);

    LocalDateTime start = LocalDateTime.parse("2025-03-03T09:00");
    LocalDateTime end = LocalDateTime.parse("2025-03-03T10:00");
    SeriesRule rule = new SeriesRule(days, 8, null, start.toLocalTime());
    src.createSeries(new EventSpec(
            "LongSeries",
            start,
            end,
            "",
            "",
            EventSpec.Status.PUBLIC,
            false),
        rule
    );

    String cmdLine =
        "copy events between 2025-03-17 and 2025-03-24 --target DST_SER_OUT to 2025-04-01";
    Command cmd = parser.parse(cmdLine);
    cmd.execute(manager, printStream);

    List<Event> d1 = dst.eventsOn(LocalDate.parse("2025-04-01"));
    List<Event> d2 = dst.eventsOn(LocalDate.parse("2025-04-08"));

    boolean hasFirst = false;
    for (Event e : d1) {
      if (e.subject().equals("LongSeries")) {
        hasFirst = true;
        break;
      }
    }
    boolean hasSecond = false;
    for (Event e : d2) {
      if (e.subject().equals("LongSeries")) {
        hasSecond = true;
        break;
      }
    }

    Assert.assertTrue(hasFirst);
    Assert.assertTrue(hasSecond);

    List<Event> outside = dst.eventsOn(LocalDate.parse("2025-04-15"));
    boolean hasOutside = false;
    for (Event e : outside) {
      if (e.subject().equals("LongSeries")) {
        hasOutside = true;
        break;
      }
    }
    Assert.assertFalse(hasOutside);
  }

  /**
   * Tests that when copying a partially overlapping series in a range,
   * only overlapping occurrences are copied, and they remain a series
   * in the destination calendar.
   */
  @Test
  public void testCopyEventsBetweenPreservesSeriesForOverlappingRange() {
    CalendarModel src = new CalendarModelImpl("UTC");
    CalendarModel dst = new CalendarModelImpl("UTC");

    manager.createCalendar("SRC_SERIES_RANGE", src);
    manager.createCalendar("DST_SERIES_RANGE", dst);

    manager.selectCalendar("SRC_SERIES_RANGE");

    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.MONDAY);
    days.add(DayOfWeek.WEDNESDAY);

    LocalDateTime firstStart = LocalDateTime.parse("2025-03-03T09:00");
    LocalDateTime firstEnd = LocalDateTime.parse("2025-03-03T10:00");

    SeriesRule rule = new SeriesRule(days, 6, null, firstStart.toLocalTime());
    src.createSeries(
        new EventSpec(
            "Team Sync",
            firstStart,
            firstEnd,
            "",
            "",
            EventSpec.Status.PUBLIC,
            false
        ),
        rule
    );

    String cmdLine =
        "copy events between 2025-03-08 and 2025-03-15 "
            + "--target DST_SERIES_RANGE to 2025-04-01";
    Command cmd = parser.parse(cmdLine);
    cmd.execute(manager, printStream);

    List<Event> day1 = dst.eventsOn(LocalDate.parse("2025-04-03"));
    List<Event> day2 = dst.eventsOn(LocalDate.parse("2025-04-05"));
    List<Event> dayOutside = dst.eventsOn(LocalDate.parse("2025-04-10"));

    boolean hasOnApr3 = day1.stream().anyMatch(e -> e.subject().equals("Team Sync"));
    boolean hasOnApr5 = day2.stream().anyMatch(e -> e.subject().equals("Team Sync"));
    boolean hasOnApr10 = dayOutside.stream().anyMatch(e -> e.subject().equals("Team Sync"));

    Assert.assertTrue("Expected Team Sync on 2025-04-03", hasOnApr3);
    Assert.assertTrue("Expected Team Sync on 2025-04-05", hasOnApr5);
    Assert.assertFalse("Did NOT expect Team Sync on 2025-04-10", hasOnApr10);

    manager.selectCalendar("DST_SERIES_RANGE");

    String editCmdLine =
        "edit series subject \"Team Sync\" from 2025-04-03T09:00 with \"Team Sync (Updated)\"";
    Command editCmd = parser.parse(editCmdLine);
    editCmd.execute(manager, printStream);

    day1 = dst.eventsOn(LocalDate.parse("2025-04-03"));
    day2 = dst.eventsOn(LocalDate.parse("2025-04-05"));

    boolean day1Updated = day1.stream().anyMatch(e -> e.subject().equals("Team Sync (Updated)"));
    boolean day2Updated = day2.stream().anyMatch(e -> e.subject().equals("Team Sync (Updated)"));

    Assert.assertTrue("Series subject not updated on 2025-04-03", day1Updated);
    Assert.assertTrue("Series subject not updated on 2025-04-05", day2Updated);
  }
}