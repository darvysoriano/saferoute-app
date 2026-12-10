package mx.saferoute.app.feature.family.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.util.List;
import mx.saferoute.app.core.data.LoadError;
import mx.saferoute.app.testing.FakeBackend;
import org.junit.Test;

/** Grupos, tutores, invitación y revocación (RF-011 a RF-013). */
public class FamilyRepositoryTest {

  private final FakeBackend backend = new FakeBackend();
  private final FamilyRepository repository = new FamilyRepository(backend.family);

  @Test
  public void grupos_detalleInvitacionYRevocacion() {
    FamilyDtos.GroupSummaryDto noId = new FamilyDtos.GroupSummaryDto();
    FamilyDtos.GroupSummaryDto sparse = new FamilyDtos.GroupSummaryDto();
    sparse.familyGroupId = "fg-2";
    backend.groups.add(noId);
    backend.groups.add(sparse);

    List<FamilyGroup> groups = repository.groups().value();
    assertEquals(2, groups.size());
    assertTrue(groups.get(0).isOwner());
    assertFalse(groups.get(1).isOwner());
    assertEquals("", groups.get(1).name());

    GroupDetail detail = repository.group(FakeBackend.GROUP).value();
    assertEquals(2, detail.members().size());
    assertEquals(FakeBackend.GUARDIAN, detail.ownerGuardianId());
    assertEquals("saferoute://invitations/accept?token=abc", repository.invite(FakeBackend.GROUP).value());
    assertTrue(repository.revoke(FakeBackend.GROUP, "g-jorge").value());
    assertTrue(backend.calls.contains("revoke:g-jorge"));
  }

  @Test
  public void errores_seDevuelvenComoOutcome() {
    backend.failure = FakeBackend.http(403, "FAM-003");
    assertEquals("FAM-003", repository.revoke(FakeBackend.GROUP, "g").problemCode());
    assertEquals(LoadError.FORBIDDEN, repository.groups().error());
    assertFalse(repository.group("x").isSuccess());
    backend.failure = new IOException("sin red");
    assertEquals(LoadError.OFFLINE, repository.invite("x").error());
  }

  @Test
  public void respuestasIncompletas_sonErrorDeServidor() {
    FamilyRepository broken =
        new FamilyRepository(
            new FamilyRemote() {
              @Override
              public FamilyDtos.GroupDetailDto rename(String familyGroupId, String name) {
                return new FamilyDtos.GroupDetailDto();
              }

              @Override
              public FamilyDtos.GroupSummaryDto accept(String token) {
                return new FamilyDtos.GroupSummaryDto();
              }

              @Override
              public List<FamilyDtos.GroupSummaryDto> groups() {
                return List.of();
              }

              @Override
              public FamilyDtos.GroupDetailDto group(String familyGroupId) {
                return new FamilyDtos.GroupDetailDto();
              }

              @Override
              public FamilyDtos.InvitationDto invite(String familyGroupId) {
                return new FamilyDtos.InvitationDto();
              }

              @Override
              public void revoke(String familyGroupId, String guardianId) {}
            });
    assertEquals(LoadError.SERVER, broken.group("x").error());
    assertEquals(LoadError.SERVER, broken.invite("x").error());
    FamilyDtos.GroupDetailDto noMembers = new FamilyDtos.GroupDetailDto();
    noMembers.familyGroupId = "fg";
    noMembers.ownerGuardianId = "g";
    FamilyDtos.MemberDto anonymous = new FamilyDtos.MemberDto();
    FamilyDtos.MemberDto sparse = new FamilyDtos.MemberDto();
    sparse.guardianId = "g2";
    noMembers.members = List.of(anonymous, sparse);
    FamilyRepository withSparse =
        new FamilyRepository(
            new FamilyRemote() {
              @Override
              public FamilyDtos.GroupDetailDto rename(String familyGroupId, String name) {
                return new FamilyDtos.GroupDetailDto();
              }

              @Override
              public FamilyDtos.GroupSummaryDto accept(String token) {
                return new FamilyDtos.GroupSummaryDto();
              }

              @Override
              public List<FamilyDtos.GroupSummaryDto> groups() {
                return List.of();
              }

              @Override
              public FamilyDtos.GroupDetailDto group(String familyGroupId) {
                return noMembers;
              }

              @Override
              public FamilyDtos.InvitationDto invite(String familyGroupId) {
                return new FamilyDtos.InvitationDto();
              }

              @Override
              public void revoke(String familyGroupId, String guardianId) {}
            });
    GroupDetail detail = withSparse.group("fg").value();
    assertEquals(1, detail.members().size());
    assertEquals("member", detail.members().get(0).role());
    assertEquals("", detail.name());
  }

  @Test
  public void renombrarYAceptarInvitacion() {
    assertEquals("Familia Soto", repository.rename(FakeBackend.GROUP, " Familia Soto ").value().name());
    assertTrue(backend.calls.contains("renameGroup:Familia Soto"));

    FamilyGroup joined = repository.accept(FakeBackend.INVITATION_TOKEN).value();
    assertEquals(FakeBackend.INVITED_GROUP, joined.familyGroupId());
    assertFalse(joined.isOwner());
    assertEquals("FAM-002", repository.accept("usada").problemCode());
    backend.failure = new IOException("sin red");
    assertEquals(LoadError.OFFLINE, repository.rename(FakeBackend.GROUP, "x").error());
  }

  @Test
  public void mapeo_descartaDetalleSinIdentificadores() {
    FamilyDtos.GroupDetailDto empty = new FamilyDtos.GroupDetailDto();
    assertEquals(null, FamilyMapper.detail(empty));
    FamilyDtos.GroupDetailDto partial = new FamilyDtos.GroupDetailDto();
    partial.familyGroupId = "fg";
    partial.ownerGuardianId = "g";
    FamilyDtos.MemberDto anonymous = new FamilyDtos.MemberDto();
    FamilyDtos.MemberDto bare = new FamilyDtos.MemberDto();
    bare.guardianId = "g";
    partial.members = List.of(anonymous, bare);
    GroupDetail detail = FamilyMapper.detail(partial);
    assertEquals(1, detail.members().size());
    assertEquals("member", detail.members().get(0).role());
    assertEquals("", detail.name());
  }
}
