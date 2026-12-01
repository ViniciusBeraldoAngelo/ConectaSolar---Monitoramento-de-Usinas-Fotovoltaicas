package br.com.conectasolar.api.simulacao;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Grava leituras em lote com JDBC.
 * O preenchimento inicial cria dezenas de milhares de linhas; com JPA e ids IDENTITY
 * o Hibernate faria um INSERT por vez, então aqui o lote é montado direto.
 */
@Component
public class LeituraWriter {

    private static final int TAMANHO_LOTE = 1000;
    private static final String SQL = """
            insert into leitura_geracao
                (inversor_id, momento, data_local, hora_local, energia_kwh, potencia_kw, irradiancia_wm2)
            values (?, ?, ?, ?, ?, ?, ?)""";

    private final JdbcTemplate jdbc;

    public LeituraWriter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record NovaLeitura(long inversorId, ZonedDateTime inicioLocal, ModeloSolar.Amostra amostra) {
    }

    public void gravar(List<NovaLeitura> leituras) {
        List<Object[]> lote = new ArrayList<>(TAMANHO_LOTE);
        for (NovaLeitura l : leituras) {
            lote.add(new Object[] {
                    l.inversorId(),
                    l.inicioLocal().toOffsetDateTime().withOffsetSameInstant(ZoneOffset.UTC),
                    l.inicioLocal().toLocalDate(),
                    l.inicioLocal().getHour(),
                    l.amostra().energiaKwh(),
                    l.amostra().potenciaKw(),
                    l.amostra().irradianciaWm2()
            });
            if (lote.size() == TAMANHO_LOTE) {
                jdbc.batchUpdate(SQL, lote);
                lote.clear();
            }
        }
        if (!lote.isEmpty()) {
            jdbc.batchUpdate(SQL, lote);
        }
    }
}
