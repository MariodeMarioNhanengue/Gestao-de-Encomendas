/**
 * Escolhe o link do WhatsApp conforme o aparelho:
 * - telemóvel: link wa.me (abre a app do WhatsApp);
 * - computador: WhatsApp Web direto na conversa (o wa.me mostra uma página intermédia com "Abrir app").
 */
export function escolherLink(resposta, userAgent = '') {
  const telemovel = /Android|iPhone|iPad|iPod/i.test(userAgent)
  return telemovel ? resposta.link : (resposta.linkWeb ?? resposta.link)
}
