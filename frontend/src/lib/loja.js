/** Dados da loja mostrados no rodapé. Para mudar um contacto, basta alterar aqui. */
export const LOJA = {
  nome: 'Mix Center',
  descricao: 'Encomende online e receba em casa.',
  zonasEntrega: 'Maputo Cidade e Matola',
  email: 'mariopalmira7@gmail.com',
  telefone: '+258845529830',
  desenvolvedor: 'Mário de Mário Nhanengue',
}

const digitos = (t) => String(t).replace(/\D/g, '')

/** "+258 84 552 9830" para mostrar: indicativo + 2 + 3 + 4 dígitos. */
export function telefoneBonito(tel) {
  const d = digitos(tel)
  return d.length === 12 ? `+${d.slice(0, 3)} ${d.slice(3, 5)} ${d.slice(5, 8)} ${d.slice(8)}` : tel
}

export const linkTel = (tel) => `tel:+${digitos(tel)}`
export const linkWhatsApp = (tel, texto = '') =>
  `https://wa.me/${digitos(tel)}${texto ? `?text=${encodeURIComponent(texto)}` : ''}`
export const linkEmail = (email) => `mailto:${email}`
