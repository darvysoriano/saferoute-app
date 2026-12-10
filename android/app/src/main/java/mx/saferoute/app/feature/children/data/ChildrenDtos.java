package mx.saferoute.app.feature.children.data;

import org.jspecify.annotations.Nullable;

/** Cuerpos JSON de los menores y su vinculación (SDD §7.5). */
public final class ChildrenDtos {

  private ChildrenDtos() {}

  public static final class ChildDto {
    public @Nullable String childId;
    public @Nullable String displayName;
    public @Nullable Integer birthYear;
  }

  public static final class ChildRequest {
    public @Nullable String displayName;
    public @Nullable Integer birthYear;
    public @Nullable Boolean clearBirthYear;
  }

  public static final class PairingCodeDto {
    public @Nullable String pairingCode;
    public @Nullable String expiresAt;
    public @Nullable String qrImage;
  }
}
