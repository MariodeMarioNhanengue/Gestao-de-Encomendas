package mz.encomendas.config;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** A produção recusa arrancar com configuração insegura. */
class ConfigProducaoTest {

    private static final String SEGREDO = "x9Qf3Lw8Zr2Ty6Uo1Pa5Sd7Gh4Jk0Bn3Vc8Mq2We9R";

    private static List<String> problemas(String storage, String cloudinary, String cors, String front, String jwt, String mail, String admin) {
        return ConfigProducao.problemas(storage, cloudinary, cors, front, jwt, mail, admin);
    }

    private static List<String> valida() {
        return problemas("cloudinary", "cloudinary://k:s@nuvem", "https://mixcenter.co.mz", "https://mixcenter.co.mz",
                SEGREDO, "smtp.gmail.com", "");
    }

    @Test
    void configuracaoCorretaNaoTemProblemas() {
        assertTrue(valida().isEmpty(), valida().toString());
    }

    @Test
    void recusaArmazenamentoLocalEmProducao() {
        List<String> p = problemas("local", "", "https://a.com", "https://a.com", SEGREDO, "smtp.gmail.com", "");
        assertEquals(1, p.size());
        assertTrue(p.get(0).contains("STORAGE"));
    }

    @Test
    void cloudinarySemUrlEProblema() {
        assertTrue(problemas("cloudinary", " ", "https://a.com", "https://a.com", SEGREDO, "smtp.gmail.com", "")
                .stream().anyMatch(x -> x.contains("CLOUDINARY_URL")));
    }

    @Test
    void corsSoAceitaHttpsPublico() {
        for (String cors : List.of("http://localhost:5173", "https://localhost", "http://mixcenter.co.mz", "*",
                "https://ok.com,http://127.0.0.1:5173", "")) {
            assertFalse(problemas("cloudinary", "u", cors, "https://a.com", SEGREDO, "smtp.gmail.com", "").isEmpty(), cors);
        }
        assertTrue(problemas("cloudinary", "u", "https://a.com, https://www.a.com", "https://a.com", SEGREDO, "smtp.gmail.com", "").isEmpty());
    }

    @Test
    void frontendUrlTemDeSerHttpsPublico() {
        for (String f : List.of("", "http://localhost:5173", "http://mixcenter.co.mz")) {
            assertTrue(problemas("cloudinary", "u", "https://a.com", f, SEGREDO, "smtp.gmail.com", "")
                    .stream().anyMatch(x -> x.contains("FRONTEND_URL")), f);
        }
    }

    @Test
    void jwtSecretCurtoOuDeExemploERecusado() {
        for (String j : List.of("", "curto", "GERE_UMA_CHAVE_ALEATORIA_COM_32_OU_MAIS_CARACTERES", "changeme-changeme-changeme-changeme",
                "test-secret-with-at-least-32-characters-long")) {
            assertTrue(problemas("cloudinary", "u", "https://a.com", "https://a.com", j, "smtp.gmail.com", "")
                    .stream().anyMatch(x -> x.contains("JWT_SECRET")), j);
        }
    }

    @Test
    void semServidorDeEmailEProblema() {
        for (String m : List.of("", "localhost", "127.0.0.1")) {
            assertTrue(problemas("cloudinary", "u", "https://a.com", "https://a.com", SEGREDO, m, "")
                    .stream().anyMatch(x -> x.contains("MAIL_HOST")), m);
        }
    }

    @Test
    void palavraPasseDeAdminCurtaERecusadaMasVaziaPode() {
        assertTrue(problemas("cloudinary", "u", "https://a.com", "https://a.com", SEGREDO, "smtp.gmail.com", "curta123")
                .stream().anyMatch(x -> x.contains("ADMIN_PASSWORD")));
        assertTrue(problemas("cloudinary", "u", "https://a.com", "https://a.com", SEGREDO, "smtp.gmail.com", "").isEmpty());
        assertTrue(problemas("cloudinary", "u", "https://a.com", "https://a.com", SEGREDO, "smtp.gmail.com", "uma-palavra-passe-forte-123").isEmpty());
    }

    @Test
    void juntaTodosOsProblemasDeUmaVez() {
        assertTrue(problemas("local", "", "http://localhost", "http://localhost", "x", "", "a").size() >= 5);
    }
}
