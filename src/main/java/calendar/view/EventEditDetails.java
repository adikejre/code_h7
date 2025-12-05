package calendar.view;

import java.time.LocalDateTime;

/**
 * Container for event edit details.
 * Holds all the information needed to edit an existing event.
 */
public class EventEditDetails {
  public final String subject;
  public final LocalDateTime start;
  public final LocalDateTime end;
  public final String property;
  public final String newValue;
  public final String scope;

  /**
   * Create event edit details.
   *
   * @param subject  the original event subject (to identify the event)
   * @param start    the original event start time (to identify the event)
   * @param end      the original event end time (to identify the event, may be null)
   * @param property which property to edit (subject, location, description, etc.)
   * @param newValue the new value for the property
   * @param scope    the edit scope (INSTANCE, FROM_HERE, WHOLE_SERIES)
   */
  public EventEditDetails(String subject, LocalDateTime start, LocalDateTime end,
                          String property, String newValue, String scope) {
    this.subject = subject;
    this.start = start;
    this.end = end;
    this.property = property;
    this.newValue = newValue;
    this.scope = scope;
  }
}