package calendar.copy;

import calendar.model.CalendarModel;
import calendar.model.EventSpec;
import calendar.model.impl.Event;
import calendar.model.impl.EventId;
import calendar.model.impl.SeriesId;
import calendar.model.impl.SeriesRule;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Implements {@link CopyService} by providing utilities to copy single events,
 * all events on a date, or events across a date range between calendar models.
 * Preserves event properties while adjusting dates and times as needed.
 */
public class CopyServiceImpl implements CopyService {

  @Override
  public void copyEvent(CalendarModel src, String subject, LocalDateTime srcStart,
                        CalendarModel dst, LocalDateTime dstStart) {
    Event srcEvt = findBySubjectAndStart(src, subject, srcStart);

    Duration dur = Duration.between(srcEvt.start(), srcEvt.end());
    LocalDateTime targetStart = dstStart;
    LocalDateTime targetEnd = targetStart.plus(dur);

    EventSpec spec = new EventSpec(
        srcEvt.subject(), targetStart, targetEnd,
        srcEvt.description(), srcEvt.location(),
        srcEvt.status(), srcEvt.allDay()
    );

    dst.createSingle(spec);
  }

  @Override
  public void copyEventsOnDate(CalendarModel src, LocalDate srcDate,
                               CalendarModel dst, LocalDate dstStartDate) {

    List<Event> srcEvents = src.eventsOn(srcDate);
    if (srcEvents.isEmpty()) {
      return;
    }

    ZoneId srcZone = ZoneId.of(src.getTimezone());
    ZoneId dstZone = ZoneId.of(dst.getTimezone());

    List<Event> singles = nonSeriesEvents(srcEvents);
    Map<SeriesId, List<Event>> seriesGroups = groupBySeries(srcEvents);

    for (Event e : singles) {
      ZonedDateTime srcStartZ = e.start().atZone(srcZone);
      ZonedDateTime srcEndZ = e.end().atZone(srcZone);

      LocalTime destStartTime = srcStartZ.withZoneSameInstant(dstZone).toLocalTime();
      LocalTime destEndTime = srcEndZ.withZoneSameInstant(dstZone).toLocalTime();

      LocalDateTime destStart = dstStartDate.atTime(destStartTime);
      LocalDateTime destEnd = dstStartDate.atTime(destEndTime);

      EventSpec spec = new EventSpec(
          e.subject(), destStart, destEnd,
          e.description(), e.location(), e.status(), e.allDay()
      );
      dst.createSingle(spec);
    }

    for (List<Event> group : seriesGroups.values()) {
      List<Event> shadows = new ArrayList<>();

      for (Event e : group) {
        ZonedDateTime s = e.start().atZone(srcZone).withZoneSameInstant(dstZone);
        ZonedDateTime en = e.end().atZone(srcZone).withZoneSameInstant(dstZone);

        LocalDateTime destStart = dstStartDate.atTime(s.toLocalTime());
        LocalDateTime destEnd = dstStartDate.atTime(en.toLocalTime());

        shadows.add(new Event(new EventId(), null,
            e.subject(), destStart, destEnd,
            e.description(), e.location(), e.status(), e.allDay()));
      }

      shadows.sort(Comparator.comparing(Event::start));

      EventSpec baseSpec = makeBaseSpecFrom(group.get(0), shadows.get(0).start());
      SeriesRule rule = buildRuleForCopiedSeries(shadows);

      dst.createSeries(baseSpec, rule);
    }
  }


  @Override
  public void copyEventsBetween(CalendarModel src, LocalDate fromDate, LocalDate toDate,
                                CalendarModel dst, LocalDate dstStartDate) {
    LocalDateTime winStart = fromDate.atStartOfDay();
    LocalDateTime winEnd = toDate.plusDays(1).atStartOfDay().minusSeconds(1);

    List<Event> srcEvents = src.eventsBetween(winStart, winEnd);
    if (srcEvents.isEmpty()) {
      return;
    }

    LocalDateTime dstAnchor = dstStartDate.atStartOfDay();

    Map<SeriesId, List<Event>> bySeries = groupBySeries(srcEvents);
    for (Map.Entry<SeriesId, List<Event>> entry : bySeries.entrySet()) {
      List<Event> group = entry.getValue();
      if (group.isEmpty()) {
        continue;
      }

      Event firstSrc = group.get(0);

      Duration offsetFromWindowStart = Duration.between(winStart, firstSrc.start());
      LocalDateTime destFirstStart = dstAnchor.plus(offsetFromWindowStart);

      EventSpec base = makeBaseSpecFrom(firstSrc, destFirstStart);

      Set<DayOfWeek> days = new HashSet<>();
      for (Event srcEv : group) {
        Duration off = Duration.between(firstSrc.start(), srcEv.start());
        LocalDateTime thisDestStart = destFirstStart.plus(off);
        days.add(thisDestStart.getDayOfWeek());
      }

      int occurrences = group.size();
      SeriesRule rule = new SeriesRule(days, occurrences, null,
          destFirstStart.toLocalTime());

      dst.createSeries(base, rule);
    }

    List<Event> singles = nonSeriesEvents(srcEvents);
    for (Event e : singles) {
      Duration offset = Duration.between(winStart, e.start());
      Duration dur = Duration.between(e.start(), e.end());

      LocalDateTime targetStart = dstAnchor.plus(offset);
      LocalDateTime targetEnd = targetStart.plus(dur);

      EventSpec spec = new EventSpec(
          e.subject(), targetStart, targetEnd,
          e.description(), e.location(), e.status(), e.allDay());
      dst.createSingle(spec);
    }
  }

  private Event findBySubjectAndStart(CalendarModel src, String subject, LocalDateTime start) {
    List<Event> day = src.eventsOn(start.toLocalDate());
    return day.stream()
        .filter(e -> e.subject().equals(subject) && e.start().equals(start))
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException(
            "Event not found: \"" + subject + "\" at " + start));
  }

  private Map<SeriesId, List<Event>> groupBySeries(List<Event> events) {
    Map<SeriesId, List<Event>> bySeries = new HashMap<>();
    for (Event e : events) {
      if (e.seriesId() != null) {
        bySeries.computeIfAbsent(e.seriesId(), k -> new ArrayList<>()).add(e);
      }
    }
    for (List<Event> group : bySeries.values()) {
      group.sort(Comparator.comparing(Event::start));
    }
    return bySeries;
  }

  private List<Event> nonSeriesEvents(List<Event> events) {
    List<Event> singles = new ArrayList<>();
    for (Event e : events) {
      if (e.seriesId() == null) {
        singles.add(e);
      }
    }
    return singles;
  }

  private SeriesRule buildRuleForCopiedSeries(List<Event> destSeriesEvents) {
    Set<DayOfWeek> days = new HashSet<>();
    for (Event e : destSeriesEvents) {
      days.add(e.start().getDayOfWeek());
    }
    int occurrences = destSeriesEvents.size();
    LocalTime startTime = destSeriesEvents.get(0).start().toLocalTime();
    return new SeriesRule(days, occurrences, null, startTime);
  }

  private EventSpec makeBaseSpecFrom(Event srcEvent, LocalDateTime destStart) {
    Duration span = Duration.between(srcEvent.start(), srcEvent.end());
    LocalDateTime destEnd = destStart.plus(span);

    return new EventSpec(
        srcEvent.subject(),
        destStart,
        destEnd,
        srcEvent.description(),
        srcEvent.location(),
        srcEvent.status(),
        srcEvent.allDay()
    );
  }
}