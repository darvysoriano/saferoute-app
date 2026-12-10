package mx.saferoute.infrastructure.config;

import com.github.kagkarlsson.scheduler.SchedulerClient;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import javax.sql.DataSource;
import mx.saferoute.application.port.ChildLock;
import mx.saferoute.application.port.ChildRepository;
import mx.saferoute.application.port.DataErasureScheduler;
import mx.saferoute.application.port.DestinationRepository;
import mx.saferoute.application.port.DeviceEventStore;
import mx.saferoute.application.port.DeviceRepository;
import mx.saferoute.application.port.DomainEventPublisher;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GeofenceSyncStore;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.port.OpaqueTokenGenerator;
import mx.saferoute.application.port.PairingAttemptLimiter;
import mx.saferoute.application.port.PairingCodeGenerator;
import mx.saferoute.application.port.PrivacyNoticeRepository;
import mx.saferoute.application.port.QrCodeRenderer;
import mx.saferoute.application.port.RefreshTokenStore;
import mx.saferoute.application.port.SafetyEventRepository;
import mx.saferoute.application.port.SessionTaskScheduler;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.port.WatchSessionRepository;
import mx.saferoute.application.service.ChildService;
import mx.saferoute.application.service.ChildSettings;
import mx.saferoute.application.service.DestinationService;
import mx.saferoute.application.service.DeviceService;
import mx.saferoute.application.service.FamilyService;
import mx.saferoute.application.service.NotificationService;
import mx.saferoute.application.service.SafetyEventService;
import mx.saferoute.application.service.WatchSessionService;
import mx.saferoute.domain.model.session.VigilanceSettings;
import mx.saferoute.infrastructure.identity.CaffeinePairingAttemptLimiter;
import mx.saferoute.infrastructure.identity.JwtTokenService;
import mx.saferoute.infrastructure.identity.SecurePairingCodeGenerator;
import mx.saferoute.infrastructure.identity.ZxingQrCodeRenderer;
import mx.saferoute.infrastructure.persistence.repository.JpaChildRepository;
import mx.saferoute.infrastructure.persistence.repository.JpaDestinationRepository;
import mx.saferoute.infrastructure.persistence.repository.JpaDeviceEventStore;
import mx.saferoute.infrastructure.persistence.repository.JpaDeviceRepository;
import mx.saferoute.infrastructure.persistence.repository.JpaGeofenceSyncStore;
import mx.saferoute.infrastructure.persistence.repository.JpaSafetyEventRepository;
import mx.saferoute.infrastructure.persistence.repository.JpaWatchSessionRepository;
import mx.saferoute.infrastructure.persistence.repository.PostgresChildLock;
import mx.saferoute.infrastructure.scheduling.DbSchedulerDataErasureScheduler;
import mx.saferoute.infrastructure.scheduling.DbSchedulerSessionTaskScheduler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.TransactionAwareDataSourceProxy;

/**
 * Adaptadores y casos de uso del grupo familiar, los menores y su dispositivo (RF-011 a RF-019).
 */
@Configuration(proxyBeanMethods = false)
public class FamilyConfiguration {

  @Bean
  ChildRepository childRepository(EntityManager entityManager) {
    return new JpaChildRepository(entityManager);
  }

  @Bean
  DeviceRepository deviceRepository(EntityManager entityManager) {
    return new JpaDeviceRepository(entityManager);
  }

  @Bean
  DestinationRepository destinationRepository(EntityManager entityManager) {
    return new JpaDestinationRepository(entityManager);
  }

  @Bean
  GeofenceSyncStore geofenceSyncStore(EntityManager entityManager) {
    return new JpaGeofenceSyncStore(entityManager);
  }

  @Bean
  VigilanceSettings vigilanceSettings() {
    return VigilanceSettings.defaults();
  }

  @Bean
  WatchSessionRepository watchSessionRepository(EntityManager entityManager) {
    return new JpaWatchSessionRepository(entityManager);
  }

  @Bean
  SafetyEventRepository safetyEventRepository(EntityManager entityManager) {
    return new JpaSafetyEventRepository(entityManager);
  }

  @Bean
  DeviceEventStore deviceEventStore(EntityManager entityManager) {
    return new JpaDeviceEventStore(entityManager);
  }

  @Bean
  ChildLock childLock(EntityManager entityManager) {
    return new PostgresChildLock(entityManager);
  }

  /** Cliente propio de db-scheduler, como el de data-erasure: se une a la transacción en curso. */
  @Bean
  SessionTaskScheduler sessionTaskScheduler(DataSource dataSource) {
    return new DbSchedulerSessionTaskScheduler(
        SchedulerClient.Builder.create(new TransactionAwareDataSourceProxy(dataSource)).build());
  }

