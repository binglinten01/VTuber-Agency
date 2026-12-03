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

Login uses the current synchronous AuthController API: it clears the previous session, calls authentication, checks the newly established user and loads the role page. Failed authentication or page loading leaves Login available with feedback and restores the controls. Slow authentication can still block the UI; a background result API remains future backend coordination. Connected workspace pages are fan Discover, Stream schedule, and Fan polls, creator Content proposals and My streams, manager Content proposals, and the Manage VTubers roster read described below. Creator Fan polls retains its sample/preview behavior.

Manager **Content proposals** loads the agency-wide pending queue from PostgreSQL and saves approvals/rejections with the logged-in reviewer's ID, an optional approval note or required rejection reason, and a database review timestamp. Opening, Refresh, and confirmed saves load through background tasks. Only a still-pending proposal can be reviewed, and exactly one updated row confirms success. An unconfirmed save retains the draft and requires Refresh before retrying. Each operation closes its own JDBC connection and resources. Navigation/logout cancels pending tasks and ignores late results; cancellation cannot undo an already committed review. Reviewed history is deferred, so saved decisions leave the pending queue. Live PostgreSQL persistence has not yet been verified.

Manager **Manage VTubers** loads the signed-in manager's assigned creators through the existing `ManagerController.getManagedVTubers()` method. The page shows stage names, account usernames, talent status, and follower counts; search filters the loaded records and Refresh rereads them on a background task. Loading, empty, and retryable error states are supported, and navigation/logout cancels pending reads and ignores late results. Add VTuber and Remove remain unavailable in this frontend. The backend already provides assignment of an existing account; an account picker and assignment safeguards remain to be connected, while removal needs a backend unassign operation. The former platform/channel creation form has been removed because those fields are not supplied by the existing account model. Backend and database files were not modified for this roster integration; live PostgreSQL reads remain unverified.

Every fan, creator, and manager workspace page has **Log out** above the sidebar profile. It opens a fresh Login form in the same window and clears the current session through `AuthController.logout()`. The fan Discover, schedule, and polls pages also cancel pending background requests and ignore their late results. If Login cannot load, an error is shown and the current page and session remain available for retry. Cancelling a vote or follow request does not undo a change that has already been saved.

Registration offers a non-editable account role selector using the existing UserRole enum (FAN, VTUBER, MANAGER), with FAN selected by default. The UI passes the selected role to the existing three-argument AuthController.register method. Register and Enter submit the form, blank input or a missing role is rejected, backend feedback is displayed and passwords are cleared after an attempt. The role selector is disabled during submission and after confirmed account creation. A confirmed success disables the completed form and offers Log in; registration does not sign the user in. A Login page-load failure preserves the account-created state and allows navigation retry. Registration uses the current exact success String and synchronous API, so hashing/database work can block the UI. Real persistence requires the configured PostgreSQL database; UI verification with controlled responses does not establish a live signup.
Fan **Discover VTubers** now uses the existing backend. Opening and **Refresh** load the signed-in fan's display name, real creator accounts, and saved follow IDs. Stage-name search uses `UtilityFunction.searchVTubers()` when **Search** or Enter is pressed; Clear or removing the search text restores the full list through `getAllVTubers()`. Followed creators appear first, with each group sorted by stage name. The following count covers all saved follows, including creators outside the search results.

**Follow / Following** save through the existing `FanFunction.followVTuber()` and `unfollowVTuber()` helpers, then reload the current results and saved follows. Discover, fan schedule, and fan poll requests share `FanRequestQueue`, a single background worker; controls prevent overlapping submissions. `DiscoveryOperations` supplies detached results; `ExistingDiscoveryOperations` maps the existing queries without adding SQL. It captures the authenticated fan ID before background work, closes returned read cursors/statements, and leaves the backend's shared connection open. Navigation/logout cancels pending tasks and discards late results; an already-running write may still finish for the original fan. Missing/wrong-role sessions see a sign-in message. Loading, empty, no-match, and retryable error states are supported.

The backend's follow relationship and follower-count updates are separate statements. If a write returns false, throws, or cannot be confirmed by a matching reread, the page avoids claiming success and requires another read before more follow actions. Backend/database files and schema were not changed. Controlled UI and JDBC-double checks verify frontend behavior and mapping; live PostgreSQL persistence remains unverified because no project `.env` is available. Fan schedule and Fan polls both read saved follows.
The preview window is titled **VTuber Agency · UI preview**. This option skips database initialization and database cleanup; it does not authenticate a user or provide database operations. Running without `--ui-preview` keeps the normal database startup path and requires a configured `.env` file and PostgreSQL.

