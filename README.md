# VTuber Agency Management System

A Java OOP university project for managing a virtual talent agency, including talents, managers, fans, streaming schedules, and events.

## 1. Tech Stack

- **Language:** Java 21
- **UI:** JavaFX
- **Database:** PostgreSQL
- **Database Access:** JDBC (no ORM)
- **Build Tool:** Maven
- **Architecture:** MVC-style, 3-tier architecture

## 2. Project Structure

```text
vtuber-agency/
├── pom.xml                       # Maven configuration
├── README.md
├── .gitignore
│
└── src/
    ├── main/
    │   ├── java/com/vtuberagency/
    │   │   ├── Main.java         # Application entry point
    │   │   │
    │   │   ├── ui/               # UI layer
    │   │   ├── controller/       # Business logic layer
    │   │   ├── model/            # Shared domain classes
    │   │   └── database/         # Database layer
    │   │
    │   └── resources/            # FXML, CSS, images, etc.
    │
    └── test/java/                # Tests
```

## 3. Responsibilities

### UI — `ui/`

Responsible for everything the user sees and interacts with.

Examples:
- Login screen
- Talent management dashboard
- Stream scheduling interface
- Event management interface

**Put here:**
- JavaFX views and UI event handlers
- Navigation between screens
- Displaying data received from controllers

FXML, CSS, and images should go into `src/main/resources/`.

### Controller — `controller/`

Responsible for handling requests from the UI and applying business rules.

Examples:
- Creating or updating talents
- Scheduling streams
- Checking availability
- Managing events
- Validating user actions

**Put here:**
- Controller classes
- Business rules and validation
- Calls to the database layer

Example:

```java
public class TalentController {
    private TalentDatabase database;

    public TalentController(TalentDatabase database) {
        this.database = database;
    }

    public boolean addTalent(Talent talent) {
        if (talent.getName().isBlank()) {
            return false;
        }

        return database.insertTalent(talent);
    }
}
```

`TalentDatabase` is an example of a database class that must be implemented separately.

### Model — `model/`

Contains Java classes representing the entities in our system.

Possible examples:
- `User.java`
- `Manager.java`
- `Talent.java`
- `Fan.java`
- `Stream.java`
- `Event.java`

Models define the data and relevant behavior of objects.

Example:

```java
public class Talent {
    private int id;
    private String name;

    public Talent(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public String getName() {
        return name;
    }
}
```

Models are shared between layers. **Discuss changes to shared model classes with teammates** to avoid breaking their code.

### Database — `database/`

Responsible for communication with PostgreSQL using JDBC.

**Put here:**
- Database connection handling
- SQL queries (`SELECT`, `INSERT`, `UPDATE`, `DELETE`)
- Converting database results into model objects

Examples:
- `DatabaseConnection.java`
- `TalentDatabase.java`
- `StreamDatabase.java`
- `EventDatabase.java`

SQL schema and sample data scripts can be placed in `src/main/resources/sql/` if needed.

## 4. How the Layers Communicate

```text
User
  |
  v
UI (JavaFX)
  |
  | Calls controller methods
  v
Controller
  |
  | Calls database methods
  v
Database (JDBC)
  |
  v
PostgreSQL
```

For example, when a manager creates an event:

1. The UI collects the event information.
2. The controller validates the information.
3. The controller calls the database layer.
4. The database layer executes SQL.
5. The result is returned to the controller and then the UI.

All layers run within one desktop application. **No HTTP API or REST server is required.**

## 5. Running the Project

### Requirements

- JDK 21
- Maven
- PostgreSQL (required when using database features)

Check your installations:

```bash
java -version
mvn -version
```

Clone the repository:

```bash
git clone <repository-url>
cd vtuber-agency
```

Run the application:

```bash
mvn javafx:run
```

Maven downloads the required Java dependencies automatically.

To preview Discover VTubers without a database connection:

```bash
mvn compile javafx:run -Djavafx.args=--ui-preview
```

In NetBeans, use **Run Maven > Goals...** and enter `compile javafx:run -Djavafx.args=--ui-preview`.
The manager workspace has three pages: **Content proposals**, **Stream schedule**, and **Manage VTubers**. The creator workspace has **Content proposals**, **My streams**, and **Fan polls**. Both overview dashboards have been removed; each workspace's pages link directly to its other two pages. Normal startup opens **Login**. A successful login opens Discover for fans, Content proposals for creators, or Manage VTubers for managers. The UI preview entry is Discover.

Login uses the current synchronous AuthController API: it clears the previous session, calls authentication, checks the newly established user and loads the role page. Failed authentication or page loading leaves Login available with feedback and restores the controls. Slow authentication can still block the UI; a background result API remains future backend coordination. Workspace pages retain sample data except for the manager Content proposals page described below.

