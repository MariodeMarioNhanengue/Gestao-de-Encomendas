/**
 * Validação do formulário de encomenda (RF05, RF06, RF21, RN05, RN06).
 * É só para dar resposta rápida ao cliente: o servidor valida tudo outra vez e é quem manda (RN14).
 */

export const MAX_FOTO_BYTES = 5 * 1024 * 1024
export const TIPOS_FOTO_BI = ['image/jpeg', 'image/png']

/** Devolve +258XXXXXXXXX ou null. Aceita "84 123 4567", "+258841234567", "258841234567"... */
export function normalizarTelefone(texto) {
  let t = String(texto ?? '').replace(/[\s\-().]/g, '')
  if (t.startsWith('00')) t = '+' + t.slice(2)
  const m = /^(?:\+?258)?(8[2-7]\d{7})$/.exec(t)
  return m ? '+258' + m[1] : null
}

/** BI: 12 dígitos e 1 letra. Devolve o BI normalizado (maiúsculas, sem espaços) ou null. */
export function normalizarBi(texto) {
  const t = String(texto ?? '').replace(/[\s-]/g, '').toUpperCase()
  return /^\d{12}[A-Z]$/.test(t) ? t : null
}

/** Valida o ficheiro da foto do BI (tipo e tamanho). Devolve a mensagem de erro ou null. */
export function validarFotoBi(ficheiro) {
  if (!ficheiro) return 'Envie a foto do BI.'
  if (!TIPOS_FOTO_BI.includes(ficheiro.type)) return 'A foto do BI deve ser JPG ou PNG.'
  if (ficheiro.size > MAX_FOTO_BYTES) return 'A foto do BI deve ter no máximo 5 MB.'
  if (ficheiro.size === 0) return 'O ficheiro está vazio.'
  return null
}

const vazio = (v) => String(v ?? '').trim() === ''

/**
 * Valida todos os campos. Devolve um objeto { campo: mensagem } (vazio se estiver tudo bem).
 * Os nomes dos campos são os mesmos que o servidor devolve em `campos`.
 */
export function validarFormulario(v) {
  const e = {}
  if (vazio(v.nomeCompleto)) e.nomeCompleto = 'O nome completo é obrigatório.'
  else if (v.nomeCompleto.trim().length > 150) e.nomeCompleto = 'Máximo 150 caracteres.'

  if (vazio(v.numeroBi)) e.numeroBi = 'O número do BI é obrigatório.'
  else if (!normalizarBi(v.numeroBi)) e.numeroBi = 'BI inválido: 12 dígitos e 1 letra (ex.: 110100123456A).'

  if (vazio(v.telefone)) e.telefone = 'O telefone é obrigatório.'
  else if (!normalizarTelefone(v.telefone)) e.telefone = 'Telefone inválido (ex.: 84 123 4567).'

  if (!v.temWhatsapp) e.temWhatsapp = 'O número tem de ter WhatsApp para podermos contactá-lo.'

  if (!vazio(v.email) && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(v.email.trim())) e.email = 'Email inválido.'

  if (vazio(v.zonaId)) e.zonaId = 'Escolha a zona de entrega.'

  if (vazio(v.bairro)) e.bairro = 'O bairro é obrigatório.'
  else if (v.bairro.trim().length > 120) e.bairro = 'Máximo 120 caracteres.'

  if (String(v.enderecoDetalhe ?? '').length > 255) e.enderecoDetalhe = 'Máximo 255 caracteres.'

  const foto = validarFotoBi(v.foto)
  if (foto) e.fotoBi = foto

  if (!v.consentimento) e.consentimento = 'É necessário autorizar o tratamento do BI e da foto do BI.'
  return e
}
