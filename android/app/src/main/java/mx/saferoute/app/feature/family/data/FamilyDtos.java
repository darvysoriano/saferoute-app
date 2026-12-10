package mx.saferoute.app.feature.family.data;

import java.util.List;
import org.jspecify.annotations.Nullable;

/** Cuerpos JSON de /family-groups e invitaciones (docs/api/openapi.yaml). */
public final class FamilyDtos {

  private FamilyDtos() {}

  public static final class GroupSummaryDto {
    public @Nullable String familyGroupId;
    public @Nullable String name;
    public @Nullable String role;
    public int memberCount;
  }

  public static final class GroupDetailDto {
    public @Nullable String familyGroupId;
    public @Nullable String name;
    public @Nullable String ownerGuardianId;
    public @Nullable List<MemberDto> members;
  }

  public static final class MemberDto {
    public @Nullable String guardianId;
    public @Nullable String displayName;
    public @Nullable String role;
  }

  public static final class RenameRequest {
    public String name = "";
  }

  public static final class InvitationRequest {
    public @Nullable String email;
  }

  public static final class InvitationDto {
    public @Nullable String inviteUrl;
    public @Nullable String expiresAt;
  }
}
