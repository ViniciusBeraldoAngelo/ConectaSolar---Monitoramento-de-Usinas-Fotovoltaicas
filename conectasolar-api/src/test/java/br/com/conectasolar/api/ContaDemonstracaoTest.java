package br.com.conectasolar.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import com.fasterxml.jackson.databind.ObjectMapper;

import br.com.conectasolar.api.simulacao.DadosDemonstracao;

/**
 * A conta de demonstração fica aberta para qualquer visitante da demo online.
 * Ela pode ser usada à vontade, mas não pode ser apagada, crescer nem ser trancada,
 * e o que os visitantes mudam volta ao original.
 */
@SpringBootTest(properties = "app.demo.ativa=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ContaDemonstracaoTest {

    static final String EMAIL_DEMO = "demo@conectasolar.com";
    static final String SENHA_DEMO = "demo1234";

    static final String USINA = """
            {"nome":"Usina Teste","cidade":"Goiânia - GO","concessionaria":"Equatorial Goiás","tarifaKwh":0.92,
             "inversores":[{"codigo":"inv-01","modelo":"Monofásico 5 kW","potenciaNominalKw":5.0,"potenciaModulosKwp":5.4}]}""";

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Autowired
    DadosDemonstracao dadosDemonstracao;

    @Test
    void demonstracaoNaoPodeExcluirAConta() throws Exception {
        String token = login(EMAIL_DEMO, SENHA_DEMO);

        mvc.perform(delete("/api/me").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"senha\":\"" + SENHA_DEMO + "\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value(Matchers.containsString("conta de demonstração")));

        loginCom(EMAIL_DEMO, SENHA_DEMO).andExpect(status().isOk());
    }

    @Test
    void demonstracaoNaoPodeCadastrarOutraUsinaMasUmaContaComumPode() throws Exception {
        mvc.perform(post("/api/usinas").header("Authorization", "Bearer " + login(EMAIL_DEMO, SENHA_DEMO))
                        .contentType(MediaType.APPLICATION_JSON).content(USINA))
                .andExpect(status().isForbidden());

        String email = "teste-" + UUID.randomUUID() + "@exemplo.com";
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\":\"Pessoa Teste\",\"email\":\"" + email + "\",\"senha\":\"senha-forte-123\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/usinas").header("Authorization", "Bearer " + login(email, "senha-forte-123"))
                        .contentType(MediaType.APPLICATION_JSON).content(USINA))
                .andExpect(status().isCreated());
    }

    @Test
    void senhasErradasNaoTrancamADemonstracao() throws Exception {
        for (int i = 0; i < 7; i++) {
            loginCom(EMAIL_DEMO, "senha-errada").andExpect(status().isUnauthorized());
        }
        loginCom(EMAIL_DEMO, SENHA_DEMO).andExpect(status().isOk());
    }

    @Test
    void restauracaoVoltaFaturasEPedidosAoOriginal() throws Exception {
        String token = login(EMAIL_DEMO, SENHA_DEMO);
        MvcResult me = mvc.perform(get("/api/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        long usinaId = json.readTree(me.getResponse().getContentAsString()).get("usinas").get(0).get("id").asLong();

        mvc.perform(post("/api/usinas/{id}/faturas", usinaId).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"competencia\":\"2020-01\",\"consumoKwh\":300,\"valor\":80,\"vencimento\":\"2020-02-10\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/usinas/{id}/solicitacoes", usinaId).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"servico\":\"limpeza\"}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/usinas/{id}/faturas", usinaId).header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.length()").value(9));

        dadosDemonstracao.restaurarDados();

        mvc.perform(get("/api/usinas/{id}/faturas", usinaId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(8));
        mvc.perform(get("/api/usinas/{id}/solicitacoes", usinaId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private String login(String email, String senha) throws Exception {
        MvcResult r = loginCom(email, senha).andExpect(status().isOk()).andReturn();
        return json.readTree(r.getResponse().getContentAsString()).get("token").asText();
    }

    private ResultActions loginCom(String email, String senha) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"senha\":\"" + senha + "\"}"));
    }
}
