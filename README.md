# VTuber Agency Management System

A Java desktop application for an agency's fans, VTubers, and managers. Fans discover and follow creators, VTubers submit content proposals and schedule streams, and managers review proposals and look up stream schedules.

This university project follows an **MVC-style (Model-View-Controller) layered architecture**. It demonstrates Java object-oriented programming, JavaFX event handling, and PostgreSQL access through JDBC, with separate responsibilities for presentation, application operations, and persistence.

## Features

| Role | Pages | Available actions |
| --- | --- | --- |
| Fan | Discover VTubers, Stream schedule | Browse creators, follow or unfollow a creator, and view upcoming streams for a selected followed creator. |
| VTuber | Content proposals, My streams | Submit proposals, view proposal history and review details, view upcoming streams, and schedule a new stream. |
| Manager | Content proposals, Stream schedule | Review pending proposals, approve or reject them with review notes, and load upcoming streams using a VTuber's full stage name. |
| All roles | View profile | View saved account and role-specific information, refresh it, and return to the originating workspace. |

Registration supports `FAN`, `VTUBER`, and `MANAGER` accounts. Passwords are hashed with bcrypt through Password4j. Registration creates an account; users then sign in through Login.

Successful login opens Discover VTubers for fans and Content proposals for VTubers and managers. Every workspace and the profile page provide Log out, which clears the session and returns to Login in the same window.

### Using the workspaces

- **Fans:** Follow creators in Discover VTubers, then open Stream schedule. Choose a followed creator from the dropdown. Refresh reloads saved follows and the selected creator's upcoming streams.
- **VTubers:** Submit a title and description under Content proposals. Select a proposal to see its status and review details. Under My streams, enter a title, platform, date, and start time to schedule a stream. Supported platforms are YouTube and Twitch.
- **Managers:** Select a pending proposal to review it. Rejection requires a reason. Reviewed proposals leave the pending queue. Under Stream schedule, enter the full saved stage name and select Load schedule or press Enter. Refresh reloads the last submitted name.

Schedule lookup uses an exact, case-sensitive stage-name match. Stream dates and times are entered and displayed in UTC; time input uses `HH:mm`.

If a save or follow action cannot be confirmed, refresh and check the saved state before trying again. The interface retains drafts when submission is unconfirmed.

## Technology

| Component | Technology |
| --- | --- |
| Language | Java, targeting Java 21 |
| Desktop interface | JavaFX Controls and FXML 21.0.10 |
| Styling | JavaFX CSS |
| Database | PostgreSQL |
| Database driver | PostgreSQL JDBC 42.7.14 |
| Password hashing | Password4j 1.8.4, bcrypt |
| Local configuration | dotenv-java 3.2.0 |
| Build | Maven with the JavaFX Maven plugin |

The application runs as one desktop process and connects directly to PostgreSQL. It does not require a separate web server.

## Setup and running

### Prerequisites

- JDK 21 or a compatible newer JDK.
- Maven available on your terminal's PATH. The repository does not include a Maven wrapper.
- A running PostgreSQL server with the project's database schema installed.

Check the Java and Maven installations:

```sh
java -version
mvn -version
```

### Configure PostgreSQL

Obtain the project schema or database dump from the project team and import it into PostgreSQL. This repository currently contains no SQL schema, migration, or seed scripts. Creating an empty database alone is insufficient, and the application does not create its tables automatically.

Create a `.env` file in the project root, next to `pom.xml`:

```dotenv
DB_ADDRESS=localhost
DB_PORT=5432
DB_NAME=vtuber_agency
DB_USER=your_database_user
DB_PASSWORD=your_database_password
```

Replace these example values with your local database settings. `DB_ADDRESS` is the hostname or IP address; the application constructs the JDBC URL from the address, port, and database name.

The `.env` file is ignored by Git. Keep actual credentials out of source code and commits.

### Build and launch

Run these commands from the project root:

```sh
mvn compile
mvn javafx:run
```

Maven downloads the dependencies declared in `pom.xml`. Startup connects to PostgreSQL before opening Login. If the database connection fails, the application shows an error and exits.

In NetBeans, open the project as a Maven project, choose **Run Maven > Goals...**, and run:

```text
compile javafx:run
```

Use the project root as the working directory so the configuration loader can find `.env`.

