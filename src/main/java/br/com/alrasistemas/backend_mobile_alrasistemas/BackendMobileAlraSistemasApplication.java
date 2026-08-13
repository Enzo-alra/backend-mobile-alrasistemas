package br.com.alrasistemas.backend_mobile_alrasistemas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class BackendMobileAlraSistemasApplication {

    public static void main(String[] args) {
        SpringApplication.run(BackendMobileAlraSistemasApplication.class, args);
    }
}
