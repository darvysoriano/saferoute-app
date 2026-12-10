package mx.saferoute.api.controller.dto;

import java.util.UUID;
import mx.saferoute.application.dto.ChildView;
import org.jspecify.annotations.Nullable;

public record ChildResponse(
    UUID childId,
    UUID familyGroupId,
    String displayName,
    @Nullable Integer birthYear,
    @Nullable String photoUrl) {

  public static ChildResponse from(ChildView view) {
    return new ChildResponse(
        view.childId().value(),
        view.familyGroupId().value(),
        view.displayName().value(),
        view.birthYear() == null ? null : view.birthYear().value(),
        view.photoUrl());
  }
}