## Project structure

```text
src/main/
├── java/com/vtuberagency/
│   ├── Main.java                 Application startup and shutdown
│   ├── config/                   Environment configuration
│   ├── ui/
│   │   ├── auth/                 Login and registration controllers
│   │   ├── fan/                  Discovery and fan schedule controllers
│   │   ├── manager/              Proposal review and schedule controllers
│   │   ├── vtuber/               Proposal and stream controllers
│   │   └── shared/               Profile controller and logout navigation
│   ├── controller/               Business operations, validation, result mapping
│   ├── database/                 JDBC connections and SQL operations
│   ├── model/                    Users, proposals, schedules, and enums
│   ├── session/                  Current user and role checks
│   └── exception/                Application exception types
└── resources/
    ├── fxml/                     Nine screen layouts
    └── com/vtuberagency/
        ├── css/                  Shared stylesheet
        └── images/               Application images
```

### MVC architecture

The application separates its responsibilities using Model-View-Controller concepts:

| MVC responsibility | Project location | Purpose |
| --- | --- | --- |
| **Model** | `model/`, supported by business and persistence code | Represents users, proposals, schedules, and their state. Business controllers and database functions provide the operations that load and change that state. |
| **View** | `resources/fxml/`, CSS, and images | Defines screen layouts and visual styling. UI controllers also build dynamic rows and update displayed values. |
| **Controller** | `ui/auth/`, `ui/fan/`, `ui/manager/`, `ui/vtuber/`, and `ui/shared/` | Handles user events, calls application operations, updates the view, and coordinates navigation. |

The `controller/` package contains business-operation classes such as `ScheduleController` and `ProposalController`. These are separate from the JavaFX UI controllers: they validate requests, check roles, and coordinate database access. The `database/` package supplies the JDBC persistence layer.

This is an MVC-style design with additional layers. FXML does not execute SQL, and UI event handlers delegate saved-data operations to the business and database layers.

### How the layers communicate

```text
FXML screen and JavaFX UI controller
                  |
                  v
Business controller -> JDBC database functions -> PostgreSQL
                  |
                  v
          Model objects and UI feedback
```

- **UI controllers** connect FXML controls to event handlers, collect input, render results, and navigate between screens.
- **Business controllers** expose application operations, check input and roles, and map database results into model objects where needed.
- **Database classes** manage connections and execute SQL through JDBC.
- **Models** represent data shared across the application. `Fan`, `Vtuber`, and `Manager` extend the abstract `User` class and provide their roles through `getRole()`.
- **SessionContext** stores the signed-in user and supplies role checks for protected operations.

For example, scheduling a stream starts in `Vtuber_contentController`, calls `ScheduleController.addSchedule(...)`, and reaches `VTuberFunction.addSchedule(...)` to insert the record. The UI then reloads the saved schedule.

In FXML, `fx:controller` selects the screen's controller, `onAction` connects an event to a handler, and `fx:id` connects a control to a matching controller field when direct access is needed. `styleClass` applies shared CSS styling.

## Current scope and limitations

- Profiles are read-only. Returning from Profile recreates the workspace, so earlier drafts and selections are not restored.
- My streams supports viewing and creating streams. Editing, cancelling, and setting an end time are unavailable in the current interface.
- Managers see pending proposals; a separate reviewed-history page is not implemented.
- The interface does not include polls, event management, overview dashboards, a manager roster, or creator search.
- Most database-backed UI operations run synchronously and may pause the interface while waiting. Manager proposal loading and review use JavaFX background tasks.
- Compilation and controlled UI checks do not establish that a particular PostgreSQL installation has the correct schema or that live persistence works. Verify those against the configured project database.

## Verification and contribution

Run `mvn compile` before submitting changes. There is currently no committed automated test suite under `src/test`; local verification artifacts under `target/` are ignored by Git.

For a manual check, use accounts for each role and exercise registration/login, profile navigation, logout, follow/unfollow, stream lookup and creation, and proposal submission/review. Refresh after writes and check the saved results using a test database. Also check empty lists and failed reads.

Work on a feature branch and open a pull request for integration. Coordinate changes to shared models, session behavior, database schema, and business-controller signatures with teammates. Keep credentials, compiled files, and generated `target/` output out of commits.
