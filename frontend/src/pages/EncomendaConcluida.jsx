import { useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { formatMZN } from '../services/api'
import { useTitulo } from '../hooks/useAsync'

/** RF08: confirmação com o número de referência. Os detalhes só existem logo após a encomenda (vêm do estado da navegação). */
export default function EncomendaConcluida() {
  const { codigo } = useParams()
  const pedido = useLocation().state?.pedido
  const [copiado, setCopiado] = useState(false)
  useTitulo('Encomenda registada')

  async function copiar() {
    try {
      await navigator.clipboard.writeText(codigo)
      setCopiado(true)
      setTimeout(() => setCopiado(false), 2000)
    } catch { /* sem permissão: o código continua visível para copiar à mão */ }
  }

  return (
    <div className="page mx-auto max-w-xl">
      <div className="card p-6 text-center">
        <p className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-green-100 text-2xl text-green-700" aria-hidden="true">✓</p>
        <h1 className="mt-3 text-2xl font-bold">Encomenda registada</h1>
        <p className="mt-1 text-slate-600">Guarde o seu código de referência:</p>
        <p className="mt-3 select-all rounded-lg bg-slate-100 px-4 py-3 text-2xl font-bold tracking-wide text-brand-700">{codigo}</p>
        <button type="button" onClick={copiar} className="btn-outline mt-3">{copiado ? 'Copiado ✓' : 'Copiar código'}</button>
        <p className="mt-5 text-sm text-slate-600">
          Vamos analisar a encomenda e contactá-lo por WhatsApp com o prazo de entrega.
        </p>
      </div>

      {pedido && (
        <div className="card mt-4 space-y-2 p-4 text-sm">
          {pedido.itens.map((i, k) => (
            <div key={k} className="flex justify-between gap-4">
              <span>{i.quantidade} × {i.nomeProduto}</span><span>{formatMZN(i.totalLinha)}</span>
            </div>
          ))}
          <div className="flex justify-between text-slate-600"><span>Taxa de entrega</span><span>{formatMZN(pedido.taxaEntrega)}</span></div>
          <div className="flex justify-between border-t border-slate-200 pt-2 font-semibold text-slate-900">
            <span>Total</span><span className="price text-lg">{formatMZN(pedido.total)}</span>
          </div>
          <p className="pt-2 text-slate-600">Entrega: {pedido.bairro}, {pedido.cidade}</p>
        </div>
      )}

      <p className="mt-4 text-center text-sm text-slate-600">
        Pode acompanhar o estado em qualquer altura com o código e o seu telefone:{' '}
        <Link to={`/consultar?codigo=${codigo}`} className="link">Consultar encomenda</Link>
      </p>
      <div className="mt-5 text-center"><Link to="/" className="btn-primary">Voltar ao início</Link></div>
    </div>
  )
}
