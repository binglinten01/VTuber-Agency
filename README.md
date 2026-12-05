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
Each role also has access to a shared **View profile** page. The manager workspace has two main pages: **Content proposals** and **Stream schedule**. The fan workspace has **Discover VTubers** and **Stream schedule**. The creator workspace has **Content proposals** and **My streams**. Overview dashboards have been removed; each workspace provides direct navigation among its remaining pages. Normal startup opens **Login**. A successful login opens Discover for fans, Content proposals for creators, or Content proposals for managers. UI preview opens the manager Content proposals page. Preview does not authenticate a user, so that page shows a manager sign-in message; use normal startup and a MANAGER login to load saved proposals.

Login uses the current synchronous AuthController API: it clears the previous session, calls authentication, checks the newly established user and loads the role page. Failed authentication or page loading leaves Login available with feedback and restores the controls. Slow authentication can still block the UI; a background result API remains future backend coordination. The manager Content proposals page is connected; manager Stream schedule now submits a full VTuber stage name through the existing String schedule API. Creator Content proposals and My streams are connected through the existing business APIs. Fan Stream schedule is connected for one selected followed VTuber. Fan Discover loads all creators and supports Follow through the existing FanController business methods.

Manager **Content proposals** loads the agency-wide pending queue from PostgreSQL and saves approvals/rejections with the logged-in reviewer's ID, an optional approval note or required rejection reason, and a database review timestamp. Opening, Refresh, and confirmed saves load through background tasks. Only a still-pending proposal can be reviewed, and exactly one updated row confirms success. An unconfirmed save retains the draft and requires Refresh before retrying. Each operation closes its own JDBC connection and resources. Navigation/logout cancels pending tasks and ignores late results; cancellation cannot undo an already committed review. Reviewed history is deferred, so saved decisions leave the pending queue. Live PostgreSQL persistence has not yet been verified.

Manager **Stream schedule** now accepts the full saved **stage name** rather than a numeric account ID. Press **Load schedule** or Enter to call `ScheduleController.getSchedules(stageName)`. The field, selected-name state, headings and row creator text use String stage names; integer parsing/validation was removed. **Refresh** reloads the last submitted name, ignoring unsubmitted edits. The existing backend query requires an exact, case-sensitive name match. This is full-name lookup, not partial-name search or an autocomplete dropdown.

The frontend caller migration changes only three schedule UI controllers and the manager FXML; backend/database/model/session files remain unchanged. Fan schedule passes its selected followed creator's saved stage name. My streams uses existing VtuberController.getProfile to obtain the current creator's real stage name, adopts its intentionally replaced session reference, then requests schedules with that String. Usernames and numeric IDs are not substituted for missing stage names. Creation still uses the existing signed-in creator's numeric ownership ID through addSchedule. Navigation/Profile/Back/logout remain available.

Compilation and 80 controlled actual-FXML/business/JDBC assertions passed for argument types, stage-name validation, Enter/Refresh, missing names, profile/session replacement, retries, existing creation and navigation. Schedule fixtures were empty to isolate the caller fix. The subsequently approved backend query fix adds `s.vtuber_id` to the selected columns so ScheduleController can map nonempty results; the `String stageName` parameter and database schema remain unchanged. Compilation and 28 additional controlled actual-FXML/business/JDBC assertions passed for saving once, reloading the saved row, Refresh, and displaying it in fan and manager schedules. No live database or production writes were used; checks/dummy configuration are under ignored target/frontend-stage-calls and target/schedule-column-fix. Earlier ID-based lessons/check counts describe historical integrations.

Manager **Manage VTubers** has been removed from the frontend, including its FXML, UI controller, unused ManagedVtuber display helper, sidebar links and roster-only styles. The manager's default login destination and UI preview now open **Content proposals**. The backend/database were not changed for this removal. In particular, no creator accounts or manager assignments were deleted.

Every fan, creator, and manager workspace page has **Log out** above the sidebar profile. It opens a fresh Login form in the same window and clears the current session through `AuthController.logout()`. Fan pages and connected creator pages retire the current page on navigation/logout and reject stale-session actions/results. Their current typed read/business calls, including Discover Follow, are synchronous. If Login cannot load, an error is shown and the current page and session remain available for retry. Cancelling a request does not undo a change that has already been saved.

