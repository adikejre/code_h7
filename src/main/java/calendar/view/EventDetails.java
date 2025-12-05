package calendar.view;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Container for event creation details.
 * Holds all the information needed to create a new event,
 * matching the EventSpec model requirements.
 */
public class EventDetails {
  public final String subject;
  public final LocalDateTime start;
  public final LocalDateTime end;
  public final String description;
  public final String location;
  public final String status;
  public final boolean isAllDay;
  public final boolean isRecurring;
  public final String weekdays;
  public final Integer occurrences;
  public final LocalDate untilDate;

  /**
   * Create event details with all fields.
   *
   * @param subject     the event title/subject
   * @param start       the start date-time
   * @param end         the end date-time
   * @param description the event description
   * @param location    the event location
   * @param status      the event status: "PUBLIC" or "PRIVATE"
   * @param isAllDay    whether this is an all-day event
   * @param isRecurring whether this event repeats
   * @param weekdays    for recurring events: which days
   * @param occurrences for recurring events: how many times
   * @param untilDate   for recurring events: repeat until this date
   */
  public EventDetails(String subject, LocalDateTime start, LocalDateTime end,
                      String description, String location, String status,
                      boolean isAllDay, boolean isRecurring, String weekdays,
                      Integer occurrences, LocalDate untilDate) {
    this.subject = subject;
    this.start = start;
    this.end = end;
    this.description = description;
    this.location = location;
    this.status = status;
    this.isAllDay = isAllDay;
    this.isRecurring = isRecurring;
    this.weekdays = weekdays;
    this.occurrences = occurrences;
    this.untilDate = untilDate;
  }
}