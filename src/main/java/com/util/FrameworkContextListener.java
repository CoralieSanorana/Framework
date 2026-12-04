package main.com.util;

import main.com.model.*;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

import javax.servlet.ServletContext;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import java.util.HashMap;
import java.util.Map;

public class FrameworkContextListener implements ServletContextListener {

    public static final String MAPPING_MAP_ATTRIBUTE = "framework.urlMappingMap";
    public static final String SPRING_CONTEXT_ATTRIBUTE = "framework.springContext";

    private ConfigurableApplicationContext springContext;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext context = event.getServletContext();

        // 1. Demarrage du contexte Spring Boot sans serveur web embarque
        springContext = new SpringApplicationBuilder(SpringBootAppConfig.class)
                .web(WebApplicationType.NONE)
                .run();

        context.setAttribute(SPRING_CONTEXT_ATTRIBUTE, springContext);
        SpringContextHolder.init(context);

        // 2. Chargement des mappings du framework MVC existant
        String packageToScan = context.getInitParameter("package_controllers");
        Map<VerbUrl, Mapping> mappings = new HashMap<>();
        MappingInitializer initializer = new MappingInitializer();

        try {
            initializer.initializeMappings(packageToScan, mappings);
            context.setAttribute(MAPPING_MAP_ATTRIBUTE, mappings);
            System.out.println("[framework] Spring Boot et mappings charges au demarrage.");
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors du chargement au demarrage", e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (springContext != null && springContext.isActive()) {
            springContext.close();
        }
        SpringContextHolder.destroy();
        event.getServletContext().removeAttribute(SPRING_CONTEXT_ATTRIBUTE);
        event.getServletContext().removeAttribute(MAPPING_MAP_ATTRIBUTE);
        System.out.println("[framework] Ressources liberees a l'arret de l'application.");
    }
}