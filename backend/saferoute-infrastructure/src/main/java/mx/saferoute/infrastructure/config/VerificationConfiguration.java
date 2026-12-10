package mx.saferoute.infrastructure.config;

import com.github.kagkarlsson.scheduler.SchedulerClient;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import javax.sql.DataSource;
import mx.saferoute.application.port.ChildLock;
import mx.saferoute.application.port.DestinationRepository;
import mx.saferoute.application.port.DeviceEventStore;
import mx.saferoute.application.port.DeviceRepository;
import mx.saferoute.application.port.LocationRequestStore;
import mx.saferoute.application.port.LocationSampleStore;
import mx.saferoute.application.port.PushSender;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.port.VerificationTaskScheduler;
import mx.saferoute.application.port.WatchSessionRepository;
import mx.saferoute.application.service.SafetyEventService;
import mx.saferoute.application.service.VerificationService;
import mx.saferoute.domain.model.session.VigilanceSettings;
import mx.saferoute.infrastructure.persistence.repository.JpaLocationRequestStore;
import mx.saferoute.infrastructure.persistence.repository.JpaLocationSampleStore;
import mx.saferoute.infrastructure.scheduling.DbSchedulerVerificationTaskScheduler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.TransactionAwareDataSourceProxy;

/** Ciclo de verificación cada 20 minutos (RF-044, SDD §9). */
@Configuration(proxyBeanMethods = false)
public class VerificationConfiguration {

  @Bean
  LocationRequestStore locationRequestStore(EntityManager entityManager) {
    return new JpaLocationRequestStore(entityManager);
  }

  @Bean
  LocationSampleStore locationSampleStore(EntityManager entityManager) {
    return new JpaLocationSampleStore(entityManager);
  }

  /** Se une a la transacción en curso, como el resto de las tareas de sesión. */
  @Bean
  VerificationTaskScheduler verificationTaskScheduler(DataSource dataSource) {
    return new DbSchedulerVerificationTaskScheduler(
        SchedulerClient.Builder.create(new TransactionAwareDataSourceProxy(dataSource)).build());
  }

  @Bean
  VerificationService verificationService(
      DeviceRepository devices,
      DestinationRepository destinations,
      WatchSessionRepository sessions,
      DeviceEventStore deviceEvents,
      LocationRequestStore locationRequests,
      LocationSampleStore locationSamples,
      VerificationTaskScheduler tasks,
      PushSender pushSender,
      SafetyEventService safetyEvents,
      ChildLock childLock,
      UnitOfWork unitOfWork,
      Clock clock,
      VigilanceSettings settings) {
    return new VerificationService(
        devices,
        destinations,
        sessions,
        deviceEvents,
        locationRequests,
        locationSamples,
        tasks,
        pushSender,
        safetyEvents,
        childLock,
        unitOfWork,
        clock,
        settings);
  }
}
