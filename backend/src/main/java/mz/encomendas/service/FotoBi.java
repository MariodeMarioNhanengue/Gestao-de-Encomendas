package mz.encomendas.service;

import java.util.Optional;

/**
 * RN05: a foto do BI só pode ser JPG ou PNG. Não confiamos no tipo declarado pelo navegador:
 * o tipo é deduzido dos primeiros bytes do ficheiro (assinatura).
 */
public final class FotoBi {

    public static final String JPEG = "image/jpeg";
    public static final String PNG = "image/png";
    /** Bytes necessários para reconhecer as duas assinaturas. */
    public static final int BYTES_ASSINATURA = 8;

    private FotoBi() {}

    public static Optional<String> detetarTipo(byte[] inicio) {
        if (inicio == null) return Optional.empty();
        if (inicio.length >= 3
                && (inicio[0] & 0xFF) == 0xFF && (inicio[1] & 0xFF) == 0xD8 && (inicio[2] & 0xFF) == 0xFF) {
            return Optional.of(JPEG);
        }
        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A};
        if (inicio.length >= png.length) {
            for (int i = 0; i < png.length; i++) if (inicio[i] != png[i]) return Optional.empty();
            return Optional.of(PNG);
        }
        return Optional.empty();
    }
}