Fan **Stream schedule** now loads through the existing `FanFunction.getFollowedSchedules(fanId)` and `getFanProfile(fanId)` reads when opened or refreshed. The frontend captures the authenticated fan ID, maps `stage_name`, `title`, `scheduled_at`, and `platform`, excludes past start times, and preserves the query's chronological ordering. It shows creator names, titles, platforms, UTC start dates/times, and a stream count. The query does not return schedule IDs, creator IDs, or end times, so the frontend uses its own `FanStreamView` display class with exactly the returned fields; the shared `Schedule` model is unchanged. A missing scheduled time is treated as a read error rather than an invented start time.

Both existing navigation paths (Discover and Fan polls) use the connected schedule controller automatically. Opening the schedule after a running Discover follow request queues the read behind that write. Refresh reloads saved follows and schedules, including follow/unfollow changes made since the last read. Loading, empty, success, wrong-role/signed-out, and retryable error states are supported. Navigation/logout cancels pending reads and rejects late results, including results from a replaced login session. The returned read cursors/statements are closed; the existing backend owns its shared connection. The schedule feature issues no database writes, and backend/database/domain/session files were not modified. Compilation, controlled FXML/lifecycle/queue checks, and JDBC-double mapping checks passed; live PostgreSQL reads remain unverified without the project's `.env`.

Fan **Fan polls** now reads saved followed-creator polls through `FanFunction.getActivePolls(fanId)`, loads real option IDs/text with `getPollOptions()`, gets saved voting status with `hasVoted()`, and maps counts from `VTuberFunction.getPollResults()`. Opening and **Refresh** use the same background read, including the existing fan-profile query. Normal navigation supplies `ExistingFanPollOperations` after capturing the authenticated fan ID. All requests share the fan queue, so opening polls waits behind a pending Discover follow update. Missing/wrong-role sessions, loading, empty, success, retryable errors, navigation/logout, and replaced login sessions are handled.

Voting rereads current poll availability, options, and prior-vote status before delegating to the existing `FanFunction.voteInPoll()`. Overlapping vote submissions are disabled. A confirmed backend save reloads saved results and voting status; a false save, exception, or failed readback never triggers an automatic retry. The affected poll remains blocked until a successful Refresh. A preflight refusal shows its reason and requests Refresh. Navigation/logout discards late results, but a running vote may still finish for its captured fan. Votes already positively observed by the adapter stay recorded for that page instance, even if a later boolean status check fails.

The query does not provide creator IDs or the fan's previously selected option, and it permits a null deadline. One new frontend adapter file contains ordinary nested `Poll`, `Option`, `Result`, and `VoteResult` display classes matching those fields; shared `FanPollView`/`PollOptionView` and all backend/model/session files are unchanged. A null deadline displays **No closing date**. Previously voted polls display **Your vote is recorded** and disable all options without claiming which was selected. Counts are matched by exact option text, preserving option-ID order. Duplicate labels make the existing text-grouped results ambiguous, so per-option counts, totals, percentages, and bars are hidden for that poll instead of invented. Missing or failed result rows are errors, not zero votes.

Backend limits remain: `hasVoted()` returns false on both no existing vote and SQL failure, and `voteInPoll()` does not itself reject previous votes or enforce follows. The frontend checks these before voting, but protection against races and duplicate votes across sessions depends on existing database constraints, which have not been verified. No backend SQL, schema, or constraints were added. Controlled JDBC-double, FXML, lifecycle, and queue checks passed; live PostgreSQL persistence remains unverified without the project's `.env`. Creator poll publishing is still a preview, so this fan page needs polls already saved in the database. Lesson `teach/backend-audit/lessons/0007-fan-polls-existing-backend.html` explains the integration using the supplied lecture concepts.

The schedule feature has three standalone helper classes: `FanStreamView`, `ExistingFanScheduleOperations`, and the shared `FanRequestQueue`. The small `Result` class is nested inside the adapter and holds the fan name and copied stream list. The adapter implements Java's existing `Callable<Result>` interface; there is no custom schedule-loading interface or separate result-wrapper file. For controlled reads, supply `Stream_scheduleController(Callable<ExistingFanScheduleOperations.Result>)` through an `FXMLLoader` controller factory before `load()`. `call()` returns the fan name and detached rows, already filtered and ordered for its captured fan, or throws on failure. Normal FXML loading supplies the existing-backend adapter automatically. The code retains ordinary constructors/getters, typed `ArrayList` collections, loops, and named task/handler classes in the lecture style. `Callable`, JavaFX `Task`, and the shared executor are supplemental API material explained in `teach/backend-audit/lessons/0006-fan-schedule-existing-backend.html`.

