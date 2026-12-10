package mx.saferoute.app.feature.family.data;

import java.util.List;

/** Tutores de un grupo (RF-011, RF-012). */
public record GroupDetail(String familyGroupId, String name, String ownerGuardianId, List<Member> members) {

  public record Member(String guardianId, String displayName, String role) {}
}
