package mx.saferoute.app.feature.family.data;

/** Grupo del tutor (RF-013); {@code role}: owner o member. */
public record FamilyGroup(String familyGroupId, String name, String role, int memberCount) {

  public boolean isOwner() {
    return "owner".equals(role);
  }
}
