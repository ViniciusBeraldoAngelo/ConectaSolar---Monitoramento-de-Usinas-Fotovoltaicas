package br.com.conectasolar.api.simulacao;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Restaura a conta de demonstração todo dia às 4h. Num servidor que dorme quando
 * ninguém usa, a restauração que roda ao subir a API (DadosDemonstracao) cobre o resto.
 */
@Component
@ConditionalOnProperty(prefix = "app.demo", name = "ativa", havingValue = "true")
public class RestauracaoDemonstracaoJob {

    private final DadosDemonstracao dados;

    public RestauracaoDemonstracaoJob(DadosDemonstracao dados) {
        this.dados = dados;
    }

    @Scheduled(cron = "0 0 4 * * *", zone = "${app.fuso}")
    public void restaurarTodoDia() {
        dados.restaurarDados();
    }
}
