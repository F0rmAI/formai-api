package com.formai.api.shared.interfaces.rest;

// Swagger tags, defined once: several controllers share each tag, and springdoc keeps a separate
// entry per distinct description, so every @Tag must take both name and description from here.
// Tags group operations by purpose, not by bounded context; each description says which
// application uses it: the trainer's web platform or the client's mobile app.
public final class ApiTags {

    public static final String ACCOUNT_ACCESS = "Account access";
    public static final String ACCOUNT_ACCESS_DESCRIPTION =
            "Sign-up, sign-in and sign-out, client account activation with the trainer's code, and"
                    + " password recovery. The issued JWT travels only in an httpOnly cookie (see"
                    + " JwtCookieFactory), never in the response body.";

    public static final String CLIENTS = "Clients";
    public static final String CLIENTS_DESCRIPTION =
            "Trainer (web): register clients and renew their activation code, list them with their"
                    + " current routine and last workout, rename or deactivate them, and keep their"
                    + " body profile. Client (mobile app): own name and email.";

    public static final String EXERCISES = "Exercises";
    public static final String EXERCISES_DESCRIPTION =
            "Trainer (web): the global exercise catalog plus own exercises (archive and restore),"
                    + " the standard muscle groups, and the link to a published machine.";

    public static final String ROUTINES = "Routines";
    public static final String ROUTINES_DESCRIPTION =
            "Trainer (web): routines with sessions and prescribed exercises, their version history"
                    + " and duplicates, and their assignment to clients.";

    public static final String WORKOUTS = "Workouts";
    public static final String WORKOUTS_DESCRIPTION =
            "Client (mobile app): current routine, today's session, record and correct sets, finish"
                + " a session, and own workout history. Trainer (web): a client's workout history.";

    public static final String PROGRESS = "Progress";
    public static final String PROGRESS_DESCRIPTION =
            "Trainer (web): a client's adherence report and progress "
                    + "charts. Client (mobile app): own progress charts over 4, 8 or 12 weeks.";

    public static final String REMINDERS = "Reminders";
    public static final String REMINDERS_DESCRIPTION =
            "Client (mobile app): register or remove the phone that receives push workout reminders.";

    public static final String MACHINE_CATALOG = "Machine catalog";
    public static final String MACHINE_CATALOG_DESCRIPTION =
            "Administrator (web): register, review, publish and retire machines. Client and"
                    + " trainer: published usage guides.";
    public static final String MACHINE_RECOGNITION = "Machine recognition";
    public static final String MACHINE_RECOGNITION_DESCRIPTION =
            "Client (mobile app): recognize machines, select manually, confirm and correct own"
                    + " recognition attempts.";
    public static final String RECOGNITION_MODELS = "Recognition models";
    public static final String RECOGNITION_MODELS_DESCRIPTION =
            "Administrator (web): model versions, accuracy gates, activation and confidence"
                    + " threshold.";

    public static final String MACHINE_USAGE = "Machine usage";
    public static final String MACHINE_USAGE_DESCRIPTION =
            "Trainer (web): recognitions and guide views of own clients, with machine stability. No"
                    + " model accuracy.";

    private ApiTags() {}
}
