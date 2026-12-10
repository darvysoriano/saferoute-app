package mx.saferoute.domain.model.family;

/** Rol de un tutor dentro del grupo. */
public enum MembershipRole {
  /** Tutor principal: invita, revoca, transfiere el rol, exporta y elimina el grupo. */
  OWNER,
  /** Tutor secundario: recibe avisos y consulta información. */
  MEMBER
}
