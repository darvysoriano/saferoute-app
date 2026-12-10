package mx.saferoute.app.feature.children.data;

import java.io.IOException;
import java.util.List;
import mx.saferoute.app.core.network.ApiCalls;
import mx.saferoute.app.feature.children.data.ChildrenDtos.ChildDto;
import mx.saferoute.app.feature.children.data.ChildrenDtos.ChildRequest;
import mx.saferoute.app.feature.children.data.ChildrenDtos.PairingCodeDto;
import org.jspecify.annotations.Nullable;

/** Fuente remota de los menores. */
public interface ChildrenRemote {

  List<ChildDto> children(String familyGroupId) throws IOException;

  ChildDto create(String familyGroupId, String displayName, @Nullable Integer birthYear)
      throws IOException;

  ChildDto update(String childId, String displayName, @Nullable Integer birthYear)
      throws IOException;

  void delete(String childId) throws IOException;

  PairingCodeDto pairingCode(String childId) throws IOException;

  void unpair(String childId) throws IOException;

  static ChildrenRemote of(ChildrenApi api) {
    return new ChildrenRemote() {
      @Override
      public List<ChildDto> children(String familyGroupId) throws IOException {
        return ApiCalls.execute(api.children(familyGroupId));
      }

      @Override
      public ChildDto create(String familyGroupId, String displayName, @Nullable Integer birthYear)
          throws IOException {
        return ApiCalls.execute(api.create(familyGroupId, request(displayName, birthYear)));
      }

      @Override
      public ChildDto update(String childId, String displayName, @Nullable Integer birthYear)
          throws IOException {
        ChildRequest request = request(displayName, birthYear);
        request.clearBirthYear = birthYear == null;
        return ApiCalls.execute(api.update(childId, request));
      }

      @Override
      public void delete(String childId) throws IOException {
        ApiCalls.executeEmpty(api.delete(childId));
      }

      @Override
      public PairingCodeDto pairingCode(String childId) throws IOException {
        return ApiCalls.execute(api.pairingCode(childId));
      }

      @Override
      public void unpair(String childId) throws IOException {
        ApiCalls.executeEmpty(api.unpair(childId));
      }

      private ChildRequest request(String displayName, @Nullable Integer birthYear) {
        ChildRequest request = new ChildRequest();
        request.displayName = displayName;
        request.birthYear = birthYear;
        return request;
      }
    };
  }
}
