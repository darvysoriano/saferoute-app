package mx.saferoute.app.feature.destinations.data;

import java.io.IOException;
import java.util.List;
import mx.saferoute.app.core.network.ApiCalls;
import mx.saferoute.app.feature.destinations.data.DestinationDtos.DestinationDto;
import mx.saferoute.app.feature.destinations.data.DestinationDtos.DestinationRequest;
import mx.saferoute.app.feature.destinations.data.DestinationDtos.StatusRequest;

/** Fuente remota de los destinos. */
public interface DestinationsRemote {

  List<DestinationDto> destinations(String familyGroupId) throws IOException;

  DestinationDto create(String familyGroupId, DestinationRequest request) throws IOException;

  DestinationDto update(String destinationId, DestinationRequest request) throws IOException;

  DestinationDto changeStatus(String destinationId, String status) throws IOException;

  void delete(String destinationId) throws IOException;

  static DestinationsRemote of(DestinationsApi api) {
    return new DestinationsRemote() {
      @Override
      public List<DestinationDto> destinations(String familyGroupId) throws IOException {
        return ApiCalls.execute(api.destinations(familyGroupId));
      }

      @Override
      public DestinationDto create(String familyGroupId, DestinationRequest request)
          throws IOException {
        return ApiCalls.execute(api.create(familyGroupId, request));
      }

      @Override
      public DestinationDto update(String destinationId, DestinationRequest request)
          throws IOException {
        return ApiCalls.execute(api.update(destinationId, request));
      }

      @Override
      public DestinationDto changeStatus(String destinationId, String status) throws IOException {
        StatusRequest request = new StatusRequest();
        request.status = status;
        return ApiCalls.execute(api.status(destinationId, request));
      }

      @Override
      public void delete(String destinationId) throws IOException {
        ApiCalls.executeEmpty(api.delete(destinationId));
      }
    };
  }
}
