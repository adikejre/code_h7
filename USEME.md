# Overview

A calendar application supporting multiple calendars, timezones, single and recurring events, editing, printing, copying between calendars, CSV/iCal export, and full GUI interaction.
The application follows MVC architecture and works on Windows / macOS / Linux.

## 1. Requirements:
   - Java 11+
   - Gradle (wrapper included — no installation required)
   - Works on Windows, macOS, and Linux
## 2. Build Instructions
   - From the project root:
     - macOS / Linux: ./gradlew clean jar
     - Windows: .\\gradlew.bat clean jar 
   - The runnable JAR will be created at:
build/libs/

## 3. Running the Application
   - GUI Mode (default): java -jar build/libs/<JAR\_NAME>.jar
   - Interactive Mode: java -jar build/libs/<JAR\_NAME>.jar --mode interactive 
   - Headless Mode: java -jar build/libs/<JAR\_NAME>.jar --mode headless res/commands.txt

## 4. Using the GUI: 
   Below is a bullet-point list of how to perform all supported GUI operations. 
   - Launching: 
     - Run the JAR with no arguments. 
     - The GUI opens showing a month view.

   - Current Calendar \& Timezone: 
     - The top-left shows current calendar name and timezone.
     - Default calendar is created automatically using system timezone.

   - Create Calendar: 
     - Click “Create Calendar” (top right). 
     - Enter a calendar name. 
     - Choose a timezone from the dropdown. 
     - Calendar is added to the system.

   - Switch Calendar:
      - Click “Select Calendar”.
      - Choose a calendar from the list.
      - Calendar name + timezone update instantly.

   - Navigate Calendar:
     - Click days on the month grid to select a date.
     - Right panel shows all events for that date.

   - Create Event: 
     - Select a date.
     - Click “Create Event”.
     - Fill the Event Creation dialog:
       - Subject
       - Start \& End (or choose All-Day)
       - Recurrence: Weekdays (optional)
       - Number of occurrences or Until date
       - Description 
       - Location 
       - Status
     - Click Create.

   - Edit Events: You can edit in two ways:
     - Via Edit Button: 
       - Select a date. 
       - Click “Edit Event”.
       - A message instructs you to double-click an event.

     - Via Double-click:
       - Double-click any event in the event list.
       - Edit dialog opens.
       - Choose edit scope:
         - Instance (one event),
         - From here (this and future in series), or
         - Whole series.
       - Modify property and submit.

   - View Events for Selected Day:
     - Selecting a date automatically updates the right-side event list.
     - Events appear with time, subject, and metadata.

## 5. Using Command-Line Mode (Interactive \& Headless)

   - Calendar Commands:
     - create calendar --name Personal --timezone America/New\_York
     - edit calendar --name Personal --property timezone America/Chicago
     - use calendar --name Personal

   - Event Creation
     - Single event:
     create event "Meeting" from 2025-03-10T10:00 to 2025-03-10T11:00
     - All-day:
     create event "Holiday" on 2025-12-25
     - Recurring:
       - create event "Standup" from 2025-03-01T09:00 to 2025-03-01T09:30 repeats MTWRF for 10 times
       - create event "Yoga" on 2025-03-08 repeats SU until 2025-04-15

   - Editing Events
     - Edit instance:
     edit event subject "Meeting" from 2025-03-10T10:00 to 2025-03-10T11:00 with "Updated Meeting"

     - Edit future:
     edit events location "Standup" from 2025-03-12T09:00 with "Room 22"

     - Edit series:
     edit series description "Yoga" from 2025-03-08 with "Morning session"

   - Querying:
     - print events on 2025-03-10
     - print events from 2025-03-10T00:00 to 2025-03-20T23:59
     - show status on 2025-03-10T10:30

   - Copying Events (CLI Only)
     - copy event "Meeting" on 2025-03-10T10:00 --target Work to 2025-04-01T10:00
     - copy events on 2025-03-10 --target School to 2025-03-20
     - copy events between 2025-03-01 and 2025-03-15 --target Travel to 2025-04-10

   - Exporting (CLI Only)
     - CSV: export cal mycal.csv
     - iCal: export cal mycal.ical

## 6. Architecture Overview:
   - Controller:
     - GuiController
     - InteractiveRunner
     - HeadlessRunner
     - CommandParser
     - CommandBuilder
   - Model;
     - CalendarManager, CalendarManagerImpl
     - CalendarModel, CalendarModelImpl
     - Event, EventSpec
     - SeriesRule, SeriesId, EventId
   - Copying
     - CopyService
     - CopyServiceImpl
   - Exporting
     - Exporter
     - CsvExporter
     - IcalExporter

Events belong to calendars with independent timezones, preserving correctness of scheduling and recurrence rules.

End of USEME.md