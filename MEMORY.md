# MEMORY.md - FormAI API

Inter-session memory. Keep about 50 lines; never store credentials.

## Current status (2026-11-28)
- Branch `feature/machine-catalog-and-recognition`; local, uncommitted work. No commit, push, deployment or changes to other repositories.
- Catalog and recognition follow four layers, CQRS-lite, double repositories/MapStruct, ACL facades, Flyway and role restrictions. Planning links only published machines.
- Increment: private LLM guide drafts (Anthropic through Spring RestClient), GuideView, trainer usage and admin accuracy reports, instability flags, configurable activation gates, current machine links in routine and workout responses.
- Scope reduction: template Prescription has sets/reps/rest only; AssignedLoad carries nonnegative kg; a null target load means free load. Rest is never overridden.
- `mvn -q verify`: 783 tests, 0 failures/errors/skips (planning 174, tracking 162, ArchUnit 6). JaCoCo gate: 93.4 % on domain and application, 85.1 % overall. CI runs `mvn -B verify`.
- Demo (`scripts/demo/`: demo-setup.sh, recognize.sh, make_animations.py, machines.json): model v4 (5 classes) Top-1 86.39 % / Top-3 97.47 % passes the default gates 85/95 with no override. Simulation: top-1 15/15 correct; 9/15 RECOGNIZED at 0.70, 6/15 UNCERTAIN with the correct first candidate.
- Web and mobile E2E checked locally on 2026-11-28 (API + web + Expo Go simulator).
- 2026-11-29 push reminders (FR-019): notifications V2 push_devices, /push-devices (CLIENT), reminders scheduled from WorkoutSessionScheduled (event now carries timeZone) and cancelled on WorkoutSessionFinished; Expo Push API verified end to end with an iPhone on Expo Go. Pitfall: Expo answers `data` as an object for a single message, so the request always sends a list.
- Local database recreated on 2026-11-28: V6 had been applied before its content changed (checksum mismatch).

## Decisions
- Registration starts IN_REVIEW. Publishing needs 1–4 steps, 1–2 mistakes, at least 8 JPEG photos and an animation of up to 30 s. Editing published content requires a new review; retirement keeps history and its date.
- GuideDraft is separate from UsageGuide, visible only to ADMINISTRATOR, cleared on publication. Generated text never replaces reviewed content automatically.
- Anthropic: ANTHROPIC_API_KEY and ANTHROPIC_MODEL (default claude-haiku-5-5). Blank key, provider error or invalid output gives a generic 503; tests intercept HTTP and never send real requests.
- GuideView records only opens of published guides, by authenticated client. Catalog count requests carry client IDs: empty clients give no rows.
- Reports take ISO dates, inclusive in UTC. Accuracy = confirmed hits / attributed attempts x 100 (two decimals). Usage attributes to the selected machine, falling back to the top prediction. Trainer reports never expose precision.
- Activation defaults 85 / 95 %, set by FORMAI_RECOGNITION_MIN_TOP1 / _TOP3. Any demo override must disclose the real metrics.
- Active model UUID 00000000-0000-0000-0000-000000000001. ONNX input: float32 RGB [1,3,224,224], 0–255; normalization and softmax are in the graph.
- Planning V6 seeds 7 fixed-UUID global exercises. Tracking resolves exercise-machine links in one batch after the response ownership checks.
- No photo is written without reuseAuthorized. Machine media is public; recognition photos and models are private.
- Refresh cookies rotate; reuse of a revoked token revokes every session. Account activation chooses email, password and consent version; redeeming another trainer's code moves the existing account and its history.

## Pitfalls
- Never edit a migration that has been applied or deployed; add a new version. Editing one changes its checksum and forces a local database rebuild.
- Stop any running API before Maven: both write target/.
- Local native apps need JWT_COOKIE_SECURE=false. Blank the Brevo settings during manual tests to prevent real email.
- Controller tests use user(realId).roles(...) with the real SecurityConfig. External provider tests use MockRestServiceServer.
- AFTER_COMMIT needs a transactional publisher; iam listeners need fallbackExecution. Startup model-load errors must be caught.
- Eager lists need @OrderColumn; duplicate class names across modules need prefixed bean names.
- Demo credentials are printed by demo-setup.sh; never copy them into docs or memory.
- Source diagrams are read-only (OneDrive Diagramas/Clases/_modelo/formai-api.yaml). Never edit the source YAML or generated diagrams during implementation.

## Remaining work
- Latency and accuracy beyond the 5-machine demo are not evaluated.
- Operational backup/restore, broader load and security checks, deployment and production signing remain separate.
- Backlog: tracking's first RoutineAssigned sync lacks recovery; clients and iam share a transaction; old command boundaries, real-JWT context tests and Brevo transaction ownership need separate work.
