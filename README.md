# Vulpix
Game launcher for Windows and Linux

Vulpix is a desktop app for gamers, especially Linux users. It keeps all your games in one library, whether they are native Linux games, Windows games run through Proton (via [umu-launcher](https://github.com/Open-Wine-Components/umu-launcher)), or native Windows games. The right way to launch each game is picked automatically.

Features:
- **Library** – add, edit and remove games, sort them into collections, search, cover art fetched automatically from SteamGridDB
- **Launching** – one click to play, with Proton version, Wine prefix and launch options set per game
- **Play time tracking** – time spent in each game is recorded in play sessions and shown in the library and on profiles
- **User accounts** – sign up and sign in, automatic login on the next start, a list of signed-in devices, sign out from all devices
- **Friends** – send, accept and decline friend requests, see which friends are online and their recent activity
- **Chat** – private messages between friends, new messages appear automatically and older history loads on request
- **Settings** – English, Slovak, Ukrainian and Russian, dark and light theme, both switchable without a restart

The project has three modules: `vulpix-app` (JavaFX client), `vulpix-server` (Spring Boot REST API with PostgreSQL) and `vulpix-shared` (DTOs shared by both).

Entities: User, Session (refresh token), Application, Collection (application folder), PlaySession (in-game time), Friendship, Chat. See the ER diagram in [MERMAID.md](MERMAID.md).

Windows: login / sign up, library (main window), add / edit application, settings, user profile, friends, chat with a friend, friend profile

| črta                   | požadované body | zdôvodnenie, ak nie je zrejmé                                                                                        |
|------------------------|-----------------|----------------------------------------------------------------------------------------------------------------------|
| entity                 | 6               | users, sessions, applications, collections, play_sessions, friendships, chats, messages                              |
| okná                   | 9               | Login, Library (complex), Profile, Friends, Add/edit application, settings, chat (complex), friend profile (complex) |
| SQL                    | 4               | JdbcClient + PostgreSQL                                                                                              |
| NoSQL                  | 0               |                                                                                                                      |
| DAO                    | 2               |                                                                                                                      |
| Factory                | 1               | ApplicationLauncher                                                                                                  |
| REST DAO               | 2               |                                                                                                                      |
| unit testy             | 5               | + ChatService, FriendshipService, ApplicationService, FriendProfileService                                           |
| prispôsobivý layout    | 1               |                                                                                                                      |
| netradičná technológia | 2               | jjwt                                                                                                                 |
| dizajn                 | 2               |                                                                                                                      |
| viacjazyčnosť          | 1               |                                                                                                                      |
| kreativita             | 2               | Multiplatformový launcher                                                                                            |
| spolu                  | 37              |                                                                                                                      |

## Running

Requirements: JDK 21, Docker Engine + Docker Compose. Gradle is bundled through the wrapper (`./gradlew`), so it doesn't need to be installed.
Optional: [umu-launcher](https://github.com/Open-Wine-Components/umu-launcher) (`umu-run` on `PATH`) to run Windows games on Linux through Proton.

```bash
# 1. Environment files (dev values, used by Docker Compose and the server)
cp .env.example .env
cp vulpix-server/src/main/resources/.env.example vulpix-server/src/main/resources/.env

# 2. Database (PostgreSQL)
docker compose up -d

# 3. REST server (http://localhost:5000/api), keep it running
./gradlew :vulpix-server:bootRun

# 4. JavaFX app, in a second terminal
./gradlew :vulpix-app:run
```

On Windows use `gradlew.bat` instead of `./gradlew`.

Optional: set `STEAM_GRID_DB_API_KEY` in `vulpix-server/src/main/resources/.env` to fetch game covers automatically from [SteamGridDB](https://www.steamgriddb.com/). An empty key turns this feature off.

### Tests

```bash
./gradlew test
```

The server integration tests start their own PostgreSQL container through TestContainers, so Docker must be running.

## Libraries used

### vulpix-app (JavaFX client)

| Library | Purpose |
|---|---|
| JavaFX 21 (`javafx.controls`, `javafx.fxml`) | GUI |
| Spring Context | dependency injection, controller factory for FXML |
| Jackson Databind | JSON (REST communication, settings file) |
| Lombok | boilerplate reduction |
| Phosphor Icons (font) | icons |
| JUnit 5, Mockito | unit tests |

### vulpix-server (REST API)

| Library | Purpose |
|---|---|
| Spring Boot (Web MVC, JDBC, Validation) | REST API, `JdbcClient`, request validation |
| PostgreSQL JDBC driver | database |
| Spring Security, OAuth2 Resource Server | endpoint protection, JWT verification |
| jjwt | issuing access and refresh tokens |
| Spring Security Crypto | password hashing |
| Lombok | boilerplate reduction |
| JUnit 5, Spring Boot Test, TestContainers (PostgreSQL) | integration tests |

### vulpix-shared

| Library | Purpose |
|---|---|
| Jakarta Validation API | validation annotations on shared DTOs |

### Build and tooling

| Tool | Purpose |
|---|---|
| Gradle (multi-project build) | build |
| Spotless + google-java-format | code formatting |
| Docker Compose | PostgreSQL |
| umu-launcher (external, optional) | running Windows games through Proton on Linux |
| SteamGridDB API (external, optional) | game cover images |
