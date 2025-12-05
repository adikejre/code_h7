import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import calendar.gui.Features;
import calendar.gui.GuiController;
import calendar.manager.CalendarManager;
import calendar.manager.CalendarManagerImpl;
import calendar.model.CalendarModel;
import calendar.model.EventSpec;
import calendar.model.impl.CalendarModelImpl;
import calendar.model.impl.Event;
import calendar.model.impl.SeriesRule;
import calendar.view.EventDetails;
import calendar.view.EventEditDetails;
import calendar.view.ViewInterface;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests the GuiController logic.
 */
public class GuiControllerTest {

  private CalendarManager manager;
  private FakeView view;
  private GuiController controller;

  /**
   * Simple fake view used to drive the controller and
   * record what the controller tells the view.
   */
  private static class FakeView implements ViewInterface {

    LocalDate selectedDate = LocalDate.of(2025, 11, 10);
    String nextCalendarName;
    String nextTimezone;
    String nextSelectedCalendarName;
    EventDetails nextEventDetails;
    EventEditDetails nextEditDetails;

    String lastCalendarName;
    String lastCalendarTimezone;
    String lastEventsDisplay;
    final List<String> messages = new ArrayList<>();

    Features features;

    @Override
    public void showMessage(String message) {
      messages.add(message);
    }

    @Override
    public LocalDate getSelectedDate() {
      return selectedDate;
    }

    @Override
    public void setCurrentCalendar(String name, String timezone) {
      this.lastCalendarName = name;
      this.lastCalendarTimezone = timezone;
    }

    @Override
    public void setEventsDisplay(String eventsText) {
      this.lastEventsDisplay = eventsText;
    }

    @Override
    public void updateSelectedDateLabel(LocalDate date) {
      this.selectedDate = date;
    }

    @Override
    public String promptForCalendarName() {
      return nextCalendarName;
    }

    @Override
    public String promptForTimezone(String defaultTimezone) {
      return nextTimezone != null ? nextTimezone : defaultTimezone;
    }

    @Override
    public String promptToSelectCalendar(String[] availableCalendars) {
      return nextSelectedCalendarName;
    }

    @Override
    public EventDetails promptForEventCreation(LocalDate defaultDate) {
      return nextEventDetails;
    }

    @Override
    public EventEditDetails promptForEventEdit() {
      return nextEditDetails;
    }

    @Override
    public EventEditDetails showEventEditDialog(Event event) {
      return nextEditDetails;
    }

    @Override
    public void addFeatures(Features features) {
      this.features = features;
    }

    @Override
    public void makeVisible() {
    }

    String getLastMessage() {
      return messages.isEmpty() ? null : messages.get(messages.size() - 1);
    }
  }

  /**
   * Initializes a fresh CalendarManager, a FakeView, and a new GuiController
   * before each test. Ensures every test runs with a clean controller–view–model
   * setup.
   */
  @Before
  public void setUp() {
    manager = new CalendarManagerImpl();
    view = new FakeView();
    controller = new GuiController(manager, view);
  }

  /**
   * The controller constructor should create and select a default calendar
   * in the system timezone.
   */
  @Test
  public void testDefaultCalendarCreatedOnStartup() {
    Set<String> names = manager.getAllCalendarNames();
    assertTrue(names.contains("Default"));
    assertEquals("Default", view.lastCalendarName);
    assertNotNull(manager.getSelectedCalendar());
  }

  /**
   * Creating a new calendar via the controller should add it to the manager.
   */
  @Test
  public void testCreateCalendarSuccess() {
    view.nextCalendarName = "Work";
    view.nextTimezone = "UTC";

    controller.createCalendar();

    assertTrue(manager.getAllCalendarNames().contains("Work"));
    boolean hasSuccess = view.messages.stream()
        .anyMatch(m -> m.contains("created successfully"));
    assertTrue(hasSuccess);
  }

