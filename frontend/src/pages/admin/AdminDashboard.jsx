import { useState } from 'react'
import { Link } from 'react-router-dom'
import { formatMZN, pedidosAdmin } from '../../services/api'
import { useAsync, useTitulo } from '../../hooks/useAsync'
import { ESTADOS, classeEstado, rotuloEstado } from '../../lib/estados'

const PERIODOS = [7, 30, 90]

function Cartao({ titulo, valor, ajuda }) {
  return (
    <div className="card p-4">
      <p className="text-sm text-slate-500">{titulo}</p>
      <p className="mt-1 text-2xl font-bold text-slate-900">{valor}</p>
      {ajuda && <p className="mt-0.5 text-xs text-slate-500">{ajuda}</p>}
    </div>
  )
}

export default function AdminDashboard() {
  useTitulo('Resumo')
  const [dias, setDias] = useState(30)
  const { data: d, loading, erro, recarregar } = useAsync(() => pedidosAdmin.dashboard(dias), [dias])

  if (erro) return <p role="alert" className="alert-error">{erro.message}</p>
  if (loading && !d) return <div className="grid gap-3 sm:grid-cols-3" aria-hidden="true">{[1, 2, 3, 4, 5, 6].map((i) => <div key={i} className="skeleton h-24" />)}</div>
  if (!d) return null

  const maxTop = Math.max(1, ...d.maisEncomendados.map((p) => p.quantidade))
  const maxZona = Math.max(1, ...d.porZona.map((z) => z.pedidos))

  return (
    <div>
      <div className="mb-4 flex flex-wrap items-center gap-3">
        <h1 className="page-title">Resumo</h1>
        <div className="ml-auto flex gap-1" role="group" aria-label="Período">
          {PERIODOS.map((p) => (
            <button key={p} type="button" aria-pressed={dias === p} onClick={() => setDias(p)}
              className={`rounded-full px-3 py-1.5 text-sm font-medium ${dias === p ? 'bg-brand-700 text-white' : 'bg-white text-slate-600 ring-1 ring-slate-200 hover:bg-slate-100'}`}>
              {p} dias
            </button>
          ))}
          <button type="button" className="btn-outline !py-1.5" onClick={recarregar}>Atualizar</button>
        </div>
      </div>

      <h2 className="mb-2 font-semibold text-slate-900">Encomendas por estado</h2>
      <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-6">
        {ESTADOS.map((e) => (
          <Link key={e} to={`/admin/encomendas?estado=${e}`} className="card block p-3 transition hover:border-brand-300 hover:shadow-md">
            <span className={`badge ${classeEstado(e)}`}>{rotuloEstado(e)}</span>
            <p className="mt-2 text-2xl font-bold text-slate-900">{d.porEstado[e] ?? 0}</p>
          </Link>
        ))}
      </div>

      <div className="mt-5 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        <Cartao titulo="Pedidos hoje" valor={d.pedidosHoje} />
        <Cartao titulo={`Pedidos (${d.dias} dias)`} valor={d.pedidosNoPeriodo} ajuda={`${d.totalPedidos} no total`} />
        <Cartao titulo={`Valor encomendado (${d.dias} dias)`} valor={formatMZN(d.valorNoPeriodo)} ajuda="Sem cancelados" />
        <Cartao titulo={`Valor entregue (${d.dias} dias)`} valor={formatMZN(d.valorEntregueNoPeriodo)} />
      </div>

      <div className="mt-5 grid gap-4 lg:grid-cols-2">
        <section className="card p-4">
          <h2 className="mb-3 font-semibold text-slate-900">Produtos mais encomendados ({d.dias} dias)</h2>
          {d.maisEncomendados.length === 0 ? <p className="text-sm text-slate-500">Ainda não há encomendas neste período.</p> : (
            <ul className="space-y-3">
              {d.maisEncomendados.map((p) => (
                <li key={p.produtoId}>
                  <div className="flex justify-between gap-3 text-sm">
                    <span className="font-medium text-slate-800">{p.nome}</span>
                    <span className="text-slate-600">{p.quantidade} un. · {p.pedidos} {p.pedidos === 1 ? 'pedido' : 'pedidos'}</span>
                  </div>
                  <div className="mt-1 h-2 rounded-full bg-slate-100" aria-hidden="true">
                    <div className="h-2 rounded-full bg-brand-700" style={{ width: `${(p.quantidade / maxTop) * 100}%` }} />
                  </div>
                </li>
              ))}
            </ul>
          )}
        </section>

        <div className="space-y-4">
          <section className="card p-4">
            <h2 className="mb-3 font-semibold text-slate-900">Pedidos por zona</h2>
            {d.porZona.length === 0 ? <p className="text-sm text-slate-500">Sem dados.</p> : (
              <ul className="space-y-2">
                {d.porZona.map((z) => (
                  <li key={z.cidade}>
                    <div className="flex justify-between text-sm"><span>{z.cidade}</span><span className="text-slate-600">{z.pedidos}</span></div>
                    <div className="mt-1 h-2 rounded-full bg-slate-100" aria-hidden="true">
                      <div className="h-2 rounded-full bg-accent-500" style={{ width: `${(z.pedidos / maxZona) * 100}%` }} />
                    </div>
                  </li>
                ))}
              </ul>
            )}
          </section>

          <section className="card p-4">
            <h2 className="mb-2 font-semibold text-slate-900">Stock baixo</h2>
            {d.stockBaixo.length === 0 ? <p className="text-sm text-slate-500">Nenhum produto com pouco stock.</p> : (
              <ul className="divide-y divide-slate-100 text-sm">
                {d.stockBaixo.map((p) => (
                  <li key={p.produtoId} className="flex justify-between py-1.5">
                    <span>{p.nome}</span>
                    <span className={p.stock === 0 ? 'font-semibold text-red-600' : 'text-amber-700'}>{p.stock === 0 ? 'Esgotado' : `${p.stock} un.`}</span>
                  </li>
                ))}
              </ul>
            )}
          </section>
        </div>
      </div>
    </div>
  )
}
