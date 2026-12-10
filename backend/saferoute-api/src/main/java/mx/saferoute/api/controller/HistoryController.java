package mx.saferoute.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import mx.saferoute.api.controller.dto.HistoryResponse;
import mx.saferoute.api.security.CurrentGuardian;
import mx.saferoute.application.dto.HistoryQuery;
import mx.saferoute.application.service.HistoryService;
import mx.saferoute.domain.error.Errors;
import mx.saferoute.domain.error.SemanticException;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.family.FamilyGroupId;
import org.jspecify.annotations.Nullable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Historial de eventos (RF-052, RF-051; SDD §7.7). */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "history", description = "Historial de eventos de los últimos 30 días (RF-052)")
public class HistoryController {

  private static final String DESCRIPTION =
      "Filtros opcionales: type (repetible), destinationId, from y to (ISO 8601, fin exclusivo)."
          + " sort=desc (por defecto, del más reciente al más antiguo) o asc. Paginación con"
          + " cursor y limit (1 a 100). Solo hay 30 días: un from anterior se recorta e"
          + " isRangeTruncated lo indica. Errores: VAL-001, FAM-001, FAM-004, CHD-001.";

  private final HistoryService historyService;

  public HistoryController(HistoryService historyService) {
    this.historyService = historyService;
  }

  @GetMapping("/family-groups/{familyGroupId}/events")
  @Operation(
      operationId = "listGroupEvents",
      summary = "List the family group's event history, optionally for one child",
      description = DESCRIPTION)
  public HistoryResponse groupHistory(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID familyGroupId,
      @RequestParam(required = false) @Nullable UUID childId,
      @RequestParam(required = false) @Nullable UUID destinationId,
      @Parameter(description = "ARRIVAL, LATE_ARRIVAL, DEPARTURE, RETURN, NO_ARRIVAL…")
          @RequestParam(name = "type", required = false)
          @Nullable List<String> types,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          @Nullable Instant from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          @Nullable Instant to,
      @RequestParam(defaultValue = "desc") String sort,
      @RequestParam(required = false) @Nullable String cursor,
      @RequestParam(defaultValue = "50") int limit) {
    return HistoryResponse.from(
        historyService
            .groupHistory(
                CurrentGuardian.of(jwt),
                new FamilyGroupId(familyGroupId),
                query(childId, destinationId, types, from, to, sort, cursor, limit))
            .orElseThrow());
  }

  @GetMapping("/children/{childId}/events")
  @Operation(
      operationId = "listChildEvents",
      summary = "List one child's event history",
      description = DESCRIPTION)
  public HistoryResponse childHistory(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID childId,
      @RequestParam(required = false) @Nullable UUID destinationId,
      @RequestParam(name = "type", required = false) @Nullable List<String> types,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          @Nullable Instant from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          @Nullable Instant to,
      @RequestParam(defaultValue = "desc") String sort,
      @RequestParam(required = false) @Nullable String cursor,
      @RequestParam(defaultValue = "50") int limit) {
    return HistoryResponse.from(
        historyService
            .childHistory(
                CurrentGuardian.of(jwt),
                new ChildId(childId),
                query(null, destinationId, types, from, to, sort, cursor, limit))
            .orElseThrow());
  }

  private static HistoryQuery query(
      @Nullable UUID childId,
      @Nullable UUID destinationId,
      @Nullable List<String> types,
      @Nullable Instant from,
      @Nullable Instant to,
      String sort,
      @Nullable String cursor,
      int limit) {
    if (!"desc".equalsIgnoreCase(sort) && !"asc".equalsIgnoreCase(sort)) {
      throw new SemanticException(
          Errors.Validation.INVALID_INPUT.withDescription("sort debe ser asc o desc"));
    }
    return new HistoryQuery(
        childId,
        destinationId,
        types == null ? Set.of() : Set.copyOf(types),
        from,
        to,
        "asc".equalsIgnoreCase(sort),
        cursor,
        limit);
  }
}