  /**
   * Attempting to create a calendar with a duplicate name should fail gracefully.
   */
  @Test
  public void testCreateCalendarDuplicateName() {
    manager.createCalendar("Work", new CalendarModelImpl("UTC"));
    view.nextCalendarName = "Work";
    view.nextTimezone = "UTC";
    controller.createCalendar();
    int beforeCount = manager.getAllCalendarNames().size();
    int afterCount = manager.getAllCalendarNames().size();
    assertEquals(beforeCount, afterCount);

    boolean duplicateMsg = view.messages.stream()
        .anyMatch(m -> m.contains("already exists"));
    assertTrue(duplicateMsg);
  }

  /**
   * Selecting a calendar via the controller should update the manager and view.
   */
  @Test
  public void testSelectCalendarChangesCurrentCalendar() {
    CalendarModel workModel = new CalendarModelImpl("UTC");
    manager.createCalendar("Work", workModel);

    view.nextSelectedCalendarName = "Work";

    controller.selectCalendar();

    assertEquals(workModel, manager.getSelectedCalendar());
    assertEquals("Work", view.lastCalendarName);
  }

  /**
   * Creating a single non-recurring event via the controller should
   * end up in the selected calendar on that date.
   */
  @Test
  public void testCreateSingleEventThroughController() {
    LocalDate date = LocalDate.of(2025, 11, 20);
    view.selectedDate = date;

    LocalDateTime start = date.atTime(10, 0);
    LocalDateTime end = date.atTime(11, 0);

    view.nextEventDetails = new EventDetails(
        "Team Meeting",
        start,
        end,
        "weekly sync",
        "Room 101",
        "PUBLIC",
        false,
        false,
        "",
        null,
        null
    );


    controller.createEvent();

    List<Event> events = manager.getSelectedCalendar().eventsOn(date);
    assertEquals(1, events.size());
    Event e = events.get(0);
    assertEquals("Team Meeting", e.subject());
    assertEquals(start, e.start());
    assertEquals(end, e.end());
    assertEquals("Room 101", e.location());
  }

  /**
   * Creating a recurring series (until a date) via the controller should
   * create multiple events on appropriate weekdays.
   */
  @Test
  public void testCreateRecurringEventSeriesUntil() {
    LocalDate startDate = LocalDate.of(2025, 11, 3);
    view.selectedDate = startDate;

    LocalDateTime start = startDate.atTime(9, 0);
    LocalDateTime end = startDate.atTime(10, 0);

    LocalDate until = startDate.plusWeeks(3);

    view.nextEventDetails = new EventDetails(
        "Standup",
        start,
        end,
        "",
        "",
        "PUBLIC",
        false,
        true,
        "MW",
        null,
        until
    );


    controller.createEvent();

    CalendarModel model = manager.getSelectedCalendar();
    int count = 0;
    LocalDate d = startDate;
    while (!d.isAfter(until)) {
      count += model.eventsOn(d).size();
      d = d.plusDays(1);
    }

    assertTrue("Expected multiple occurrences of recurring event", count >= 4);
  }

  /**
   * Editing a single event instance via the controller should only
   * change that one.
   */
  @Test
  public void testEditEventInstance() {
    CalendarModel model = manager.getSelectedCalendar();

    LocalDate date = LocalDate.of(2025, 11, 25);
    LocalDateTime start = date.atTime(14, 0);
    LocalDateTime end = date.atTime(15, 0);

    model.createSingle(new calendar.model.EventSpec(
        "Original",
        start,
        end,
        "",
        "",
        calendar.model.EventSpec.Status.PUBLIC,
        false
    ));

    view.nextEditDetails = new EventEditDetails(
        "Original",
        start,
        end,
        "subject",
        "Updated",
        "INSTANCE"
    );

    controller.editEvent();

    List<Event> events = model.eventsOn(date);
    assertEquals(1, events.size());
    assertEquals("Updated", events.get(0).subject());
  }

