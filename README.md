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
The manager workspace has two pages: **Content proposals** and **Stream schedule**. The fan workspace has **Discover VTubers** and **Stream schedule**. The creator workspace has **Content proposals** and **My streams**. Overview dashboards have been removed; each workspace provides direct navigation among its remaining pages. Normal startup opens **Login**. A successful login opens Discover for fans, Content proposals for creators, or Content proposals for managers. UI preview opens the manager Content proposals page. Preview does not authenticate a user, so that page shows a manager sign-in message; use normal startup and a MANAGER login to load saved proposals.

Login uses the current synchronous AuthController API: it clears the previous session, calls authentication, checks the newly established user and loads the role page. Failed authentication or page loading leaves Login available with feedback and restores the controls. Slow authentication can still block the UI; a background result API remains future backend coordination. The manager Content proposals page is connected; the manager Stream schedule remains a local preview. Creator Content proposals is also connected through the existing business API. Fan saved-data connections and creator My streams remain deferred as described in their TODO files.

Manager **Content proposals** loads the agency-wide pending queue from PostgreSQL and saves approvals/rejections with the logged-in reviewer's ID, an optional approval note or required rejection reason, and a database review timestamp. Opening, Refresh, and confirmed saves load through background tasks. Only a still-pending proposal can be reviewed, and exactly one updated row confirms success. An unconfirmed save retains the draft and requires Refresh before retrying. Each operation closes its own JDBC connection and resources. Navigation/logout cancels pending tasks and ignores late results; cancellation cannot undo an already committed review. Reviewed history is deferred, so saved decisions leave the pending queue. Live PostgreSQL persistence has not yet been verified.

Manager **Manage VTubers** has been removed from the frontend, including its FXML, UI controller, unused ManagedVtuber display helper, sidebar links and roster-only styles. The manager's default login destination and UI preview now open **Content proposals**. The backend/database were not changed for this removal. In particular, no creator accounts or manager assignments were deleted.

Every fan, creator, and manager workspace page has **Log out** above the sidebar profile. It opens a fresh Login form in the same window and clears the current session through `AuthController.logout()`. The fan Discover and schedule pages also cancel pending background requests and ignore their late results. If Login cannot load, an error is shown and the current page and session remain available for retry. Cancelling a request does not undo a change that has already been saved.

Registration offers a non-editable account role selector using the existing UserRole enum (FAN, VTUBER, MANAGER), with FAN selected by default. The UI passes the selected role to the existing three-argument AuthController.register method. Register and Enter submit the form, blank input or a missing role is rejected, backend feedback is displayed and passwords are cleared after an attempt. The role selector is disabled during submission and after confirmed account creation. A confirmed success disables the completed form and offers Log in; registration does not sign the user in. A Login page-load failure preserves the account-created state and allows navigation retry. Registration uses the current exact success String and synchronous API, so hashing/database work can block the UI. Real persistence requires the configured PostgreSQL database; UI verification with controlled responses does not establish a live signup.
Fan **Discover VTubers** and **Stream schedule** retain frontend responsibilities only. Their JDBC adapters were removed in the earlier architecture cleanup. Default FXML navigation supplies no backend implementation, shows explicit unavailable messages and disables backend-dependent Refresh/follow requests until typed business operations are provided. Rendering, controls, status/feedback views, guarded tasks and navigation/logout remain.

`FanRequestQueue` remains the shared UI task worker, and `FanStreamView` remains a four-field display object with defensive timestamp copies. `DiscoveryOperations` remains a UI contract with an unfiltered `load()` call; the schedule Result is nested inside `Stream_scheduleController`. Fan Discover search has been removed: its input, Search/Clear buttons, query state and handlers are gone. Discover retains the creator list, follow controls and Refresh. The manager roster page and its filter have since been removed. The [Fan backend TODO](FAN-BACKEND-TODO.md) covers the remaining typed reads and follow operations.

**Polls have been removed from the frontend.** Both fan/creator poll FXML pages, their controllers, unused frontend preview helpers, navigation handlers/buttons and poll-only progress styles were removed. Existing backend poll methods, shared poll models and database tables/data were left unchanged. Poll implementation requirements are marked out of frontend scope in the TODO lists. Historical teaching material is labelled accordingly.

The preview window is titled **VTuber Agency · UI preview**. This option skips database initialization and database cleanup; it does not authenticate a user or provide database operations. Running without `--ui-preview` keeps the normal database startup path and requires a configured `.env` file and PostgreSQL.

Database connection settings will be configured separately. Do not commit database passwords or other credentials.

Creator **Content proposals** now loads saved history through `ProposalController.getProposalHistory()` and submits through `ProposalController.submitProposal(title, description)`. The existing UI controller handles form input, uses existing validation for immediate feedback, renders real proposal IDs/statuses/timestamps/manager notes, and keeps the selected proposal's details on Refresh when that ID still exists. No new application source files or JDBC adapters were added; all row mapping and SQL remain in the unchanged backend. The sidebar uses the signed-in username, matching the history API's creator label.

A successful history read enables submission, including an empty history. Confirmed submission clears the completed form and reloads saved rows without guessing IDs. False/exceptional submission keeps the draft and requires Refresh/checking history before retrying; insertion is never automatically repeated. A confirmed save followed by failed history reload is reported separately and requires Refresh. Signed-out/wrong-role users and retired/replaced sessions cannot submit from this page. Delete/withdraw remains unsupported.

These existing business methods are synchronous and consult the current global session. The frontend calls them on the JavaFX thread, following the existing Login pattern, so UI-driven logout/navigation cannot replace the session in the middle of a call. This deliberately removes the old task wrappers and unused Submission container. Slow database work can block the interface; nonblocking session-bound APIs remain optional backend work, not implemented in the UI. Backend resource/affected-row behavior is unchanged, so confirmation means the backend returned true, not an independent persistence guarantee.

Creator **My streams** retains its existing frontend scaffolding and remains deferred. See [CREATOR-BACKEND-TODO.md](CREATOR-BACKEND-TODO.md) for current feature status and remaining work. Compilation, real-FXML checks using the actual business methods with controlled JDBC responses, and rendered-layout inspection passed. Live PostgreSQL persistence remains unverified without project database configuration. Local Lesson `teach/backend-audit/lessons/0015-creator-proposals-business-api.html` explains the current direct business-controller integration. Removed polls/search/roster features were not restored.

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
