package mx.saferoute.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Fila de la tabla privacy_notice. */
@Entity
@Table(name = "privacy_notice")
public class PrivacyNoticeEntity {

  @Id
  @Column(name = "privacy_notice_id", nullable = false, updatable = false)
  private UUID privacyNoticeId;

  @Column(name = "version", nullable = false)
  private String version;

  @Column(name = "published_at", nullable = false)
  private Instant publishedAt;

  @Column(name = "url", nullable = false)
  private String url;

  @Column(name = "is_active", nullable = false)
  private boolean isActive;

  public UUID getPrivacyNoticeId() {
    return privacyNoticeId;
  }

  public void setPrivacyNoticeId(UUID privacyNoticeId) {
    this.privacyNoticeId = privacyNoticeId;
  }

  public String getVersion() {
    return version;
  }

  public void setVersion(String version) {
    this.version = version;
  }

  public Instant getPublishedAt() {
    return publishedAt;
  }

  public void setPublishedAt(Instant publishedAt) {
    this.publishedAt = publishedAt;
  }

  public String getUrl() {
    return url;
  }

  public void setUrl(String url) {
    this.url = url;
  }

  public boolean isActive() {
    return isActive;
  }

  public void setIsActive(boolean isActive) {
    this.isActive = isActive;
  }
}
