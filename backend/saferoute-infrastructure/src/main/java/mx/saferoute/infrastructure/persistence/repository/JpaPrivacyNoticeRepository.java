package mx.saferoute.infrastructure.persistence.repository;

import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.Optional;
import mx.saferoute.application.dto.PrivacyNoticeView;
import mx.saferoute.application.port.PrivacyNoticeCatalog;
import mx.saferoute.application.port.PrivacyNoticeRepository;
import mx.saferoute.infrastructure.persistence.entity.PrivacyNoticeEntity;

/** Versiones del aviso de privacidad sobre la tabla privacy_notice. */
public final class JpaPrivacyNoticeRepository
    implements PrivacyNoticeRepository, PrivacyNoticeCatalog {

  private final EntityManager entityManager;

  public JpaPrivacyNoticeRepository(EntityManager entityManager) {
    this.entityManager = entityManager;
  }

  @Override
  public Optional<String> findCurrentVersion(Instant now) {
    return entityManager
        .createQuery(
            "SELECT p.version FROM PrivacyNoticeEntity p WHERE p.isActive = true AND p.publishedAt <= :now"
                + " ORDER BY p.publishedAt DESC",
            String.class)
        .setParameter("now", now)
        .setMaxResults(1)
        .getResultList()
        .stream()
        .findFirst();
  }

  @Override
  public Optional<PrivacyNoticeView> findCurrent(Instant now) {
    return entityManager
        .createQuery(
            "SELECT p FROM PrivacyNoticeEntity p WHERE p.isActive = true AND p.publishedAt <= :now"
                + " ORDER BY p.publishedAt DESC",
            PrivacyNoticeEntity.class)
        .setParameter("now", now)
        .setMaxResults(1)
        .getResultList()
        .stream()
        .findFirst()
        .map(notice ->
            new PrivacyNoticeView(notice.getVersion(), notice.getPublishedAt(), notice.getUrl()));
  }
}
