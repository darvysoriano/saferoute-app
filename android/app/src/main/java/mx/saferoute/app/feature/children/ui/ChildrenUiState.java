package mx.saferoute.app.feature.children.ui;

import java.util.List;
import mx.saferoute.app.feature.children.data.Child;
import mx.saferoute.app.feature.children.data.PairingCode;
import org.jspecify.annotations.Nullable;

/** Menores del grupo y, si se pidió, el código de vinculación a mostrar (RF-015). */
public record ChildrenUiState(
    boolean isLoading,
    List<Child> children,
    @Nullable Integer error,
    @Nullable PairingCode pairing,
    @Nullable String pairingChildName) {

  public static final ChildrenUiState INITIAL = new ChildrenUiState(false, List.of(), null, null, null);

  public ChildrenUiState loading() {
    return new ChildrenUiState(true, children, null, pairing, pairingChildName);
  }

  public ChildrenUiState withChildren(List<Child> value) {
    return new ChildrenUiState(false, List.copyOf(value), null, pairing, pairingChildName);
  }

  public ChildrenUiState failed(int message) {
    return new ChildrenUiState(false, children, message, pairing, pairingChildName);
  }

  public ChildrenUiState withPairing(@Nullable PairingCode code, @Nullable String childName) {
    return new ChildrenUiState(false, children, null, code, childName);
  }
}
