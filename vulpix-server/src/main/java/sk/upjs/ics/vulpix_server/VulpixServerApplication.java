package sk.upjs.ics.vulpix_server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class VulpixServerApplication {

  public static void main(String[] args) {
    SpringApplication.run(VulpixServerApplication.class, args);
  }
}
