/** Estados do pedido (RN10): rótulos, cores e textos dos botões do painel. */
export const ESTADOS = ['PENDENTE', 'EM_ANALISE', 'CONFIRMADO', 'EM_ENTREGA', 'ENTREGUE', 'CANCELADO']

const ROTULOS = {
  PENDENTE: 'Pendente', EM_ANALISE: 'Em análise', CONFIRMADO: 'Confirmado',
  EM_ENTREGA: 'Em entrega', ENTREGUE: 'Entregue', CANCELADO: 'Cancelado',
}
const CORES = {
  PENDENTE: 'bg-amber-100 text-amber-800', EM_ANALISE: 'bg-sky-100 text-sky-800',
  CONFIRMADO: 'bg-indigo-100 text-indigo-800', EM_ENTREGA: 'bg-violet-100 text-violet-800',
  ENTREGUE: 'bg-green-100 text-green-800', CANCELADO: 'bg-red-100 text-red-800',
}
const ACOES = {
  EM_ANALISE: 'Iniciar análise', CONFIRMADO: 'Confirmar encomenda', EM_ENTREGA: 'Enviar para entrega',
  ENTREGUE: 'Marcar como entregue', CANCELADO: 'Cancelar encomenda',
}

export const rotuloEstado = (e) => ROTULOS[e] ?? e
export const classeEstado = (e) => CORES[e] ?? 'bg-slate-100 text-slate-700'
export const rotuloAcao = (e) => ACOES[e] ?? e

/** "2026-11-26T12:05:00" -> "26/11/2026 12:05" (sem converter fusos: o servidor já usa a hora de Maputo). */
export function formatarData(iso) {
  const m = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})/.exec(iso ?? '')
  return m ? `${m[3]}/${m[2]}/${m[1]} ${m[4]}:${m[5]}` : (iso ?? '')
}

const DESCRICOES = {
  PENDENTE: 'Recebemos a sua encomenda e vamos analisá-la.',
  EM_ANALISE: 'Estamos a verificar os dados da encomenda.',
  CONFIRMADO: 'Encomenda confirmada. Estamos a preparar a entrega.',
  EM_ENTREGA: 'A sua encomenda está a caminho.',
  ENTREGUE: 'Encomenda entregue. Obrigado!',
  CANCELADO: 'Esta encomenda foi cancelada. Contacte-nos se precisar de ajuda.',
}
/** Texto para o cliente (sem jargão interno). */
export const descricaoCliente = (e) => DESCRICOES[e] ?? ''
