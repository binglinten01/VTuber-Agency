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

To open UI preview without a database connection:

```bash
mvn compile javafx:run -Djavafx.args=--ui-preview
```

In NetBeans, use **Run Maven > Goals...** and enter `compile javafx:run -Djavafx.args=--ui-preview`.
The manager workspace has three pages: **Content proposals**, **Stream schedule**, and **Manage VTubers**. The creator workspace has **Content proposals**, **My streams**, and **Fan polls**. Both overview dashboards have been removed; each workspace's pages link directly to its other two pages. Normal startup opens **Login**. A successful login opens Discover for fans, Content proposals for creators, or Manage VTubers for managers. The current UI preview entry is Manage VTubers. Preview does not authenticate a user, so the connected roster shows a manager sign-in message; use normal startup and a MANAGER login to load saved records.

Login uses the current synchronous AuthController API: it clears the previous session, calls authentication, checks the newly established user and loads the role page. Failed authentication or page loading leaves Login available with feedback and restores the controls. Slow authentication can still block the UI; a background result API remains future backend coordination. Connected manager pages are Content proposals and the Manage VTubers roster read described below. Fan and creator saved-data connections await the typed backend contracts listed in their TODO files.

Manager **Content proposals** loads the agency-wide pending queue from PostgreSQL and saves approvals/rejections with the logged-in reviewer's ID, an optional approval note or required rejection reason, and a database review timestamp. Opening, Refresh, and confirmed saves load through background tasks. Only a still-pending proposal can be reviewed, and exactly one updated row confirms success. An unconfirmed save retains the draft and requires Refresh before retrying. Each operation closes its own JDBC connection and resources. Navigation/logout cancels pending tasks and ignores late results; cancellation cannot undo an already committed review. Reviewed history is deferred, so saved decisions leave the pending queue. Live PostgreSQL persistence has not yet been verified.

Manager **Manage VTubers** loads the signed-in manager's assigned creators through the existing `ManagerController.getManagedVTubers()` method. The page shows stage names, account usernames, talent status, and follower counts; search filters the loaded records and Refresh rereads them on a background task. Loading, empty, and retryable error states are supported, and navigation/logout cancels pending reads and ignores late results. Add VTuber and Remove remain unavailable in this frontend. The backend already provides assignment of an existing account; an account picker and assignment safeguards remain to be connected, while removal needs a backend unassign operation. The former platform/channel creation form has been removed because those fields are not supplied by the existing account model. Backend and database files were not modified for this roster integration; live PostgreSQL reads remain unverified.

Every fan, creator, and manager workspace page has **Log out** above the sidebar profile. It opens a fresh Login form in the same window and clears the current session through `AuthController.logout()`. The fan Discover, schedule, and polls pages also cancel pending background requests and ignore their late results. If Login cannot load, an error is shown and the current page and session remain available for retry. Cancelling a vote or follow request does not undo a change that has already been saved.

Registration offers a non-editable account role selector using the existing UserRole enum (FAN, VTUBER, MANAGER), with FAN selected by default. The UI passes the selected role to the existing three-argument AuthController.register method. Register and Enter submit the form, blank input or a missing role is rejected, backend feedback is displayed and passwords are cleared after an attempt. The role selector is disabled during submission and after confirmed account creation. A confirmed success disables the completed form and offers Log in; registration does not sign the user in. A Login page-load failure preserves the account-created state and allows navigation retry. Registration uses the current exact success String and synchronous API, so hashing/database work can block the UI. Real persistence requires the configured PostgreSQL database; UI verification with controlled responses does not establish a live signup.
Fan **Discover VTubers**, **Stream schedule**, and **Fan polls** now retain frontend responsibilities only. The `ExistingDiscoveryOperations`, `ExistingFanScheduleOperations` and `ExistingFanPollOperations` implementations were removed because they mapped JDBC results and called database helpers from ui/. Default FXML navigation supplies no backend implementation, shows explicit unavailable messages and disables search/Refresh/follow/vote requests until typed business operations are provided. The pages retain rendering, input controls, status/feedback views, guarded tasks and navigation/logout.

`FanRequestQueue` remains unchanged as a UI task worker, and `FanStreamView` remains unchanged as a four-field display object with copied timestamp values. `DiscoveryOperations` remains a UI contract. Fan poll display/result containers now live inside `Fan_pollsController`, and the schedule Result lives inside `Stream_scheduleController`. Discover accepts the supplied business outcome; its post-action read refreshes the display and no longer proves a write by comparing saved follow IDs. A successful action with a failed display reload is reported separately.

The tracked [Fan backend TODO](FAN-BACKEND-TODO.md) covers typed profile/discovery/schedule/poll reads, session-bound business operations, atomic follow/counter changes, authoritative voting checks, reliable outcomes and acceptance criteria. No existing backend, database, model or session files were changed in this cleanup. A clean compilation and frontend-only FXML/state/task/navigation checks passed without database initialization. Local Lesson `teach/backend-audit/lessons/0014-fan-frontend-boundary.html` and `reference/fan-mvc-boundary.html` supersede the historical fan integration lessons.

The preview window is titled **VTuber Agency · UI preview**. This option skips database initialization and database cleanup; it does not authenticate a user or provide database operations. Running without `--ui-preview` keeps the normal database startup path and requires a configured `.env` file and PostgreSQL.

Database connection settings will be configured separately. Do not commit database passwords or other credentials.

Creator **Content proposals**, **My streams**, and **Fan polls** retain their frontend forms, input feedback, rendering, details/edit modes, confirmations and guarded task/navigation behavior. Their former `ExistingCreatorProposalOperations`, `ExistingCreatorStreamOperations` and `ExistingCreatorPollOperations` implementations were removed because they performed JDBC mapping and backend business coordination inside `ui/`.

The screens keep small nested UI dependency interfaces and presentation/result containers. Default FXML loading supplies no implementation, shows saved data as unavailable, and disables Refresh/persistence actions. This is a deferred backend connection, not an empty successful database read or a local publishing preview. Controlled frontend dependencies can still exercise the rendering and event paths. No JDBC mapping, direct database helper calls, ownership verification, write readback or partial-publish compensation remains in these creator controllers.

Backend/database/model/session files were left unchanged. Existing raw cursor reads and global-session write wrappers remain available in the backend, but no new frontend workaround is used to bypass their limitations. The tracked [Creator backend TODO](CREATOR-BACKEND-TODO.md) lists typed reads, session-bound business operations, authoritative validation/authorization, reliable affected-row outcomes and transactional poll publishing needed before reconnecting the screens. It also documents the UI interfaces and acceptance checks. Fan requirements are listed separately in [FAN-BACKEND-TODO.md](FAN-BACKEND-TODO.md); manager integrations remain outside these cleanups.

Compilation and frontend-only FXML/state/navigation checks passed without database initialization. Local Lesson `teach/backend-audit/lessons/0013-creator-frontend-boundary.html` and `reference/creator-mvc-boundary.html` explain the current boundary. Earlier creator integration lessons are marked historical. The existing `/teach` ignore rule keeps learning files local.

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
