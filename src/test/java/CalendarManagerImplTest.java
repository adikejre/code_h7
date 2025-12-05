import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import calendar.manager.CalendarManager;
import calendar.manager.CalendarManagerImpl;
import calendar.model.CalendarModel;
import calendar.model.impl.CalendarModelImpl;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

/**
 * Tests {@code CalendarManagerImpl} for managing multiple calendars, switching
 * active calendars, and delegating operations correctly to each calendar model.
 */
public class CalendarManagerImplTest {

  private CalendarManager manager;
  private CalendarModel modelA;
  private CalendarModel modelB;

  /**
   * Initializes a fresh CalendarManager and two CalendarModel instances
   * before each test. Ensures tests run with clean, independent models.
   */
  @Before
  public void setup() {
    manager = new CalendarManagerImpl();
    modelA = new CalendarModelImpl("UTC");
    modelB = new CalendarModelImpl("America/New_York");
  }

  @Test
  public void testCreateCalendar() {
    manager.createCalendar("Work", modelA);
    List<String> names = manager.listCalendars();

    assertEquals(1, names.size());
    assertEquals("Work", names.get(0));
  }

  @Test
  public void testCreateCalendarWithDuplicateName() {
    manager.createCalendar("Work", modelA);
    try {
      manager.createCalendar("Work", modelB);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testCreateCalendarWithInvalidName() {
    try {
      manager.createCalendar("   ", modelA);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testCreateCalendarWithNullName() {
    try {
      manager.createCalendar(null, modelA);
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testSelectCalendar() {
    manager.createCalendar("Work", modelA);
    manager.createCalendar("Personal", modelB);
    manager.selectCalendar("Personal");
    assertEquals(modelB, manager.getSelectedCalendar());
  }

  @Test
  public void testSelectNonExistingCalendar() {
    try {
      manager.selectCalendar("Unknown");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testRenameCalendar() {
    manager.createCalendar("Work", modelA);
    manager.renameCalendar("Work", "Office");
    List<String> names = manager.listCalendars();
    assertTrue(names.contains("Office"));
    assertFalse(names.contains("Work"));
    assertEquals(modelA, manager.getSelectedCalendar());
  }

  @Test
  public void testRenameCalendarToExistingName() {
    manager.createCalendar("Work", modelA);
    manager.createCalendar("Personal", modelB);
    try {
      manager.renameCalendar("Work", "Personal");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testRenameCalendarInvalidNewName() {
    manager.createCalendar("Work", modelA);
    try {
      manager.renameCalendar("Work", "");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testRenameNonExistingCalendar() {
    try {
      manager.renameCalendar("Unknown", "Office");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testDeleteCalendar() {
    manager.createCalendar("Work", modelA);
    manager.createCalendar("Personal", modelB);
    manager.deleteCalendar("Work");
    List<String> names = manager.listCalendars();
    assertEquals(1, names.size());
    assertEquals("Personal", names.get(0));
  }

  @Test
  public void testDeleteCalendarInvalid() {
    try {
      manager.deleteCalendar("Unknown");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testGetSelectedCalendarAfterDeletion() {
    manager.createCalendar("Work", modelA);
    manager.deleteCalendar("Work");
    try {
      manager.getSelectedCalendar();
      assert false;
    } catch (IllegalStateException e) {
      assert true;
    }
  }

  @Test
  public void testAutoSelectFirstCalendar() {
    manager.createCalendar("Work", modelA);
    assertEquals(modelA, manager.getSelectedCalendar());
  }

  @Test
  public void testGetCalendar() {
    manager.createCalendar("Work", modelA);
    manager.createCalendar("Personal", modelB);
    assertEquals(modelA, manager.getCalendar("Work"));
    assertEquals(modelB, manager.getCalendar("Personal"));
  }

  @Test
  public void testGetCalendarNonExistent() {
    try {
      manager.getCalendar("Unknown");
      assert false;
    } catch (IllegalArgumentException e) {
      assert true;
    }
  }

  @Test
  public void testListCalendars() {
    manager.createCalendar("Work", modelA);
    manager.createCalendar("Personal", modelB);
    List<String> names = manager.listCalendars();
    assertEquals(2, names.size());
    assertTrue(names.contains("Work"));
    assertTrue(names.contains("Personal"));
  }

  @Test
  public void testListCalendarsEmpty() {
    List<String> names = manager.listCalendars();
    assertEquals(0, names.size());
  }

  @Test
  public void testRenameUpdatesSelectedCalendar() {
    manager.createCalendar("Work", modelA);
    manager.selectCalendar("Work");
    manager.renameCalendar("Work", "Office");
    assertEquals(modelA, manager.getSelectedCalendar());
    assertEquals(modelA, manager.getCalendar("Office"));
  }

  @Test
  public void testDeleteNonSelectedCalendar() {
    manager.createCalendar("Work", modelA);
    manager.createCalendar("Personal", modelB);
    manager.selectCalendar("Work");
    manager.deleteCalendar("Personal");
    assertEquals(modelA, manager.getSelectedCalendar());
  }

  @Test
  public void testMultipleCalendarsWithDifferentTimezones() {
    CalendarModel utcModel = new CalendarModelImpl("UTC");
    CalendarModel nyModel = new CalendarModelImpl("America/New_York");
    CalendarModel laModel = new CalendarModelImpl("America/Los_Angeles");
    manager.createCalendar("UTC", utcModel);
    manager.createCalendar("NY", nyModel);
    manager.createCalendar("LA", laModel);
    assertEquals("UTC", manager.getCalendar("UTC").getTimezone());
    assertEquals("America/New_York", manager.getCalendar("NY").getTimezone());
    assertEquals("America/Los_Angeles", manager.getCalendar("LA").getTimezone());
  }
}