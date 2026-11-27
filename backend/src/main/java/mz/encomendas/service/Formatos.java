package mz.encomendas.service;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Normalização e validação de telefone e BI (RF21, RN05, RN06). Sem dependências do Spring. */
public final class Formatos {

    /** Opcional +258/258, depois 9 dígitos começados por 82..87 (RN06). */
    private static final Pattern TELEFONE = Pattern.compile("^(?:\\+?258)?(8[2-7]\\d{7})$");
    /** BI moçambicano: 12 dígitos seguidos de 1 letra (ex.: 110100123456A). */
    private static final Pattern BI = Pattern.compile("^\\d{12}[A-Z]$");

    private Formatos() {}

    /** Devolve o telefone no formato +258XXXXXXXXX, ou vazio se não for um número moçambicano válido. */
    public static Optional<String> telefone(String bruto) {
        if (bruto == null) return Optional.empty();
        String t = bruto.replaceAll("[\\s\\-().]", "");
        if (t.startsWith("00")) t = "+" + t.substring(2);
        Matcher m = TELEFONE.matcher(t);
        return m.matches() ? Optional.of("+258" + m.group(1)) : Optional.empty();
    }

    /** Devolve o BI em maiúsculas e sem espaços, ou vazio se o formato for inválido. */
    public static Optional<String> bi(String bruto) {
        if (bruto == null) return Optional.empty();
        String t = bruto.replaceAll("[\\s\\-]", "").toUpperCase();
        return BI.matcher(t).matches() ? Optional.of(t) : Optional.empty();
    }
}
