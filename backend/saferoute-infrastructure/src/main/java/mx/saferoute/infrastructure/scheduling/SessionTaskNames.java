package mx.saferoute.infrastructure.scheduling;

/** Nombres de las tareas de db-scheduler de la vigilancia (SDD §4.7), compartidos con el Worker. */
public final class SessionTaskNames {

  public static final String WINDOW_OPENED = "window-opened";
  public static final String ARRIVAL_DEADLINE = "arrival-deadline";
  public static final String WINDOW_CLOSED = "window-closed";
  public static final String SESSION_MATERIALIZER = "session-materializer";
  public static final String DEVICE_SILENCE_CHECK = "device-silence-check";
  public static final String VERIFICATION_DUE = "verification-due";
  public static final String VERIFICATION_TIMEOUT = "verification-timeout";
  public static final String DEPARTURE_CONFIRMATION = "departure-confirmation";
  public static final String PARTITION_MAINTENANCE = "partition-maintenance";
  public static final String DISPATCH_NOTIFICATION = DbSchedulerNotificationTaskScheduler.TASK_NAME;

  private SessionTaskNames() {}
}
