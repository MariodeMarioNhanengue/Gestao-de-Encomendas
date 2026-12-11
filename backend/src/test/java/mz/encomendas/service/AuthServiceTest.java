package mz.encomendas.service;

import mz.encomendas.dto.LoginRequest;
import mz.encomendas.exception.ApiException;
import mz.encomendas.model.Administrador;
import mz.encomendas.repository.AdministradorRepository;
import mz.encomendas.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Login do admin: tentativas limitadas e sem revelar se o email existe. */
class AuthServiceTest {

    private final AdministradorRepository repo = mock(AdministradorRepository.class);
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);   // custo baixo: só para testes
    private final JwtService jwt = mock(JwtService.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-11-30T10:00:00Z"), ZoneId.of("Africa/Maputo"));
    private AuthService service;

    @BeforeEach
    void preparar() {
        service = new AuthService(repo, encoder, jwt, clock);
        Administrador a = new Administrador();
        a.setNome("Administrador");
        a.setEmail("admin@exemplo.com");
        a.setSenhaHash(encoder.encode("SenhaForte#2026"));
        a.setAtivo(true);
        when(repo.findByEmailIgnoreCase("admin@exemplo.com")).thenReturn(Optional.of(a));
        when(jwt.generate("admin@exemplo.com")).thenReturn("token-de-teste");
    }

    private ApiException falha(String email, String password, String ip) {
        return assertThrows(ApiException.class, () -> service.login(new LoginRequest(email, password), ip));
    }

    @Test
    void credenciaisCertasDaoOToken() {
        assertEquals("token-de-teste", service.login(new LoginRequest(" Admin@Exemplo.com ", "SenhaForte#2026"), "1.1.1.1").token());
    }

    @Test
    void palavraPasseErradaEEmailInexistenteDaoARespostaIgual() {
        ApiException errada = falha("admin@exemplo.com", "errada", "1.1.1.1");
        ApiException inexistente = falha("ninguem@exemplo.com", "errada", "1.1.1.1");
        assertEquals(HttpStatus.UNAUTHORIZED, errada.getStatus());
        assertEquals(HttpStatus.UNAUTHORIZED, inexistente.getStatus());
        assertEquals(errada.getMessage(), inexistente.getMessage());
    }

    @Test
    void administradorInativoNaoEntra() {
        Administrador inativo = new Administrador();
        inativo.setEmail("off@exemplo.com");
        inativo.setSenhaHash(encoder.encode("SenhaForte#2026"));
        inativo.setAtivo(false);
        when(repo.findByEmailIgnoreCase("off@exemplo.com")).thenReturn(Optional.of(inativo));
        assertEquals(HttpStatus.UNAUTHORIZED, falha("off@exemplo.com", "SenhaForte#2026", "1.1.1.1").getStatus());
    }

    @Test
    void depoisDeDezFalhasOIpFicaBloqueadoMesmoComAPalavraPasseCerta() {
        for (int i = 0; i < 10; i++) assertEquals(HttpStatus.UNAUTHORIZED, falha("admin@exemplo.com", "errada" + i, "2.2.2.2").getStatus());
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, falha("admin@exemplo.com", "SenhaForte#2026", "2.2.2.2").getStatus());
        assertNotNull(service.login(new LoginRequest("admin@exemplo.com", "SenhaForte#2026"), "3.3.3.3"));   // outro IP entra
    }

    @Test
    void umLoginCertoLimpaAsFalhasAnteriores() {
        for (int ronda = 0; ronda < 3; ronda++) {
            for (int i = 0; i < 9; i++) falha("admin@exemplo.com", "errada", "4.4.4.4");
            assertNotNull(service.login(new LoginRequest("admin@exemplo.com", "SenhaForte#2026"), "4.4.4.4"));
        }
    }

    @Test
    void ataqueDeVariosIpsAoMesmoEmailTambemEBloqueado() {
        for (int i = 0; i < 20; i++) falha("admin@exemplo.com", "errada", "10.0.0." + i);
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, falha("admin@exemplo.com", "SenhaForte#2026", "10.0.1.1").getStatus());
    }
}
