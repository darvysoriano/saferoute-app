package mx.saferoute.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Punto de entrada del API: REST /api/v1 y WebSocket /ws/v1. */
@SpringBootApplication(scanBasePackages = "mx.saferoute")
public class SafeRouteApiApplication {

  public static void main(String[] args) {
    SpringApplication.run(SafeRouteApiApplication.class, args);
  }
}
