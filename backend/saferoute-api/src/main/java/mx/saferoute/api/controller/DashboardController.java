package mx.saferoute.api.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import mx.saferoute.api.controller.dto.DashboardResponse;
import mx.saferoute.api.controller.dto.StatisticsResponse;
import mx.saferoute.api.security.CurrentGuardian;
import mx.saferoute.application.service.DashboardService;
import mx.saferoute.domain.model.family.FamilyGroupId;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Panel del grupo y estadísticas (pantalla Inicio; RF-043, RF-055). */
@RestController
@RequestMapping("/api/v1/family-groups/{familyGroupId}")
@Tag(name = "dashboard", description = "Panel del grupo y estadísticas (RF-043, RF-055)")
public class DashboardController {

  private final DashboardService dashboardService;

  public DashboardController(DashboardService dashboardService) {
    this.dashboardService = dashboardService;
  }

  @GetMapping("/dashboard")
  @Operation(
      operationId = "getDashboard",
      summary = "Get each child's status and today's event counts",
      description =
          "timeZone: zona IANA del teléfono del tutor para definir \"hoy\" (UTC por defecto)."
              + " Errores: VAL-001, FAM-001, FAM-004.")
  public DashboardResponse dashboard(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID familyGroupId,
      @RequestParam(required = false) @Nullable String timeZone) {
    return DashboardResponse.from(
        dashboardService
            .dashboard(CurrentGuardian.of(jwt), new FamilyGroupId(familyGroupId), timeZone)
            .orElseThrow());
  }

  @GetMapping("/statistics")
  @Operation(
      operationId = "getStatistics",
      summary = "Get event counts per day, week or month for the last 30 days",
      description =
          "period: day (por defecto), week (semana ISO, lunes) o month. Todos los periodos"
              + " aparecen aunque no tengan eventos. Filtros opcionales childId y destinationId."
              + " Errores: VAL-001, FAM-001, FAM-004, CHD-001.")
  public StatisticsResponse statistics(
      @AuthenticationPrincipal Jwt jwt,
      @PathVariable UUID familyGroupId,
      @RequestParam(defaultValue = "day") String period,
      @RequestParam(required = false) @Nullable String timeZone,
      @RequestParam(required = false) @Nullable UUID childId,
      @RequestParam(required = false) @Nullable UUID destinationId) {
    return StatisticsResponse.from(
        dashboardService
            .statistics(
                CurrentGuardian.of(jwt),
                new FamilyGroupId(familyGroupId),
                period,
                timeZone,
                childId,
                destinationId)
            .orElseThrow());
  }
}
