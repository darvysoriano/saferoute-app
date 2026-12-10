package mx.saferoute.application.port;

/** Códigos de vinculación de 6 dígitos con un generador criptográficamente seguro (RF-015). */
public interface PairingCodeGenerator {

  String generate();
}