  /**
   * Editing FROM_HERE via the controller should change this and future
   * instances but not earlier ones.
   */
  @Test
  public void testEditEventsFromHere() {
    CalendarModel model = manager.getSelectedCalendar();

    LocalDate first = LocalDate.of(2025, 11, 3);
    LocalDateTime start = first.atTime(9, 0);
    LocalDateTime end = first.atTime(10, 0);

    java.util.Set<java.time.DayOfWeek> days =
        java.util.Collections.singleton(java.time.DayOfWeek.MONDAY);

    calendar.model.impl.SeriesRule rule =
        new calendar.model.impl.SeriesRule(days, 4, null, start.toLocalTime());

    model.createSeries(new calendar.model.EventSpec(
            "Lecture",
            start,
            end,
            "",
            "",
            calendar.model.EventSpec.Status.PUBLIC,
            false),
        rule);

    LocalDate third = first.plusWeeks(2);
    LocalDateTime thirdStart = third.atTime(9, 0);

    view.nextEditDetails = new EventEditDetails(
        "Lecture",
        thirdStart,
        thirdStart.plusHours(1),
        "subject",
        "Updated Lecture",
        "FROM_HERE"
    );

    controller.editEvent();

    assertEquals("Lecture",
        model.eventsOn(first).get(0).subject());

    assertEquals("Updated Lecture",
        model.eventsOn(third).get(0).subject());
    assertEquals("Updated Lecture",
        model.eventsOn(third.plusWeeks(1)).get(0).subject());
  }

  /**
   * Editing WHOLE_SERIES via the controller should change all instances.
   */
  @Test
  public void testEditWholeSeries() {
    CalendarModel model = manager.getSelectedCalendar();

    LocalDate first = LocalDate.of(2025, 11, 5);
    LocalDateTime start = first.atTime(13, 0);
    LocalDateTime end = first.atTime(14, 0);

    java.util.Set<java.time.DayOfWeek> days =
        java.util.Collections.singleton(java.time.DayOfWeek.WEDNESDAY);

    calendar.model.impl.SeriesRule rule =
        new calendar.model.impl.SeriesRule(days, 3, null, start.toLocalTime());

    model.createSeries(new calendar.model.EventSpec(
            "Seminar",
            start,
            end,
            "",
            "",
            calendar.model.EventSpec.Status.PUBLIC,
            false),
        rule);

    view.nextEditDetails = new EventEditDetails(
        "Seminar",
        start,
        end,
        "subject",
        "Updated Seminar",
        "WHOLE_SERIES"
    );

    controller.editEvent();

    assertEquals("Updated Seminar",
        model.eventsOn(first).get(0).subject());
    assertEquals("Updated Seminar",
        model.eventsOn(first.plusWeeks(1)).get(0).subject());
    assertEquals("Updated Seminar",
        model.eventsOn(first.plusWeeks(2)).get(0).subject());
  }

  /**
   * onDateSelected should refresh the events shown for that date.
   */
  @Test
  public void testOnDateSelectedRefreshesEvents() {
    CalendarModel model = manager.getSelectedCalendar();

    LocalDate date = LocalDate.of(2025, 11, 15);
    LocalDateTime start = date.atTime(10, 0);
    LocalDateTime end = date.atTime(11, 0);

    model.createSingle(new calendar.model.EventSpec(
        "Brunch",
        start,
        end,
        "",
        "",
        calendar.model.EventSpec.Status.PUBLIC,
        false
    ));

    view.selectedDate = date;

    controller.onDateSelected(date);

    assertNotNull(view.lastEventsDisplay);
    assertTrue(view.lastEventsDisplay.contains("Brunch"));
  }

