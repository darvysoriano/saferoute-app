package mx.saferoute.app.feature.childmode.data;

import java.io.IOException;
import mx.saferoute.app.core.network.ApiCalls;
import mx.saferoute.app.feature.childmode.data.ChildModeDtos.HeartbeatRequest;
import mx.saferoute.app.feature.childmode.data.ChildModeDtos.HeartbeatResponse;
import mx.saferoute.app.feature.childmode.data.ChildModeDtos.LocationRequest;
import mx.saferoute.app.feature.childmode.data.ChildModeDtos.PairRequest;
import mx.saferoute.app.feature.childmode.data.ChildModeDtos.PairResponse;
import mx.saferoute.app.feature.childmode.data.ChildModeDtos.RefreshRequest;
import mx.saferoute.app.feature.childmode.data.ChildModeDtos.TokensDto;

/**
 * Fuente remota del modo menor. {@code pair} y {@code refresh} usan el cliente sin renovación; los
 * demás, el del dispositivo con su token.
 */
public interface ChildModeRemote {

  PairResponse pair(PairRequest request) throws IOException;

  TokensDto refresh(String refreshToken) throws IOException;

  HeartbeatResponse heartbeat(HeartbeatRequest request) throws IOException;

  void location(LocationRequest request) throws IOException;

  ChildModeDtos.GeofencesDto geofences() throws IOException;

  ChildModeDtos.EventsResponse events(ChildModeDtos.EventsRequest request) throws IOException;

  void pushToken(String token) throws IOException;

  static ChildModeRemote of(ChildModeApi plain, ChildModeApi device) {
    return new ChildModeRemote() {
      @Override
      public PairResponse pair(PairRequest request) throws IOException {
        return ApiCalls.execute(plain.pair(request));
      }

      @Override
      public TokensDto refresh(String refreshToken) throws IOException {
        RefreshRequest request = new RefreshRequest();
        request.refreshToken = refreshToken;
        return ApiCalls.execute(plain.refresh(request));
      }

      @Override
      public HeartbeatResponse heartbeat(HeartbeatRequest request) throws IOException {
        return ApiCalls.execute(device.heartbeat(request));
      }

      @Override
      public void location(LocationRequest request) throws IOException {
        ApiCalls.executeEmpty(device.location(request));
      }

      @Override
      public ChildModeDtos.GeofencesDto geofences() throws IOException {
        return ApiCalls.execute(device.geofences());
      }

      @Override
      public ChildModeDtos.EventsResponse events(ChildModeDtos.EventsRequest request)
          throws IOException {
        return ApiCalls.execute(device.events(request));
      }

      @Override
      public void pushToken(String token) throws IOException {
        ApiCalls.executeEmpty(device.pushToken(token));
      }
    };
  }
}
