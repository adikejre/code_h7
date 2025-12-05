# 1\. Additional Design Changes
Below is a list of design changes, with brief justification for each.
## 1.1 Introduced Separate CommandParser and CommandBuilder
- Change: Instead of a monolithic controller parsing and running commands, parsing was isolated in CommandParser, while CommandBuilder constructs executable command objects.
- Justification: Improves modularity, testability, and keeps parsing logic independent from execution.

## 1.2 Added a Dedicated GUI Controller (GuiController)
- Change: A controller specialized for GUI interactions was created instead of reusing the CLI controller.
- Justification: GUI interaction semantics differ significantly from text commands; isolating the GUI controller avoids tight coupling between UI and CLI logic.

## 1.3 Added a Features Interface
- Change: GUI communicates with the controller exclusively through a callback interface (Features).
- Justification: Supports inversion of control and keeps the view passive. Also makes the controller fully mockable for testing.

## 1.4 Added ViewInterface \& EventView Abstraction
- Change: View communicates through a dedicated interface, and events are exposed through a read-only EventView.
- Justification: Prevents GUI from depending on internal model logic. Stronger separation aligns with MVC and avoids leaking implementation details.

## 1.5 Added Controller Methods Supporting Full Event Metadata
- Change: Event creation now supports description, location, and status directly (via “Full” creation methods).
- Justification: Required for a complete GUI dialog experience.

## 1.6 Refined Editing Logic to Support Three Scopes
- Change: Clear scoping implemented:
  - INSTANCE
  - FROM\_HERE
  - WHOLE\_SERIES
- Justification: Makes recurring editing explicit and user-controlled.

## 1.7 Created a Default Calendar Automatically on GUI Startup
- Change: GUI initializes a calendar named "Default" in the system timezone without user interaction.
- Justification: Provides smoother UX, avoids a blank interface, and makes the GUI usable immediately.

## 1.8 Added Full-Series Handling Utilities in Controller
- Change: Added logic to detect, interpret, and apply edits to recurring series.
- Justification: Required to support editing from GUI without requiring text commands; adds clarity and reliability.

# 2. Features Working in Final Submission

General
* Multi-calendar management
* Default calendar automatically created
* Timezone support per calendar

GUI
* Month view with clickable dates
* Event list showing events for selected date
* Create single, all-day, and recurring events
* Edit events (instance / from-here / whole-series)
* Double-click event editing
* Error dialogs for invalid input

CLI
* Fully supports creation, editing, series creation, copy operations, export, printing, busy status
* Headless mode executes scripts correctly
* Interactive mode works as expected