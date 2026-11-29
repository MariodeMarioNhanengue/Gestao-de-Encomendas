package mz.encomendas.service;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

/**
 * Limita tentativas por chave (IP, código de encomenda...) numa janela de tempo, em memória.
 * Serve para uma única instância do backend; com várias instâncias seria preciso um armazenamento partilhado.
 * Sem dependências do Spring.
 */
public class LimitadorTentativas {

    private static final int MAX_CHAVES = 10_000;

    private final Clock clock;
    private final int maximo;
    private final long janelaMs;
    private final Map<String, Deque<Long>> registos = new HashMap<>();

    public LimitadorTentativas(Clock clock, int maximo, Duration janela) {
        this.clock = clock;
        this.maximo = maximo;
        this.janelaMs = janela.toMillis();
    }

    /** true se a chave ainda não atingiu o máximo de tentativas dentro da janela. */
    public synchronized boolean permitido(String chave) {
        Deque<Long> d = registos.get(chave);
        if (d == null) return true;
        podar(d);
        if (d.isEmpty()) registos.remove(chave);
        return d.size() < maximo;
    }

    public synchronized void registar(String chave) {
        if (registos.size() >= MAX_CHAVES) limparExpirados();
        Deque<Long> d = registos.computeIfAbsent(chave, k -> new ArrayDeque<>());
        podar(d);
        d.addLast(clock.millis());
    }

    public synchronized void limpar(String chave) {
        registos.remove(chave);
    }

    private void podar(Deque<Long> d) {
        long limite = clock.millis() - janelaMs;
        while (!d.isEmpty() && d.peekFirst() <= limite) d.pollFirst();
    }

    private void limparExpirados() {
        registos.values().forEach(this::podar);
        registos.values().removeIf(Deque::isEmpty);
    }
}
