package mx.saferoute.infrastructure.config;

import jakarta.persistence.EntityManager;
import java.time.Clock;
import mx.saferoute.application.port.ChildRepository;
import mx.saferoute.application.port.DeviceRepository;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.SafetyEventQueries;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.port.WatchSessionRepository;
import mx.saferoute.application.service.DashboardService;
import mx.saferoute.application.service.HistoryService;
import mx.saferoute.infrastructure.persistence.repository.JpaSafetyEventQueries;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Historial (RF-052) y panel del grupo (RF-043, RF-055). */
@Configuration(proxyBeanMethods = false)
public class HistoryConfiguration {

  @Bean
  SafetyEventQueries safetyEventQueries(EntityManager entityManager) {
    return new JpaSafetyEventQueries(entityManager);
  }

  @Bean
  HistoryService historyService(
      FamilyGroupRepository familyGroups,
      ChildRepository children,
      SafetyEventQueries queries,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new HistoryService(familyGroups, children, queries, unitOfWork, clock);
  }

  @Bean
  DashboardService dashboardService(
      FamilyGroupRepository familyGroups,
      ChildRepository children,
      DeviceRepository devices,
      WatchSessionRepository sessions,
      SafetyEventQueries queries,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new DashboardService(
        familyGroups, children, devices, sessions, queries, unitOfWork, clock);
  }
}
