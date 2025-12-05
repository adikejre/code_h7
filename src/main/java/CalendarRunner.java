import calendar.cli.HeadlessRunner;
import calendar.cli.InteractiveRunner;
import calendar.manager.CalendarManager;
import calendar.manager.CalendarManagerImpl;
import calendar.view.JframeView;

/**
 * Entry point for the calendar application.
 * Supports interactive, headless (file-based), and GUI modes.
 */
public class CalendarRunner {

  /**
   * Main entry point for the program.
   * Behavior per spec:
   * - java -jar JARNAME.jar                -> launch GUI
   * - java -jar JARNAME.jar --mode interactive
   * - java -jar JARNAME.jar --mode headless path-of-script-file
   */
  public static void main(String[] args) {
    // No arguments: launch GUI
    if (args == null || args.length == 0) {
      CalendarManager manager = new CalendarManagerImpl();
      launchGui(manager);
      return;
    }

    // With arguments: delegate to run() and exit with its code
    int exitCode = run(args);
    System.exit(exitCode);
  }

  /**
   * Runs the calendar application with the given arguments (non-GUI modes).
   *
   * @param args command-line arguments
   * @return 0 if successful, otherwise 1
   */
  static int run(String[] args) {
    // For direct calls from tests: treat null/empty as error here.
    if (args == null || args.length == 0) {
      System.err.println(
          "Error: Missing arguments. Use --mode interactive | --mode headless <file>");
      return 1;
    }

    if (!"--mode".equalsIgnoreCase(args[0]) || args.length < 2) {
      System.err.println("Error: first arg must be --mode <interactive|headless> [file]");
      return 1;
    }

    String which = args[1].toLowerCase();
    CalendarManager manager = new CalendarManagerImpl();

    switch (which) {
      case "interactive":
        new InteractiveRunner(manager, System.in, System.out).run();
        return 0;

      case "headless":
        if (args.length < 3) {
          System.err.println("Error: headless mode requires a path to a commands file.");
          return 1;
        }
        new HeadlessRunner(manager, args[2], System.out).run();
        return 0;

      default:
        System.err.println("Error: unknown mode '" + which + "'. Use interactive | headless.");
        return 1;
    }
  }

  /**
   * Launches the GUI.
   */
  private static void launchGui(CalendarManager manager) {
    calendar.view.ViewInterface view = new JframeView();
    new calendar.gui.GuiController(manager, view);
    view.makeVisible();
  }
}