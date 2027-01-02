package com.dappunq;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.util.Arrays;

@SpringBootApplication
public class DappApplication {
    /* TODO:
    - Verificar que se actualicen las Valuation en cada recálculo, incluso las del usuario que aún no tiene tenencia (la regla si hay tenencia, entonces hay valuación sigue vigente, pero no es bidireccional).
        - ¿Holding debería conocer a Valuation?
        - Sacar usuarioId de requests cuyo endpoint está protegido por JWT, ya que lo absorbe y es fuente más confiable.
        - Ver de poner un constraint que sea por cada user_id debe haber una única estrategia actual.
        - Evaluar hacer que se borre la Tenencia en la base de datos cuando llega a 0.
        - Hacer más front para los referidos: notificar que se obtiene un 5% de descuento, que el invitado al loguearse vea un aviso o al comprar, etcétera.
        - Evaluar eliminar el constructor de HoldingEntity que setea sus precios en cero.
        - Actualizar versión de: TailwindCSS, librerías del frontend, etcétera.
        - Ver como nombrar las constraints
     */
    static void main(String[] args) {
        boolean rotateCommand = Arrays.stream(args)
                .anyMatch(arg -> arg.startsWith("--app.command=rotate-scraping-api-key"));

        if (rotateCommand) {
            System.setProperty("spring.main.web-application-type", "none");
            System.setProperty("spring.main.banner-mode", "off");
            System.setProperty("logging.level.root", "OFF");
        }

        SpringApplication application = new SpringApplication(DappApplication.class);
        if (rotateCommand) {
            application.setWebApplicationType(WebApplicationType.NONE);
        }
        application.run(args);
    }
}