Registration offers a non-editable account role selector using the existing UserRole enum (FAN, VTUBER, MANAGER), with FAN selected by default. The UI passes the selected role to the existing three-argument AuthController.register method. Register and Enter submit the form, blank input or a missing role is rejected, backend feedback is displayed and passwords are cleared after an attempt. The role selector is disabled during submission and after confirmed account creation. A confirmed success disables the completed form and offers Log in; registration does not sign the user in. A Login page-load failure preserves the account-created state and allows navigation retry. Registration uses the current exact success String and synchronous API, so hashing/database work can block the UI. Real persistence requires the configured PostgreSQL database; UI verification with controlled responses does not establish a live signup.
Every role now has a shared, read-only **View profile** page, accessible from the sidebar on all six workspace pages. Fan profiles show account ID, username, role and display name. VTuber profiles add stage name, talent status, debut date, follower count and assigned manager ID. Manager profiles show hire date, salary and assigned talent count. The existing FanController/VtuberController/ManagerController.getProfile methods supply these typed model objects. No profile edit/username update was added.

The two new frontend files are `ui/ProfileController.java` and `fxml/profile.fxml`; existing workspace controllers/FXML only add profile entry/navigation and reuse a named page-exit callback for both profile entry and logout. The view loads before the old page is retired. It is installed before requesting profile data because each existing backend getter replaces the session user object. Profile adopts the returned session reference after checking identity/role; Refresh adopts the next returned object. **Back to workspace** recreates the exact originating page, capturing the updated session and reloading its data; previous draft forms/selections are not restored. Signed-out/stale pages cannot read, failed reads clear old fields and permit Refresh, and failed view/Back loading keeps the current page available.

This is a frontend-only integration: backend/database/model/session code, SQL, JDBC mapping and saved data were not changed. Profile calls are synchronous on the JavaFX thread and can block interaction/painting. Dates are formatted as calendar dates, including java.sql.Date values. Optional text/dates use “Not provided” and a missing manager uses “Not assigned.” Numeric values retain existing backend mapping: nullable JDBC numbers may arrive as zero; the frontend does not infer missing versus zero. Salary has no invented currency.

Offline compilation and 355 actual-FXML/business/JDBC assertions passed, covering all six entry points/three roles, correct fields, session replacement and repeated Refresh, fresh Back destinations, logout, missing data, read/missing-profile failures, stale sessions and resource-load recovery. Layouts were inspected for all roles at 1280/960 pixels. Tests and dummy configuration are under ignored target/view-profile; a JDBC stand-in intercepts both shared and caller-owned connections, with no live PostgreSQL or database writes. Live profile/data compatibility still needs configured-database verification. Local Lessons `0022-shared-view-profile.html` and `0023-profile-session-and-back.html` under `teach/backend-audit/lessons` explain the implementation and OOP.

Fan **Discover VTubers** loads all creators and now supports **Follow** through the existing backend. Opening the page or pressing Refresh reads `FanController.getAllVTubers()` and `FanController.getFollowedVTubers()`. Rows preserve creator order, names/usernames and a plain creator count. Saved follows show a disabled **Following** button; other creators have **Follow**. Search, Unfollow, followed-first grouping and follow totals remain absent.

Clicking Follow passes the row's real VTuber ID to `FanController.followVTuber(vtuberId)`. A true result changes the button to Following and shows confirmation directing the fan to Stream schedule. The existing schedule page rereads saved followed creators on opening/Refresh; the new follow becomes a dropdown choice, and selecting it loads that one creator's upcoming streams. No streams yields the existing empty-schedule message. No schedule controller changes were necessary.

Follow controls and Refresh are disabled while busy. Known follows cannot be inserted again from the page. A false/exceptional write is unconfirmed: buttons remain disabled until a successful manual Refresh checks saved follow status. The UI never automatically repeats an insert. This matters because the unchanged backend inserts the relationship and updates the follower count separately; a later failure can leave a relationship saved despite a false result. The UI does not repair counters or implement transactions. Page/session guards reject stale actions/results. Reads/errors clear old rows and permit Refresh retry. The sidebar uses the session username without a profile/session replacement.

