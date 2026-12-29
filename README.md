# QuizLive

QuizLive is a real-time multiplayer quiz platform inspired by games like Kahoot.

A host starts a quiz on a computer, the questions are displayed on a large screen, and players join from their phones using a game code. Players answer on their own devices while the server manages the game state, answers, timer and scores.

The project is built as a learning project to explore modern frontend and backend development, real-time communication and full-stack application architecture.

> **Status:** phases 0 to 12 and 14 to 15 are complete. The app works end to end on a local network, including on real phones. Phases 13 and 16 remain planned. See [Development Roadmap](#development-roadmap).

## Features

### Working

* Host accounts: register, log in (JWT), log out
* Quiz editor: create quizzes with multiple-choice questions
* "My Quizzes" overview, with a quick way to start a game from a quiz
* Quiz storage in PostgreSQL
* Games linked to a quiz, or to built-in demo questions when no quiz is chosen
* Unique game codes and a player lobby
* Join a game with a game code and a name, no account needed
* Each player receives a private, game-scoped UUID token on joining; answer submissions use that token instead of the player's public name
* Player sessions, including answer state, are restored after a page refresh
* Mobile-first player interface
* Dedicated large-screen interface (wider layout, large game code and timer)
* Host control panel
* Real-time updates over WebSockets (STOMP)
* Server-side countdown timer (20 seconds per question)
* Answer locking when the timer ends, and one answer per player
* Answering closes early as soon as every player has answered, and all screens show this
* The host shows the results and starts the next question as two separate actions
* Player names are unique within a game (case-insensitive)
* Final top 3 on the large screen and phones (plus your own rank on your phone), with answer time as tiebreaker
* Server-side answer validation
* Speed-based scoring: up to 1000 points, at least 100 for a correct answer, 0 for a wrong one
* Result screen with the correct answer and a live leaderboard after every question
* Ownership checks: only the owner of a quiz or game can use it as host
* Light and dark theme with a manual switch
* After entering code and name, players pick one of 20 avatars (each only once; players after the 20th get a dice icon); shown in the lobby, standings and host page
* Estimate questions: players type a number; closest gets 1000 points, then 750, 500, 250; an optional margin gives 0 points to guesses further off
* Joker: twice per game a player can double their points for a round (consecutive questions in the same category), chosen on the round's first question
* Confetti at the final standings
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

* QR code for joining games
* Intermediate standings (top 5 plus the player's own rank)
* Animations, including leaderboard animations
* Extra question types and game modes (see Phase 13)
* Handling of disconnects and other edge cases (see Phase 15)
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
                    │   Game engine   │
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

* **Server-authoritative game logic.** Question order, timer, validation and scoring all live on the backend.
* **The correct answer stays on the server** until the question has ended. Clients receive a reduced question object without it.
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

* PostgreSQL, hosted on Neon

### Hosting

* Frontend: Firebase Hosting (`pubquiz-2026.web.app`)
* Backend: run locally with Maven; it connects to Neon using the credentials in `backend/local.properties`
* Game night: the Firebase frontend reaches the local backend through a Cloudflare quick tunnel (see [Game night](#game-night-with-a-cloudflare-tunnel)); running everything over Wi-Fi is the [backup](#backup-running-locally-over-wi-fi)

### Testing

* JUnit 5, Mockito and AssertJ (unit tests for the game and quiz services)
* Integration tests with a running server, including WebSocket delivery over STOMP
* A concurrency test for simultaneous answers
* Playwright end-to-end tests for player-state recovery after refresh and WebSocket reconnect, host quiz/game creation, the host-screen-player game flow, join validation, and protected host routes

### Development

* Visual Studio Code
* Git and GitHub
* Node.js
* JDK 21

## Project Structure

```text
quiz-live/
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
│   └── pom.xml
│
├── frontend/
│   ├── src/
│   │   ├── api/          requests to the backend, session, error messages
│   │   ├── components/   small reusable views
│   │   ├── hooks/        state and logic per page
│   │   ├── pages/
│   │   └── ...
│   ├── package.json
│   └── vite.config.js
│
├── .gitignore
└── README.md
```

The exact structure may still change as the project develops.

## Getting Started

You need JDK 21, Maven and Node.js.

1. **Database.** Keep the database on Neon. Update `backend/local.properties` (or copy `backend/local .properties.template` if it does not exist) with the Neon JDBC URL (including `?sslmode=require`), username, password and a JWT secret. Make sure the URL is not a localhost address. This file is ignored by Git.
2. **Backend.** In `backend/`, run `mvn spring-boot:run`. Run the tests with `mvn test`. The backend listens on port 8080 and connects to Neon; it does not require Docker.
3. **Frontend.** The hosted frontend stays on Firebase. In a browser on the same computer as the backend, its production build uses `http://localhost:8080` for API and WebSocket requests. For local development, in `frontend/`, run `npm install` and then `npm run dev`; the app is served on port 5173.

The Firebase frontend can use the local Maven backend only from a browser on that same computer. Players opening the Firebase site on other devices cannot reach your computer's `localhost`; they need a publicly reachable backend URL, configured as `VITE_API_URL` when building the frontend, and that URL's origin must be added to `ALLOWED_ORIGINS`.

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
3. Wait a few minutes, then check that the new `trycloudflare.com` address resolves: `nslookup <address without https://> 1.1.1.1`.
4. Put `VITE_API_URL=https://<address>.trycloudflare.com` in `frontend/.env.production.local`.
5. In `frontend/`, run `npm run build` and `firebase deploy --only hosting`.
6. Open `https://pubquiz-2026.web.app`.

Restarting the tunnel gives a new address, so repeat steps 3 to 5. Quick tunnels have no uptime guarantee. Pause Windows updates for the evening.

### Backup: running locally over Wi-Fi

Backend and frontend run on the host computer. All players must be on the same Wi-Fi. An internet connection is still needed for the Neon database.

1. In `backend/`, run `mvn spring-boot:run`.
2. In `frontend/`, run `npm run dev -- --host`.
3. Find the computer's IPv4 address with `ipconfig`.
4. Open `http://<IPv4 address>:5173` on the host computer, the large screen and the phones. A QR code for this address makes joining easier.

If phones cannot connect, allow Node.js and Java through the Windows firewall for private networks.

### Trying it on a phone

The dev server is reachable from other devices on the same network. Open `http://<ip-of-your-computer>:5173` on the phone. The frontend takes the backend address from the address the page was opened with, so the same code works on `localhost` and on a local IP address.

The backend only accepts requests from `localhost` and `192.168.*.*` on port 5173. That is meant for development and must be replaced with the real domain when deploying (Phase 16).

## How the Game Works

### 1. Host creates a game

The host logs in, opens a quiz from "My Quizzes" (or chooses the demo quiz) and starts a new game. The server generates a unique game code.

```text
Game Code: 482731
```

### 2. Players join

Players open QuizLive on their phones and enter the game code and a name. No account is needed. The join response gives that phone a private UUID token for this game; the token is not included in the public player list or WebSocket events.

```text
Game Code
[ 482731 ]

Name
[ Jorn ]

[ JOIN ]
```

The host panel and the large screen update in real time as players join.

### 3. The host starts a question

The large screen shows the question and the answers. The player's phone shows the question with large answer buttons.

```text
What is the capital of France?

Amsterdam     Paris
Madrid        Rome

20 seconds
```

### 4. Players answer

A player taps an answer. The phone sends the selected answer with its private player token, rather than identifying itself by name. It then shows that the answer was sent while it waits for the others. Each player can answer once per question.

### 5. The server processes the answers

The backend checks that:

* the game exists and the submitted player token belongs to a player in that game
* a question is active
* the player has not answered yet

A correct answer scores more points the faster it arrives. When the deadline passes, or when every player has answered, the server closes answering.

### 6. Results

Once answering is closed, the large screen and the phones show this. The host then chooses to show the results. The large screen shows the correct answer and the leaderboard, and each phone shows whether the player was right ("No answer" if they did not answer) and their total score. Only then can the host start the next question. After the last question, the final top 3 is shown.

## Game State

```text
LOBBY
  │  host starts a question
  ▼
QUESTION_ACTIVE ◄───────────────┐
  │  timer ends, or all players │
  │  have answered              │
  ▼                             │
QUESTION_ENDED (answering closed)
  │  host shows the results     │
  ▼                             │
RESULTS_SHOWN ──────────────────┘  host starts the next question
  │  host asks for a question and none are left
  ▼
GAME_FINISHED (broadcast to all clients)
```

The backend controls these states so that all connected clients stay in sync. Starting a question is only allowed from `LOBBY` or `RESULTS_SHOWN`.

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
QUESTION_STARTED
ANSWER_SUBMITTED
ANSWERING_CLOSED      (no more answers, results not shown yet)
QUESTION_ENDED        (sent when the host shows the results: correct answer and leaderboard)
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
* ✅ **Phase 7, Timer.** Server-controlled question timer.
* ✅ **Phase 7.5, Contract-first API and frontend refactor.** OpenAPI contract, an `api/` layer, hooks and small view components.
* ✅ **Phase 8, Scoring.** Speed-based scores and leaderboard.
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

  Still open from this phase: animations and leaderboard animations.
* ⬜ **Phase 13, Additional features.** Possible additions: image and music questions, true/false questions, teams, QR-code joining, random questions and answer order, categories, difficulty levels, bonus questions, avatars, power-ups.
* ✅ **Phase 14, Testing.** Backend logic, REST endpoints, WebSocket communication, state transitions, scoring and many simultaneous players, including a real concurrency test.
* ✅ **Phase 15, Security and error handling.** Per-game player-token authentication, excluding player tokens/game ownership IDs from broadcast events, player-state recovery after refresh and WebSocket reconnect, and rejection of late, repeated and invalid answers.
* ⬜ **Phase 16, Deployment.** Frontend, backend and database hosting, environment variables, HTTPS, production WebSockets and a strict CORS configuration.

## Known Issues and Next Steps

* `backend/uploads/` is not in Git: back it up, or export the quiz (the export includes the media).
* Exporting or importing may fail for quizzes with hundreds of MB of media.
* Browsers can block audio and video autoplay until you have clicked on the large screen once.
* Don't edit or delete a quiz while a game using it is running.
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