  /**
   * onEventClicked should locate the corresponding event and perform the
   * requested edit via showEventEditDialog.
   */
  @Test
  public void testOnEventClickedEditsSelectedEvent() {
    CalendarModel model = manager.getSelectedCalendar();

    LocalDate date = LocalDate.of(2025, 11, 18);
    LocalDateTime start = date.atTime(16, 0);
    LocalDateTime end = date.atTime(17, 0);

    model.createSingle(new calendar.model.EventSpec(
        "Review",
        start,
        end,
        "",
        "",
        calendar.model.EventSpec.Status.PUBLIC,
        false
    ));

    view.selectedDate = date;
    controller.viewEventsOnSelectedDate();

    view.nextEditDetails = new EventEditDetails(
        "Review",
        start,
        end,
        "location",
        "Conference Room B",
        "INSTANCE"
    );

    controller.onEventClicked("Review");

    Event updated = model.eventsOn(date).get(0);
    assertEquals("Conference Room B", updated.location());
  }

  @Test
  public void testCreateAllDayRecurringSeriesFornTimesViaGui() {
    LocalDate baseDate = LocalDate.of(2025, 11, 3);
    view.selectedDate = baseDate;

    LocalDateTime start = baseDate.atTime(0, 0);
    LocalDateTime end = start.plusHours(1);
    view.nextEventDetails = new EventDetails(
        "AllDay Standup",
        start,
        end,
        "daily sync",
        "Room 101",
        "PUBLIC",
        true,
        true,
        "MW",
        3,
        null
    );

    controller.createEvent();

    CalendarModel model = manager.getSelectedCalendar();

    int count = model.eventsBetween(
        baseDate.atStartOfDay(),
        baseDate.plusDays(14).atTime(23, 59)
    ).size();

    org.junit.Assert.assertEquals(3, count);
  }

  @Test
  public void testCreateAllDayRecurringSeriesUntilDateViaGui() {
    LocalDate baseDate = LocalDate.of(2025, 11, 3);
    view.selectedDate = baseDate;

    LocalDateTime start = baseDate.atTime(0, 0);
    LocalDateTime end = start.plusHours(1);

    LocalDate until = baseDate.plusWeeks(2);
    view.nextEventDetails = new EventDetails(
        "AllDay Workshop",
        start,
        end,
        "training",
        "Lab A",
        "PUBLIC",
        true,
        true,
        "MWF",
        null,
        until
    );

    controller.createEvent();

    CalendarModel model = manager.getSelectedCalendar();

    List<calendar.model.impl.Event> events = model.eventsBetween(
        baseDate.atStartOfDay(),
        until.atTime(23, 59)
    );

    org.junit.Assert.assertFalse(events.isEmpty());
    for (calendar.model.impl.Event e : events) {
      java.time.DayOfWeek dow = e.start().getDayOfWeek();
      org.junit.Assert.assertTrue(
          dow == java.time.DayOfWeek.MONDAY
              || dow == java.time.DayOfWeek.WEDNESDAY
              || dow == java.time.DayOfWeek.FRIDAY
      );
    }
  }

  @Test
  public void testCreateTimedRecurringSeriesFornTimesViaGui() {
    LocalDate baseDate = LocalDate.of(2025, 11, 3);
    view.selectedDate = baseDate;

    LocalDateTime start = baseDate.atTime(9, 0);
    LocalDateTime end = baseDate.atTime(10, 0);

    view.nextEventDetails = new EventDetails(
        "Morning Standup",
        start,
        end,
        "dev sync",
        "Zoom",
        "PUBLIC",
        false,
        true,
        "TR",
        4,
        null
    );

    controller.createEvent();

    CalendarModel model = manager.getSelectedCalendar();

    List<calendar.model.impl.Event> events = model.eventsBetween(
        baseDate.atStartOfDay(),
        baseDate.plusWeeks(2).atTime(23, 59)
    );

    long matching = events.stream()
        .filter(e -> e.subject().equals("Morning Standup"))
        .count();

    org.junit.Assert.assertEquals(4, matching);

    for (calendar.model.impl.Event e : events) {
      if (!e.subject().equals("Morning Standup")) {
        continue;
      }
      org.junit.Assert.assertEquals(start.toLocalTime(), e.start().toLocalTime());
      org.junit.Assert.assertEquals(end.toLocalTime(), e.end().toLocalTime());

      java.time.DayOfWeek dow = e.start().getDayOfWeek();
      org.junit.Assert.assertTrue(
          dow == java.time.DayOfWeek.TUESDAY
              || dow == java.time.DayOfWeek.THURSDAY
      );
    }
  }

