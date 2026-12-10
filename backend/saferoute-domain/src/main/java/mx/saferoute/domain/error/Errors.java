package mx.saferoute.domain.error;

/**
 * Catálogo de errores de SafeRoute (SDD §4.9). La unicidad de los códigos se verifica con una
 * prueba (ErrorsTest).
 */
public final class Errors {

  private Errors() {}

  /** Validación de entrada (VAL). */
  public static final class Validation {

    private Validation() {}

    public static final ErrorDefinition INVALID_INPUT =
        new ErrorDefinition(
            "VAL-001",
            "Validation failed",
            "Datos de entrada inválidos",
            ErrorCategory.VALIDATION,
            Severity.LOW,
            400,
            false);

    public static final ErrorDefinition UNSUPPORTED_APP_VERSION =
        new ErrorDefinition(
            "VAL-002",
            "App version no longer supported",
            "Versión de la app inferior a la mínima soportada",
            ErrorCategory.VALIDATION,
            Severity.LOW,
            426,
            false);
  }

  /** Autenticación (AUT). */
  public static final class Auth {

    private Auth() {}

    public static final ErrorDefinition INVALID_CREDENTIALS =
        new ErrorDefinition(
            "AUT-001",
            "Invalid credentials",
            "Credenciales o token de identidad inválidos",
            ErrorCategory.SECURITY,
            Severity.LOW,
            401,
            false);

    public static final ErrorDefinition EMAIL_NOT_VERIFIED =
        new ErrorDefinition(
            "AUT-002",
            "Email not verified",
            "El correo del tutor no está verificado",
            ErrorCategory.SECURITY,
            Severity.LOW,
            403,
            false);

    public static final ErrorDefinition REFRESH_TOKEN_REUSED =
        new ErrorDefinition(
            "AUT-003",
            "Session revoked",
            "Reutilización de un token de refresco ya rotado",
            ErrorCategory.SECURITY,
            Severity.MEDIUM,
            401,
            false);

    public static final ErrorDefinition EMAIL_ALREADY_REGISTERED =
        new ErrorDefinition(
            "AUT-004",
            "Email already registered",
            "El correo ya tiene una cuenta",
            ErrorCategory.BUSINESS,
            Severity.LOW,
            409,
            false);

    public static final ErrorDefinition TOO_MANY_ATTEMPTS =
        new ErrorDefinition(
            "AUT-005",
            "Too many attempts",
            "Límite de intentos de autenticación superado",
            ErrorCategory.SECURITY,
            Severity.LOW,
            429,
            false);

    public static final ErrorDefinition INVALID_ONE_TIME_TOKEN =
        new ErrorDefinition(
            "AUT-006",
            "Invalid or expired token",
            "Token de un solo uso inválido, usado o vencido",
            ErrorCategory.VALIDATION,
            Severity.LOW,
            400,
            false);

    public static final ErrorDefinition REAUTHENTICATION_REQUIRED =
        new ErrorDefinition(
            "AUT-007",
            "Reauthentication required",
            "La operación exige reautenticación reciente",
            ErrorCategory.SECURITY,
            Severity.LOW,
            401,
            false);
  }

  /** Grupo familiar (FAM). */
  public static final class Family {

    private Family() {}

    public static final ErrorDefinition NOT_FOUND =
        new ErrorDefinition(
            "FAM-001",
            "Family group not found",
            "Grupo familiar no encontrado",
            ErrorCategory.RESOURCE,
            Severity.LOW,
            404,
            false);

    public static final ErrorDefinition INVITATION_EXPIRED =
        new ErrorDefinition(
            "FAM-002",
            "Invitation expired",
            "Invitación vencida, usada o inexistente",
            ErrorCategory.BUSINESS,
            Severity.LOW,
            410,
            false);

    public static final ErrorDefinition OWNER_ONLY =
        new ErrorDefinition(
            "FAM-003",
            "Only the family owner can do this",
            "Operación reservada al tutor principal",
            ErrorCategory.SECURITY,
            Severity.LOW,
            403,
            false);

    public static final ErrorDefinition NOT_A_MEMBER =
        new ErrorDefinition(
            "FAM-004",
            "Not a guardian of this family",
            "El tutor no pertenece al grupo del recurso",
            ErrorCategory.SECURITY,
            Severity.LOW,
            403,
            false);

    public static final ErrorDefinition OWNER_CANNOT_BE_REVOKED =
        new ErrorDefinition(
            "FAM-005",
            "The family owner cannot be removed",
            "No se puede revocar al tutor principal; primero se transfiere el rol",
            ErrorCategory.BUSINESS,
            Severity.MEDIUM,
            409,
            false);
  }

  /** Menores (CHD). */
  public static final class Child {

    private Child() {}

    public static final ErrorDefinition NOT_FOUND =
        new ErrorDefinition(
            "CHD-001",
            "Child not found",
            "Menor no encontrado",
            ErrorCategory.RESOURCE,
            Severity.LOW,
            404,
            false);
  }

  /** Dispositivos y vinculación (DEV). */
  public static final class Device {

    private Device() {}

    public static final ErrorDefinition INVALID_PAIRING_CODE =
        new ErrorDefinition(
            "DEV-001",
            "Invalid or expired pairing code",
            "Código de vinculación inválido, usado o vencido",
            ErrorCategory.VALIDATION,
            Severity.LOW,
            400,
            false);

    public static final ErrorDefinition NOT_PAIRED =
        new ErrorDefinition(
            "DEV-002",
            "Device not paired",
            "El dispositivo no está vinculado o fue desvinculado",
            ErrorCategory.SECURITY,
            Severity.LOW,
            401,
            false);

