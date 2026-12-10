package mx.saferoute.application.port;

/** Tokens opacos aleatorios y su hash; en la base solo se guarda el hash. */
public interface OpaqueTokenGenerator {

  String generate();

  String hash(String rawToken);
}