Only the Discover UI controller and its FXML changed for this Follow integration; no new application Java file or backend/database/model/session change was needed. The existing list-only `DiscoveryOperations` source remains optional for controlled display checks; supplying one disables real Follow writes. Default FXML uses the business methods. Calls remain synchronous on the JavaFX thread, so slow database work can pause interaction/painting. Unfollow remains unavailable because only its raw database helper exists, without a corresponding FanController business method.

Offline compilation, 149 controlled actual-FXML/business/JDBC assertions and layout inspection at 1280/960 pixels passed. Checks exercised saved Follow → real schedule navigation/dropdown → selected-creator read, known/duplicate follows, empty schedules, false/partial/exceptional writes, manual Refresh recovery, roles, replaced sessions and logout. Artifacts and dummy configuration remain under ignored target/discover-follow. No live PostgreSQL connection or production database writes were performed. See [fan status/TODO](FAN-BACKEND-TODO.md) and local Lesson `teach/backend-audit/lessons/0021-follow-into-fan-schedule.html`.

Fan **Stream schedule** is now connected using existing typed business methods. `FanController.getFollowedVTubers()` supplies the signed-in fan's saved followed creator choices. A non-editable dropdown selects one VTuber; `ScheduleController.getSchedules(selectedCreator.getStageName())` now requests that creator's schedules using the saved stage name. A missing name is reported instead of using the username as a substitute. The first available choice loads on opening. Refresh reloads followed choices and preserves the selected saved creator ID when still followed; otherwise it chooses a remaining creator or shows no follows. Selecting another creator replaces the displayed schedule; this page does not query/merge all followed schedules.

An explicit UI loop retains future starts in the backend query's chronological order, then copies typed Schedule fields into the existing FanStreamView for rendering. Title/platform, creator name, date and start are displayed in UTC. Missing stage names use the username; selector labels also show the username when useful for distinction. The sidebar uses the signed-in username without calling the session-replacing profile method. No follow records, schedules, IDs or end times are invented. No follows, no upcoming streams and read failures have distinct messages. Old rows are cleared on selection/read errors, and Refresh can retry.

The page remains read-only. Backend role/authorization, SQL, mapping, resource management and database behavior were not changed or reimplemented in the frontend. The UI limits choices to saved followed accounts; this is presentation behavior, not a new backend follow-eligibility guarantee. Calls use the current synchronous APIs on the JavaFX thread, matching Login and the connected creator pages; slow database work can pause the interface. Busy/page/session guards reject overlapping requests and stale-session results. No new application source file or JDBC adapter was added; the old schedule task/Callable/Result wrappers were removed.

`FanRequestQueue` is retained as an unchanged UI helper, although the current pages no longer use it after task removal. `FanStreamView` remains an unchanged four-field display object with defensive timestamp copies. Discover's optional list-only interface carries no followed IDs or write outcome; default Follow actions use the existing business methods. Search, polls, Unfollow and the manager roster/filter remain absent; Discover Follow is restored. The [Fan backend TODO](FAN-BACKEND-TODO.md) records the current Discover/Follow/schedule connections and the missing Unfollow business operation.

Discover Follow now lets a fan add saved follow relationships. Fan Stream schedule still selects from saved followed accounts; opening or Refresh picks up those saved follows. Expanding that selector to every creator is a separate scope decision.

Offline compilation and 79 controlled real-FXML/business-method checks passed for fan Stream schedule, including followed choices, single-creator reads, upcoming filtering, UTC rendering, Refresh preservation, failures, replaced sessions and navigation/logout. The rendered layout was inspected. Temporary checks used a JDBC stand-in and dummy configuration under ignored target/connect-fan-schedule, with no live PostgreSQL connection or database writes. Live persistence/timestamp behavior still requires the configured database. Local Lesson `teach/backend-audit/lessons/0017-fan-single-creator-schedule.html` explains the current selection/read flow.