  @Test
  public void testCreateEventReturnsImmediatelyWhenDetailsNull() {
    view.nextEventDetails = null;

    controller.createEvent();

    CalendarModel model = manager.getSelectedCalendar();
    List<calendar.model.impl.Event> events = model.eventsBetween(
        LocalDate.now().atStartOfDay(),
        LocalDate.now().plusDays(1).atStartOfDay()
    );

    org.junit.Assert.assertTrue(events.isEmpty());
  }

  @Test
  public void testCreateNonRecurringAllDayEventViaGui() {
    LocalDate date = LocalDate.of(2025, 11, 3);
    view.selectedDate = date;

    LocalDateTime start = date.atStartOfDay();
    LocalDateTime end = start.plusHours(1);

    view.nextEventDetails = new EventDetails(
        "Holiday",
        start,
        end,
        "day off",
        "Home",
        "PUBLIC",
        true,
        false,
        null,
        null,
        null
    );

    controller.createEvent();

    CalendarModel model = manager.getSelectedCalendar();
    List<calendar.model.impl.Event> events = model.eventsOn(date);

    org.junit.Assert.assertEquals(1, events.size());

    calendar.model.impl.Event e = events.get(0);
    org.junit.Assert.assertEquals("Holiday", e.subject());
    org.junit.Assert.assertTrue(e.allDay());
  }

  @Test
  public void testCreateNonRecurringTimedEventViaGui() {
    LocalDate date = LocalDate.of(2025, 11, 3);
    view.selectedDate = date;

    LocalDateTime start = date.atTime(9, 0);
    LocalDateTime end = date.atTime(10, 0);

    view.nextEventDetails = new EventDetails(
        "Doctor Appointment",
        start,
        end,
        "check up",
        "Clinic",
        "PRIVATE",
        false,
        false,
        null,
        null,
        null
    );

    controller.createEvent();

    CalendarModel model = manager.getSelectedCalendar();
    List<calendar.model.impl.Event> events = model.eventsOn(date);

    org.junit.Assert.assertEquals(1, events.size());

    calendar.model.impl.Event e = events.get(0);
    org.junit.Assert.assertEquals("Doctor Appointment", e.subject());
    org.junit.Assert.assertEquals(start, e.start());
    org.junit.Assert.assertEquals(end, e.end());
    org.junit.Assert.assertFalse(e.allDay());
  }

  @Test
  public void testOnEventClickedWhenUserCancelsNoUpdate() {
    FakeView fv = (FakeView) view;
    LocalDate date = LocalDate.of(2025, 11, 21);
    fv.selectedDate = date;

    CalendarModel model = manager.getSelectedCalendar();
    LocalDateTime start = LocalDateTime.of(2025, 11, 21, 9, 0);
    LocalDateTime end = LocalDateTime.of(2025, 11, 21, 10, 0);

    model.createSingle(new EventSpec(
        "CancelableEvent",
        start,
        end,
        "",
        "",
        EventSpec.Status.PUBLIC,
        false
    ));

    controller.viewEventsOnSelectedDate();

    fv.nextEditDetails = null;

    controller.onEventClicked("CancelableEvent");

    List<Event> events = model.eventsOn(date);
    assertEquals(1, events.size());
    assertEquals("CancelableEvent", events.get(0).subject());
  }

