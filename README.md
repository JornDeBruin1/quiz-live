# QuizLive

QuizLive is a real-time multiplayer quiz platform inspired by games like Kahoot.

A host starts a quiz on a computer, the questions are displayed on a large screen, and players join from their phones using a game code. Players answer on their own devices while the server manages the game state, answers and scores. There is no time limit: the host decides when answering closes.

The project is built as a learning project to explore modern frontend and backend development, real-time communication and full-stack application architecture.

> **Status:** phases 0 to 15 are complete. The app works end to end on a local network, including on real phones. Phase 16 (deployment) is in progress. See [Development Roadmap](#development-roadmap).

## Features

### Working

* Host accounts: register, log in (JWT), log out
* Quiz editor with these question types:
  * multiple choice with one or more correct answers
  * true/false (a shortcut button in the editor)
  * ordering: players drag the items into the right order
  * estimate: players type a number
  * open: players type a short answer
* Image, audio or video per question, shown on the large screen (uploads up to 50 MB)
* "My Quizzes" overview, with a quick way to start a game from a quiz
* Quiz storage in PostgreSQL
* Games linked to a quiz, or to built-in demo questions when no quiz is chosen
* Unique game codes and a player lobby
* Join a game with a game code and a name, no account needed
* Each player receives a private, game-scoped UUID token on joining; answer submissions use that token instead of the player's public name
* Player sessions, including answer state, are restored after a page refresh
* Mobile-first player interface
* Dedicated large-screen interface (wider layout, large game code)
* Host control panel, with a button that opens the large screen in a new tab
* Real-time updates over WebSockets (STOMP)
* No countdown: the host closes answering, and each player answers once
* Answering closes early as soon as every player has answered, and all screens show this
* The host shows the results and starts the next question as two separate actions
* Player names are unique within a game (case-insensitive)
* Final top 3 on the large screen and phones (plus your own rank on your phone), with answer time as tiebreaker
* Server-side answer validation
* Fixed scoring of up to 1000 points per question, with partial points (see [Scoring](#scoring))
* Result screen with the correct answer and a top 5 leaderboard with animated position changes after every question (your own rank and score on your phone)
* After a multiple choice or true/false question, a bar chart on the large screen shows how many players picked each answer (no names)
* For multiple choice, true/false and open questions the standings appear only when the host clicks "Toon stand"
* The question number is shown before the question on the large screen
* Ownership checks: only the owner of a quiz or game can use it as host
* Light and dark theme with a manual switch
* After entering code and name, players pick one of 20 avatars (each only once; players after the 20th get a dice icon); shown in the lobby, standings and host page
* Joker: twice per game a player can double their points for a round (consecutive questions in the same category), chosen on the round's first question
* Confetti at the final standings
* A QR code on the large screen that opens the join page with the game code filled in
* The host page restores its game after a refresh
* Categories: give questions a category with an optional image; a title card appears on the large screen when a new category starts (host clicks again to show the question)
* Edit and delete quizzes, reorder questions and preview media in the editor
* The host can remove a player in the lobby or between questions
* A notice on screen, phone and host page when the connection drops; it reconnects automatically
* Export a quiz from "My Quizzes" to a single JSON file, including images, audio and video; import it in the quiz editor, check it and save (the file contains the correct answers, so don't share it with players)
* After a game, the player's session is cleared and a "Nieuw spel" button returns to the join screen
* A "back to start" button on the join screen (hidden during a game)
* Quiz list with aligned actions, and hover effects for mouse users (respects reduced motion)
* Responsive layout, tested on a phone over the local network

### Planned

* Deployment (see Phase 16)

## Architecture

QuizLive consists of three clients connected to one backend.

```text
                    ┌──────────────────┐
                    │       HOST       │
                    │      React       │
                    │  (logged in, JWT)│
                    └────────┬─────────┘
                             │
                             ▼
                    ┌──────────────────┐
                    │   Java Backend   │
                    │   Spring Boot    │
                    │                  │
                    │   Game engine    │
                    │   REST API       │
                    │   WebSockets     │
                    │   Security (JWT) │
                    └───┬──────────┬───┘
                        │          │
                        │          ▼
                        │   ┌────────────┐
                        │   │ PostgreSQL │
                        │   └────────────┘
         ┌──────────────┼──────────────┐
         ▼              ▼              ▼
   ┌──────────┐   ┌──────────┐   ┌──────────┐
   │  PLAYER  │   │  PLAYER  │   │  SCREEN  │
   │  Mobile  │   │  Mobile  │   │  Display │
   │  React   │   │  React   │   │  React   │
   └──────────┘   └──────────┘   └──────────┘
```

The backend is the authoritative source for the game state. Clients do not decide whether an answer is correct or how many points a player gets. They send actions to the backend, and the backend processes them.

### Design decisions

* **Server-authoritative game logic.** Question order, validation and scoring all live on the backend.
* **The correct answer stays on the server** until the host shows the results. Clients receive a reduced question object without it.
* **Player answer authentication uses a private game-scoped UUID token.** The joining phone receives its token in the join response; player tokens and game ownership IDs are excluded from broadcast events.
* **Contract-first API.** The REST API is described in an OpenAPI file, and the backend generates its API interfaces and models from it.
* **REST for the starting state, WebSockets for live updates.** The large screen fetches the current game once and then follows events.
* **JWT in an `Authorization` header** instead of cookie sessions, because the frontend and backend will run on different domains.
* **Pessimistic row locking** (`findForUpdate`) on game changes, so simultaneous answers cannot overwrite each other.
* **Guarded state transitions.** The next question can only be started from `LOBBY` or `RESULTS_SHOWN`. Anything else is rejected with `409 Conflict`.
* **Frontend split by responsibility.** Pages show things, hooks hold state and logic, an `api/` layer holds the requests, and views are small components.

## Technology Stack

### Frontend

* React with Vite
* JavaScript
* React Router
* `@dnd-kit` (drag and drop for ordering questions)
* `qrcode.react` (join QR code)
* Plain CSS with CSS variables (design tokens), mobile-first
* STOMP over WebSockets (`@stomp/stompjs`)

### Backend

* Java 21
* Spring Boot 4.1.1 with Maven
* REST API, generated from an OpenAPI contract
* WebSockets with STOMP
* Spring Security with JWT and BCrypt password hashing
* Spring Data JPA

### Database

* PostgreSQL, running locally on the host computer (a Neon database is also set up and can be selected in `local.properties`)
* Uploaded media is stored as files in `backend/uploads/`, not in the database

### Hosting

* Frontend: Firebase Hosting (`pubquiz-2026.web.app`)
* Backend and database: run locally; the backend uses Maven and connects to the local PostgreSQL
* Game night: the Firebase frontend reaches the local backend through a Cloudflare quick tunnel (see [Game night](#game-night-with-a-cloudflare-tunnel)); running everything over Wi-Fi is the [backup](#backup-running-locally-over-wi-fi)

### Testing

* JUnit 5, Mockito and AssertJ (unit tests for the game and quiz services)
* Integration tests with a running server, including WebSocket delivery over STOMP
* A concurrency test for simultaneous answers
* Playwright end-to-end tests for player-state recovery after refresh, the host-screen-player game flow, join validation and protected host routes

### Development

* Visual Studio Code
* Git and GitHub
* Node.js
* JDK 21

## Project Structure

```text
quiz-live/
│
├── api/
│   └── openapi.yaml      REST API contract
│
├── backend/
│   ├── src/
│   │   ├── main/java/com/pubquiz/backend/
│   │   │   ├── controller/   REST controllers
│   │   │   ├── service/      game and quiz logic
│   │   │   ├── model/        JPA entities
│   │   │   ├── repository/   database access
│   │   │   ├── mapper/       entity <-> API model
│   │   │   ├── config/       security, CORS, WebSocket
│   │   │   └── exception/    custom exceptions and their HTTP status
│   │   └── test/
│   ├── Dockerfile        build for Render (context: repo root)
│   └── pom.xml
│
├── frontend/
│   ├── src/
│   │   ├── api/          requests to the backend, session, error messages
│   │   ├── components/   small reusable views
│   │   ├── hooks/        state and logic per page
│   │   ├── pages/
│   │   └── ...
│   ├── tests/e2e/        Playwright tests
│   ├── firebase.json
│   ├── package.json
│   └── vite.config.js
│
├── .gitignore
└── README.md
```

The exact structure may still change as the project develops.

## Getting Started

You need JDK 21, Maven and Node.js.

1. **Database.** Install PostgreSQL and create an empty database named `pubquiz`. Create `backend/local.properties` (copy `backend/local .properties.template`, note the space in that file name) with your database password and a JWT secret of at least 32 characters. The URL and username default to the local database in `application.properties`. This file is ignored by Git. To use Neon instead, add the Neon JDBC URL (with `?sslmode=require`), username and password to `local.properties`.
2. **Backend.** In `backend/`, run `mvn spring-boot:run`. Run the tests with `mvn test`. The backend listens on port 8080 and connects to the database; it does not require Docker.
3. **Frontend.** The hosted frontend stays on Firebase. In a browser on the same computer as the backend, its production build uses `http://localhost:8080` for API and WebSocket requests. For local development, in `frontend/`, run `npm install` and then `npm run dev`; the app is served on port 5173.

The Firebase frontend can use the local Maven backend only from a browser on that same computer. Players opening the Firebase site on other devices cannot reach your computer's `localhost`; they need a publicly reachable backend URL, configured as `VITE_API_URL` when building the frontend, and the frontend's origin must be listed in the backend's [allowed origins](#allowed-origins).

### Game night with a Cloudflare tunnel

The backend runs on a computer that stays on and awake. The host and players only need a browser and can be anywhere. Install the tunnel once with `winget install --id Cloudflare.cloudflared`.

1. In `backend/`, start the backend (PowerShell):
   ```powershell
   mvn spring-boot:run
   ```
2. In a second terminal, start the tunnel and keep it open:
   ```powershell
   & "C:\Program Files (x86)\cloudflared\cloudflared.exe" tunnel --url http://localhost:8080
   ```
3. Check that the new `trycloudflare.com` address resolves: `nslookup <address without https://> 8.8.8.8`. This can take more than 20 minutes ([cloudflared issue 1835](https://github.com/cloudflare/cloudflared/issues/1835)). Keep the tunnel open and check again every few minutes; a restart gives a new address and the wait starts over.
4. Check that `https://pubquiz-2026.web.app` is in the [allowed origins](#allowed-origins). Put `VITE_API_URL=https://<address>.trycloudflare.com` in `frontend/.env.production.local`.
5. In `frontend/`, run `npm run build` and `firebase deploy --only hosting`.
6. Open `https://pubquiz-2026.web.app`.

Restarting the tunnel gives a new address, so repeat steps 3 to 5. Quick tunnels have no uptime guarantee, so start the tunnel at least an hour before the game. Pause Windows updates for the evening.

### Backup: running locally over Wi-Fi

Backend and frontend run on the host computer. All players must be on the same Wi-Fi. With the local database no internet connection is needed for the game itself.

1. In `backend/`, run `mvn spring-boot:run`.
2. In `frontend/`, run `npm run dev -- --host`.
3. Find the computer's IPv4 address with `ipconfig`.
4. Open `http://<IPv4 address>:5173` on the host computer, the large screen and the phones. The large screen shows a QR code for joining; open the screen via the IPv4 address too, because the QR code uses the address in the browser. Add `http://<IPv4 address>:5173` to the [allowed origins](#allowed-origins).

If phones cannot connect, allow Node.js and Java through the Windows firewall for private networks.

### Trying it on a phone

The dev server is reachable from other devices on the same network. Open `http://<ip-of-your-computer>:5173` on the phone. The frontend takes the backend address from the address the page was opened with, so the same code works on `localhost` and on a local IP address.

### Allowed origins

The backend only accepts requests from the origins in `app.allowed-origins`. `application.properties` lists `localhost:5173`, two specific local IP addresses and the Firebase site. For another address, set your own list in `backend/local.properties`, which overrides it, and restart the backend:

```properties
app.allowed-origins=http://localhost:5173,http://<IPv4 address>:5173,https://pubquiz-2026.web.app
```

## How the Game Works

### 1. Host creates a game

The host logs in, opens a quiz from "My Quizzes" (or chooses the demo quiz) and starts a new game. The server generates a unique game code.

```text
Game Code: 482731
```

### 2. Players join

Players scan the QR code on the large screen, or open QuizLive and type the game code. They enter a name and pick an avatar. No account is needed. The join response gives that phone a private UUID token for this game; the token is not included in the public player list or WebSocket events.

```text
Game Code
[ 482731 ]

Name
[ Jorn ]

[ JOIN ]
```

The host panel and the large screen update in real time as players join.

### 3. The host starts a question

If the question starts a new category, the large screen first shows a title card and the host clicks again. The large screen then shows the question, its media and the answers. The player's phone shows the question with the matching input: answer buttons, a drag-and-drop list, a text field or a number field.

### 4. Players answer

With one correct answer, a tap sends it immediately. Otherwise the player selects, orders or types, and presses send. The phone identifies itself with its private player token, not by name. Each player can answer once per question.

### 5. The server processes the answers

The backend checks that the game exists, a question is active, the token belongs to a player in that game, that player has not answered yet and the answer fits the question type. Answering closes when every player has answered, or when the host presses "Sluit antwoorden".

### 6. Results

The host then chooses to show the results. The large screen shows the correct answer, and each phone shows the result, points, rank and total score. For multiple choice and true/false questions the screen also shows the number of votes per answer, and for open and estimate questions every answer with the player's name. For multiple choice, true/false and open questions the host then clicks "Toon stand" to show the top 5; for ordering and estimate questions the top 5 is shown right away. Only then can the host start the next question. After the last question, the final top 3 is shown.

## Scoring

Speed does not affect points.

| Question type | Points |
| --- | --- |
| One correct answer | 1000 if correct, otherwise 0 |
| Several correct answers | 1000 × (right − wrong) / number of correct answers, never below 0; if not every correct answer is picked, this gives partial points |
| Ordering | 1000 × share of items in the right position |
| Open | 1000 if the answer matches, otherwise 0 |
| Estimate | closest 1000, then 750, 500, 250; equal distance scores equally; outside the margin 0 |

A joker doubles the points. It can only be played on the first question of a round (consecutive questions in the same category) and lasts for that round; each player has two. Without categories, every question is its own round. On equal scores, the lower total answer time ranks higher (estimate questions do not count towards this time).

## Game State

```text
LOBBY
  │  host starts a question
  ▼
QUESTION_ACTIVE ◄───────────────┐
  │  all players answered, or   │
  │  host closes answering      │
  ▼                             │
QUESTION_ENDED (answering closed)
  │  host shows the results     │
  ▼                             │
RESULTS_SHOWN ──────────────────┘  host starts the next question
  │  host asks for a question and none are left
  ▼
GAME_FINISHED (broadcast to all clients)
```

The backend controls these states so that all connected clients stay in sync. Starting a question is only allowed from `LOBBY` or `RESULTS_SHOWN`. A category title card does not change the state.

## Real-Time Communication

All live updates go to one channel per game, `/topic/game/{gameCode}`. Every message is an event with a type and a payload.

```text
Host starts a question (REST)
  │
  ▼
Java Server
  │
  ├──────────────► Screen
  ├──────────────► Player 1
  └──────────────► Player 2
```

Events in use:

```text
PLAYER_JOINED
PLAYER_REMOVED
CATEGORY_STARTED      (title card for a new category)
QUESTION_STARTED
ANSWER_SUBMITTED
ANSWERING_CLOSED      (no more answers, results not shown yet)
QUESTION_ENDED        (sent when the host shows the results: correct answer, vote counts and leaderboard)
STANDINGS_SHOWN       (the host clicked "Toon stand")
GAME_FINISHED
```

## Development Roadmap

The project is developed in phases. ✅ means done.

* ✅ **Phase 0, Development environment.** JDK, Maven, Node.js, VS Code, Git, Spring Boot.
* ✅ **Phase 1, React quiz.** A basic quiz without a backend.
* ✅ **Phase 2, Spring Boot backend.** Basic domain objects and REST endpoints.
* ✅ **Phase 3, Connect React and Java.** HTTP and CORS.
* ✅ **Phase 4, Host, Player and Screen.** Routing and separate pages.
* ✅ **Phase 5, WebSockets.** STOMP and a reusable socket hook.
* ✅ **Phase 6, Game flow.** Server-authoritative questions and answers.
* ✅ **Phase 7, Timer.** Server-controlled question timer (removed again in phase 13).
* ✅ **Phase 7.5, Contract-first API and frontend refactor.** OpenAPI contract, an `api/` layer, hooks and small view components.
* ✅ **Phase 8, Scoring.** Scores and leaderboard (speed-based at first, fixed points since phase 13).
* ✅ **Phase 9, Quiz editor.** Hosts can create quizzes.
* ✅ **Phase 10, Database.** PostgreSQL with JPA for quizzes, questions, games, players and scores.
* ✅ **Phase 11, Authentication.** Host accounts with JWT, host-only endpoints, "My Quizzes".
* ✅ **Phase 12, UI/UX.**
  * Responsive, mobile-first design with CSS variables
  * Large-screen layout
  * Light and dark theme with a switch
  * Shared header and navigation
  * Clear error messages, guarded game states, a quiz loaded on the host page, and a return to the original page after logging in
  * The question ends early when everyone has answered
  * Tested on a real phone
* ✅ **Phase 13, Additional features.** Media questions, several correct answers, ordering, true/false and estimate questions, categories, avatars, jokers, QR-code joining, quiz edit/export/import and animations. No question timer.
* ✅ **Phase 14, Testing.** Backend logic, REST endpoints, WebSocket communication, state transitions, scoring and many simultaneous players, including a real concurrency test.
* ✅ **Phase 15, Security and error handling.** Per-game player-token authentication, excluding player tokens/game ownership IDs from broadcast events, player-state recovery after refresh and WebSocket reconnect, and rejection of answers after closing, repeated and invalid answers.
* ⬜ **Phase 16, Deployment (in progress).** Done: frontend on Firebase, a Neon database set up, a backend Dockerfile. Open: permanent backend hosting, production allowed origins and persistent media storage.

## Known Issues and Next Steps

* The `ALLOWED_ORIGINS` environment variable is not read: that line in `application.properties` is commented out.
* `backend/uploads/` is not in Git: back it up, or export the quiz (the export includes the media).
* Exporting or importing may fail for quizzes with hundreds of MB of media.
* Browsers can block audio and video autoplay until you have clicked on the large screen once.
* Don't edit or delete a quiz while a game using it is running.
* Refreshing the large screen after "Toon stand" shows the answers again, not the standings.
* Refreshing the large screen during a category card hides the card; click on to the question.
* If a login token expires while a page is open, the user is sent to the login page but not back to the page they were on afterwards.

## Learning Goals

This project is primarily a learning project. The main goals are practical experience with:

* React
* Java
* Spring Boot
* REST APIs and API contracts
* WebSockets
* Object-oriented programming
* State management
* Client-server architecture
* Databases, SQL and JPA
* Authentication
* Git
* Testing
* Deployment

The project is developed in small steps, one phase at a time, instead of generating the whole application at once.

## Future Vision

The final goal is a QuizLive instance running on a computer or server where a whole group can join using their phones. The host controls the game, the large screen shows the quiz, and every phone is a personal controller.

```text
             HOST
               │
               ▼
        ┌─────────────┐
        │   QuizLive  │
        │   Server    │
        └──────┬──────┘
               │
       ┌───────┼────────┐
       │       │        │
       ▼       ▼        ▼
    SCREEN   PLAYER   PLAYER
             PHONE    PHONE
```