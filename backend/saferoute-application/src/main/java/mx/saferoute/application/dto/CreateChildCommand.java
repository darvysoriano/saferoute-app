package mx.saferoute.application.dto;

import org.jspecify.annotations.Nullable;

/**
 * Alta de un menor (RF-014). Solo los datos mínimos del PRD: alias y año de nacimiento opcional.
 */
public record CreateChildCommand(String displayName, @Nullable Integer birthYear) {}
