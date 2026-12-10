package mx.saferoute.infrastructure.config;

import java.time.Clock;
import mx.saferoute.application.port.DestinationRepository;
import mx.saferoute.application.port.FamilyGroupRepository;
import mx.saferoute.application.port.GuardianRepository;
import mx.saferoute.application.port.NotificationPreferenceRepository;
import mx.saferoute.application.port.PrivacyNoticeCatalog;
import mx.saferoute.application.port.UnitOfWork;
import mx.saferoute.application.service.PreferenceService;
import mx.saferoute.application.service.ProfileService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Perfil, aviso de privacidad y consentimientos (RF-060, RF-061) y preferencias (RF-053). El
 * catálogo del aviso es el mismo bean que {@code PrivacyNoticeRepository} (AccountConfiguration).
 */
@Configuration(proxyBeanMethods = false)
public class ProfileConfiguration {

  @Bean
  ProfileService profileService(
      GuardianRepository guardians,
      PrivacyNoticeCatalog notices,
      UnitOfWork unitOfWork,
      Clock clock) {
    return new ProfileService(guardians, notices, unitOfWork, clock);
  }

  @Bean
  PreferenceService preferenceService(
      NotificationPreferenceRepository preferences,
      DestinationRepository destinations,
      FamilyGroupRepository familyGroups,
      UnitOfWork unitOfWork) {
    return new PreferenceService(preferences, destinations, familyGroups, unitOfWork);
  }
}
