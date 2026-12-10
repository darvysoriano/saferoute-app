package mx.saferoute.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

/** Fila de la tabla external_login. */
@Entity
@Table(name = "external_login")
public class ExternalLoginEntity {

  @Id
  @Column(name = "external_login_id", nullable = false, updatable = false)
  private UUID externalLoginId;

  @Column(name = "guardian_id", nullable = false, updatable = false)
  private UUID guardianId;

  @Column(name = "provider", nullable = false, updatable = false)
  private String provider;

  @Column(name = "subject", nullable = false, updatable = false)
  private String subject;

  public UUID getExternalLoginId() {
    return externalLoginId;
  }

  public void setExternalLoginId(UUID externalLoginId) {
    this.externalLoginId = externalLoginId;
  }

  public UUID getGuardianId() {
    return guardianId;
  }

  public void setGuardianId(UUID guardianId) {
    this.guardianId = guardianId;
  }

  public String getProvider() {
    return provider;
  }

  public void setProvider(String provider) {
    this.provider = provider;
  }

  public String getSubject() {
    return subject;
  }

  public void setSubject(String subject) {
    this.subject = subject;
  }
}
