package mx.saferoute.infrastructure.config;

import com.github.kagkarlsson.scheduler.SchedulerClient;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import jakarta.persistence.EntityManager;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import javax.sql.DataSource;
import mx.saferoute.application.port.ChildRepository;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.NotificationPreferenceRepository;
import mx.saferoute.application.port.NotificationRepository;
import mx.saferoute.application.port.NotificationTaskScheduler;
import mx.saferoute.application.port.PushSender;
import mx.saferoute.application.port.PushTokenRepository;
import mx.saferoute.application.port.SafetyEventRepository;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.service.NotificationService;
import mx.saferoute.infrastructure.persistence.repository.JpaNotificationPreferenceRepository;
import mx.saferoute.infrastructure.persistence.repository.JpaNotificationRepository;
import mx.saferoute.infrastructure.persistence.repository.JpaPushTokenRepository;
import mx.saferoute.infrastructure.push.CircuitBreakerPushSender;
import mx.saferoute.infrastructure.push.FcmPushSender;
import mx.saferoute.infrastructure.push.LogPushSender;
import mx.saferoute.infrastructure.scheduling.DbSchedulerNotificationTaskScheduler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.TransactionAwareDataSourceProxy;

/** Notificaciones a los tutores (SDD §10; RF-038 a RF-042). */
@Configuration(proxyBeanMethods = false)
public class NotificationConfiguration {

  private static final Logger LOG = LoggerFactory.getLogger(NotificationConfiguration.class);
  private static final String FIREBASE_APP_NAME = "saferoute";

  @Bean
  NotificationRepository notificationRepository(EntityManager entityManager) {
    return new JpaNotificationRepository(entityManager);
  }

  @Bean
  NotificationPreferenceRepository notificationPreferenceRepository(EntityManager entityManager) {
    return new JpaNotificationPreferenceRepository(entityManager);
  }

  @Bean
  PushTokenRepository pushTokenRepository(EntityManager entityManager) {
    return new JpaPushTokenRepository(entityManager);
  }

  @Bean
  NotificationTaskScheduler notificationTaskScheduler(DataSource dataSource, Clock clock) {
    return new DbSchedulerNotificationTaskScheduler(
        SchedulerClient.Builder.create(new TransactionAwareDataSourceProxy(dataSource)).build(),
        clock);
  }

  /**
   * saferoute.push.provider elige el envío (SDD §10.6): {@code fcm} exige la cuenta de servicio de
   * Firebase y falla al arrancar sin ella, para no perder avisos en silencio; {@code log} solo
   * registra el tipo de aviso.
   */
  @Bean
  PushSender pushSender(
      @Value("${saferoute.push.provider:log}") String provider,
      @Value("${saferoute.push.firebase-credentials-path:}") String credentialsPath)
      throws IOException {
    if (!"fcm".equals(provider)) {
      LOG.warn("saferoute.push.provider={}: los avisos solo se registran en el log", provider);
      return new LogPushSender();
    }
    if (credentialsPath.isBlank()) {
      throw new IllegalStateException(
          "saferoute.push.provider=fcm requiere saferoute.push.firebase-credentials-path");
    }
    try (InputStream credentials = Files.newInputStream(Path.of(credentialsPath))) {
      FirebaseOptions options =
          FirebaseOptions.builder()
              .setCredentials(GoogleCredentials.fromStream(credentials))
              .build();
      FirebaseApp app =
          FirebaseApp.getApps().stream()
              .filter(existing -> existing.getName().equals(FIREBASE_APP_NAME))
              .findFirst()
              .orElseGet(() -> FirebaseApp.initializeApp(options, FIREBASE_APP_NAME));
      // 5 errores transitorios seguidos abren el circuito 60 s (ver CircuitBreakerPushSender).
      return new CircuitBreakerPushSender(
          FcmPushSender.using(FirebaseMessaging.getInstance(app)),
          5,
          java.time.Duration.ofSeconds(60),
          java.time.Clock.systemUTC());
    }
  }

  @Bean
  NotificationService notificationService(
      SafetyEventRepository safetyEvents,
      ChildRepository children,
      FamilyGroupRepository familyGroups,
      NotificationRepository notifications,
      NotificationPreferenceRepository preferences,
      PushTokenRepository pushTokens,
      PushSender pushSender,
      NotificationTaskScheduler tasks,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new NotificationService(
        safetyEvents,
        children,
        familyGroups,
        notifications,
        preferences,
        pushTokens,
        pushSender,
        tasks,
        unitOfWork,
        clock);
  }
}
