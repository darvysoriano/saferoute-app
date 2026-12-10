package mx.saferoute.application.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import mx.saferoute.application.dto.PreferenceView;
import mx.saferoute.application.port.DestinationRepository;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.NotificationPreferenceRepository;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.domain.common.Result;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.model.destination.Destination;
import mx.saferoute.domain.model.destination.DestinationId;
import mx.saferoute.domain.model.event.SafetyEventType;
import mx.saferoute.domain.model.guardian.GuardianId;
import mx.saferoute.domain.model.notification.NotificationPreference;
import org.jspecify.annotations.Nullable;

/**
 * Preferencias de aviso del tutor (RF-053, RF-054; SDD §7.3). Sin preferencia guardada, cada tipo
 * está activo y es prioritario según {@code SafetyEventType.isPriorityByDefault} (SDD §10.4). Una
 * preferencia por destino solo se admite en destinos de un grupo del tutor.
 */
public final class PreferenceService {

  /** Tipos que generan aviso push y, por tanto, se pueden configurar. */
  public static final List<SafetyEventType> CONFIGURABLE_TYPES =
      java.util.Arrays.stream(SafetyEventType.values()).filter(SafetyEventType::isPushed).toList();

  private final NotificationPreferenceRepository preferences;
  private final DestinationRepository destinations;
  private final FamilyGroupRepository familyGroups;
  private final UnitOfWork unitOfWork;

  public PreferenceService(
      NotificationPreferenceRepository preferences,
      DestinationRepository destinations,
      FamilyGroupRepository familyGroups,
      UnitOfWork unitOfWork) {
    this.preferences = Objects.requireNonNull(preferences, "preferences");
    this.destinations = Objects.requireNonNull(destinations, "destinations");
    this.familyGroups = Objects.requireNonNull(familyGroups, "familyGroups");
    this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
  }

  /** Una preferencia global por tipo configurable más las guardadas por destino. */
  public List<PreferenceView> preferences(GuardianId guardianId) {
    return unitOfWork.inTransaction(() -> views(preferences.findByGuardian(guardianId)));
  }

  /** Guarda los cambios y devuelve las preferencias resultantes. */
  public Result<List<PreferenceView>> update(
      GuardianId guardianId, List<PreferenceChange> changes) {
    if (changes.isEmpty() || changes.size() > 200) {
      return invalid("Envía entre 1 y 200 preferencias");
    }
    Set<String> keys = new HashSet<>();
    for (PreferenceChange change : changes) {
      if (change.eventType() == null || !change.eventType().isPushed()) {
        return invalid("Tipo de aviso no configurable");
      }
      if (!keys.add(change.destinationId() + "|" + change.eventType())) {
        return invalid("Preferencia repetida para " + change.eventType());
      }
    }
    return unitOfWork.inTransaction(() -> {
      for (PreferenceChange change : changes) {
        if (change.destinationId() != null && !canConfigure(guardianId, change.destinationId())) {
          return Result.failure(Errors.Destination.NOT_FOUND);
        }
      }
      preferences.saveAll(
          changes.stream()
              .map(change ->
                  new NotificationPreference(
                      guardianId,
                      change.destinationId(),
                      change.eventType(),
                      change.isEnabled(),
                      change.isPriority()))
              .toList());
      return Result.success(views(preferences.findByGuardian(guardianId)));
    });
  }

  /** Cambio pedido por el tutor; {@code destinationId} nulo = global. */
  public record PreferenceChange(
      @Nullable DestinationId destinationId,
      @Nullable SafetyEventType eventType,
      boolean isEnabled,
      boolean isPriority) {}

  private boolean canConfigure(GuardianId guardianId, DestinationId destinationId) {
    Optional<Destination> destination = destinations.findById(destinationId);
    return destination.isPresent()
        && familyGroups
            .findById(destination.get().familyGroupId())
            .map(group -> group.isActiveMember(guardianId))
            .orElse(false);
  }

  private static List<PreferenceView> views(List<NotificationPreference> stored) {
    Map<SafetyEventType, NotificationPreference> global =
        stored.stream()
            .filter(NotificationPreference::isGlobal)
            .collect(Collectors.toMap(NotificationPreference::eventType, Function.identity()));
    List<PreferenceView> result = new ArrayList<>();
    for (SafetyEventType type : CONFIGURABLE_TYPES) {
      NotificationPreference saved = global.get(type);
      result.add(
          saved == null
              ? new PreferenceView(null, type, true, type.isPriorityByDefault(), true)
              : new PreferenceView(null, type, saved.isEnabled(), saved.isPriority(), false));
    }
    stored.stream()
        .filter(preference -> !preference.isGlobal())
        .sorted(
            java.util.Comparator.comparing(
                    (NotificationPreference p) -> p.destinationId().value().toString())
                .thenComparing(NotificationPreference::eventType))
        .forEach(preference ->
            result.add(
                new PreferenceView(
                    preference.destinationId(),
                    preference.eventType(),
                    preference.isEnabled(),
                    preference.isPriority(),
                    false)));
    return result;
  }

  private static <T> Result<T> invalid(String description) {
    return Result.failure(Errors.Validation.INVALID_INPUT.withDescription(description));
  }
}
