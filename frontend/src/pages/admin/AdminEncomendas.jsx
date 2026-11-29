import { useEffect, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { encomenda, formatMZN, pedidosAdmin } from '../../services/api'
import { useAsync, useTitulo } from '../../hooks/useAsync'
import { ESTADOS, classeEstado, formatarData, rotuloEstado } from '../../lib/estados'

const POLL_MS = 30000

export default function AdminEncomendas() {
  useTitulo('Encomendas')
  const [params] = useSearchParams() // o dashboard liga para /admin/encomendas?estado=PENDENTE
  const inicial = params.get('estado')
  const [f, setF] = useState({ estado: ESTADOS.includes(inicial) ? inicial : '', zonaId: '', from: '', to: '', page: 0 })
  const lista = useAsync(
    () => pedidosAdmin.listar({ status: f.estado, zoneId: f.zonaId, from: f.from, to: f.to, page: f.page, size: 20 }),
    [f.estado, f.zonaId, f.from, f.to, f.page])
  const contagens = useAsync(() => pedidosAdmin.contagens(), [])
  const zonas = useAsync(() => encomenda.zonas(), [])

  // Atualiza sozinho para as encomendas novas aparecerem sem recarregar a página
  useEffect(() => {
    const t = setInterval(() => { lista.recarregar(); contagens.recarregar() }, POLL_MS)
    return () => clearInterval(t)
  }, [lista.recarregar, contagens.recarregar])

  const muda = (campo) => (e) => setF((x) => ({ ...x, [campo]: e.target.value, page: 0 }))
  const c = contagens.data ?? {}
  const total = Object.values(c).reduce((a, b) => a + b, 0)
  const pag = lista.data

  const aba = (valor, rotulo, n) => (
    <button key={valor} type="button" onClick={() => setF((x) => ({ ...x, estado: valor, page: 0 }))}
      aria-pressed={f.estado === valor}
      className={`rounded-full px-3 py-1.5 text-sm font-medium transition ${
        f.estado === valor ? 'bg-brand-700 text-white' : 'bg-white text-slate-600 ring-1 ring-slate-200 hover:bg-slate-100'}`}>
      {rotulo}{n != null && <span className="ml-1.5 opacity-75">({n})</span>}
    </button>
  )

  return (
    <div>
      <div className="mb-4 flex flex-wrap items-center gap-3">
        <h1 className="page-title">Encomendas</h1>
        {c.PENDENTE > 0 && <span className="badge bg-amber-100 text-amber-800">{c.PENDENTE} por tratar</span>}
      </div>

      <div className="mb-4 flex flex-wrap gap-2" role="group" aria-label="Filtrar por estado">
        {aba('', 'Todas', total)}
        {ESTADOS.map((e) => aba(e, rotuloEstado(e), c[e] ?? 0))}
      </div>

      <div className="mb-5 grid gap-3 sm:grid-cols-3">
        <div>
          <label htmlFor="zona" className="label">Zona</label>
          <select id="zona" className="input" value={f.zonaId} onChange={muda('zonaId')}>
            <option value="">Todas</option>
            {(zonas.data ?? []).map((z) => <option key={z.id} value={z.id}>{z.cidade}</option>)}
          </select>
        </div>
        <div>
          <label htmlFor="de" className="label">De</label>
          <input id="de" type="date" className="input" value={f.from} onChange={muda('from')} />
        </div>
        <div>
          <label htmlFor="ate" className="label">Até</label>
          <input id="ate" type="date" className="input" value={f.to} onChange={muda('to')} />
        </div>
      </div>

      {lista.erro && <p role="alert" className="alert-error mb-3">{lista.erro.message}</p>}
      {lista.loading && !pag && <div className="space-y-3" aria-hidden="true"><div className="skeleton h-20" /><div className="skeleton h-20" /></div>}

      {pag && pag.itens.length === 0 && <p className="text-slate-500">Não há encomendas com estes filtros.</p>}

      <ul className="space-y-3">
        {pag?.itens.map((p) => (
          <li key={p.id}>
            <Link to={`/admin/encomendas/${p.id}`} className="card block p-4 transition hover:border-brand-300 hover:shadow-md">
              <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
                <span className="font-bold text-slate-900">{p.codigo}</span>
                <span className={`badge ${classeEstado(p.estado)}`}>{rotuloEstado(p.estado)}</span>
                <span className="text-sm text-slate-500">{formatarData(p.criadoEm)}</span>
                <span className="price ml-auto text-lg">{formatMZN(p.total)}</span>
              </div>
              <p className="mt-1 text-sm text-slate-700">{p.clienteNome} · {p.cidade}</p>
              <p className="text-sm text-slate-500">{p.produtos}{p.prazoEntregaDias ? ` · prazo ${p.prazoEntregaDias} d` : ''}</p>
            </Link>
          </li>
        ))}
      </ul>

      {pag && pag.totalPaginas > 1 && (
        <div className="mt-5 flex items-center justify-between">
          <button className="btn-outline" disabled={f.page === 0} onClick={() => setF((x) => ({ ...x, page: x.page - 1 }))}>Anterior</button>
          <span className="text-sm text-slate-600">Página {pag.pagina + 1} de {pag.totalPaginas}</span>
          <button className="btn-outline" disabled={f.page + 1 >= pag.totalPaginas} onClick={() => setF((x) => ({ ...x, page: x.page + 1 }))}>Seguinte</button>
        </div>
      )}
    </div>
  )
}