  @Bean
  WatchSessionService watchSessionService(
      DestinationRepository destinations,
      WatchSessionRepository sessions,
      SessionTaskScheduler tasks,
      ChildLock childLock,
      DomainEventPublisher eventPublisher,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new WatchSessionService(
        destinations, sessions, tasks, childLock, eventPublisher, unitOfWork, clock);
  }

  @Bean
  SafetyEventService safetyEventService(
      DeviceRepository devices,
      DestinationRepository destinations,
      WatchSessionRepository sessions,
      SafetyEventRepository safetyEvents,
      DeviceEventStore deviceEvents,
      ChildLock childLock,
      NotificationService notifications,
      DomainEventPublisher eventPublisher,
      UnitOfWork unitOfWork,
      Clock clock,
      VigilanceSettings settings) {
    return new SafetyEventService(
        devices,
        destinations,
        sessions,
        safetyEvents,
        deviceEvents,
        childLock,
        notifications,
        eventPublisher,
        unitOfWork,
        clock,
        settings);
  }

  @Bean
  ChildSettings childSettings(
      @Value("${saferoute.pairing.qr-content-base:saferoute://pair?code=}") String qrContentBase) {
    ChildSettings defaults = ChildSettings.defaults();
    return new ChildSettings(
        qrContentBase, defaults.maxPairingFailures(), defaults.pairingFailureWindow());
  }

  @Bean
  PairingCodeGenerator pairingCodeGenerator() {
    return new SecurePairingCodeGenerator();
  }

  @Bean
  QrCodeRenderer qrCodeRenderer() {
    return new ZxingQrCodeRenderer();
  }

  @Bean
  PairingAttemptLimiter pairingAttemptLimiter(ChildSettings settings) {
    return new CaffeinePairingAttemptLimiter(
        settings.maxPairingFailures(), settings.pairingFailureWindow());
  }

  /**
   * Cliente propio de db-scheduler, sin exponerlo como bean para no chocar con el Scheduler del
   * Worker. El proxy hace que la inserción en scheduled_tasks se una a la transacción en curso.
   */
  @Bean
  DataErasureScheduler dataErasureScheduler(DataSource dataSource) {
    SchedulerClient client =
        SchedulerClient.Builder.create(new TransactionAwareDataSourceProxy(dataSource)).build();
    return new DbSchedulerDataErasureScheduler(client);
  }

  @Bean
  FamilyService familyService(
      FamilyGroupRepository familyGroups,
      GuardianRepository guardians,
      ChildRepository children,
      OpaqueTokenGenerator opaqueTokens,
      DomainEventPublisher eventPublisher,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new FamilyService(
        familyGroups, guardians, children, opaqueTokens, eventPublisher, unitOfWork, clock);
  }

  @Bean
  ChildService childService(
      FamilyGroupRepository familyGroups,
      GuardianRepository guardians,
      ChildRepository children,
      DeviceRepository devices,
      PrivacyNoticeRepository privacyNotices,
      RefreshTokenStore refreshTokens,
      JwtTokenService tokenService,
      OpaqueTokenGenerator opaqueTokens,
      PairingCodeGenerator pairingCodes,
      QrCodeRenderer qrRenderer,
      PairingAttemptLimiter attemptLimiter,
      DataErasureScheduler erasureScheduler,
      GeofenceSyncStore syncStore,
      DomainEventPublisher eventPublisher,
      UnitOfWork unitOfWork,
      Clock clock,
      ChildSettings settings) {
    return new ChildService(
        familyGroups,
        guardians,
        children,
        devices,
        privacyNotices,
        refreshTokens,
        tokenService,
        opaqueTokens,
        pairingCodes,
        qrRenderer,
        attemptLimiter,
        erasureScheduler,
        syncStore,
        eventPublisher,
        unitOfWork,
        clock,
        settings);
  }

  @Bean
  DestinationService destinationService(
      FamilyGroupRepository familyGroups,
      ChildRepository children,
      DestinationRepository destinations,
      DeviceRepository devices,
      GeofenceSyncStore syncStore,
      WatchSessionService watchSessions,
      DomainEventPublisher eventPublisher,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new DestinationService(
        familyGroups,
        children,
        destinations,
        devices,
        syncStore,
        watchSessions,
        eventPublisher,
        unitOfWork,
        clock);
  }

  @Bean
  DeviceService deviceService(
      DeviceRepository devices,
      GeofenceSyncStore syncStore,
      SafetyEventService safetyEvents,
      DomainEventPublisher eventPublisher,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new DeviceService(devices, syncStore, safetyEvents, eventPublisher, unitOfWork, clock);
  }
}
