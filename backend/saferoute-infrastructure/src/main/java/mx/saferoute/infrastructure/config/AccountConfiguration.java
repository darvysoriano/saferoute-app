package mx.saferoute.infrastructure.config;

import com.nimbusds.jose.jwk.ECKey;
import jakarta.persistence.EntityManager;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.ParseException;
import java.time.Clock;
import mx.saferoute.application.port.AccountMailer;
import mx.saferoute.application.port.AccountTokenStore;
import mx.saferoute.application.port.DomainEventPublisher;
import mx.saferoute.application.port.ExternalLoginRepository;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GoogleIdentityVerifier;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.port.OpaqueTokenGenerator;
import mx.saferoute.application.port.PasswordHasher;
import mx.saferoute.application.port.PrivacyNoticeRepository;
import mx.saferoute.application.port.RefreshTokenStore;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.service.AccountService;
import mx.saferoute.application.service.AccountSettings;
import mx.saferoute.infrastructure.event.SpringDomainEventPublisher;
import mx.saferoute.infrastructure.identity.Argon2PasswordHasher;
import mx.saferoute.infrastructure.identity.JwtTokenService;
import mx.saferoute.infrastructure.identity.NimbusGoogleIdentityVerifier;
import mx.saferoute.infrastructure.identity.Sha256OpaqueTokenGenerator;
import mx.saferoute.infrastructure.mail.DisabledAccountMailer;
import mx.saferoute.infrastructure.mail.SmtpAccountMailer;
import mx.saferoute.infrastructure.persistence.SpringUnitOfWork;
import mx.saferoute.infrastructure.persistence.repository.CachedPrivacyNotices;
import mx.saferoute.infrastructure.persistence.repository.JpaAccountTokenStore;
import mx.saferoute.infrastructure.persistence.repository.JpaExternalLoginRepository;
import mx.saferoute.infrastructure.persistence.repository.JpaFamilyGroupRepository;
import mx.saferoute.infrastructure.persistence.repository.JpaGuardianRepository;
import mx.saferoute.infrastructure.persistence.repository.JpaPrivacyNoticeRepository;
import mx.saferoute.infrastructure.persistence.repository.JpaRefreshTokenStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Composición del caso de uso de cuenta con sus adaptadores (SDD §4.2: registro por capa). */
@Configuration(proxyBeanMethods = false)
@EntityScan("mx.saferoute.infrastructure.persistence.entity")
@EnableConfigurationProperties({SafeRouteSecurityProperties.class, SafeRouteMailProperties.class})
public class AccountConfiguration {

  private static final Logger LOG = LoggerFactory.getLogger(AccountConfiguration.class);

  @Bean
  @ConditionalOnMissingBean
  Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  AccountSettings accountSettings() {
    return AccountSettings.defaults();
  }

  @Bean
  UnitOfWork unitOfWork(PlatformTransactionManager transactionManager) {
    return new SpringUnitOfWork(new TransactionTemplate(transactionManager));
  }

  @Bean
  DomainEventPublisher domainEventPublisher(ApplicationEventPublisher applicationEventPublisher) {
    return new SpringDomainEventPublisher(applicationEventPublisher);
  }

  @Bean
  GuardianRepository guardianRepository(EntityManager entityManager) {
    return new JpaGuardianRepository(entityManager);
  }

  @Bean
  FamilyGroupRepository familyGroupRepository(EntityManager entityManager) {
    return new JpaFamilyGroupRepository(entityManager);
  }

  @Bean
  ExternalLoginRepository externalLoginRepository(EntityManager entityManager) {
    return new JpaExternalLoginRepository(entityManager);
  }

  /** Aviso vigente con caché de 5 minutos; también es el PrivacyNoticeCatalog del perfil. */
  @Bean
  CachedPrivacyNotices privacyNoticeRepository(EntityManager entityManager, Clock clock) {
    return new CachedPrivacyNotices(
        new JpaPrivacyNoticeRepository(entityManager), java.time.Duration.ofMinutes(5), clock);
  }

  @Bean
  AccountTokenStore accountTokenStore(EntityManager entityManager) {
    return new JpaAccountTokenStore(entityManager);
  }

  @Bean
  RefreshTokenStore refreshTokenStore(EntityManager entityManager) {
    return new JpaRefreshTokenStore(entityManager);
  }

  @Bean
  PasswordHasher passwordHasher() {
    return new Argon2PasswordHasher();
  }

  @Bean
  OpaqueTokenGenerator opaqueTokenGenerator() {
    return new Sha256OpaqueTokenGenerator();
  }

  @Bean
  JwtTokenService jwtTokenService(
      SafeRouteSecurityProperties properties,
      AccountSettings settings,
      org.springframework.core.env.Environment environment)
      throws IOException, ParseException {
    String keyPath = properties.jwtSigningKeyPath();
    ECKey key;
    if (keyPath == null || keyPath.isBlank()) {
      // Una clave efímera invalida las sesiones en cada reinicio y difiere entre instancias.
      if (environment.matchesProfiles("prod | uat | qa")) {
        throw new IllegalStateException(
            "saferoute.security.jwt-signing-key-path es obligatorio fuera de dev (RNF-SEG-03)");
      }
      LOG.warn(
          "Sin saferoute.security.jwt-signing-key-path: se usa una clave de firma efímera; solo es"
              + " válido en dev");
      key = JwtTokenService.generateEphemeralKey();
    } else {
      key = ECKey.parse(Files.readString(Path.of(keyPath), StandardCharsets.UTF_8));
    }
    return new JwtTokenService(key, properties.jwtIssuer(), settings.accessTokenTtl());
  }

  @Bean
  GoogleIdentityVerifier googleIdentityVerifier(
      SafeRouteSecurityProperties properties, Clock clock) {
    NimbusGoogleIdentityVerifier verifier =
        NimbusGoogleIdentityVerifier.forGoogle(properties.googleClientId(), clock);
    if (!verifier.isConfigured()) {
      LOG.warn(
          "Sin saferoute.security.google-client-id: se rechaza todo inicio de sesión con Google");
    }
    return verifier;
  }

  @Bean
  AccountMailer accountMailer(
      ObjectProvider<JavaMailSender> mailSender, SafeRouteMailProperties properties) {
    JavaMailSender sender = mailSender.getIfAvailable();
    return sender == null ? new DisabledAccountMailer() : new SmtpAccountMailer(sender, properties);
  }

  @Bean
  AccountService accountService(
      GuardianRepository guardians,
      FamilyGroupRepository familyGroups,
      ExternalLoginRepository externalLogins,
      PrivacyNoticeRepository privacyNotices,
      AccountTokenStore accountTokens,
      RefreshTokenStore refreshTokens,
      PasswordHasher passwordHasher,
      OpaqueTokenGenerator opaqueTokens,
      JwtTokenService tokenService,
      GoogleIdentityVerifier googleVerifier,
      AccountMailer mailer,
      DomainEventPublisher eventPublisher,
      UnitOfWork unitOfWork,
      Clock clock,
      AccountSettings settings) {
    return new AccountService(
        guardians,
        familyGroups,
        externalLogins,
        privacyNotices,
        accountTokens,
        refreshTokens,
        passwordHasher,
        opaqueTokens,
        tokenService,
        googleVerifier,
        mailer,
        eventPublisher,
        unitOfWork,
        clock,
        settings);
  }
}