**Polls have been removed from the frontend.** Both fan/creator poll FXML pages, their controllers, unused frontend preview helpers, navigation handlers/buttons and poll-only progress styles were removed. Existing backend poll methods, shared poll models and database tables/data were left unchanged. Poll implementation requirements are marked out of frontend scope in the TODO lists. Historical teaching material is labelled accordingly.

The preview window is titled **VTuber Agency · UI preview**. This option skips database initialization and database cleanup; it does not authenticate a user or provide database operations. Running without `--ui-preview` keeps the normal database startup path and requires a configured `.env` file and PostgreSQL.

Database connection settings will be configured separately. Do not commit database passwords or other credentials.

Creator **Content proposals** now loads saved history through `ProposalController.getProposalHistory()` and submits through `ProposalController.submitProposal(title, description)`. The existing UI controller handles form input, uses existing validation for immediate feedback, renders real proposal IDs/statuses/timestamps/manager notes, and keeps the selected proposal's details on Refresh when that ID still exists. No new application source files or JDBC adapters were added; all row mapping and SQL remain in the unchanged backend. The sidebar uses the signed-in username, matching the history API's creator label.

A successful history read enables submission, including an empty history. Confirmed submission clears the completed form and reloads saved rows without guessing IDs. False/exceptional submission keeps the draft and requires Refresh/checking history before retrying; insertion is never automatically repeated. A confirmed save followed by failed history reload is reported separately and requires Refresh. Signed-out/wrong-role users and retired/replaced sessions cannot submit from this page. Delete/withdraw remains unsupported.

These existing business methods are synchronous and consult the current global session. The frontend calls them on the JavaFX thread, following the existing Login pattern, so UI-driven logout/navigation cannot replace the session in the middle of a call. This deliberately removes the old task wrappers and unused Submission container. Slow database work can block the interface; nonblocking session-bound APIs remain optional backend work, not implemented in the UI. Backend resource/affected-row behavior is unchanged, so confirmation means the backend returned true, not an independent persistence guarantee.

Creator **My streams** now supports viewing upcoming streams, scheduling a new stream and Refresh. Default loading first calls the existing `VtuberController.getProfile()` to obtain the signed-in creator's saved stage name, adopts the returned session reference, then calls `ScheduleController.getSchedules(stageName)`. The UI retains its explicit upcoming display loop. A missing stage name is an error. The approved query correction described above allows nonempty schedule results to load after saving and on Refresh. Rows display title, platform, date and start time in UTC.

The form commits and strictly parses typed dates/time, reuses `ScheduleController.validateScheduleInput`, checks supported platform/future input for UI feedback, then calls `ScheduleController.addSchedule`. These UI checks do not add authoritative backend business validation. A confirmed save clears the completed form and reloads history; an unconfirmed save keeps the draft and requires Refresh/checking the list before retrying. A confirmed save with failed reload is reported separately. Backend booleans are trusted as returned; the unchanged insert helper does not check its affected-row count. No saved ID, ownership verification or JDBC mapping is implemented in the UI.

Reschedule/cancel row buttons, the Actions column, edit mode, Cancel editing, confirmation dialog, corresponding handlers/interface methods, task wrappers and ChangeResult were removed from My streams. The remaining optional StreamOperations load/add interface supports controlled UI checks; production loading uses the business controller directly. No new application source file was added. The existing backend update/delete methods and database data remain unchanged; end time is unsupported by the current add API. Synchronous calls and page/session guards follow Content proposals, including the UI-blocking tradeoff described above.

See [CREATOR-BACKEND-TODO.md](CREATOR-BACKEND-TODO.md) for current status and optional backend hardening. Offline compilation, 60 controlled real-FXML checks through the unchanged business methods and JDBC stand-in, and rendered-layout inspection passed for My streams. These checks cover creator selection, upcoming filtering, UTC inputs/display, validation, save/read outcomes, stale sessions and navigation. Live PostgreSQL persistence remains unverified without project database configuration. Local lessons `teach/backend-audit/lessons/0015-creator-proposals-business-api.html` and `0016-my-streams-view-and-create.html` explain the current direct business-controller integrations. Removed polls/search/roster features were not restored.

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
