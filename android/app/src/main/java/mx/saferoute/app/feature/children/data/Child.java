package mx.saferoute.app.feature.children.data;

import org.jspecify.annotations.Nullable;

/** Menor del grupo (RF-014); {@code isPaired} sale del último panel guardado. */
public record Child(String childId, String displayName, @Nullable Integer birthYear, boolean isPaired) {}
