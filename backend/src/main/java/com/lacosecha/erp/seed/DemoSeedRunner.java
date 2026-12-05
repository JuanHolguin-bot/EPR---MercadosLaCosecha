package com.lacosecha.erp.seed;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

/**
 * Ejecuta el seed de demostración al arrancar la aplicación cuando
 * {@code app.seed.demo.enabled=true}. Si {@code app.seed.demo.exit-after-run}
 * es true, la aplicación termina al finalizar para poder usarse como script.
 */
@Configuration
@ConditionalOnProperty(prefix = "app.seed.demo", name = "enabled", havingValue = "true")
public class DemoSeedRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoSeedRunner.class);

    @Bean
    public ApplicationRunner ejecutarSeedDemo(DemoSeedService demoSeedService,
                                              DemoSeedProperties properties) {
        return args -> {
            try {
                String resumen = demoSeedService.ejecutar();
                log.info("SEED DEMO OK -> {}", resumen);
                log.info("SEED DEMO KPIs -> {}", demoSeedService.resumenKpis());
            } catch (RuntimeException ex) {
                log.error("SEED DEMO falló: {}", ex.getMessage(), ex);
                if (properties.isExitAfterRun()) {
                    System.exit(1);
                }
                throw ex;
            }
            if (properties.isExitAfterRun()) {
                System.exit(0);
            }
        };
    }
}
