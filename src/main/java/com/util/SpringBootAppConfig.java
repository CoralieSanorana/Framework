package main.com.util;

import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication
@ComponentScan(basePackages = {"app", "main.com"})
@EntityScan(basePackages = {"app.model"})
@EnableJpaRepositories(basePackages = {"app.repository"})
public class SpringBootAppConfig {
}