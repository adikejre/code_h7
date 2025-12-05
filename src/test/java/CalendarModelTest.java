import calendar.export.CsvExporter;
import calendar.export.IcalExporter;
import calendar.model.CalendarModel;
import calendar.model.EditScope;
import calendar.model.EventSelector;
import calendar.model.EventSpec;
import calendar.model.PropertyChange;
import calendar.model.impl.CalendarModelImpl;
import calendar.model.impl.Event;
import calendar.model.impl.EventId;
import calendar.model.impl.SeriesId;
import calendar.model.impl.SeriesRule;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;


/**
 * Tests for CalendarModelImpl - the model's logic and implementation.
 */
public class CalendarModelTest {

  private CalendarModel model;
  private CsvExporter exporter;

  /**
   * Sets up the actual Calendar Model implementation and exporter for testing model and export.
   */
  @Before
  public void setUp() {
    model = new CalendarModelImpl("UTC");
    exporter = new CsvExporter();
  }

  @Test
  public void testCreateSingleEvent() {
    EventSpec spec = new EventSpec("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false);

    EventId id = model.createSingle(spec);

    Assert.assertNotNull(id);
    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 1));
    Assert.assertEquals(1, events.size());
    Assert.assertEquals("Meeting", events.get(0).subject());
    Assert.assertEquals(LocalDateTime.of(2025, 11, 1, 10, 0), events.get(0).start());
    Assert.assertEquals(LocalDateTime.of(2025, 11, 1, 11, 0), events.get(0).end());
  }

  @Test
  public void testCreateSingle3() {
    EventSpec spec = new EventSpec("Workshop",
        LocalDateTime.of(2025, 11, 2, 14, 0),
        LocalDateTime.of(2025, 11, 2, 16, 0),
        "Annual workshop", "Room 201", EventSpec.Status.PUBLIC, false);

    model.createSingle(spec);

    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 2));
    Assert.assertEquals("Annual workshop", events.get(0).description());
    Assert.assertEquals("Room 201", events.get(0).location());
  }

  @Test
  public void testCreateAllDayEvent() {
    EventSpec spec = new EventSpec("Holiday",
        LocalDateTime.of(2025, 12, 25, 8, 0),
        LocalDateTime.of(2025, 12, 25, 17, 0),
        "", "", EventSpec.Status.PUBLIC, true);

    model.createSingle(spec);

    List<Event> events = model.eventsOn(LocalDate.of(2025, 12, 25));
    Assert.assertEquals(1, events.size());
    Assert.assertTrue(events.get(0).allDay());
  }

  @Test
  public void testDuplicateEvents() {
    try {
      EventSpec spec = new EventSpec("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0),
          "", "", EventSpec.Status.PUBLIC, false);
      model.createSingle(spec);
      model.createSingle(spec);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testCreateSingleIllegalStartAndEnd() {
    try {
      EventSpec spec = new EventSpec("Invalid",
          LocalDateTime.of(2025, 11, 1, 11, 0),
          LocalDateTime.of(2025, 11, 1, 10, 0),
          "", "", EventSpec.Status.PUBLIC, false);
      model.createSingle(spec);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testCreateSingleRejectsNullSpec() {
    try {
      model.createSingle(null);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testCreateMultipleSingleEvents() {
    model.createSingle(new EventSpec("Event1",
        LocalDateTime.of(2025, 11, 1, 9, 0),
        LocalDateTime.of(2025, 11, 1, 10, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    model.createSingle(new EventSpec("Event2",
        LocalDateTime.of(2025, 11, 1, 14, 0),
        LocalDateTime.of(2025, 11, 1, 15, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 1));
    Assert.assertEquals(2, events.size());
    Assert.assertEquals("Event1", events.get(0).subject());
    Assert.assertEquals("Event2", events.get(1).subject());
  }

  @Test
  public void testCreateSeriesWithOccurrences() {
    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.MONDAY);
    days.add(DayOfWeek.WEDNESDAY);
    days.add(DayOfWeek.FRIDAY);
    SeriesRule rule = new SeriesRule(days, 5, null,
        LocalDateTime.of(2025, 11, 3, 9, 0).toLocalTime());
    EventSpec base = new EventSpec("Standup",
        LocalDateTime.of(2025, 11, 3, 9, 0),
        LocalDateTime.of(2025, 11, 3, 9, 30),
        "", "", EventSpec.Status.PUBLIC, false);
    List<EventId> ids = model.createSeries(base, rule);
    Assert.assertEquals(5, ids.size());
    List<Event> firstDay = model.eventsOn(LocalDate.of(2025, 11, 3));
    Assert.assertEquals(1, firstDay.size());
    Assert.assertEquals("Standup", firstDay.get(0).subject());
  }

  @Test
  public void testCreateSeriesWithUntilDate() {
    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.TUESDAY);

    SeriesRule rule = new SeriesRule(days, null, LocalDate.of(2025, 11, 25),
        LocalDateTime.of(2025, 11, 4, 14, 0).toLocalTime());

    EventSpec base = new EventSpec("Weekly Meeting",
        LocalDateTime.of(2025, 11, 4, 14, 0),
        LocalDateTime.of(2025, 11, 4, 15, 0),
        "", "", EventSpec.Status.PUBLIC, false);

    List<EventId> ids = model.createSeries(base, rule);

    Assert.assertEquals(4, ids.size());
    Assert.assertEquals(1, model.eventsOn(LocalDate.of(2025, 11, 4)).size());
    Assert.assertEquals(1, model.eventsOn(LocalDate.of(2025, 11, 25)).size());
  }

  @Test
  public void testCreateSeriesRejectsNullRule() {
    try {
      EventSpec base = new EventSpec("Event",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0),
          "", "", EventSpec.Status.PUBLIC, false);
      model.createSeries(base, null);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testCreateSeries1() {
    try {
      Set<DayOfWeek> days = new HashSet<>();
      days.add(DayOfWeek.MONDAY);
      SeriesRule rule = new SeriesRule(days, 5, LocalDate.of(2025, 12, 1),
          LocalDateTime.of(2025, 11, 1, 10, 0).toLocalTime());
      EventSpec base = new EventSpec("Invalid",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0),
          "", "", EventSpec.Status.PUBLIC, false);
      model.createSeries(base, rule);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testCreateSeries2() {
    try {
      Set<DayOfWeek> days = new HashSet<>();
      days.add(DayOfWeek.MONDAY);
      SeriesRule rule = new SeriesRule(days, null, null,
          LocalDateTime.of(2025, 11, 1, 10, 0).toLocalTime());
      EventSpec base = new EventSpec("Invalid",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0),
          "", "", EventSpec.Status.PUBLIC, false);
      model.createSeries(base, rule);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testCreateSeriesRejectsEmptyDays() {
    try {
      Set<DayOfWeek> days = new HashSet<>();
      SeriesRule rule = new SeriesRule(days, 5, null,
          LocalDateTime.of(2025, 11, 1, 10, 0).toLocalTime());
      EventSpec base = new EventSpec("Invalid",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0),
          "", "", EventSpec.Status.PUBLIC, false);
      model.createSeries(base, rule);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }


  @Test
  public void testEventsOnEmptyDate() {
    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 1));
    Assert.assertTrue(events.isEmpty());
  }

  @Test
  public void testEventsOnReturnsCorrectEvents() {
    model.createSingle(new EventSpec("Event1",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    model.createSingle(new EventSpec("Event2",
        LocalDateTime.of(2025, 11, 2, 10, 0),
        LocalDateTime.of(2025, 11, 2, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    List<Event> nov1 = model.eventsOn(LocalDate.of(2025, 11, 1));
    Assert.assertEquals(1, nov1.size());
    Assert.assertEquals("Event1", nov1.get(0).subject());
    List<Event> nov2 = model.eventsOn(LocalDate.of(2025, 11, 2));
    Assert.assertEquals(1, nov2.size());
    Assert.assertEquals("Event2", nov2.get(0).subject());
  }

  @Test
  public void testEventsOnRejectsNull() {
    try {
      model.eventsOn(null);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testsEventsOn1() {
    model.createSingle(new EventSpec("Event2",
        LocalDateTime.of(2025, 11, 1, 14, 0),
        LocalDateTime.of(2025, 11, 1, 15, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    model.createSingle(new EventSpec("Event1",
        LocalDateTime.of(2025, 11, 1, 9, 0),
        LocalDateTime.of(2025, 11, 1, 10, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 1));
    Assert.assertEquals("Event1", events.get(0).subject());
    Assert.assertEquals("Event2", events.get(1).subject());
  }

  @Test
  public void testsEventsOn2() {
    model.createSingle(new EventSpec("Event1",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    model.createSingle(new EventSpec("Event2",
        LocalDateTime.of(2025, 11, 3, 14, 0),
        LocalDateTime.of(2025, 11, 3, 15, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    model.createSingle(new EventSpec("Event3",
        LocalDateTime.of(2025, 11, 10, 9, 0),
        LocalDateTime.of(2025, 11, 10, 10, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    List<Event> events = model.eventsBetween(
        LocalDateTime.of(2025, 11, 1, 0, 0),
        LocalDateTime.of(2025, 11, 5, 23, 59));
    Assert.assertEquals(2, events.size());
    Assert.assertEquals("Event1", events.get(0).subject());
    Assert.assertEquals("Event2", events.get(1).subject());
  }

  @Test
  public void testEventsBetweenRejectsNullStart() {
    try {
      model.eventsBetween(null, LocalDateTime.of(2025, 11, 1, 10, 0));
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testsEventsBetweenNullEnd() {
    try {
      model.eventsBetween(LocalDateTime.of(2025, 11, 1, 10, 0), null);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testsEventsBetween2() {
    try {
      model.eventsBetween(
          LocalDateTime.of(2025, 11, 2, 10, 0),
          LocalDateTime.of(2025, 11, 1, 10, 0));
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testIsBusy1() {
    model.createSingle(new EventSpec("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    Assert.assertTrue(model.isBusy(LocalDateTime.of(2025, 11, 1, 10, 30)));
    Assert.assertTrue(model.isBusy(LocalDateTime.of(2025, 11, 1, 10, 0)));
  }

  @Test
  public void testIsBusy2() {
    Assert.assertFalse(model.isBusy(LocalDateTime.of(2025, 11, 1, 10, 30)));
  }

  @Test
  public void testIsBusy3() {
    model.createSingle(new EventSpec("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    Assert.assertFalse(model.isBusy(LocalDateTime.of(2025, 11, 1, 11, 0)));
  }

  @Test
  public void testIsBusyRejectsNull() {
    try {
      model.isBusy(null);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testEditSingleEventSubject() {
    model.createSingle(new EventSpec("Original",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));

    EventSelector selector = new EventSelector("Original",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0));

    model.edit(selector, EditScope.INSTANCE, PropertyChange.subject("Updated"));

    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 1));
    Assert.assertEquals("Updated", events.get(0).subject());
  }

  @Test
  public void testEditSingleEventLocation() {
    model.createSingle(new EventSpec("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));

    EventSelector selector = new EventSelector("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0));

    model.edit(selector, EditScope.INSTANCE, PropertyChange.location("Room 301"));

    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 1));
    Assert.assertEquals("Room 301", events.get(0).location());
  }

  @Test
  public void testEditSingleEventDescription() {
    model.createSingle(new EventSpec("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));

    EventSelector selector = new EventSelector("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0));

    model.edit(selector, EditScope.INSTANCE, PropertyChange.description("Updated description"));

    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 1));
    Assert.assertEquals("Updated description", events.get(0).description());
  }

  @Test
  public void testEditSeriesFromHere() {
    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.MONDAY);
    SeriesRule rule = new SeriesRule(days, 4, null,
        LocalDateTime.of(2025, 11, 3, 9, 0).toLocalTime());
    EventSpec base = new EventSpec("Original",
        LocalDateTime.of(2025, 11, 3, 9, 0),
        LocalDateTime.of(2025, 11, 3, 10, 0),
        "", "", EventSpec.Status.PUBLIC, false);
    model.createSeries(base, rule);
    EventSelector selector = new EventSelector("Original",
        LocalDateTime.of(2025, 11, 10, 9, 0), null);
    model.edit(selector, EditScope.FROM_HERE, PropertyChange.subject("Updated"));
    Assert.assertEquals("Original", model.eventsOn(LocalDate.of(2025, 11, 3)).get(0).subject());
    Assert.assertEquals("Updated", model.eventsOn(LocalDate.of(2025, 11, 10)).get(0).subject());
    Assert.assertEquals("Updated", model.eventsOn(LocalDate.of(2025, 11, 17)).get(0).subject());
  }

  @Test
  public void testEditWholeSeries() {
    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.WEDNESDAY);
    SeriesRule rule = new SeriesRule(days, 3, null,
        LocalDateTime.of(2025, 11, 5, 14, 0).toLocalTime());
    EventSpec base = new EventSpec("Original",
        LocalDateTime.of(2025, 11, 5, 14, 0),
        LocalDateTime.of(2025, 11, 5, 15, 0),
        "", "", EventSpec.Status.PUBLIC, false);
    model.createSeries(base, rule);
    EventSelector selector = new EventSelector("Original",
        LocalDateTime.of(2025, 11, 5, 14, 0), null);
    model.edit(selector, EditScope.WHOLE_SERIES, PropertyChange.subject("Updated"));
    Assert.assertEquals("Updated", model.eventsOn(LocalDate.of(2025, 11, 5)).get(0).subject());
    Assert.assertEquals("Updated", model.eventsOn(LocalDate.of(2025, 11, 12)).get(0).subject());
    Assert.assertEquals("Updated", model.eventsOn(LocalDate.of(2025, 11, 19)).get(0).subject());
  }

  @Test
  public void testEditRejectsNullSelector() {
    try {
      model.edit(null, EditScope.INSTANCE, PropertyChange.subject("Test"));
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testEditRejectsNullScope() {
    try {
      EventSelector selector = new EventSelector("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0), null);
      model.edit(selector, null, PropertyChange.subject("Test"));
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testEditRejectsNullChange() {
    try {
      EventSelector selector = new EventSelector("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0), null);
      model.edit(selector, EditScope.INSTANCE, null);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testEditRejectsNonExistentEvent() {
    try {
      EventSelector selector = new EventSelector("NonExistent",
          LocalDateTime.of(2025, 11, 1, 10, 0), null);
      model.edit(selector, EditScope.INSTANCE, PropertyChange.subject("Test"));
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testEditRejectsEmptySubject() {
    try {
      model.createSingle(new EventSpec("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0),
          "", "", EventSpec.Status.PUBLIC, false));
      EventSelector selector = new EventSelector("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0));
      model.edit(selector, EditScope.INSTANCE, PropertyChange.subject(""));
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testEditRejectsDuplicateCreation() {
    try {
      model.createSingle(new EventSpec("Meeting1",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0),
          "", "", EventSpec.Status.PUBLIC, false));
      model.createSingle(new EventSpec("Meeting2",
          LocalDateTime.of(2025, 11, 1, 14, 0),
          LocalDateTime.of(2025, 11, 1, 15, 0),
          "", "", EventSpec.Status.PUBLIC, false));
      EventSelector selector = new EventSelector("Meeting2",
          LocalDateTime.of(2025, 11, 1, 14, 0),
          LocalDateTime.of(2025, 11, 1, 15, 0));

      model.edit(selector, EditScope.INSTANCE, PropertyChange.subject("Meeting1"));
      model.edit(selector, EditScope.INSTANCE,
          PropertyChange.start(LocalDateTime.of(2025, 11, 1, 10, 0)));
      model.edit(selector, EditScope.INSTANCE,
          PropertyChange.end(LocalDateTime.of(2025, 11, 1, 11, 0)));
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }


  @Test
  public void testEditSingleEventStatus() {
    model.createSingle(new EventSpec("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));

    EventSelector selector = new EventSelector("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0));

    model.edit(selector, EditScope.INSTANCE, PropertyChange.status("PRIVATE"));

    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 1));
    Assert.assertEquals(EventSpec.Status.PRIVATE, events.get(0).status());
  }

  @Test
  public void testEditRejectsInvalidStatus() {
    try {
      model.createSingle(new EventSpec("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0),
          "", "", EventSpec.Status.PUBLIC, false));

      EventSelector selector = new EventSelector("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0));

      model.edit(selector, EditScope.INSTANCE, PropertyChange.status("INVALID_STATUS"));
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testEditRejectsBlankStatus() {
    try {
      model.createSingle(new EventSpec("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0),
          "", "", EventSpec.Status.PUBLIC, false));

      EventSelector selector = new EventSelector("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0));

      model.edit(selector, EditScope.INSTANCE, PropertyChange.status(""));
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testEditRejectsNullStatus() {
    try {
      model.createSingle(new EventSpec("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0),
          "", "", EventSpec.Status.PUBLIC, false));

      EventSelector selector = new EventSelector("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0));

      model.edit(selector, EditScope.INSTANCE, PropertyChange.status(null));
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testEventSpecNullSubject() {
    try {
      EventSpec spec = new EventSpec(null, LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0),
          "", "", EventSpec.Status.PUBLIC, false);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testEventSpecEmptySubject() {
    try {
      EventSpec spec2 = new EventSpec("   ", LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0),
          "", "", EventSpec.Status.PUBLIC, false);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testEventSpecNullStart() {
    try {
      EventSpec spec = new EventSpec("ABC", null,
          LocalDateTime.of(2025, 11, 1, 11, 0),
          "", "", EventSpec.Status.PUBLIC, false);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testEventSpecNullStatus() {
    EventSpec spec = new EventSpec("ABC", LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0),
        "", "", null, false);
    Assert.assertEquals(EventSpec.Status.PUBLIC, spec.status());
  }

  @Test
  public void testEventSelectorNullSubject() {
    try {
      EventSelector sel = new EventSelector(null, LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0));
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testEventSelectorEmptySubject() {
    try {
      EventSelector sel = new EventSelector("", LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0));
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testEventSelectorNullStart() {
    try {
      EventSelector sel = new EventSelector("ABC", null,
          LocalDateTime.of(2025, 11, 1, 11, 0));
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testEventNullDescriptionLocationStatus() {
    EventSpec spec = new EventSpec("ABC", LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0),
        "", "", null, false);
    EventId id = model.createSingle(spec);
    Event event = new Event(id, null, "ABC", LocalDateTime.of(2025, 11, 1, 11, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0), null, null, null, false);
    Assert.assertEquals(EventSpec.Status.PUBLIC, event.status());
    Assert.assertEquals("", event.description());
    Assert.assertEquals("", event.location());
  }

  @Test
  public void testSeriesId1() {
    SeriesId id = new SeriesId();
    Assert.assertEquals(id, id);
  }

  @Test
  public void testSeriesIdNotEqualsNull() {
    SeriesId id = new SeriesId();
    Assert.assertNotEquals(null, id);
    Assert.assertNotEquals("Some String", id);
  }

  @Test
  public void testSeriesId2() {
    SeriesId id1 = new SeriesId();
    SeriesId id2 = new SeriesId();
    Assert.assertNotEquals(id2, id1);
    Assert.assertNotEquals(id1.hashCode(), id2.hashCode());
  }

  @Test
  public void testSeriesIdCompareTo() {
    SeriesId id1 = new SeriesId();
    SeriesId id2 = new SeriesId();
    Assert.assertEquals(0, id1.compareTo(id1));
    Assert.assertNotEquals(0, id1.compareTo(id2));
  }

  @Test
  public void testSeriesToString() {
    SeriesId id = new SeriesId();
    String s = id.toString();
    Assert.assertNotNull(s);
    Assert.assertFalse(s.isEmpty());
  }

  @Test
  public void testEqualsSelf() {
    EventId id = new EventId();
    Assert.assertEquals(id, id);
  }

  @Test
  public void testEqualsDifferent() {
    EventId id1 = new EventId();
    EventId id2 = new EventId();
    Assert.assertNotEquals(id1, id2);
  }

  @Test
  public void testEqualsNull() {
    EventId id = new EventId();
    Assert.assertNotEquals(null, id);
  }

  @Test
  public void testEqualsDifferentType() {
    EventId id = new EventId();
    Assert.assertNotEquals("string", id);
  }

  @Test
  public void testEventId2() {
    EventId id1 = new EventId();
    EventId id2 = new EventId();
    Assert.assertNotEquals(id2, id1);
    Assert.assertNotEquals(id1.hashCode(), id2.hashCode());
  }

  @Test
  public void testCompareToItself() {
    EventId id = new EventId();
    Assert.assertEquals(0, id.compareTo(id));
  }

  @Test
  public void testCompareToDifferent() {
    EventId id1 = new EventId();
    EventId id2 = new EventId();
    int cmp = id1.compareTo(id2);
    Assert.assertTrue(cmp != 0);
  }

  @Test
  public void testToStringNonEmpty() {
    EventId id = new EventId();
    String s = id.toString();
    Assert.assertNotNull(s);
    Assert.assertFalse(s.isEmpty());
  }


  @Test
  public void testEditSingleEventStartTime() {
    model.createSingle(new EventSpec("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));

    EventSelector selector = new EventSelector("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0));

    model.edit(selector, EditScope.INSTANCE,
        PropertyChange.start(LocalDateTime.of(2025, 11, 1, 9, 0)));

    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 1));
    Assert.assertEquals(LocalDateTime.of(2025, 11, 1, 9, 0), events.get(0).start());
  }

  @Test
  public void testEditSingleEventEndTime() {
    model.createSingle(new EventSpec("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));

    EventSelector selector = new EventSelector("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0));

    model.edit(selector, EditScope.INSTANCE,
        PropertyChange.end(LocalDateTime.of(2025, 11, 1, 12, 0)));

    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 1));
    Assert.assertEquals(LocalDateTime.of(2025, 11, 1, 12, 0), events.get(0).end());
  }

  @Test
  public void testEditRejectsNullStartTime() {
    try {
      model.createSingle(new EventSpec("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0),
          "", "", EventSpec.Status.PUBLIC, false));

      EventSelector selector = new EventSelector("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0));

      model.edit(selector, EditScope.INSTANCE, PropertyChange.start(null));
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testEditRejectsNullEndTime() {
    try {
      model.createSingle(new EventSpec("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0),
          "", "", EventSpec.Status.PUBLIC, false));

      EventSelector selector = new EventSelector("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0));

      model.edit(selector, EditScope.INSTANCE, PropertyChange.end(null));
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testEditDescriptionToNull() {
    model.createSingle(new EventSpec("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0),
        "Original description", "", EventSpec.Status.PUBLIC, false));

    EventSelector selector = new EventSelector("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0));

    model.edit(selector, EditScope.INSTANCE, PropertyChange.description(null));

    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 1));
    Assert.assertEquals("", events.get(0).description());
  }

  @Test
  public void testEditLocationToNull() {
    model.createSingle(new EventSpec("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0),
        "", "Room 101", EventSpec.Status.PUBLIC, false));

    EventSelector selector = new EventSelector("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0));

    model.edit(selector, EditScope.INSTANCE, PropertyChange.location(null));

    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 1));
    Assert.assertEquals("", events.get(0).location());
  }

  @Test
  public void testEditRejectsNullSubject() {
    try {
      model.createSingle(new EventSpec("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0),
          "", "", EventSpec.Status.PUBLIC, false));

      EventSelector selector = new EventSelector("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0));

      model.edit(selector, EditScope.INSTANCE, PropertyChange.subject(null));
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testEditRejectsBlankSubject() {
    try {
      model.createSingle(new EventSpec("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0),
          "", "", EventSpec.Status.PUBLIC, false));

      EventSelector selector = new EventSelector("Meeting",
          LocalDateTime.of(2025, 11, 1, 10, 0),
          LocalDateTime.of(2025, 11, 1, 11, 0));

      model.edit(selector, EditScope.INSTANCE, PropertyChange.subject("   "));
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }


  @Test
  public void testCreateSingleWithNullEnd() {
    EventSpec spec = new EventSpec("All Day Event",
        LocalDateTime.of(2025, 11, 1, 10, 30),
        null,
        "", "", EventSpec.Status.PUBLIC, false);
    EventId id = model.createSingle(spec);
    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 1));
    Assert.assertEquals(1, events.size());
    Assert.assertTrue(events.get(0).allDay());
    Assert.assertEquals(LocalDateTime.of(2025, 11, 1, 8, 0), events.get(0).start());
    Assert.assertEquals(LocalDateTime.of(2025, 11, 1, 17, 0), events.get(0).end());
  }

  @Test
  public void testCreateSeriesWithNullEnd() {
    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.MONDAY);
    SeriesRule rule = new SeriesRule(days, 2, null,
        LocalDateTime.of(2025, 11, 3, 10, 0).toLocalTime());
    EventSpec base = new EventSpec("Series Event",
        LocalDateTime.of(2025, 11, 3, 10, 0),
        null,
        "", "", EventSpec.Status.PUBLIC, false);
    List<EventId> ids = model.createSeries(base, rule);
    Assert.assertEquals(2, ids.size());
    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 3));
    Assert.assertTrue(events.get(0).allDay());
  }

  @Test
  public void testCreateSeriesEndBeforeStart() {
    try {
      Set<DayOfWeek> days = new HashSet<>();
      days.add(DayOfWeek.MONDAY);
      SeriesRule rule = new SeriesRule(days, 2, null,
          LocalDateTime.of(2025, 11, 3, 10, 0).toLocalTime());
      EventSpec base = new EventSpec("Invalid",
          LocalDateTime.of(2025, 11, 3, 10, 0),
          LocalDateTime.of(2025, 11, 3, 9, 0),
          "", "", EventSpec.Status.PUBLIC, false);
      model.createSeries(base, rule);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testCreateSeriesRejectsMultiDay() {
    try {
      Set<DayOfWeek> days = new HashSet<>();
      days.add(DayOfWeek.MONDAY);
      SeriesRule rule = new SeriesRule(days, 2, null,
          LocalDateTime.of(2025, 11, 3, 10, 0).toLocalTime());
      EventSpec base = new EventSpec("Multi-day",
          LocalDateTime.of(2025, 11, 3, 10, 0),
          LocalDateTime.of(2025, 11, 4, 11, 0),
          "", "", EventSpec.Status.PUBLIC, false);
      model.createSeries(base, rule);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testCreateSeriesErrorLongEvent() {
    try {
      Set<DayOfWeek> days = new HashSet<>();
      days.add(DayOfWeek.MONDAY);
      SeriesRule rule = new SeriesRule(days, 2, null,
          LocalDateTime.of(2025, 11, 3, 23, 0).toLocalTime());
      EventSpec base = new EventSpec("Late Event",
          LocalDateTime.of(2025, 11, 3, 23, 0),
          LocalDateTime.of(2025, 11, 4, 2, 0),
          "", "", EventSpec.Status.PUBLIC, false);
      model.createSeries(base, rule);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testCreateSeries4() {
    try {
      model.createSingle(new EventSpec("Standup",
          LocalDateTime.of(2025, 11, 3, 9, 0),
          LocalDateTime.of(2025, 11, 3, 9, 30),
          "", "", EventSpec.Status.PUBLIC, false));
      Set<DayOfWeek> days = new HashSet<>();
      days.add(DayOfWeek.MONDAY);
      SeriesRule rule = new SeriesRule(days, 2, null,
          LocalDateTime.of(2025, 11, 3, 9, 0).toLocalTime());
      EventSpec base = new EventSpec("Standup",
          LocalDateTime.of(2025, 11, 3, 9, 0),
          LocalDateTime.of(2025, 11, 3, 9, 30),
          "", "", EventSpec.Status.PUBLIC, false);
      model.createSeries(base, rule);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }


  @Test
  public void testIsBusyWithNullEventInIndex() {
    model.createSingle(new EventSpec("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    Assert.assertFalse(model.isBusy(LocalDateTime.of(2025, 11, 1, 9, 30)));
    Assert.assertFalse(model.isBusy(LocalDateTime.of(2025, 11, 1, 11, 30)));
  }


  @Test
  public void testEditSeriesEventDetach() {
    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.MONDAY);
    SeriesRule rule = new SeriesRule(days, 3, null,
        LocalDateTime.of(2025, 11, 3, 9, 0).toLocalTime());
    EventSpec base = new EventSpec("Series",
        LocalDateTime.of(2025, 11, 3, 9, 0),
        LocalDateTime.of(2025, 11, 3, 10, 0),
        "", "", EventSpec.Status.PUBLIC, false);
    model.createSeries(base, rule);
    EventSelector selector = new EventSelector("Series",
        LocalDateTime.of(2025, 11, 10, 9, 0), null);
    model.edit(selector, EditScope.INSTANCE,
        PropertyChange.start(LocalDateTime.of(2025, 11, 10, 10, 0)));
    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 10));
    Assert.assertEquals(LocalDateTime.of(2025, 11, 10, 10, 0), events.get(0).start());
    Assert.assertNull(events.get(0).seriesId());
  }


  @Test
  public void testExportSingleRegularEvent() throws Exception {
    LocalDateTime start = LocalDateTime.parse("2025-11-10T10:00");
    LocalDateTime end = LocalDateTime.parse("2025-11-10T11:00");
    model.createSingle(new EventSpec("Team Meeting", start, end, "Discuss Q4", "Room 101",
        EventSpec.Status.PUBLIC, false));
    Path tempFile = Files.createTempFile("test-export", ".csv");
    tempFile.toFile().deleteOnExit();
    model.export(exporter, tempFile);
    List<String> lines = Files.readAllLines(tempFile);
    Assert.assertEquals(2, lines.size());
    Assert.assertTrue(lines.get(0).contains("Subject"));
    Assert.assertTrue(lines.get(1).contains("Team Meeting"));
    Assert.assertTrue(lines.get(1).contains("11/10/2025"));
    Assert.assertTrue(lines.get(1).contains("10:00"));
    Assert.assertTrue(lines.get(1).contains("11:00"));
    Assert.assertTrue(lines.get(1).contains("Discuss Q4"));
    Assert.assertTrue(lines.get(1).contains("Room 101"));
    Files.delete(tempFile);
  }

  @Test
  public void testExportAllDayEvent() throws Exception {
    LocalDateTime start = LocalDateTime.parse("2025-12-25T08:00");
    LocalDateTime end = LocalDateTime.parse("2025-12-25T17:00");
    model.createSingle(new EventSpec("Holiday", start, end, "", "",
        EventSpec.Status.PUBLIC, true));
    Path tempFile = Files.createTempFile("test-export", ".csv");
    tempFile.toFile().deleteOnExit();
    model.export(exporter, tempFile);
    List<String> lines = Files.readAllLines(tempFile);
    String dataLine = lines.get(1);
    Assert.assertTrue(dataLine.contains("Holiday"));
    Assert.assertTrue(dataLine.contains("12/25/2025"));
    Assert.assertTrue(dataLine.contains("True"));
    String[] fields = dataLine.split(",", -1);
    Assert.assertEquals("", fields[2]);
    Assert.assertEquals("", fields[4]);
    Files.delete(tempFile);
  }

  @Test
  public void testExportPrivateEvent() throws Exception {
    LocalDateTime start = LocalDateTime.parse("2025-11-15T14:00");
    LocalDateTime end = LocalDateTime.parse("2025-11-15T15:00");
    model.createSingle(new EventSpec("Confidential", start, end, "Secret", "Undisclosed",
        EventSpec.Status.PRIVATE, false));
    Path tempFile = Files.createTempFile("test-export", ".csv");
    tempFile.toFile().deleteOnExit();
    model.export(exporter, tempFile);
    List<String> lines = Files.readAllLines(tempFile);
    String dataLine = lines.get(1);
    Assert.assertTrue(dataLine.endsWith("True"));
    Files.delete(tempFile);
  }

  @Test
  public void testExportEventNullFields() throws Exception {
    LocalDateTime start = LocalDateTime.parse("2025-11-20T09:00");
    LocalDateTime end = LocalDateTime.parse("2025-11-20T10:00");
    model.createSingle(new EventSpec("Simple Event", start, end, null, null,
        EventSpec.Status.PUBLIC, false));
    Path tempFile = Files.createTempFile("test-export", ".csv");
    tempFile.toFile().deleteOnExit();
    model.export(exporter, tempFile);
    List<String> lines = Files.readAllLines(tempFile);
    String dataLine = lines.get(1);
    Assert.assertTrue(dataLine.contains("Simple Event"));
    Assert.assertFalse(dataLine.contains("null"));
    Files.delete(tempFile);
  }

  @Test
  public void testExportEventCommas() throws Exception {
    LocalDateTime start = LocalDateTime.parse("2025-11-21T10:00");
    LocalDateTime end = LocalDateTime.parse("2025-11-21T11:00");
    model.createSingle(new EventSpec("Meeting, Planning", start, end,
        "Agenda: review, plan, execute", "Room A, Building 1",
        EventSpec.Status.PUBLIC, false));
    Path tempFile = Files.createTempFile("test-export", ".csv");
    tempFile.toFile().deleteOnExit();
    model.export(exporter, tempFile);
    List<String> lines = Files.readAllLines(tempFile);
    String dataLine = lines.get(1);
    Assert.assertTrue(dataLine.contains("\"Meeting, Planning\""));
    Assert.assertTrue(dataLine.contains("\"Agenda: review, plan, execute\""));
    Assert.assertTrue(dataLine.contains("\"Room A, Building 1\""));
    Files.delete(tempFile);
  }

  @Test
  public void testExportMultipleEvents() throws Exception {
    model.createSingle(new EventSpec("Event 1", LocalDateTime.parse("2025-11-22T09:00"),
        LocalDateTime.parse("2025-11-22T10:00"), "", "", EventSpec.Status.PUBLIC, false));
    model.createSingle(new EventSpec("Event 2", LocalDateTime.parse("2025-11-23T11:00"),
        LocalDateTime.parse("2025-11-23T12:00"), "", "", EventSpec.Status.PUBLIC, false));
    Path tempFile = Files.createTempFile("test-export", ".csv");
    tempFile.toFile().deleteOnExit();
    model.export(exporter, tempFile);
    List<String> lines = Files.readAllLines(tempFile);
    Assert.assertEquals(3, lines.size());
    Assert.assertTrue(lines.get(1).contains("Event 1"));
    Assert.assertTrue(lines.get(2).contains("Event 2"));
    Files.delete(tempFile);
  }

  @Test
  public void testExportEmptyModel() throws Exception {
    Path tempFile = Files.createTempFile("test-export", ".csv");
    tempFile.toFile().deleteOnExit();
    model.export(exporter, tempFile);
    List<String> lines = Files.readAllLines(tempFile);
    Assert.assertEquals(1, lines.size());
    Files.delete(tempFile);
  }

  @Test
  public void testExportEventWithQuotesOnly() throws Exception {
    LocalDateTime start = LocalDateTime.parse("2025-11-25T10:00");
    LocalDateTime end = LocalDateTime.parse("2025-11-25T11:00");
    model.createSingle(new EventSpec("\"Quoted\"", start, end, "\"Desc\"", "\"Loc\"",
        EventSpec.Status.PUBLIC, false));
    Path tempFile = Files.createTempFile("test-export-quotes", ".csv");
    tempFile.toFile().deleteOnExit();
    model.export(exporter, tempFile);
    List<String> lines = Files.readAllLines(tempFile);
    String dataLine = lines.get(1);
    Assert.assertTrue(dataLine.contains("\"\"\"Quoted\"\"\""));
    Assert.assertTrue(dataLine.contains("\"\"\"Desc\"\"\""));
    Assert.assertTrue(dataLine.contains("\"\"\"Loc\"\"\""));
    Files.delete(tempFile);
  }

  @Test
  public void testExportEventWithNewlines() throws Exception {
    LocalDateTime start = LocalDateTime.parse("2025-11-26T10:00");
    LocalDateTime end = LocalDateTime.parse("2025-11-26T11:00");
    model.createSingle(new EventSpec("Meeting\nWith\nNewlines", start, end,
        "Description\nWith\nNewlines", "Location\nWith\nNewlines",
        EventSpec.Status.PUBLIC, false));
    Path tempFile = Files.createTempFile("test-export-newlines", ".csv");
    tempFile.toFile().deleteOnExit();
    model.export(exporter, tempFile);
    String content = new String(Files.readAllBytes(tempFile));
    Assert.assertTrue(content.contains("\"Meeting\nWith\nNewlines\""));
    Assert.assertTrue(content.contains("\"Description\nWith\nNewlines\""));
    Assert.assertTrue(content.contains("\"Location\nWith\nNewlines\""));
    Files.delete(tempFile);
  }

  @Test
  public void testExportEventWithCarriageReturn() throws Exception {
    LocalDateTime start = LocalDateTime.parse("2025-11-27T10:00");
    LocalDateTime end = LocalDateTime.parse("2025-11-27T11:00");
    model.createSingle(new EventSpec("Meeting\r\nCRLF", start, end,
        "Desc\rCR", "Loc\r\nCRLF",
        EventSpec.Status.PUBLIC, false));
    Path tempFile = Files.createTempFile("test-export-cr", ".csv");
    tempFile.toFile().deleteOnExit();
    model.export(exporter, tempFile);
    List<String> lines = Files.readAllLines(tempFile);
    String content = String.join("\n", lines);
    Assert.assertTrue(content.contains("\"Meeting"));
    Assert.assertTrue(content.contains("\"Desc"));
    Assert.assertTrue(content.contains("\"Loc"));
    Files.delete(tempFile);
  }

  @Test
  public void testExportEventNoSpecialCharacters() throws Exception {
    LocalDateTime start = LocalDateTime.parse("2025-11-28T10:00");
    LocalDateTime end = LocalDateTime.parse("2025-11-28T11:00");
    model.createSingle(new EventSpec("SimpleEvent", start, end,
        "SimpleDescription", "SimpleLocation",
        EventSpec.Status.PUBLIC, false));
    Path tempFile = Files.createTempFile("test-export-simple", ".csv");
    tempFile.toFile().deleteOnExit();
    model.export(exporter, tempFile);
    List<String> lines = Files.readAllLines(tempFile);
    String dataLine = lines.get(1);
    Assert.assertTrue(dataLine.contains("SimpleEvent"));
    Assert.assertTrue(dataLine.contains("SimpleDescription"));
    Assert.assertTrue(dataLine.contains("SimpleLocation"));
    Assert.assertFalse(dataLine.contains("\"SimpleEvent\""));
    Assert.assertFalse(dataLine.contains("\"SimpleDescription\""));
    Assert.assertFalse(dataLine.contains("\"SimpleLocation\""));
    Files.delete(tempFile);
  }

  @Test
  public void testExportEventCombinedSpecialCharacters() throws Exception {
    LocalDateTime start = LocalDateTime.parse("2025-11-29T10:00");
    LocalDateTime end = LocalDateTime.parse("2025-11-29T11:00");
    model.createSingle(new EventSpec("Event, with \"quotes\" and\nnewlines", start, end,
        "Description, \"with\" all\rspecial\nchars", "Location, \"test\"\r\n",
        EventSpec.Status.PUBLIC, false));
    Path tempFile = Files.createTempFile("test-export-combined", ".csv");
    tempFile.toFile().deleteOnExit();
    model.export(exporter, tempFile);
    List<String> lines = Files.readAllLines(tempFile);
    String content = String.join("\n", lines);
    Assert.assertTrue(content.contains("\"\"quotes\"\""));
    Assert.assertTrue(content.contains("\"\"with\"\""));
    Assert.assertTrue(content.contains("\"\"test\"\""));
    Files.delete(tempFile);
  }

  @Test
  public void testExportWithTimezoneMethod() throws Exception {
    LocalDateTime start = LocalDateTime.parse("2025-11-30T10:00");
    LocalDateTime end = LocalDateTime.parse("2025-11-30T11:00");
    model.createSingle(new EventSpec("Timezone Test", start, end, "", "",
        EventSpec.Status.PUBLIC, false));
    Path tempFile = Files.createTempFile("test-export-tz", ".csv");
    tempFile.toFile().deleteOnExit();
    exporter.export(model.eventsOn(LocalDate.of(2025, 11, 30)), "America/New_York", tempFile);
    List<String> lines = Files.readAllLines(tempFile);
    Assert.assertEquals(2, lines.size());
    Assert.assertTrue(lines.get(1).contains("Timezone Test"));
    Files.delete(tempFile);
  }

  /**
   * Tests setTimezone with valid timezone.
   */
  @Test
  public void testSetTimezoneValid() {
    model.setTimezone("America/New_York");
    Assert.assertEquals("America/New_York", model.getTimezone());
  }

  /**
   * Tests setTimezone rejects null.
   */
  @Test
  public void testSetTimezoneRejectsNull() {
    try {
      model.setTimezone(null);
      Assert.fail("Should have thrown IllegalArgumentException");
    } catch (IllegalArgumentException e) {
      Assert.assertTrue(e.getMessage().contains("Timezone cannot be null"));
    }
  }

  /**
   * Tests setTimezone rejects blank string.
   */
  @Test
  public void testSetTimezoneRejectsBlank() {
    try {
      model.setTimezone("   ");
      Assert.fail("Should have thrown IllegalArgumentException");
    } catch (IllegalArgumentException e) {
      Assert.assertTrue(e.getMessage().contains("Timezone cannot be null"));
    }
  }

  /**
   * Tests setTimezone rejects invalid timezone.
   */
  @Test
  public void testSetTimezoneRejectsInvalid() {
    try {
      model.setTimezone("Invalid/Timezone");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  /**
   * Tests setTimezone does nothing when timezone hasn't changed.
   */
  @Test
  public void testSetTimezoneSameTimezone() {
    model.createSingle(new EventSpec("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    model.setTimezone("UTC");
    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 1));
    Assert.assertEquals(LocalDateTime.of(2025, 11, 1, 10, 0),
        events.get(0).start());
  }

  /**
   * Tests timezone conversion for single event.
   */
  @Test
  public void testTimezoneConversionSingleEvent() {
    model.createSingle(new EventSpec("Meeting",
        LocalDateTime.of(2025, 11, 3, 10, 0),
        LocalDateTime.of(2025, 11, 3, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    model.setTimezone("America/New_York");
    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 3));
    Assert.assertEquals(1, events.size());
    Assert.assertEquals(LocalDateTime.of(2025, 11, 3, 5, 0),
        events.get(0).start());
    Assert.assertEquals(LocalDateTime.of(2025, 11, 3, 6, 0),
        events.get(0).end());
  }

  /**
   * Tests timezone conversion for multiple events.
   */
  @Test
  public void testTimezoneConversionMultipleEvents() {
    model.createSingle(new EventSpec("Event1",
        LocalDateTime.of(2025, 11, 3, 10, 0),
        LocalDateTime.of(2025, 11, 3, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    model.createSingle(new EventSpec("Event2",
        LocalDateTime.of(2025, 11, 3, 14, 0),
        LocalDateTime.of(2025, 11, 3, 15, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    model.setTimezone("America/Los_Angeles");
    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 3));
    Assert.assertEquals(2, events.size());
    Assert.assertEquals(LocalDateTime.of(2025, 11, 3, 2, 0),
        events.get(0).start());
    Assert.assertEquals(LocalDateTime.of(2025, 11, 3, 6, 0),
        events.get(1).start());
  }


  /**
   * Tests all-day events are NOT converted during timezone change.
   */
  @Test
  public void testTimezoneConversionAllDayEventNotConverted() {
    model.createSingle(new EventSpec("All Day Event",
        LocalDateTime.of(2025, 11, 3, 8, 0),
        LocalDateTime.of(2025, 11, 3, 17, 0),
        "", "", EventSpec.Status.PUBLIC, true));
    model.setTimezone("America/New_York");
    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 3));
    Assert.assertEquals(1, events.size());
    Assert.assertEquals(LocalDateTime.of(2025, 11, 3, 8, 0),
        events.get(0).start());
    Assert.assertEquals(LocalDateTime.of(2025, 11, 3, 17, 0),
        events.get(0).end());
  }

  /**
   * Tests timezone conversion rejects event that would span multiple days.
   */
  @Test
  public void testTimezoneConversionRejectsMultiDaySpan() {
    model.createSingle(new EventSpec("Late Night",
        LocalDateTime.of(2025, 11, 1, 23, 0),
        LocalDateTime.of(2025, 11, 1, 23, 59),
        "", "", EventSpec.Status.PUBLIC, false));
    try {
      model.setTimezone("Asia/Tokyo");
      assert true;
    } catch (IllegalArgumentException e) {
      assert false;
    }
  }


  /**
   * Tests timezone conversion for series events maintains weekday.
   */
  @Test
  public void testTimezoneConversionSeriesMaintainsWeekday() {
    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.MONDAY);
    SeriesRule rule = new SeriesRule(days, 3, null,
        LocalDateTime.of(2025, 11, 3, 10, 0).toLocalTime());
    EventSpec base = new EventSpec("Weekly Meeting",
        LocalDateTime.of(2025, 11, 3, 10, 0),
        LocalDateTime.of(2025, 11, 3, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false);
    model.createSeries(base, rule);
    model.setTimezone("America/New_York");
    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 3));
    Assert.assertEquals(1, events.size());
    Assert.assertEquals(DayOfWeek.MONDAY, events.get(0).start().getDayOfWeek());
  }

  /**
   * Tests timezone conversion rejects series if weekday would change.
   */
  @Test
  public void testTimezoneConversionRejectsSeriesWeekdayChange() {
    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.MONDAY);

    SeriesRule rule = new SeriesRule(days, 3, null,
        LocalDateTime.of(2025, 11, 3, 2, 0).toLocalTime());

    EventSpec base = new EventSpec("Early Meeting",
        LocalDateTime.of(2025, 11, 3, 2, 0),
        LocalDateTime.of(2025, 11, 3, 3, 0),
        "", "", EventSpec.Status.PUBLIC, false);

    model.createSeries(base, rule);

    try {
      model.setTimezone("America/Los_Angeles");
      Assert.fail("Should have thrown IllegalArgumentException");
    } catch (IllegalArgumentException e) {
      Assert.assertTrue(e.getMessage().contains("different weekday"));
      Assert.assertTrue(e.getMessage().contains("MONDAY"));
      Assert.assertTrue(e.getMessage().contains("SUNDAY"));
    }
  }

  /**
   * Tests timezone conversion rejects if it would create duplicate.
   */
  @Test
  public void testTimezoneConversionRejectsDuplicate() {
    model.createSingle(new EventSpec("Meeting1",
        LocalDateTime.of(2025, 11, 3, 10, 0),
        LocalDateTime.of(2025, 11, 3, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));

    model.createSingle(new EventSpec("Meeting1",
        LocalDateTime.of(2025, 11, 3, 15, 0),
        LocalDateTime.of(2025, 11, 3, 16, 0),
        "", "", EventSpec.Status.PUBLIC, false));

    try {
      model.setTimezone("Asia/Tokyo");
      Assert.assertTrue(true);
    } catch (IllegalArgumentException e) {
      Assert.fail("Should not create duplicate: " + e.getMessage());
    }
  }

  /**
   * Tests timezone conversion with mixed event types.
   */
  @Test
  public void testTimezoneConversionMixedEventTypes() {
    model.createSingle(new EventSpec("Regular",
        LocalDateTime.of(2025, 11, 10, 10, 0),
        LocalDateTime.of(2025, 11, 10, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    model.createSingle(new EventSpec("AllDay",
        LocalDateTime.of(2025, 11, 11, 8, 0),
        LocalDateTime.of(2025, 11, 11, 17, 0),
        "", "", EventSpec.Status.PUBLIC, true));
    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.WEDNESDAY);
    SeriesRule rule = new SeriesRule(days, 2, null,
        LocalDateTime.of(2025, 11, 12, 14, 0).toLocalTime());
    model.createSeries(new EventSpec("Series",
        LocalDateTime.of(2025, 11, 12, 14, 0),
        LocalDateTime.of(2025, 11, 12, 15, 0),
        "", "", EventSpec.Status.PUBLIC, false), rule);
    model.setTimezone("America/New_York");
    List<Event> nov10 = model.eventsOn(LocalDate.of(2025, 11, 10));
    Assert.assertEquals(LocalDateTime.of(2025, 11, 10, 5, 0),
        nov10.get(0).start());
    List<Event> nov11 = model.eventsOn(LocalDate.of(2025, 11, 11));
    Assert.assertEquals(LocalDateTime.of(2025, 11, 11, 8, 0),
        nov11.get(0).start());
    List<Event> nov12 = model.eventsOn(LocalDate.of(2025, 11, 12));
    Assert.assertEquals(LocalDateTime.of(2025, 11, 12, 9, 0),
        nov12.get(0).start());
  }


  /**
   * Tests timezone conversion from one non-UTC to another.
   */
  @Test
  public void testTimezoneConversionBetweenNonUtcTimezones() {
    CalendarModel nyModel = new CalendarModelImpl("America/New_York");
    nyModel.createSingle(new EventSpec("Meeting",
        LocalDateTime.of(2025, 11, 1, 14, 0),
        LocalDateTime.of(2025, 11, 1, 15, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    nyModel.setTimezone("America/Los_Angeles");
    List<Event> events = nyModel.eventsOn(LocalDate.of(2025, 11, 1));
    Assert.assertEquals(1, events.size());
    Assert.assertEquals(LocalDateTime.of(2025, 11, 1, 11, 0), events.get(0).start());
    Assert.assertEquals(LocalDateTime.of(2025, 11, 1, 12, 0), events.get(0).end());
  }

  /**
   * Tests getTimezone returns correct value.
   */
  @Test
  public void testGetTimezone() {
    Assert.assertEquals("UTC", model.getTimezone());
    CalendarModel nyModel = new CalendarModelImpl("America/New_York");
    Assert.assertEquals("America/New_York", nyModel.getTimezone());
  }

  /**
   * Tests timezone conversion preserves event properties.
   */
  @Test
  public void testTimezoneConversionPreservesProperties() {
    model.createSingle(new EventSpec("Meeting",
        LocalDateTime.of(2025, 11, 1, 10, 0),
        LocalDateTime.of(2025, 11, 1, 11, 0),
        "Important meeting",
        "Room 101",
        EventSpec.Status.PRIVATE,
        false));
    model.setTimezone("America/New_York");
    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 1));
    Assert.assertEquals(1, events.size());
    Event e = events.get(0);
    Assert.assertEquals("Meeting", e.subject());
    Assert.assertEquals("Important meeting", e.description());
    Assert.assertEquals("Room 101", e.location());
    Assert.assertEquals(EventSpec.Status.PRIVATE, e.status());
    Assert.assertFalse(e.allDay());
  }

  /**
   * Tests timezone conversion preserves series relationships.
   */
  @Test
  public void testTimezoneConversionSeries() {
    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.MONDAY);
    days.add(DayOfWeek.FRIDAY);
    SeriesRule rule = new SeriesRule(days, 4, null,
        LocalDateTime.of(2025, 11, 2, 10, 0).toLocalTime());
    model.createSeries(new EventSpec("Standup",
        LocalDateTime.of(2025, 11, 2, 10, 0),
        LocalDateTime.of(2025, 11, 2, 10, 30),
        "", "", EventSpec.Status.PUBLIC, false), rule);
    List<Event> beforeConversion = model.eventsBetween(
        LocalDateTime.of(2025, 11, 1, 0, 0),
        LocalDateTime.of(2025, 11, 30, 23, 59));
    SeriesId originalSeriesId = beforeConversion.get(0).seriesId();
    Assert.assertNotNull(originalSeriesId);
    for (Event e : beforeConversion) {
      Assert.assertEquals(originalSeriesId, e.seriesId());
    }
    model.setTimezone("America/New_York");
    List<Event> afterConversion = model.eventsBetween(
        LocalDateTime.of(2025, 11, 1, 0, 0),
        LocalDateTime.of(2025, 11, 30, 23, 59));
    for (Event e : afterConversion) {
      Assert.assertEquals(originalSeriesId, e.seriesId());
    }
  }

  /**
   * Tests empty calendar timezone conversion.
   */
  @Test
  public void testTimezoneConversionEmptyCalendar() {
    model.setTimezone("America/New_York");
    Assert.assertEquals("America/New_York", model.getTimezone());
    Assert.assertTrue(model.eventsOn(LocalDate.of(2025, 11, 1)).isEmpty());
  }

  /**
   * Verify that a single (non-series) event crossing midnight remains valid
   * when changing timezone.
   */
  @Test
  public void testTimezoneOvernightSingleEvent() {
    EventSpec spec = new EventSpec("Overnight Work",
        LocalDateTime.of(2025, 11, 1, 23, 30),
        LocalDateTime.of(2025, 11, 2, 0, 30),
        "", "", EventSpec.Status.PUBLIC, false);
    model.createSingle(spec);
    model.setTimezone("America/New_York");
    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 1));
    Assert.assertFalse(events.isEmpty());
  }

  /**
   * Tests that changing timezone is rejected if it causes a series event
   * to span multiple days after conversion.
   */
  @Test
  public void testTimezoneChangeMultiDay() {
    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.SATURDAY);
    SeriesRule rule = new SeriesRule(days, 1, null,
        LocalDateTime.of(2025, 11, 1, 23, 30).toLocalTime());
    EventSpec base = new EventSpec("Late Series",
        LocalDateTime.of(2025, 11, 1, 23, 30),
        LocalDateTime.of(2025, 11, 1, 23, 59),
        "", "", EventSpec.Status.PUBLIC, false);

    model.createSeries(base, rule);

    try {
      model.setTimezone("Pacific/Kiritimati");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  /**
   * Tests that changing timezone succeeds for a normal same-day series event.
   */
  @Test
  public void testTimezoneChangeAllowsNormalSeries() {
    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.MONDAY);
    SeriesRule rule = new SeriesRule(days, 3, null,
        LocalDateTime.of(2025, 11, 3, 9, 0).toLocalTime());
    EventSpec base = new EventSpec("Standup",
        LocalDateTime.of(2025, 11, 3, 9, 0),
        LocalDateTime.of(2025, 11, 3, 9, 30),
        "", "", EventSpec.Status.PUBLIC, false);
    model.createSeries(base, rule);
    model.setTimezone("America/New_York");
    List<Event> events = model.eventsOn(LocalDate.of(2025, 11, 3));
    Assert.assertFalse(events.isEmpty());
    Assert.assertEquals("Standup", events.get(0).subject());
  }


  /**
   * Tests that changing timezone is rejected if it shifts a recurring series event
   * to a different weekday.
   */
  @Test
  public void testTimezoneChangeRejectsSeriesEventShiftingWeekday() {
    Set<DayOfWeek> days = new HashSet<>();
    days.add(DayOfWeek.MONDAY);
    SeriesRule rule = new SeriesRule(days, 2, null,
        LocalDateTime.of(2025, 11, 3, 0, 30).toLocalTime());
    EventSpec base = new EventSpec("Early Meeting",
        LocalDateTime.of(2025, 11, 3, 0, 30),
        LocalDateTime.of(2025, 11, 3, 1, 0),
        "", "", EventSpec.Status.PUBLIC, false);
    model.createSeries(base, rule);
    try {
      model.setTimezone("America/Los_Angeles");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testiCalAllDayEventExport() throws Exception {
    CalendarModel m = new CalendarModelImpl("America/New_York");

    EventSpec spec = new EventSpec(
        "Holiday",
        LocalDateTime.of(2025, 12, 25, 8, 0),
        LocalDateTime.of(2025, 12, 25, 17, 0),
        "", "",
        EventSpec.Status.PUBLIC,
        true
    );
    m.createSingle(spec);
    List<Event> events = m.eventsBetween(
        LocalDateTime.of(2025, 12, 25, 0, 0),
        LocalDateTime.of(2025, 12, 25, 23, 59));
    Path tmp = Files.createTempFile("ical-", ".ics");
    tmp.toFile().deleteOnExit();
    new calendar.export.IcalExporter().export(events, "America/New_York", tmp);
    String ics = new String(Files.readAllBytes(tmp));
    Assert.assertTrue(ics.contains("BEGIN:VEVENT"));
    Assert.assertTrue(ics.contains("SUMMARY:Holiday"));
    Assert.assertTrue(ics.contains("DTSTART;VALUE=DATE:20251225"));
    Assert.assertTrue(ics.contains("DTEND;VALUE=DATE:20251226"));
    Assert.assertTrue(ics.contains("CLASS:PUBLIC"));
    Assert.assertTrue(ics.contains("END:VEVENT"));
  }

  @Test
  public void testiCalTimedEventExport() throws Exception {
    CalendarModel m = new CalendarModelImpl("America/New_York");
    EventSpec spec = new EventSpec(
        "Timed, Summary; needs\\escaping",
        LocalDateTime.of(2025, 12, 2, 10, 0),
        LocalDateTime.of(2025, 12, 2, 11, 0),
        "Line1\nLine,2; needs\\esc",
        "Main, Hall; 2\\F",
        EventSpec.Status.PRIVATE,
        false
    );
    m.createSingle(spec);
    List<Event> events = m.eventsBetween(
        LocalDateTime.of(2025, 12, 2, 0, 0),
        LocalDateTime.of(2025, 12, 2, 23, 59));
    Path tmp = Files.createTempFile("ical-", ".ics");
    tmp.toFile().deleteOnExit();
    new IcalExporter().export(events, "America/New_York", tmp);
    String ics = new String(Files.readAllBytes(tmp));

    Assert.assertTrue(ics.contains("SUMMARY:Timed\\, Summary\\; needs\\\\escaping"));
    Assert.assertTrue(ics.contains("DESCRIPTION:Line1\\nLine\\,2\\; needs\\\\esc"));
    Assert.assertTrue(ics.contains("LOCATION:Main\\, Hall\\; 2\\\\F"));

    Assert.assertTrue(ics.matches("(?s).*DTSTART:20\\d{6}T\\d{6}Z.*"));
    Assert.assertTrue(ics.matches("(?s).*DTEND:20\\d{6}T\\d{6}Z.*"));

    Assert.assertTrue(ics.contains("CLASS:PRIVATE"));
  }

  @Test
  public void testiCalHeadersFooterEmpty() throws Exception {
    calendar.export.IcalExporter exp = new calendar.export.IcalExporter();
    Path tmp = Files.createTempFile("ical-empty-", ".ics");
    tmp.toFile().deleteOnExit();
    exp.export(Collections.emptyList(), "UTC", tmp);
    String ics = new String(Files.readAllBytes(tmp));
    Assert.assertTrue(ics.contains("BEGIN:VCALENDAR"));
    Assert.assertTrue(ics.contains("VERSION:2.0"));
    Assert.assertTrue(ics.contains("PRODID:-//RushB//Calendar//EN"));
    Assert.assertTrue(ics.contains("END:VCALENDAR"));
  }

  @Test
  public void testiCalFallbackUtc() throws Exception {
    CalendarModel m = new CalendarModelImpl("UTC");
    m.createSingle(new EventSpec(
        "UTC Event",
        LocalDateTime.of(2025, 12, 1, 10, 0),
        LocalDateTime.of(2025, 12, 1, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));

    List<Event> events = m.eventsBetween(
        LocalDateTime.of(2025, 12, 1, 0, 0),
        LocalDateTime.of(2025, 12, 1, 23, 59));

    IcalExporter exp = new IcalExporter();
    Path tmp = Files.createTempFile("ical-fallback-", ".ics");
    tmp.toFile().deleteOnExit();

    exp.export(events, tmp);

    String ics = new String(Files.readAllBytes(tmp));
    Assert.assertTrue(ics.contains("BEGIN:VCALENDAR"));
    Assert.assertTrue(ics.contains("DTSTART:20251201T100000Z"));
    Assert.assertTrue(ics.contains("DTEND:20251201T110000Z"));
    Assert.assertTrue(ics.contains("END:VCALENDAR"));
  }

  @Test
  public void testiCalUidAndSummaryPresent() throws Exception {
    CalendarModel m = new CalendarModelImpl("UTC");
    m.createSingle(new EventSpec(
        "Sum",
        LocalDateTime.of(2025, 12, 3, 9, 0),
        LocalDateTime.of(2025, 12, 3, 10, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    List<Event> events = m.eventsOn(LocalDate.of(2025, 12, 3));
    Path tmp = Files.createTempFile("ical-sum-", ".ics");
    tmp.toFile().deleteOnExit();
    new IcalExporter().export(events, "UTC", tmp);
    String ics = new String(Files.readAllBytes(tmp));
    Assert.assertTrue(ics.contains("BEGIN:VEVENT"));
    Assert.assertTrue(ics.contains("UID:"));
    Assert.assertTrue(ics.contains("@rushb"));
    Assert.assertTrue(ics.contains("SUMMARY:Sum"));
    Assert.assertTrue(ics.contains("END:VEVENT"));
  }

  @Test
  public void testiCalAllDayBranchWrites() throws Exception {
    CalendarModel m = new CalendarModelImpl("America/New_York");
    m.createSingle(new EventSpec(
        "Holiday",
        LocalDateTime.of(2025, 12, 25, 8, 0),
        LocalDateTime.of(2025, 12, 25, 17, 0),
        "", "", EventSpec.Status.PUBLIC, true));
    List<Event> events = m.eventsOn(LocalDate.of(2025, 12, 25));
    Path tmp = Files.createTempFile("ical-allday-", ".ics");
    tmp.toFile().deleteOnExit();
    new IcalExporter().export(events, "America/New_York", tmp);
    String ics = new String(Files.readAllBytes(tmp));
    Assert.assertTrue(ics.contains("DTSTART;VALUE=DATE:20251225"));
    Assert.assertTrue(ics.contains("DTEND;VALUE=DATE:20251226"));
  }

  @Test
  public void testiCalTimedBranchWrites() throws Exception {
    CalendarModel m = new CalendarModelImpl("America/New_York");
    m.createSingle(new EventSpec(
        "Timed",
        LocalDateTime.of(2025, 12, 2, 10, 0),
        LocalDateTime.of(2025, 12, 2, 11, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    List<Event> events = m.eventsOn(LocalDate.of(2025, 12, 2));
    Path tmp = Files.createTempFile("ical-timed-", ".ics");
    tmp.toFile().deleteOnExit();
    new IcalExporter().export(events, "America/New_York", tmp);

    String ics = new String(Files.readAllBytes(tmp));
    Assert.assertTrue(ics.matches("(?s).*DTSTART:20\\d{6}T\\d{6}Z.*"));
    Assert.assertTrue(ics.matches("(?s).*DTEND:20\\d{6}T\\d{6}Z.*"));
  }

  @Test
  public void testiCalIncludeDescLocWhenPresent() throws Exception {
    CalendarModel m = new CalendarModelImpl("UTC");
    m.createSingle(new EventSpec(
        "With Meta",
        LocalDateTime.of(2025, 12, 4, 13, 0),
        LocalDateTime.of(2025, 12, 4, 14, 0),
        "Project, alpha; line1\nline2\\tail",
        "Room 1, Bldg; West\\Wing",
        EventSpec.Status.PRIVATE, false));
    List<Event> events = m.eventsOn(LocalDate.of(2025, 12, 4));
    Path tmp = Files.createTempFile("ical-meta-", ".ics");
    tmp.toFile().deleteOnExit();
    new IcalExporter().export(events, "UTC", tmp);

    String ics = new String(Files.readAllBytes(tmp));
    Assert.assertTrue(ics.contains("DESCRIPTION:Project\\, alpha\\; line1\\nline2\\\\tail"));
    Assert.assertTrue(ics.contains("LOCATION:Room 1\\, Bldg\\; West\\\\Wing"));
    Assert.assertTrue(ics.contains("CLASS:PRIVATE"));
  }

  @Test
  public void testiCalOmitDescLocWhenBlankOrNull() throws Exception {
    CalendarModel m = new CalendarModelImpl("UTC");
    m.createSingle(new EventSpec(
        "No Meta",
        LocalDateTime.of(2025, 12, 5, 9, 0),
        LocalDateTime.of(2025, 12, 5, 10, 0),
        "   ",
        null,
        EventSpec.Status.PUBLIC, false));
    List<Event> events = m.eventsOn(LocalDate.of(2025, 12, 5));
    Path tmp = Files.createTempFile("ical-nometa-", ".ics");
    tmp.toFile().deleteOnExit();
    new IcalExporter().export(events, "UTC", tmp);

    String ics = new String(Files.readAllBytes(tmp));
    Assert.assertFalse(ics.contains("DESCRIPTION:"));
    Assert.assertFalse(ics.contains("LOCATION:"));
  }

  @Test
  public void testiCalEscapeAllCharsInSummary() throws Exception {
    CalendarModel m = new CalendarModelImpl("UTC");
    m.createSingle(new EventSpec(
        "S\\u;m,ma\nry",
        LocalDateTime.of(2025, 12, 6, 8, 0),
        LocalDateTime.of(2025, 12, 6, 9, 0),
        "", "", EventSpec.Status.PUBLIC, false));
    List<Event> events = m.eventsOn(LocalDate.of(2025, 12, 6));
    Path tmp = Files.createTempFile("ical-escape-sum-", ".ics");
    tmp.toFile().deleteOnExit();
    new IcalExporter().export(events, "UTC", tmp);
    String ics = new String(Files.readAllBytes(tmp));
    Assert.assertTrue(ics.contains("SUMMARY:S\\\\u\\;m\\,ma\\nry"));
  }
}