Manager **Content proposals** loads the agency-wide pending queue from PostgreSQL and saves approvals/rejections with the logged-in reviewer's ID, an optional approval note or required rejection reason, and a database review timestamp. Opening, Refresh, and confirmed saves load through background tasks. Only a still-pending proposal can be reviewed, and exactly one updated row confirms success. An unconfirmed save retains the draft and requires Refresh before retrying. Each operation closes its own JDBC connection and resources. Navigation/logout cancels pending tasks and ignores late results; cancellation cannot undo an already committed review. Reviewed history is deferred, so saved decisions leave the pending queue. Live PostgreSQL persistence has not yet been verified.

Every fan, creator, and manager workspace page has **Log out** above the sidebar profile. It opens a fresh Login form in the same window and clears the current session through `AuthController.logout()`. The fan schedule and polls pages also cancel pending background requests and ignore their late results. If Login cannot load, an error is shown and the current page and session remain available for retry. Cancelling a vote request does not undo a vote that has already been saved.

Registration offers a non-editable account role selector using the existing UserRole enum (FAN, VTUBER, MANAGER), with FAN selected by default. The UI passes the selected role to the existing three-argument AuthController.register method. Register and Enter submit the form, blank input or a missing role is rejected, backend feedback is displayed and passwords are cleared after an attempt. The role selector is disabled during submission and after confirmed account creation. A confirmed success disables the completed form and offers Log in; registration does not sign the user in. A Login page-load failure preserves the account-created state and allows navigation retry. Registration uses the current exact success String and synchronous API, so hashing/database work can block the UI. Real persistence requires the configured PostgreSQL database; UI verification with controlled responses does not establish a live signup.
Select **Discover VTubers** in the fan sidebar to try the supplied-data preview. Following a creator changes the button to **Following** and places their row above non-followed creators; clicking it again unfollows. Each group preserves the supplied creator order. The page supports supplied fan identity, creator lists and followed IDs, plus loading/empty/error states. Follow changes are local to that page instance and reset on navigation; they do not write to PostgreSQL or update the schedule/polls pages. Select **Stream schedule** in the sidebar to try its display and Refresh behavior.
The preview window is titled **VTuber Agency · UI preview**. This option skips database initialization and database cleanup; it does not authenticate a user or provide database operations. Running without `--ui-preview` keeps the normal database startup path and requires a configured `.env` file and PostgreSQL.

The fan Stream schedule now renders supplied `Schedule` objects with titles, creator names, platforms, UTC dates, optional end times and a stream count. Opening the page and pressing **Refresh** both request results through the same background loading path, with loading, empty, success and retryable error states. The default FXML controller reads two local Luna samples created in `initialize`; Refresh rereads that preview input. It does not query saved follows or observe Discover's local buttons.

The fan **Fan polls** page renders supplied `FanPollView` objects with creator, UTC deadline, option counts, percentages, and Vote buttons. Opening and **Refresh** use a background read; voting uses a background write. The default controller creates two local Luna samples, and a confirmed local vote remains visible after Refresh on the same page. Navigation creates a new page and resets that preview. `Fan_pollsController.PollOperations` is the read/vote handoff for an authenticated business adapter; saved voting and followed-only reads are not connected yet. `FanPollView` and `PollOptionView` are additive shared result classes; the creator poll preview classes remain available. All three fan FXML controller names now match their `com.vtuberagency.ui` classes.

For schedule integration, configure `Stream_scheduleController(Callable<List<Schedule>>)` through an `FXMLLoader` controller factory before `load()`. The callable runs on a background thread and must return fresh, already-filtered, ordered schedules for its captured authenticated fan, or throw on failure. It must own/close its JDBC resources and avoid JavaFX controls. Supply the fan display name through `showFanProfile` after loading. The controller now resides in `com.vtuberagency.ui`; the business read and database mapping remain separate teammate work.

Database connection settings will be configured separately. Do not commit database passwords or other credentials.

## 6. Git Workflow

Please do not push unfinished changes directly to `main`.

Create a feature branch:

```bash
git switch -c feature/talent-management
```

After making changes:

```bash
git add .
git commit -m "Implement talent management"
git push -u origin feature/talent-management
```

Create a pull request on GitHub to merge your changes into `main`.

**Before integrating features:**
- Make sure the project compiles.
- Check that you haven't broken another layer.
- Coordinate changes to shared classes and method signatures.
- Do not commit generated files from `target/`.

The goal is to build a working desktop application that demonstrates Java OOP principles and clean separation of responsibilities, without unnecessary complexity.
