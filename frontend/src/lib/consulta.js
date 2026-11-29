import { normalizarTelefone } from './encomenda.js'

/** "enc-2026-000007 " -> "ENC-2026-000007". */
export const normalizarCodigo = (t) => String(t ?? '').replace(/\s+/g, '').toUpperCase()

export const CODIGO_VALIDO = /^ENC-\d{4}-\d{6}$/

/** Valida os 2 campos da consulta (RF09). Devolve { campo: mensagem } (vazio se estiver tudo bem). */
export function validarConsulta({ codigo, telefone }) {
  const e = {}
  const c = normalizarCodigo(codigo)
  if (!c) e.codigo = 'Indique o código da encomenda.'
  else if (!CODIGO_VALIDO.test(c)) e.codigo = 'Código inválido. Tem este formato: ENC-2026-000123.'

  if (!String(telefone ?? '').trim()) e.telefone = 'Indique o telefone usado na encomenda.'
  else if (!normalizarTelefone(telefone)) e.telefone = 'Telefone inválido (ex.: 84 123 4567).'
  return e
}
