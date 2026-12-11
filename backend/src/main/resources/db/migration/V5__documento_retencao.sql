-- RN13: a foto do BI é eliminada depois do prazo (eliminar_apos). O registo fica, sem o ficheiro,
-- como prova de quando houve consentimento e de quando a foto foi eliminada.
ALTER TABLE documento_identificacao
  MODIFY caminho_ficheiro VARCHAR(500) NULL,
  ADD COLUMN eliminado_em TIMESTAMP NULL AFTER consentimento_em,
  ADD INDEX idx_doc_eliminar_apos (eliminar_apos);
