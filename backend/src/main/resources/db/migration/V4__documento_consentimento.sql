-- RNF02: regista quando o cliente deu consentimento para o tratamento do BI e da foto do BI.
-- O prazo de retenção (RN13) já existe em documento_identificacao.eliminar_apos.
ALTER TABLE documento_identificacao ADD COLUMN consentimento_em TIMESTAMP NULL AFTER enviado_em;
