package main.com.util;

import main.com.util.FrameworkContextListener;
import org.springframework.context.ApplicationContext;

import javax.servlet.ServletContext;

public class SpringContextHolder {

    private static volatile ServletContext servletContext;

    public static void init(ServletContext context) {
        servletContext = context;
    }

    public static void destroy() {
        servletContext = null;
    }

    public static <T> T getBean(Class<T> beanClass) {
        ServletContext ctxHolder = servletContext;
        if (ctxHolder == null) {
            throw new IllegalStateException("ServletContext non initialisé dans SpringContextHolder");
        }

        Object attr = ctxHolder.getAttribute(FrameworkContextListener.SPRING_CONTEXT_ATTRIBUTE);
        if (!(attr instanceof ApplicationContext)) {
            throw new IllegalStateException("ApplicationContext Spring introuvable dans ServletContext");
        }

        return ((ApplicationContext) attr).getBean(beanClass);
    }
}