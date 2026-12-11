package mz.encomendas.service;

import mz.encomendas.dto.LoginRequest;
import mz.encomendas.dto.TokenResponse;
import mz.encomendas.exception.ApiException;
import mz.encomendas.model.Administrador;
import mz.encomendas.repository.AdministradorRepository;
import mz.encomendas.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.util.Locale;
import java.util.UUID;

/**
 * Login do administrador (RNF01).
 * Defesas: limite de falhas por IP e por email; a mesma mensagem e o mesmo trabalho (BCrypt) quer o email exista ou não,
 * para não se poder descobrir que emails são de administradores.
 */
@Service
public class AuthService {

    static final String CREDENCIAIS_INVALIDAS = "Email ou palavra-passe incorretos";

    private final AdministradorRepository repo;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final LimitadorTentativas falhasPorIp;
    private final LimitadorTentativas falhasPorEmail;
    private final String hashFalso;

    public AuthService(AdministradorRepository repo, PasswordEncoder encoder, JwtService jwt, Clock clock) {
        this.repo = repo;
        this.encoder = encoder;
        this.jwt = jwt;
        this.falhasPorIp = new LimitadorTentativas(clock, 10, Duration.ofMinutes(15));
        this.falhasPorEmail = new LimitadorTentativas(clock, 20, Duration.ofMinutes(15));
        this.hashFalso = encoder.encode("sem-utilizador-" + UUID.randomUUID());
    }

    public TokenResponse login(LoginRequest req, String ip) {
        String chaveIp = ip == null || ip.isBlank() ? "desconhecido" : ip;
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (!falhasPorIp.permitido(chaveIp) || !falhasPorEmail.permitido(email)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Demasiadas tentativas. Tente novamente dentro de alguns minutos.");
        }

        Administrador a = repo.findByEmailIgnoreCase(email).filter(Administrador::isAtivo).orElse(null);
        // faz sempre a comparação BCrypt, mesmo sem utilizador, para o tempo de resposta não revelar se o email existe
        boolean passwordCerta = encoder.matches(req.password(), a != null ? a.getSenhaHash() : hashFalso);
        if (a == null || !passwordCerta) {
            falhasPorIp.registar(chaveIp);
            falhasPorEmail.registar(email);
            throw new ApiException(HttpStatus.UNAUTHORIZED, CREDENCIAIS_INVALIDAS);
        }
        falhasPorIp.limpar(chaveIp);
        falhasPorEmail.limpar(email);
        return new TokenResponse(jwt.generate(a.getEmail()), a.getNome());
    }
}