  @Test
  public void testOnEventClickedEditsFromHere() {
    FakeView fv = (FakeView) view;
    CalendarModel model = manager.getSelectedCalendar();

    LocalDate first = LocalDate.of(2025, 11, 3);
    LocalDateTime start = LocalDateTime.of(2025, 11, 3, 9, 0);
    LocalDateTime end = LocalDateTime.of(2025, 11, 3, 10, 0);

    Set<DayOfWeek> days = new java.util.HashSet<>();
    days.add(DayOfWeek.MONDAY);
    SeriesRule rule = new SeriesRule(days, 3, null, start.toLocalTime());

    model.createSeries(new EventSpec(
        "SeriesEvent",
        start,
        end,
        "",
        "",
        EventSpec.Status.PUBLIC,
        false
    ), rule);

    LocalDate second = first.plusWeeks(1);
    fv.selectedDate = second;
    controller.viewEventsOnSelectedDate();

    LocalDateTime secondStart = start.plusWeeks(1);
    LocalDateTime secondEnd = end.plusWeeks(1);

    fv.nextEditDetails = new EventEditDetails(
        "SeriesEvent",
        secondStart,
        secondEnd,
        "subject",
        "UpdatedFromHere",
        "FROM_HERE"
    );

    controller.onEventClicked("SeriesEvent");

    List<Event> firstDayEvents = model.eventsOn(first);
    assertEquals("SeriesEvent", firstDayEvents.get(0).subject());

    List<Event> secondDayEvents = model.eventsOn(second);
    assertEquals("UpdatedFromHere", secondDayEvents.get(0).subject());

    List<Event> thirdDayEvents = model.eventsOn(first.plusWeeks(2));
    assertEquals("UpdatedFromHere", thirdDayEvents.get(0).subject());
  }

  @Test
  public void testOnEventClickedEditsWholeSeries() {
    FakeView fv = (FakeView) view;
    CalendarModel model = manager.getSelectedCalendar();

    LocalDate first = LocalDate.of(2025, 11, 5);
    LocalDateTime start = LocalDateTime.of(2025, 11, 5, 16, 0);
    LocalDateTime end = LocalDateTime.of(2025, 11, 5, 17, 0);

    Set<DayOfWeek> days = new java.util.HashSet<>();
    days.add(DayOfWeek.WEDNESDAY);
    SeriesRule rule = new SeriesRule(days, 3, null, start.toLocalTime());

    model.createSeries(new EventSpec(
        "WholeSeriesEvent",
        start,
        end,
        "",
        "",
        EventSpec.Status.PUBLIC,
        false
    ), rule);

    fv.selectedDate = first;
    controller.viewEventsOnSelectedDate();

    fv.nextEditDetails = new EventEditDetails(
        "WholeSeriesEvent",
        start,
        end,
        "subject",
        "UpdatedSeries",
        "WHOLE_SERIES"
    );

    controller.onEventClicked("WholeSeriesEvent");

    List<Event> day1 = model.eventsOn(first);
    List<Event> day2 = model.eventsOn(first.plusWeeks(1));
    List<Event> day3 = model.eventsOn(first.plusWeeks(2));

    assertEquals("UpdatedSeries", day1.get(0).subject());
    assertEquals("UpdatedSeries", day2.get(0).subject());
    assertEquals("UpdatedSeries", day3.get(0).subject());
  }

  @Test
  public void testOnEventClickedEventNotFound() {

    CalendarModel model = manager.getSelectedCalendar();
    LocalDateTime s = LocalDateTime.of(2025, 11, 10, 10, 0);
    LocalDateTime e = LocalDateTime.of(2025, 11, 10, 11, 0);
    model.createSingle(new EventSpec("Meeting", s, e, "", "", EventSpec.Status.PUBLIC, false));

    controller.viewEventsOnSelectedDate();

    controller.onEventClicked("Different Name");
    FakeView fv = (FakeView) view;
    assertEquals("Could not find the selected event.", fv.getLastMessage());
  }