Database connection settings will be configured separately. Do not commit database passwords or other credentials.

Creator **Content proposals** now loads the captured VTuber account's profile and history using `VTuberFunction.getVTuberProfile()` and `getProposalsByVTuber()`. It maps real proposal IDs, saved statuses, submitted/reviewed timestamps, and manager notes into the existing `ContentProposal` model. Opening and **Refresh** read newest-first history in the background; Refresh restores the selected proposal's details when that ID is still present. The saved stage name replaces sample sidebar identity. Empty history permits a first submission; failed reads require Refresh. The preview-only Delete action was removed because no existing backend delete/withdraw operation is available.

**Submit for review** trims inputs, reuses `ProposalController.validateProposalInput()`, and calls the existing `VTuberFunction.submitProposal(capturedCreatorId, title, description)` method. The explicit ID keeps background work attached to its original creator rather than reading a later global login. Inputs and submissions are disabled while busy. A confirmed insert clears the completed form and reloads history without guessing the new proposal ID. If that reload fails, feedback says the proposal was saved and requires Refresh. A false/exceptional insert keeps the draft and requires Refresh/checking history before retry; submissions are never automatically repeated. A pending saved proposal is visible to the manager's existing pending query on refresh, subject to the database's existing status defaults.

One new frontend adapter file, `ExistingCreatorProposalOperations`, contains ordinary nested Result/Submission wrappers and implements the screen's nested load/submit contract. It adds no SQL and closes returned read cursors/statements without closing the shared backend connection. The existing request queue is reused for creator operations as well as fans; navigation/logout cancels pending tasks and discards late results, while a running insert may still finish for its captured creator. Signed-out/wrong-role and replaced sessions cannot submit from a stale page. Backend, database, shared model, and session files are unchanged. Compilation, controlled JDBC mapping/submission/manager-query checks, and FXML/lifecycle checks passed; no live PostgreSQL verification was performed without the project `.env`. Lecture-style explanation: `teach/backend-audit/lessons/0008-creator-proposals-existing-backend.html`.

Creator **My streams** now reads the signed-in VTuber's saved profile and upcoming schedules through the existing `VTuberFunction.getVTuberProfile(creatorId)` and `getSchedulesByVTuber(creatorId)` helpers. Opening and **Refresh** run on the shared request queue; rows use real schedule IDs, saved titles/platforms and chronological UTC start dates/times. Loading, empty, wrong-role/signed-out and retryable error states are supported. A successful empty read allows the first stream to be created. Existing navigation from creator proposals and polls loads this connected page.

**Schedule stream** trims and validates title, platform, date and future start time, reuses `ScheduleController.validateScheduleInput()`, and delegates to the existing explicit-ID `addSchedule()` method. **Reschedule** fills the form for the saved ID, locks title/platform, and changes only date/start through `updateSchedule()`. **Cancel editing** leaves edit mode without saving. **Cancel stream** requires confirmation before the existing `cancelSchedule()` deletes the schedule record. It does not control a broadcast platform. End time was removed because the existing schedule API does not persist it. Fan Stream schedule sees these saved changes on its next Refresh for followed creators.

One new frontend adapter file, `ExistingCreatorStreamOperations`, implements the screen's nested load/add/reschedule/cancel contract and contains ordinary nested Result/ChangeResult wrappers. It captures the original creator ID, uses the unchanged shared Schedule model, closes returned read cursors/statements, and adds no SQL. Update/delete backend booleans do not check affected-row counts, so the adapter first checks ownership and then verifies the expected saved timestamp or deletion through the existing query. Verification uses the full saved list before upcoming-time filtering: a past row disappearing from the display does not prove deletion. These separate reads/writes are not atomic across other sessions.

While busy, overlapping requests and edits are disabled. Confirmed actions reload saved rows without guessing new IDs. A confirmed write followed by a failed display reload is reported separately and requires Refresh; an unconfirmed/exceptional action keeps its draft and requires Refresh/checking saved rows before another attempt. Writes are never automatically repeated. Navigation/logout cancels queued work and ignores late results; an already-running write can still finish for its captured creator. Replaced sessions cannot submit from stale pages. Backend, database, shared models, session code and the existing queue were not changed for My streams. Offline compilation, controlled JDBC/FXML/lifecycle checks, and rendered-layout inspection passed; live PostgreSQL persistence remains unverified without the project `.env`. The local teaching workspace includes `teach/backend-audit/lessons/0009-my-streams-load-and-create.html`, `0010-my-streams-reschedule-and-cancel.html`, and `reference/creator-streams-integration.html` explaining the added code and its lecture connections. The existing `/teach` ignore rule keeps these learning files local.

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
