# FormAI API

![CI](https://github.com/F0rmAI/formai-api/actions/workflows/ci.yml/badge.svg)

## Summary

FormAI API, built with Java, the Spring Boot Framework, and Spring Data JPA on a
PostgreSQL database, following Domain-Driven Design. Each bounded context lives as
an internal module inside a single deployable, and contexts communicate in-process
through Open Host Services and domain events rather than over the network.

## Features

- RESTful API
- Domain-Driven Design (modular monolith)
- Own JWT authentication (locally issued by the IAM module, carried in an httpOnly cookie) with a rotating refresh token
- Role- and channel-aware sign-in (trainers on the web platform, clients on the mobile app)
- Account lockout, client activation codes and password recovery
- Trainer client management with body profiles and weight history
- Exercise catalog, versioned routines and routine assignments
- Machine catalog with reviewed usage guides, publication and retirement
- ONNX machine recognition, manual selection, feedback and configurable model versions/threshold
- Workout logging with compliance status, history, progress reports and progress charts
- Today's session scheduled on assignment, by a daily job and on startup; overdue ones skipped
- Outbox of notifications (password reset email) delivered by a scheduled dispatcher through Brevo's transactional HTTP API
- Spring Boot Framework
- Spring Data JPA
- Bean Validation
- PostgreSQL Database (schema per module)
- Flyway Migrations (per module)
- In-process Domain Events
- ArchUnit boundary enforcement
- Health endpoint (Spring Boot Actuator)
- RFC 7807 `ProblemDetail` error responses and a global fallback exception handler
- Interactive API documentation (springdoc-openapi / Swagger UI)
- Continuous Integration (GitHub Actions)
- Git Flow branching strategy (`main` protected, `develop`, `feature/*`, `release/*`)

## Bounded Contexts

The application is divided into internal modules, each one a bounded context with
its own domain, application, infrastructure, and interfaces layers.

### Identity and Access Management (IAM) Context

The IAM Context owns every FormAI account (trainers and clients) and how they get in:

- **Trainer sign-up** with email, full name and a password (8–128 characters), stored as
  a BCrypt hash (cost 12). The account is created `ACTIVE` with the `REGISTERED_USER` and `TRAINER`
  roles.
- **Sign-in per client application.** Clients sign in only from the mobile app
  (`MOBILE_APP`); trainers and administrators only from the web platform (`WEB_PLATFORM`).
  Any other combination answers `403`. Wrong credentials always answer the same `401`,
  whether the email exists or not.
- **Account lockout.** The fifth consecutive failed sign-in locks the account for 15
  minutes (`429`). A successful sign-in resets the counter.
- **Session renewal.** Sign-in also sets a 7-day `refresh_token` cookie. `POST
  /authentication/refresh` swaps it for a new JWT and a new refresh token; the one used stops
  working, and reusing a revoked one revokes every session of the account. Only its SHA-256
  hash is stored.
- **Sign-out** revokes the refresh token and clears both httpOnly cookies server-side.
  Disabling an account revokes all of its refresh tokens.
- **Client accounts with activation codes.** A trainer creates a client account
  `PENDING_ACTIVATION`, without an email, with a one-time, 8-character code valid for 72 hours,
  shown on screen and shared by hand. Reissuing a code replaces the previous one. The client
  activates the account from the mobile app with the code, the email they will sign in with
  (unique across accounts, `409` if taken), a password and the personal data processing consent,
  recorded with the version of the consent text and the acceptance date (Law No. 29733).
- **Changing trainer.** From the second redemption on the email already has an account: a client
  who redeems another trainer's code with their email and their current password keeps the same
  account, which becomes active again and moves to that trainer with all its history. A wrong
  password answers the same `409` as a taken email. A deactivated client can reset the password
  first; that does not let them sign in until they join a trainer again.
- **Password reset by email.** A request issues a one-time link token valid for 30
  minutes, and only its SHA-256 hash is stored. The request always answers the same
  message, whether the email exists or not.
- **Accumulable roles** (`REGISTERED_USER`, `TRAINER`, `CLIENT`, `ADMINISTRATOR`) travel in
  the JWT `roles` claim and land as `ROLE_<name>` authorities via `JwtAuthenticationFilter`.
  `SecurityConfig` restricts trainer routes to `ROLE_TRAINER` and client routes to
  `ROLE_CLIENT`.

Other contexts reach IAM only through its Open Host Service,
`iam.interfaces.acl.IamContextFacade`, which speaks neutral types and the
`shared.contracts.iam.AccountActivationSummary` record:

| Facade method | Purpose |
|---|---|
| `createClientAccount()` | Create a pending client account, without an email, and return its activation code |
| `reissueActivationCode(userId)` | Replace the activation code of a pending client |
| `disableAccount(userId)` | Disable an account so it can no longer sign in |
| `fetchAccountStatus(userId)` | Read the account status (`PENDING_ACTIVATION`, `ACTIVE`, `DISABLED`) |
| `fetchAccountEmail(userId)` | Read the email of an account; empty while a client account is pending |

IAM publishes these in-process domain events:

| Event | Published when | Intended consumer |
|---|---|---|
| `UserRegistered` | A trainer signs up (carries full name and email) | clients context |
| `AccountActivated` | A client activates the account (carries the email the client chose) | clients context |
| `PasswordResetRequested` | A password reset link is issued (carries the raw token) | notifications context |
| `ActivationCodeIssued` | An activation code is created or reissued | audit only |
| `AccountLocked` | An account gets locked after failed sign-ins | audit only |

### Clients Context

The Clients Context is responsible for the trainer's clients and their data for planning. It
includes the following features:

- Register a client as `INVITED` with the name only and show a 72-hour activation code on
  screen. The client's email stays empty until the client activates the account and chooses it.
- Renew the activation code of a client who has not activated the account yet.
- List, search by name and filter by status the trainer's own clients; rename a client.
- Deactivate a client: the account can no longer sign in and the history is kept.
- Move a client to another trainer when the client redeems that trainer's activation code with
  their own account: the same record, with its body profile, weight history and workouts, changes
  trainer, and the previous trainer no longer sees it. It also brings back a deactivated client.
- Let the signed-in client read their own name and email (`GET /client-profiles/me`), so the
  mobile app can greet them by name.
- Record the body profile (goal, height between 100 and 250 cm, weight above 0 kg,
  restrictions), keeping every weight change with its date.

It also exposes an Open Host Service (OHS) for in-process communication with other contexts,
`clients.interfaces.acl.ClientsContextFacade`, offering the following capabilities:

- Fetch one of a trainer's clients, returning a `ClientSummary` or empty.
- Fetch a page of a trainer's clients, returning a `ClientSummaryPage`.

It relies on an anti-corruption layer (ACL) to consume the IAM Context, translating its
contract into this context's own model. It reacts to the `UserRegistered` domain event
published by the IAM Context to register the trainer, and to `AccountActivated` to make the
client `ACTIVE`, and to `ClientAccountTransferred` to move the client to the new trainer, keeping
both contexts decoupled. It publishes `ClientDeactivated` and `ClientTransferred`.

### Planning Context

The Planning Context is responsible for the trainer's exercises, routines and assignments. It
includes the following features:

- Share a seeded global exercise catalog and complement it with exercises owned by each trainer.
  The 7 global exercises are read-only to trainers; own exercises can be archived, restored or deleted when unused.
  Names are checked against both catalogs; new exercises use Pecho, Espalda or Piernas. Legacy groups remain readable.
- Link an owned exercise to a published machine of the catalog, so its usage guide goes with the
  exercise in the clients' routines. `ExternalCatalogService` checks catalog's OHS facade;
  unpublished or retired machines answer `422`. Administrators link global exercises and can list `GET /exercises?origin=GLOBAL`; other exercise operations stay trainer-only. Retirement unlinks both global and own exercises without deleting history.
- Create routines with sessions and prescribed exercises (sets, reps, rest; no template load),
  starting as `DRAFT`, and duplicate them.
- Revise a routine: every change adds a version with its date and author.
- Assign a routine to one or several active clients from a start date and with the days of the
  week they train (every day when omitted), closing the previous assignment. A routine with no
  open assignment becomes `CLOSED` and can be assigned again without duplicating it.
- Set nonnegative per-client loads when assigning, and replace them later with `PUT /clients/{id}/assignments/current`, plus an optional note of up to 500 characters. Omitted exercises mean free load (`targetLoadKg: null` in tracking); zero and decimals are valid. Rest always comes from the routine. Loads survive versions; orphans are ignored and recorded workouts stay intact.

It also exposes an Open Host Service (OHS) for in-process communication with other contexts,
`planning.interfaces.acl.PlanningContextFacade`, offering the following capabilities:

- Fetch a client's current routine, returning an `ActiveRoutineSnapshot` at its latest version.

It relies on an anti-corruption layer (ACL) to consume the Clients Context, translating its
contract into this context's own model. It reacts to the `ClientDeactivated` domain event
published by the Clients Context to close the client's assignment, and to `ClientTransferred` to
close it and hand the assignment history over to the new trainer, keeping both contexts
decoupled. It publishes `RoutineAssigned`, `RoutineUpdated`, `AssignmentClosed` and `AssignmentPersonalized`.

### Tracking Context

The Tracking Context is responsible for what clients actually train and how they progress. It
includes the following features:

- Show the client's current routine and today's session, with every session's detail.
- Record load and reps per set, correct a set without duplicating it, and finish a session as
  `COMPLETED` when every prescribed set of every exercise is recorded or, once confirmed,
  `PARTIAL`. The daily job closes yesterday's unfinished sessions: `SKIPPED` without records,
  otherwise `COMPLETED` or `PARTIAL` on the client's behalf.
- Schedule a session only on the training days of the assignment, so rest days never count as
  skipped: as soon as a routine starting today is assigned, then every day with
  `WorkoutSessionDailyJob`, which also runs once on startup to catch up a cron missed while the
  application was down. An untouched session of a routine that stops applying that day is dropped.
- Workout history, most recent first, with volume, per-set detail and a date filter, for the
  client and for the client's trainer.
- Trainer client list with each client's current routine and last workout date.
- Progress report per period: adherence, sessions by status, and each exercise's heaviest load
  and volume in its first and last session.
- Progress chart per exercise over 4, 8 or 12 weeks, for the client and the trainer.

It relies on an anti-corruption layer (ACL) to consume the Planning and Clients Contexts,
translating their contracts into this context's own model. It reacts to the `RoutineAssigned`,
`RoutineUpdated` and `AssignmentClosed` domain events published by the Planning Context to keep
the client's current routine in sync, keeping both contexts decoupled.

### Notifications Context

The Notifications Context delivers the messages other contexts ask for: the password reset
email and the push workout reminders (FR-019):

- `PasswordResetRequestedEventHandler` reacts, after commit, to the `PasswordResetRequested`
  event published by IAM and schedules a `Notification` with the reset link
  (`PASSWORD_RESET_URL` + token). A newer request cancels the email still waiting for the
  previous link, since IAM keeps only the latest token.
- `PendingNotificationDispatcherJob` sends the due notifications every minute
  (`NOTIFICATIONS_DISPATCHER_DELAY`) and retries the failed ones, up to 5 attempts. Once an
  email is sent, cancelled or out of attempts its body is replaced by a neutral text, so the
  reset link is in the database only while the email is pending.
- Resilience is outbox + reconciliation: the `Notification` row is the outbox. If the handler
  fails after IAM's commit no email goes out; the reset request still answers the same neutral
  message and the user can ask for a new link.
- `BrevoApiEmailDeliveryService` sends through Brevo's transactional HTTP API
  (`POST /v3/smtp/email`) using `BREVO_API_KEY` and the sender verified in Brevo
  (`SMTP_FROM_EMAIL`, `SMTP_FROM_NAME`). Railway blocks outbound SMTP on Hobby,
  so the request uses HTTPS. It never logs the destination, the body (which carries
  the token) or the provider response (which can echo the address). Without the key
  or sender address the application still starts and deliveries stay `FAILED`.

- Push reminders: the mobile app registers its Expo push token with `POST /api/v1/push-devices`
  (CLIENT, idempotent; a token known for another account moves to the caller) and removes it with
  `DELETE /api/v1/push-devices/{token}` on sign-out. `WorkoutSessionScheduledEventHandler` reacts
  to tracking's `WorkoutSessionScheduled` and schedules one `WORKOUT_REMINDER` push per device at
  `NOTIFICATIONS_REMINDER_HOUR` (default 7) of the client's own day, or at once when that hour has
  passed; `WorkoutSessionFinishedEventHandler` cancels the pending reminders. `ExpoPushDeliveryService`
  sends through Expo's push service (`POST https://exp.host/--/api/v2/push/send`); `EXPO_ACCESS_TOKEN`
  is only needed when the Expo project enforces push security. Tokens are never logged.

It depends on no other context's facade; it listens to IAM and Tracking domain events.

### Catalog Context

Administrators (`ROLE_ADMINISTRATOR`) register machines in `IN_REVIEW`, edit their guides,
publish and retire them. Publication requires an MP4 animation of 1–30 seconds, 1–4 key steps
with supervision flags, 1–2 common mistakes and at least 8 JPEG reference photos. Editing a
published guide returns it to review. Retired machines and unreviewed guides are hidden from
clients. Trainers and clients can fetch a published guide; administrative catalog routes stay
restricted to administrators.

`POST /machines/{id}/guide-drafts` generates a separate, administrator-only draft (maximum
4 steps and 2 mistakes); `DELETE` discards it. Generation never changes the reviewed guide;
publication clears the draft. `MachineResource` includes `guideDraft` and `retiredAt`, and
`UsageGuideResource` includes `reviewedAt` (nullable before review). The Anthropic Messages
client uses Spring `RestClient`, `ANTHROPIC_API_KEY` and `ANTHROPIC_MODEL` (default
`claude-haiku-5-5`). Blank keys, provider failures or invalid responses return a generic 503
`GuideDraftGenerationUnavailableException`; manual editing stays available. Tests intercept
HTTP with `MockRestServiceServer` and never contact Anthropic.

Clients record guide opens with `POST /machines/{id}/guide-views` → 201 `{machineId, viewedAt}`;
only published guides can be counted. Catalog V2 persists drafts, retirement dates and views.

Public files live in `${formai.files.root}/machine-media` and are served under `/media/**`.
Only JPEG (10 MB) and MP4 (20 MB) are accepted. The registration multipart fields are `machine`
(JSON with `name`, `muscleGroup`, `animationSeconds`, `keySteps`, `commonMistakes`),
`referencePhotos` (also accepts `referencePhotos[]`) and `animation`. The guide update body
contains `keySteps` and `commonMistakes`, preserving its animation as defined in the YAML model.

### Recognition Context

Clients submit a JPEG through `photo`, with an optional boolean form field `reuseAuthorized`
(default false). Attempts are scoped to the signed-in client's UUID. The initial threshold is
0.70; lower-confidence attempts return `UNCERTAIN` and up to three available candidates.
Unreadable images return `FAILED`. Clients can confirm, correct or manually select a published
machine. Photos are never written to disk without explicit reuse consent; authorized readable
photos go into the private `recognition-photos/` folder, outside public media.

The singleton model is seeded with UUID `00000000-0000-0000-0000-000000000001`. Administrators
register versions with percentage metrics. Activation minimums default to top-1 ≥85 % and
top-3 ≥95 %, configurable with `formai.recognition.min-top-one-accuracy` /
`min-top-three-accuracy` (`FORMAI_RECOGNITION_MIN_TOP1` / `FORMAI_RECOGNITION_MIN_TOP3`).
Any local demo override must be reported alongside the real metrics. Set
`FORMAI_RECOGNITION_MODELS_DIR` to a private directory containing
`vN/model.onnx` and `vN/labels.json`; the default is `${FORMAI_FILES_ROOT:var}/models`.
Activation and startup load the graph and labels together. Missing/invalid artifacts leave
inference unavailable (`503`), while manual selection works. Training/evaluation instructions
are in [ml/README.md](ml/README.md). The demo model v4 was trained and evaluated locally, and the end-to-end demo ran on 2026-11-28 (see [Demo](#demo)).

`MachinePublished` and `MachineRetired` update recognition through command services after
catalog commits, in new transactions. Before predictions or manual selection, the published
catalog snapshot repairs missed events; retired/unreviewed machines are filtered immediately.

Reports require `from` and `to` as ISO dates, inclusive in UTC; missing/invalid/reversed dates
return 400. Trainer `GET /machine-usage-reports` returns machine name/group, recognitions,
guide views and STABLE/UNSTABLE, scoped to their current clients (including historical activity
of inactive clients); it never exposes hit rate or corrections. Admin `GET /machine-accuracy-reports`
returns active-version metrics, the published-machine count and per-machine activity. `hitRate`
is a percentage: confirmed hits / attributed attempts × 100 (two decimals); unconfirmed attempts
are not confirmed hits. Accuracy attributes an attempt to its original top prediction, or the
manual/corrected label when there was no prediction; usage attributes it to the selected machine,
falling back to the top prediction. Machines without attributed attempts are omitted from the
accuracy rows; their count remains in `recognizableMachines`. Below 80 % marks an improvement
candidate with the suggestion to add reference photos and retrain. Retired machines with activity
remain in both reports. Trainer/admin `POST /recognizable-machines/{id}/instability-flags` marks
UNSTABLE and survives catalog synchronization. Trainers can also list recognizable machines.
Recognition V2 adds stability and report indexes.

Exercise resources already expose nullable `machineId`. Active routine `sessions[].exercises[]`
and workout-session exercises now expose it too. Authorized response graphs resolve current
exercise links in one batch through planning's OHS/ACL, so linking or unlinking immediately
appears in existing routines without changing prescription versions or recorded sets.

YAML implementation notes: all new classes retain the model's names, including `GuideView`,
`GuideDraft`, `LlmGuideDraftGenerationService`, `MachineUsageReport`, `AccuracyBoard`,
`RecognitionTally`, `GuideViewTally`, `ExternalClientsService` and `MarkMachineUnstableCommand`.
Guide-view count requests additionally carry client IDs for trainer isolation; an empty machine
filter means all machines for those clients, while an empty client list always returns no views.
`fetchClientIdsOfTrainer` resolves every page through the clients query service. Planning adds
an internal `GetExerciseMachineLinksQuery` and neutral `ExerciseMachineLink` projection used
only after authorization of the containing response. HTTP upload methods use
`MultipartFile`/`Authentication` rather than raw byte arrays
and implicit identity. The recognition command service adds `handle(command, byte[])`, keeping
nonconsented bytes only in memory. Storage ports add read/delete helpers for that lifecycle.
Catalog's OHS and recognition's ACL add `fetchPublishedMachines()` with neutral
`shared.contracts.catalog.PublishedMachine` data for event recovery and label matching.
`RecognizableMachineQueryService.findAllByIds()` supplies historical names to the assembler;
`RecognitionModelRepository.findForUpdate()` serializes model administration. These additions
do not rename any in-scope YAML classes or replace its CQRS handlers.

Backend verification (2026-11-28): `mvn -q verify` passes with 783 tests and zero failures, errors or skips (including ArchUnit and the JaCoCo gate). The demo model v4 was trained locally and the web and mobile flows were checked against this API (see [Demo](#demo)). The automated tests send no live Anthropic request and no real email.

## Technology Stack

| Concern | Technology |
|---|---|
| Language | Java 25 |
| Framework | Spring Boot 3.5.15 |
| Persistence | Spring Data JPA · PostgreSQL 17 · Flyway |
| Mapping | MapStruct 1.6.3 |
| Security | Spring Security · JWT (jjwt 0.12.6) |
| API documentation | springdoc-openapi 2.9.1 (Swagger UI) |
| Architecture tests | ArchUnit 1.4.1 |

Lombok, Flyway, and the PostgreSQL driver are managed by the `spring-boot-starter-parent` BOM.

## Project Structure

```
com.formai.api
├── iam/                  Identity and Access Management (generic subdomain)
│   ├── domain/           User aggregate, ActivationCode and PasswordResetToken entities,
│   │                     value objects, commands, queries, events, exceptions
│   ├── application/      UserCommandServiceImpl, UserQueryServiceImpl, hashing and JWT
│   │                     outbound services, IamContextFacadeImpl (OHS implementation)
│   ├── infrastructure/   UserJpaEntity with embeddables, Spring Data repository, MapStruct mapper
│   └── interfaces/       REST controllers, resources, assembler, advices, IamContextFacade (OHS)
├── clients/              Clients (supporting subdomain) — trainers, clients, body profiles
├── planning/             Planning (core subdomain) — exercises, routines, assignments
├── tracking/             Tracking (core subdomain) — active routines, workout sessions, progress
├── notifications/        Notifications (generic subdomain) — notification outbox and dispatcher
├── catalog/              Catalog (supporting subdomain) — machines and reviewed usage guides
├── recognition/          Recognition (core subdomain) — attempts, model versions, ONNX inference
└── shared/               Cross-cutting: security, JWT cookie, CORS, Flyway per module,
                          OpenAPI, global exception handler, inter-module contracts
```

Dependencies only point one way: `clients` consumes `iam`, `planning` consumes `clients`, and
`tracking` consumes `planning` and `clients`, and `notifications` reacts to an `iam` event,
while `recognition` consumes `catalog` and `planning` checks its facade and retirement events,
always through an OHS facade or a domain event.

## Getting Started

### Prerequisites

- JDK 25
- Docker (PostgreSQL 17)
- Maven 3.9+

### Configuration

```bash
cp .env.example .env   # set DB_PASSWORD and JWT_SECRET (openssl rand -base64 64)
```

`PASSWORD_RESET_URL` (the front-end page that receives the reset token),
`NOTIFICATIONS_DISPATCHER_DELAY`, `JWT_EXPIRATION_MINUTES` (30) and `JWT_REFRESH_EXPIRATION_DAYS` (7)
are optional; `.env.example` shows their defaults. To send the password reset email, set the
Brevo HTTP API key (`BREVO_API_KEY`) and verified sender (`SMTP_FROM_EMAIL`, `SMTP_FROM_NAME`).

`JWT_COOKIE_SECURE` (default `true`) controls the `Secure` flag of the session cookies. Set it to
`false` only for local development over plain HTTP with the mobile app: iOS and Android never send
a `Secure` cookie to `http://localhost`, so sign-in would work but every later call would arrive
without a session.

Local file storage is configured with `FORMAI_FILES_ROOT` (default `var`). `FORMAI_RECOGNITION_MODELS_DIR` (default `${FORMAI_FILES_ROOT}/models`) points to the private directory that holds the `vN/model.onnx` and `vN/labels.json` artifacts, and `FORMAI_MEDIA_PUBLIC_BASE_URL` (default `/media`) is the public base path of the machine media. Their commented defaults are listed in `.env.example`.

### Running the application

```bash
docker compose up -d   # starts PostgreSQL 17 only
mvn spring-boot:run    # or run FormaiApplication from the IDE
```

The API listens on `http://localhost:8080`; `GET /actuator/health` answers `{"status":"UP"}`
once it is ready.

### Exploring the API with Swagger UI

Open `http://localhost:8080/swagger-ui/index.html` (raw spec at `/v3/api-docs`). Operations
are grouped by tag:

| Tag | Operations |
|---|---|
| Account access | sign-up, sign-in, sign-out, client account activation, password recovery |
| Clients | trainer: client registration, activation codes, client list with routine and last workout, deactivation, body profile |
| Exercises | trainer: the exercise catalog |
| Routines | trainer: routines, versions, duplicates, assignments |
| Workouts | client: active routine, today's session, sets, completion, history; trainer: a client's history |
| Progress | trainer: a client's progress report and charts; client: own progress charts |

Tag names and descriptions live in `shared/interfaces/rest/ApiTags`, and `OpenApiConfiguration`
lists them in this order. Paths ending in `/me` are the client's (mobile app); paths under
`/clients/{id}/…` are the trainer's view of one of their clients (web platform).

Sign in with **Try it out** on `POST /api/v1/authentication/sign-in` (use
`"application": "WEB_PLATFORM"` for a trainer). The browser stores the httpOnly JWT cookie
and sends it automatically on every later call; it does not appear in Swagger UI, but it is
visible in the browser DevTools under Application → Cookies. Use Chrome or Firefox: both
accept `Secure` cookies on `http://localhost`.

## Demo

The demo runs the product on one Mac: the API, the web app and the mobile app in Expo Go. Demo photos and videos are never committed (copyright, academic use); they live in the private Drive folder.

1. Start PostgreSQL: `docker compose up -d`
2. Start the API: `JWT_COOKIE_SECURE=false mvn spring-boot:run`
3. Prepare the demo data: `scripts/demo/demo-setup.sh <Drive>/recognition/demo <Drive>/recognition/models/v4`
4. Simulate the mobile scan with the demo photos: `scripts/demo/recognize.sh <photos>`
5. Open the web app at `http://localhost:5173` (`npm run dev` in `formai-web-app`) and the mobile app with Expo Go (see `formai-mobile-app/README.md`).

`demo-setup.sh` is idempotent. It creates an administrator (sign-up plus a role insert through `docker compose` psql), a trainer and one active client; registers and publishes the 5 recognizable machines with reference photos, usage guide and animation; links the global exercises whose IDs end in 0101, 0104, 0107, 0108 and 0110 to their machines; and copies the model to `${FORMAI_RECOGNITION_MODELS_DIR:-var/models}/vN/`, then registers and activates that version. It prints the demo credentials at the end; they are not documented here. `recognize.sh` signs in as the demo client and posts each JPEG to `/recognition-attempts`, the same call the mobile app makes.

`make_animations.py` builds the assets from a dataset directory: a 23-second 1280x720 H.264 (yuv420p) animation per machine, 8 reference photos and 3 held-out test photos. Run it from the repository root with `ml/.venv/bin/python scripts/demo/make_animations.py --dataset <dataset dir> --out <assets dir>` (requires ffmpeg and Pillow).

Model v4 (5 classes) reaches Top-1 86.39 % and Top-3 97.47 %, which passes the default activation gates (85 % and 95 %) without any override. In the recognition simulation over 15 photos, the top-1 prediction was correct in 15/15 cases; at the 0.70 threshold, 9/15 were RECOGNIZED and 6/15 were UNCERTAIN with the correct first candidate.

## Git Workflow

<p align="justify">
This project follows a lightweight Git Flow. <code>main</code> only ever holds
deployable code — nobody pushes to it directly, and no work happens on it beyond
merging a finished <code>release/*</code> (or an urgent <code>hotfix/*</code>). Every
merge into <code>main</code> is a deploy trigger, so it stays tagged with the version
it represents (e.g. <code>v1.2.0</code>).
</p>

<p align="justify">
<code>develop</code> is the integration branch. It branches off <code>main</code> once,
at the start of the project, and every <code>feature/*</code> branch is cut from it and
merged back into it via pull request. This is where several features live and get
tested together before anything is considered for release, without ever touching
<code>main</code>.
</p>

<p align="justify">
<code>feature/*</code> branches are short-lived and scoped to a single task. They branch
off <code>develop</code> and merge back into <code>develop</code> once the change is
done and CI passes. Naming convention: <code>feature/&lt;short-description&gt;</code>
(e.g. <code>feature/refresh-token</code>).
</p>

<p align="justify">
<code>release/*</code> branches are cut from <code>develop</code> once a set of features
is ready to ship. No new features land here — only the stabilization fixes needed to get
that specific batch production-ready (config tweaks, last-mile bug fixes). Naming
convention: <code>release/&lt;version&gt;</code> (e.g. <code>release/1.2.0</code>). When
it's ready, it merges into both <code>main</code> (tagged and deployed) and
<code>develop</code> (so the stabilization fixes aren't lost).
</p>

<p align="justify">
<code>hotfix/*</code> branches are the emergency exception: cut directly from
<code>main</code> to patch a production issue that can't wait for the next release,
then merged back into both <code>main</code> and <code>develop</code>.
</p>

```
main        ●───────────────────────────●─────────────●
                                          \ (tag v1.1)   \ (tag v1.2)
develop      ●───●───────●───●───●───●────●─────────●────●
                  \       \          \    release/1.2.0
              feature/x  feature/y  feature/z
```

<p align="justify">
This repository currently ships with only <code>main</code>. Create <code>develop</code>
right away — <code>git checkout -b develop && git push -u origin develop</code> — before
opening the first <code>feature/*</code> branch. <code>main</code> is protected: it only
accepts pull requests, each requiring the CI <code>build</code> job to pass.
</p>

## Security

JWT authentication is enabled by default (`shared/config/SecurityConfig`), in every
environment — there is no permit-all development mode. `/api/v1/authentication/**`
stays public (sign-up/sign-in/refresh/sign-out), as do `POST` on `/api/v1/activation-code-verifications`, `/api/v1/account-activations`,
`/api/v1/password-reset-requests` and `/api/v1/password-resets`; every other endpoint
requires a valid JWT. Trainer routes (`/clients/**`, `/exercises/**`, `/routines/**`,
`/client-overviews/**`) also require `ROLE_TRAINER`, and client routes (`/client-profiles/**`, `/active-routines/**`,
`/workout-sessions/**`, `/progress-charts/**`) require `ROLE_CLIENT`; trainer data is always
scoped to the signed-in trainer (`holderId` = JWT `sub`).

The JWT never travels in the response body or a header the client sets manually: on
sign-in, it's set as an **httpOnly, `SameSite=Lax` cookie** (`shared/config/JwtCookieFactory`),
so client-side JavaScript — and therefore XSS — can never read or exfiltrate it. The
browser attaches it automatically on later requests, and `JwtAuthenticationFilter`
reads it from the cookie rather than an `Authorization` header. The JWT lasts 30 minutes;
a second httpOnly cookie, `refresh_token` (7 days, sent only to `/api/v1/authentication`),
renews it through `POST /api/v1/authentication/refresh` and rotates on every use. Because JS
cannot delete an httpOnly cookie itself, `/sign-out` revokes the refresh token and clears both
cookies server-side.

A browser frontend on a different origin (e.g. a Vite/React dev server) needs CORS
configured with credentials (`shared/config/CorsConfig`, `CORS_ALLOWED_ORIGIN` in
`.env`) and must call this API with `credentials: 'include'` (fetch) or
`withCredentials: true` (axios) for the cookie to be sent. Set `JWT_SECRET` in `.env`
(required, no default) before starting the application.

### OWASP coverage (SSDLC)

- **A02 (Cryptographic Failures):** BCrypt password hashing with cost 12 (SHA-256 pre-hash so
  passwords up to 128 characters fit BCrypt's 72-byte limit), signed JWT (never `alg: none`).
  Password reset and refresh tokens are stored only as SHA-256 hashes; the reset link kept in the
  notification outbox is removed as soon as its delivery is closed.
- **A03 (Injection):** Spring Data JPA plus Bean Validation at the edge, no concatenated SQL.
- **A04 (Insecure Design):** sign-in returns a single generic error, never revealing whether the
  email exists or the password was wrong, and a password reset request always answers the
  same message (prevents user enumeration).
- **A08 (Logging Failures):** failed sign-in attempts are logged without the password.
- **A10 (Authentication Attacks):** stateless, 30-minute JWT; 7-day refresh token rotated on
  every use, revoked on sign-out and on account deactivation, with reuse detection; account
  lockout for 15 minutes after 5 consecutive failed sign-ins. MFA is out of scope for now.

## User Stories Coverage

User stories of the requirements specification (`FormAI_Requirements_Specification.md`) that are
ready to use. New development starts from this table.

The partial delivery (TP, the MVP of Sprints 1–2) covers US-001 to US-017 plus US-033 to US-038;
all of them are delivered. The backend now also covers US-018, US-020/021/022/023/024/025/026/027/028/029/030/032
from TB2. The demo recognition model v4 and the web and mobile flows were checked locally on 2026-11-28 (see [Demo](#demo)).

| US | User story | Endpoint | What it does |
|---|---|---|---|
| US-001 | As a personal trainer, sign up with my email and password | `POST /api/v1/authentication/sign-up` | Creates an active trainer account with a BCrypt-hashed password; a taken email answers `409` |
| US-002 | As a trainer or client, sign in and sign out securely | `POST /api/v1/authentication/sign-in` · `POST /api/v1/authentication/refresh` · `POST /api/v1/authentication/sign-out` | Issues the JWT and a rotating refresh token in httpOnly cookies per channel (trainers on the web, clients on the app), locks the account after 5 failures, and revokes the session on sign-out |
| US-003 | As a trainer, register a client and show their activation code on screen | `POST /api/v1/clients` · `POST /api/v1/clients/{id}/activation-codes` | Registers the client as `INVITED` with the name only (no email) and a 72-hour activation code, and renews it, invalidating the previous one |
| US-004 | As a client, activate my account with the code from my trainer | `POST /api/v1/activation-code-verifications` · `POST /api/v1/account-activations` | Checks that the code exists and has not expired, then activates the account with a valid code, the email to sign in with, a password and the data processing consent with the version of its text |
| US-005 | As a trainer or client, reset my password from my email | `POST /api/v1/password-reset-requests` · `POST /api/v1/password-resets` | Emails a one-time link valid for 30 minutes through Brevo, answers the same message whether the email exists or not, and rejects a used or expired link |
| US-006 | As a trainer, list, search and deactivate my clients | `GET /api/v1/clients?search&status&page&size` · `GET /api/v1/clients/{id}` · `PUT /api/v1/clients/{id}` · `POST /api/v1/clients/{id}/deactivations` · `GET /api/v1/client-overviews?search&status&page&size` | Lists and filters only my clients with their current routine and last workout, renames them, and deactivates them keeping their history until the client joins another trainer |
| US-007 | As a trainer, record each client's body profile | `GET /api/v1/clients/{id}/body-profile` · `PUT /api/v1/clients/{id}/body-profile` | Stores goal, height, weight and restrictions, rejecting out-of-range values and keeping every weight change with its date |
| US-008 | As a trainer, create routines with sessions, exercises, sets, reps and loads | `POST /api/v1/routines` · `GET /api/v1/routines?page&size` · `GET /api/v1/routines/{id}` · `POST /api/v1/routines/{id}/duplicates` | Creates routines as `DRAFT`, rejects invalid prescriptions and duplicates a routine without its clients |
| US-009 | As a trainer, use the global catalog and complement it with my own exercises | `GET /api/v1/muscle-groups` · `POST /api/v1/exercises` · `GET /api/v1/exercises?search&muscleGroup&origin&status&page&size` · `GET /api/v1/exercises/{id}` · `DELETE /api/v1/exercises/{id}` · `POST /api/v1/exercises/{id}/archivals` | Lists global and own exercises with origin and routine usage; filters by muscle group and origin; rejects duplicate names against both catalogs and nonstandard groups; global exercises are read-only to trainers; 7 globals and exactly Pecho, Espalda, Piernas for new exercises |
| US-010 | As a trainer, assign a routine to one or several clients | `POST /api/v1/routines/{id}/assignments` · `GET /api/v1/clients/{id}/assignments` | Assigns the routine to active clients from a start date and with their training days (`trainingDays`, every day when omitted), exactly one per session of the routine (`422` otherwise), closing their previous assignment; accepts an optional note of up to 500 characters and per-client `loads` (missing entries mean free load) |
| US-011 | As a trainer, modify the routine assigned to a client | `PUT /api/v1/routines/{id}` · `GET /api/v1/routines/{id}/versions` | Saves every change as a new version with its date and author, leaving past workouts untouched |
| US-012 | As a client, see my current routine and pick today's session or any other | `GET /api/v1/active-routines/me` | Shows today's session, training days, assigned nullable loads and template rests, the trainer note and every session with its latest result; today is the client's own date (`X-Client-Timezone`); no session of the day on a rest day, and `404` when no routine is assigned |
| US-013 | As a client, record the load and reps of each set | `POST /api/v1/workout-sessions/{id}/sets` · `POST /api/v1/workout-sessions/{id}/corrections` | Records each set with its date and time, rejects invalid values and corrects a set without duplicating it |
| US-014 | As a client, finish my session and see its compliance status | `POST /api/v1/workout-sessions/{id}/completions` | Finishes the session as `COMPLETED` when every prescribed set is recorded or, once confirmed, `PARTIAL`; the daily job closes unfinished sessions as `SKIPPED`, `PARTIAL` or `COMPLETED` |
| US-015 | As a client, check my workout history | `GET /api/v1/workout-sessions?from&to&page&size` · `GET /api/v1/workout-sessions/{id}` | Lists my sessions newest first with status and volume, filters by dates and shows each set |
| US-016 | As a trainer, review the workouts each client recorded | `GET /api/v1/clients/{id}/workout-sessions?from&to&page&size` | Shows a client's sessions with status and per-set detail; another trainer's client answers `403` |
| US-017 | As a trainer, see each client's adherence and basic metrics | `GET /api/v1/clients/{id}/progress-reports?from&to` | Returns adherence, sessions by status, and each exercise's heaviest load and volume in its first and last session; 0 % when there is no data |
| US-018 | As a trainer or client, see load and volume progress charts | `GET /api/v1/progress-charts/me?exerciseId&weeks` · `GET /api/v1/clients/{id}/progress-charts?exerciseId&weeks` | Returns heaviest load and volume per date over 4, 8 or 12 weeks, flagging when there is not enough data |
| US-020 | As a client, recognize a machine from a photo | `POST /api/v1/recognition-attempts` · `GET /api/v1/recognition-attempts/{id}` | Applies ONNX predictions and confidence; corrupt images become FAILED; no loaded model answers 503 |
| US-021 | As a client, select a machine when recognition is uncertain | `GET /api/v1/recognizable-machines` · `POST /api/v1/manual-selections` | Offers published machines and up to three candidates below the configured threshold |
| US-022 / US-023 | As a client, open the reviewed visual guide with routine context | `GET /api/v1/machines/{id}/usage-guide` · `POST /api/v1/machines/{id}/guide-views` · `GET /api/v1/active-routines/me` | Published animation and supervision-marked steps; nullable machine links in routine/session prescriptions |
| US-024 | As an administrator, register a machine for review | `POST /api/v1/machines` · `GET /api/v1/machines?status` · `GET /api/v1/machines/{id}` | Stores reference photos, animation and guide in IN_REVIEW |
| US-025 | As a client, confirm or correct a recognition | `POST /api/v1/recognition-attempts/{id}/confirmations` · `POST /api/v1/recognition-attempts/{id}/corrections` | Stores own feedback and corrected label; photographs are retained only with explicit reuse consent |
| US-026 | As a trainer, inspect machine recognition and guide usage | `GET /api/v1/machine-usage-reports?from&to` | Own clients only, period totals and stability; no accuracy metrics |
| US-027 | As an administrator, review and publish a complete guide | `POST /api/v1/machines/{id}/guide-drafts` · `DELETE /api/v1/machines/{id}/guide-drafts` · `PUT /api/v1/machines/{id}/usage-guide` · `POST /api/v1/machines/{id}/publications` · `GET /api/v1/machines/{id}/usage-guide` | Requires a complete guide and records reviewer/date; only published guides are delivered to clients/trainers |
| US-028 | As an administrator, retire a machine keeping history | `POST /api/v1/machines/{id}/retirements` | Excludes it from predictions/manual selection and unlinks exercises |
| US-029 | As an administrator, adjust recognition confidence | `GET /api/v1/recognition-models/{id}` · `PUT /api/v1/recognition-models/{id}/confidence-threshold` | Changes threshold in (0,1] without an app release |
| US-030 | As a trainer, link own exercises to published machines | `PUT /api/v1/exercises/{id}/machine-link` | Uses the real catalog facade; unavailable machines answer 422; TRAINER links own exercises, ADMINISTRATOR links globals only (404 otherwise) |
| US-032 | As an administrator, inspect per-machine accuracy and flag improvement needs | `GET /api/v1/machine-accuracy-reports?from&to` · `POST /api/v1/recognizable-machines/{id}/instability-flags` | Active model metrics, confirmed-hit percentage, corrections and candidates below 80 %; trainer may also flag instability |
| US-033 | As a trainer, restore an archived exercise of my catalog | `POST /api/v1/exercises/{id}/restorations` | Restores only an exercise owned by the signed-in trainer; global and foreign exercises answer `404` |
| US-034 | As a trainer, assign a closed routine again, adjusting it if needed | `POST /api/v1/routines/{id}/assignments` · `PUT /api/v1/routines/{id}` | A routine with no open assignment becomes `CLOSED`; assigning it again reopens it without duplicating it, and editing it first adds a version |
| US-035 | As a client, join another trainer keeping my account and my history | `POST /api/v1/account-activations` | Redeeming another trainer's code with my email and my current password moves my account, body profile and workouts to that trainer and closes my previous assignment; a wrong password answers `409` |
| US-036 | As a client, see my name and email in the app | `GET /api/v1/client-profiles/me` | Returns the signed-in client's own name and email |
| US-037 | As a trainer, edit loads for one client without copying the routine | `PUT /api/v1/clients/{id}/assignments/current` | Replaces `loads`, accepts nonnegative decimal kilograms including zero, clears with an empty list, preserves loads across routine versions, ignores orphans and refreshes only untouched sessions; rest is never overridden |
| US-038 | As a trainer, leave a note visible in the client's app | `POST /api/v1/routines/{id}/assignments` · `PUT /api/v1/clients/{id}/assignments/current` · `GET /api/v1/active-routines/me` | Stores an optional assignment note of at most 500 characters and exposes it as `trainerNote`; a blank note removes it |

Administrators list only `GET /exercises?origin=GLOBAL` and link global exercises through the same US-030 machine-link route. Planning V6 seeds the 7 global exercises (5 machine-based, one per recognizable machine, plus 2 free-weight) and renames assignment JSON to `loads_json`; tracking V5 permits a null target load. Template prescriptions and assigned loads are JSON, so no separate template-load or adjustment-rest SQL columns exist. These migrations target a recreated database without legacy JSON conversion.

## API Endpoints

| Method | Path | Swagger tag | Success | Errors | Auth |
|---|---|---|---|---|---|
| `POST` | `/api/v1/authentication/sign-up` | Account access | `201` | `400` `409` `422` | No |
| `POST` | `/api/v1/authentication/sign-in` | Account access | `200` + JWT cookie | `400` `401` `403` `429` | No |
| `POST` | `/api/v1/authentication/refresh` | Account access | `200` + new cookies | `401` | No (refresh cookie) |
| `POST` | `/api/v1/authentication/sign-out` | Account access | `204` | — | No |
| `POST` | `/api/v1/activation-code-verifications` | Account access | `201` | `400` `422` | No |
| `POST` | `/api/v1/account-activations` | Account access | `201` | `400` `409` `422` | No |
| `POST` | `/api/v1/password-reset-requests` | Account access | `201` | `400` | No |
| `POST` | `/api/v1/password-resets` | Account access | `201` | `400` `422` | No |
| `POST` | `/api/v1/clients` | Clients | `201` | `400` `403` | Trainer |
| `GET` | `/api/v1/clients?search&status&page&size` | Clients | `200` | `400` `403` | Trainer |
| `GET` | `/api/v1/clients/{id}` | Clients | `200` | `403` `404` | Trainer |
| `PUT` | `/api/v1/clients/{id}` | Clients | `200` | `400` `403` `404` | Trainer |
| `POST` | `/api/v1/clients/{id}/deactivations` | Clients | `201` | `403` `404` | Trainer |
| `POST` | `/api/v1/clients/{id}/activation-codes` | Clients | `201` | `403` `404` `409` | Trainer |
| `GET` | `/api/v1/clients/{id}/body-profile` | Clients | `200` | `403` `404` | Trainer |
| `PUT` | `/api/v1/clients/{id}/body-profile` | Clients | `200` | `400` `403` `404` `422` | Trainer |
| `GET` | `/api/v1/clients/{id}/assignments` | Routines | `200` | `403` | Trainer |
| `PUT` | `/api/v1/clients/{id}/assignments/current` | Routines | `200` | `400` `403` `404` `422` | Trainer |
| `GET` | `/api/v1/clients/{id}/workout-sessions?from&to&page&size` | Workouts | `200` | `400` `403` | Trainer |
| `GET` | `/api/v1/clients/{id}/progress-reports?from&to` | Progress | `200` | `400` `403` | Trainer |
| `GET` | `/api/v1/clients/{id}/progress-charts?exerciseId&weeks` | Progress | `200` | `400` `403` | Trainer |
| `GET` | `/api/v1/muscle-groups` | Exercises | `200` | `403` | Trainer |
| `POST` | `/api/v1/exercises` | Exercises | `201` | `400` `403` `409` `422` | Trainer |
| `GET` | `/api/v1/exercises?search&muscleGroup&origin&status&page&size` | Exercises | `200` | `400` `403` | Trainer |
| `GET` | `/api/v1/exercises/{id}` | Exercises | `200` | `403` `404` | Trainer |
| `DELETE` | `/api/v1/exercises/{id}` | Exercises | `204` | `403` `404` `409` | Trainer |
| `POST` | `/api/v1/exercises/{id}/archivals` | Exercises | `201` | `403` `404` | Trainer |
| `POST` | `/api/v1/exercises/{id}/restorations` | Exercises | `201` | `403` `404` | Trainer |
| `PUT` | `/api/v1/exercises/{id}/machine-link` | Exercises | `200` | `400` `403` `404` `422` | Trainer (own) / Administrator (global) |
| `POST` | `/api/v1/routines` | Routines | `201` | `400` `403` `404` `422` | Trainer |
| `GET` | `/api/v1/routines?page&size` | Routines | `200` | `400` `403` | Trainer |
| `GET` | `/api/v1/routines/{id}` | Routines | `200` | `403` `404` | Trainer |
| `PUT` | `/api/v1/routines/{id}` | Routines | `200` | `400` `403` `404` `422` | Trainer |
| `GET` | `/api/v1/routines/{id}/versions` | Routines | `200` | `403` `404` | Trainer |
| `POST` | `/api/v1/routines/{id}/duplicates` | Routines | `201` | `400` `403` `404` | Trainer |
| `POST` | `/api/v1/routines/{id}/assignments` | Routines | `201` | `400` `403` `404` `422` | Trainer |
| `GET` | `/api/v1/client-overviews?search&status&page&size` | Clients | `200` | `400` `403` | Trainer |
| `GET` | `/api/v1/client-profiles/me` | Clients | `200` | `403` `404` | Client |
| `GET` | `/api/v1/active-routines/me` | Workouts | `200` | `403` `404` | Client |
| `GET` | `/api/v1/workout-sessions?from&to&page&size` | Workouts | `200` | `400` `403` | Client |
| `GET` | `/api/v1/workout-sessions/{id}` | Workouts | `200` | `403` `404` | Client |
| `POST` | `/api/v1/workout-sessions/{id}/sets` | Workouts | `201` | `400` `403` `404` `409` `422` | Client |
| `POST` | `/api/v1/workout-sessions/{id}/corrections` | Workouts | `201` | `400` `403` `404` `409` `422` | Client |
| `POST` | `/api/v1/workout-sessions/{id}/completions` | Workouts | `201` | `403` `404` `409` | Client |
| `GET` | `/api/v1/progress-charts/me?exerciseId&weeks` | Progress | `200` | `400` `403` | Client |
| `POST` | `/api/v1/machines` | Machine catalog | `201` | 400, 409 · `403` | Administrator |
| `GET` | `/api/v1/machines?status` | Machine catalog | `200` | 400 · `403` | Administrator |
| `GET` | `/api/v1/machines/{id}` | Machine catalog | `200` | 404 · `403` | Administrator |
| `PUT` | `/api/v1/machines/{id}/usage-guide` | Machine catalog | `200` | 400, 404, 409 · `403` | Administrator |
| `GET` | `/api/v1/machines/{id}/usage-guide` | Machine catalog | `200` | 404 · `403` | Client / Trainer |
| `POST` | `/api/v1/machines/{id}/publications` | Machine catalog | `201` | 404, 409, 422 · `403` | Administrator |
| `POST` | `/api/v1/machines/{id}/retirements` | Machine catalog | `201` | 404, 409 · `403` | Administrator |
| `POST` | `/api/v1/recognition-attempts` | Machine recognition | `201` | 400, 503 · `403` | Client |
| `GET` | `/api/v1/recognition-attempts/{id}` | Machine recognition | `200` | 404 · `403` | Client |
| `POST` | `/api/v1/recognition-attempts/{id}/confirmations` | Machine recognition | `201` | 400, 404, 422 · `403` | Client |
| `POST` | `/api/v1/recognition-attempts/{id}/corrections` | Machine recognition | `201` | 400, 404, 422 · `403` | Client |
| `POST` | `/api/v1/manual-selections` | Machine recognition | `201` | 400, 422 · `403` | Client |
| `GET` | `/api/v1/recognizable-machines` | Machine recognition | `200` | — · `403` | Client |
| `GET` | `/api/v1/recognition-models/{id}` | Recognition models | `200` | 404 · `403` | Administrator |
| `PUT` | `/api/v1/recognition-models/{id}/confidence-threshold` | Recognition models | `200` | 400, 404, 422 · `403` | Administrator |
| `POST` | `/api/v1/recognition-models/{id}/versions` | Recognition models | `201` | 400, 404 · `403` | Administrator |
| `POST` | `/api/v1/recognition-models/{id}/activations` | Recognition models | `201` | 400, 404, 422 · `403` | Administrator |
| `GET`  | `/actuator/health` | — | `200` | — | No |

## Error Handling

Each module maps its own domain exceptions to `ProblemDetail` responses in a
`ControllerAdvice` with `@Order(Ordered.HIGHEST_PRECEDENCE)`. Unexpected exceptions
(anything not mapped by a module's own `ControllerAdvice`) are caught by
`shared/interfaces/rest/GlobalExceptionHandler` (`@Order(Ordered.LOWEST_PRECEDENCE)`),
which returns a generic `500` body —
never the exception message or stack trace — while logging the real cause server-side.
Spring MVC's own well-known exceptions (malformed JSON, validation errors, wrong HTTP
method) keep their correct `4xx` status untouched.

## Testing

```bash
mvn test -Dtest=ArchitectureTest   # module boundaries (ArchUnit)
mvn test                           # full suite
mvn verify                         # full suite plus the JaCoCo coverage gate
```

No test needs a running database. Every module has a test per layer; the IAM module is the
reference to copy when adding a new one: `UserTest` (domain), `UserCommandServiceImplTest` and
`UserQueryServiceImplTest` (application), `IamContextFacadeImplTest` (OHS facade),
`UserRepositoryImplTest` (persistence) and one `@WebMvcTest` per controller, which import
the real `SecurityConfig`.

The suite covers every layer of `iam`, `clients`, `planning`, `tracking`, `notifications`,
`catalog` and `recognition`, plus ArchUnit and a tiny RGB-sensitive ONNX fixture generated by
`ml/generate_test_fixture.py`. No real model, dataset, email delivery or database is needed.

`mvn verify` also runs JaCoCo 0.8.16, which fails the build when line coverage on `*/domain/**` and `*/application/**` drops below 70 %. On 2026-11-28 the measured coverage was 93.4 % on those packages and 85.1 % overall, with 783 tests and no failures.

CI (`.github/workflows/ci.yml`) runs `mvn -B verify`, tests and the JaCoCo gate, against an ephemeral PostgreSQL on
every push and pull request to `main`, `develop`, and `release/**` — see
[Git Workflow](#git-workflow).