  @Test
  public void testOnEventClickedEditDialogReturnsNull() {
    FakeView fv = (FakeView) view;

    CalendarModel model = manager.getSelectedCalendar();
    LocalDateTime s = LocalDateTime.of(2025, 11, 10, 9, 0);
    LocalDateTime e = LocalDateTime.of(2025, 11, 10, 10, 0);
    model.createSingle(new EventSpec("Task", s, e, "", "", EventSpec.Status.PUBLIC, false));

    controller.viewEventsOnSelectedDate();
    fv.nextEditDetails = null;
    controller.onEventClicked("Task");
    assertNull(fv.getLastMessage());
  }

  @Test
  public void testOnEventClickedEditInstance() {
    FakeView fv = (FakeView) view;

    CalendarModel model = manager.getSelectedCalendar();
    LocalDateTime s = LocalDateTime.of(2025, 11, 10, 9, 0);
    LocalDateTime e = LocalDateTime.of(2025, 11, 10, 10, 0);
    model.createSingle(new EventSpec("Lecture", s, e, "", "", EventSpec.Status.PUBLIC, false));

    controller.viewEventsOnSelectedDate();

    fv.nextEditDetails = new EventEditDetails(
        "Lecture",
        s,
        e,
        "subject",
        "New Lecture",
        "INSTANCE"
    );

    controller.onEventClicked("Lecture");

    assertEquals("Event updated successfully!", fv.getLastMessage());
    assertEquals("New Lecture", model.eventsOn(LocalDate.of(2025, 11, 10)).get(0).subject());
  }


  @Test
  public void testOnEventClickedEditFromHere() {
    FakeView fv = (FakeView) view;

    Set<DayOfWeek> days = Set.of(DayOfWeek.MONDAY);
    LocalDateTime start = LocalDateTime.of(2025, 11, 10, 10, 0);
    LocalDateTime end = start.plusHours(1);
    SeriesRule rule = new SeriesRule(days, 3, null, start.toLocalTime());
    manager.getSelectedCalendar()
        .createSeries(new EventSpec("SeriesEvent", start, end, "", "",
            EventSpec.Status.PUBLIC, false), rule);

    controller.viewEventsOnSelectedDate();

    LocalDateTime fromHereStart = start.plusWeeks(1);

    fv.nextEditDetails = new EventEditDetails(
        "SeriesEvent",
        fromHereStart,
        null,
        "subject",
        "UpdatedName",
        "FROM_HERE"
    );

    controller.onEventClicked("SeriesEvent");

    assertEquals("Event updated successfully!", fv.getLastMessage());
  }


  @Test
  public void testOnEventClickedEditWholeSeries() {
    FakeView fv = (FakeView) view;

    Set<DayOfWeek> days = Set.of(DayOfWeek.MONDAY);
    LocalDateTime start = LocalDateTime.of(2025, 11, 10, 9, 0);
    LocalDateTime end = start.plusHours(1);
    SeriesRule rule = new SeriesRule(days, 3, null, start.toLocalTime());
    manager.getSelectedCalendar()
        .createSeries(new EventSpec("Block", start, end, "", "",
            EventSpec.Status.PUBLIC, false), rule);

    controller.viewEventsOnSelectedDate();

    fv.nextEditDetails = new EventEditDetails(
        "Block",
        start,
        null,
        "subject",
        "BlockUpdated",
        "WHOLE_SERIES"
    );

    controller.onEventClicked("Block");

    assertEquals("Event updated successfully!", fv.getLastMessage());
  }

  @Test
  public void testSelectCalendarNoCalendarsAvailable() throws Exception {
    CalendarManager emptyManager = new CalendarManagerImpl();
    FakeView fv = new FakeView();
    GuiController ctl = new GuiController(emptyManager, fv);

    java.lang.reflect.Field f =
        CalendarManagerImpl.class.getDeclaredField("calendars");
    f.setAccessible(true);
    ((java.util.Map<?, ?>) f.get(emptyManager)).clear();

    ctl.selectCalendar();

    assertEquals("No calendars available.", fv.getLastMessage());
  }
}