    public static final ErrorDefinition TOO_MANY_PAIRING_ATTEMPTS =
        new ErrorDefinition(
            "DEV-003",
            "Too many pairing attempts",
            "Límite de intentos de vinculación superado",
            ErrorCategory.SECURITY,
            Severity.LOW,
            429,
            false);

    public static final ErrorDefinition GOOGLE_PLAY_SERVICES_REQUIRED =
        new ErrorDefinition(
            "DEV-004",
            "Device not supported",
            "El dispositivo no tiene Google Play Services",
            ErrorCategory.BUSINESS,
            Severity.LOW,
            422,
            false);
  }

  /** Destinos (DST). */
  public static final class Destination {

    private Destination() {}

    public static final ErrorDefinition NOT_FOUND =
        new ErrorDefinition(
            "DST-001",
            "Destination not found",
            "Destino no encontrado",
            ErrorCategory.RESOURCE,
            Severity.LOW,
            404,
            false);

    public static final ErrorDefinition ACTIVE_LIMIT_REACHED =
        new ErrorDefinition(
            "DST-002",
            "Active destination limit reached",
            "El menor ya tiene el máximo de destinos activos",
            ErrorCategory.BUSINESS,
            Severity.MEDIUM,
            422,
            false);

    public static final ErrorDefinition EXPECTED_ARRIVAL_OUTSIDE_WINDOW =
        new ErrorDefinition(
            "DST-003",
            "Expected arrival time is outside the watch window",
            "La hora esperada no está dentro de la ventana de vigilancia",
            ErrorCategory.BUSINESS,
            Severity.LOW,
            422,
            false);
  }

  /** Sesiones de vigilancia (SES). */
  public static final class Session {

    private Session() {}

    public static final ErrorDefinition NOT_FOUND =
        new ErrorDefinition(
            "SES-001",
            "Watch session not found",
            "Sesión de vigilancia no encontrada",
            ErrorCategory.RESOURCE,
            Severity.LOW,
            404,
            false);

    public static final ErrorDefinition TRANSITION_NOT_ALLOWED =
        new ErrorDefinition(
            "SES-002",
            "Watch session transition not allowed",
            "Transición de estado no permitida para la sesión",
            ErrorCategory.BUSINESS,
            Severity.MEDIUM,
            409,
            false);
  }

  /** Ubicación (LOC). */
  public static final class Location {

    private Location() {}

    public static final ErrorDefinition REQUEST_NOT_FOUND =
        new ErrorDefinition(
            "LOC-001",
            "Location request not found",
            "Solicitud de ubicación no encontrada",
            ErrorCategory.RESOURCE,
            Severity.LOW,
            404,
            false);

    public static final ErrorDefinition INSUFFICIENT_ACCURACY =
        new ErrorDefinition(
            "LOC-002",
            "Location accuracy is insufficient",
            "La precisión de la lectura supera el máximo aceptado",
            ErrorCategory.BUSINESS,
            Severity.LOW,
            422,
            false);
  }

  /** Búsqueda de direcciones (GEO). */
  public static final class Geocoding {

    private Geocoding() {}

    public static final ErrorDefinition UNAVAILABLE =
        new ErrorDefinition(
            "GEO-001",
            "Address search unavailable",
            "El geocodificador no responde",
            ErrorCategory.INTEGRATION,
            Severity.HIGH,
            503,
            true);
  }

  /** Notificaciones (NTF). */
  public static final class Notification {

    private Notification() {}

    public static final ErrorDefinition INVALID_PUSH_TOKEN =
        new ErrorDefinition(
            "NTF-001",
            "Invalid push token",
            "El proveedor de push rechazó el token",
            ErrorCategory.INTEGRATION,
            Severity.LOW,
            422,
            false);

    public static final ErrorDefinition NOT_FOUND =
        new ErrorDefinition(
            "NTF-002",
            "Notification not found",
            "Notificación inexistente o de otro tutor",
            ErrorCategory.RESOURCE,
            Severity.LOW,
            404,
            false);
  }

  /** Privacidad (PRV). */
  public static final class Privacy {

    private Privacy() {}

    public static final ErrorDefinition CONSENT_REQUIRED =
        new ErrorDefinition(
            "PRV-001",
            "Consent required",
            "Falta el consentimiento de la versión vigente del aviso de privacidad",
            ErrorCategory.SECURITY,
            Severity.LOW,
            403,
            false);
  }

  /** Infraestructura (INF). */
  public static final class Infrastructure {

    private Infrastructure() {}

    public static final ErrorDefinition DATABASE_UNAVAILABLE =
        new ErrorDefinition(
            "INF-001",
            "Service temporarily unavailable",
            "Base de datos no disponible",
            ErrorCategory.INFRASTRUCTURE,
            Severity.CRITICAL,
            503,
            true);
  }

  /** Integración con servicios externos (INT). */
  public static final class Integration {

    private Integration() {}

    public static final ErrorDefinition PUSH_PROVIDER_UNAVAILABLE =
        new ErrorDefinition(
            "INT-001",
            "Notification service unavailable",
            "El proveedor de push no responde",
            ErrorCategory.INTEGRATION,
            Severity.HIGH,
            503,
            true);
  }

  /** Sin clasificar (UNX): un error recurrente aquí debe catalogarse. */
  public static final class Unexpected {

    private Unexpected() {}

    public static final ErrorDefinition UNCLASSIFIED =
        new ErrorDefinition(
            "UNX-001",
            "Unexpected error",
            "Error no clasificado",
            ErrorCategory.UNEXPECTED,
            Severity.HIGH,
            500,
            false);
  }
}
