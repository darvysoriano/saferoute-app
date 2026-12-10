package mx.saferoute.application.dto;

import mx.saferoute.domain.common.DisplayName;
import mx.saferoute.domain.model.child.BirthYear;
import mx.saferoute.domain.model.child.ChildId;
import mx.saferoute.domain.model.family.FamilyGroupId;
import org.jspecify.annotations.Nullable;

/** Perfil de un menor (RF-014). */
public record ChildView(
    ChildId childId,
    FamilyGroupId familyGroupId,
    DisplayName displayName,
    @Nullable BirthYear birthYear,
    @Nullable String photoUrl) {}
