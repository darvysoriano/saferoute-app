package mx.saferoute.worker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Punto de entrada del Worker: ejecuta las tareas de db-scheduler. */
@SpringBootApplication(scanBasePackages = "mx.saferoute")
public class SafeRouteWorkerApplication {

  public static void main(String[] args) {
    SpringApplication.run(SafeRouteWorkerApplication.class, args);
  }
}
