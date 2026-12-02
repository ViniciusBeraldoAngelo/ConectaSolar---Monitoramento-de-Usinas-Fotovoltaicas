package br.com.conectasolar.api.config;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configurações próprias da aplicação (prefixo "app" no application.yml).
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String fuso,
        String urlFrontend,
        Jwt jwt,
        Cors cors,
        Geracao geracao,
        Simulacao simulacao,
        Instaladora instaladoraSimulada,
        Demo demo) {

    public record Jwt(String segredo, long validadeHoras) {
    }

    public record Cors(List<String> origens) {
    }

    public record Geracao(BigDecimal co2KgPorKwh) {
    }

    public record Simulacao(boolean ativa, int diasHistorico) {
    }

    public record Instaladora(boolean ativa, int atrasoSegundos) {
    }

    public record Demo(boolean ativa, String email, String senha) {
    }

    public ZoneId zona() {
        return ZoneId.of(fuso);
    }
}
