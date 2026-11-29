import { useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import { encomenda, formatMZN } from '../services/api'
import { useTitulo } from '../hooks/useAsync'
import { normalizarCodigo, validarConsulta } from '../lib/consulta'
import { ESTADOS, classeEstado, descricaoCliente, formatarData, rotuloEstado } from '../lib/estados'

const PASSOS = ESTADOS.filter((e) => e !== 'CANCELADO')

function Linha({ k, v, forte }) {
  return (
    <div className={`flex justify-between gap-4 text-sm ${forte ? 'border-t border-slate-200 pt-2 font-semibold text-slate-900' : 'text-slate-600'}`}>
      <dt>{k}</dt><dd className={forte ? 'price text-lg' : ''}>{v}</dd>
    </div>
  )
}

/** Linha do tempo: o que já aconteceu (com data), o estado atual e o que falta. */
function Cronologia({ estado, historico }) {
  const quando = Object.fromEntries(historico.map((h) => [h.estado, h.em]))
  const cancelada = estado === 'CANCELADO'
  const atual = PASSOS.indexOf(estado)
  return (
    <ol className="mt-4 space-y-3" aria-label="Estados da encomenda">
      {PASSOS.map((e, i) => {
        const feito = quando[e] != null
        const ativo = e === estado
        return (
          <li key={e} className="flex items-start gap-3" aria-current={ativo ? 'step' : undefined}>
            <span className={`mt-0.5 flex h-6 w-6 shrink-0 items-center justify-center rounded-full text-xs font-bold ${
              feito ? 'bg-green-600 text-white' : 'bg-slate-200 text-slate-500'} ${ativo && !cancelada ? 'ring-4 ring-green-200' : ''}`} aria-hidden="true">
              {feito ? '✓' : i + 1}
            </span>
            <div className={cancelada && !feito ? 'opacity-50' : ''}>
              <p className={`text-sm ${ativo ? 'font-semibold text-slate-900' : feito ? 'text-slate-800' : 'text-slate-500'}`}>{rotuloEstado(e)}</p>
              {feito && <p className="text-xs text-slate-500">{formatarData(quando[e])}</p>}
              {ativo && !cancelada && atual >= 0 && <p className="text-sm text-slate-600">{descricaoCliente(e)}</p>}
            </div>
          </li>
        )
      })}
      {cancelada && (
        <li className="flex items-start gap-3">
          <span className="mt-0.5 flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-red-600 text-xs font-bold text-white" aria-hidden="true">✕</span>
          <div>
            <p className="text-sm font-semibold text-red-700">Cancelada</p>
            {quando.CANCELADO && <p className="text-xs text-slate-500">{formatarData(quando.CANCELADO)}</p>}
            <p className="text-sm text-slate-600">{descricaoCliente('CANCELADO')}</p>
          </div>
        </li>
      )}
    </ol>
  )
}

export default function ConsultaEncomenda() {
  useTitulo('Consultar encomenda')
  const [params] = useSearchParams()
  const [codigo, setCodigo] = useState(normalizarCodigo(params.get('codigo')))
  const [telefone, setTelefone] = useState('')
  const [erros, setErros] = useState({})
  const [erroGeral, setErroGeral] = useState('')
  const [aConsultar, setAConsultar] = useState(false)
  const [pedido, setPedido] = useState(null)

  async function consultar(e) {
    e.preventDefault()
    setErroGeral('')
    const e1 = validarConsulta({ codigo, telefone })
    setErros(e1)
    const primeiro = Object.keys(e1)[0]
    if (primeiro) { document.getElementById(primeiro)?.focus(); return }
    setAConsultar(true)
    try {
      setPedido(await encomenda.consultar(normalizarCodigo(codigo), telefone))
    } catch (err) {
      setPedido(null)
      setErroGeral(err.message)
    } finally {
      setAConsultar(false)
    }
  }

  return (
    <div className="page mx-auto max-w-xl">
      <h1 className="page-title">Consultar encomenda</h1>
      <p className="mt-1 text-sm text-slate-600">Use o código que recebeu ao encomendar e o telefone indicado na encomenda.</p>

      <form onSubmit={consultar} noValidate className="card mt-4 space-y-4 p-4">
        <div>
          <label htmlFor="codigo" className="label">Código da encomenda</label>
          <input id="codigo" className="input uppercase" placeholder="ENC-2026-000123" autoComplete="off" value={codigo}
            aria-invalid={!!erros.codigo} aria-describedby={erros.codigo ? 'codigo-erro' : undefined}
            onChange={(e) => { setCodigo(e.target.value); setErros((x) => ({ ...x, codigo: undefined })) }} />
          {erros.codigo && <p id="codigo-erro" role="alert" className="mt-1 text-sm font-medium text-red-600">{erros.codigo}</p>}
        </div>
        <div>
          <label htmlFor="telefone" className="label">Telefone</label>
          <input id="telefone" className="input" type="tel" inputMode="tel" autoComplete="tel" placeholder="84 123 4567" value={telefone}
            aria-invalid={!!erros.telefone} aria-describedby={erros.telefone ? 'telefone-erro' : undefined}
            onChange={(e) => { setTelefone(e.target.value); setErros((x) => ({ ...x, telefone: undefined })) }} />
          {erros.telefone && <p id="telefone-erro" role="alert" className="mt-1 text-sm font-medium text-red-600">{erros.telefone}</p>}
        </div>
        {erroGeral && <p role="alert" className="alert-error">{erroGeral}</p>}
        <button type="submit" className="btn-accent w-full !py-3 !text-base" disabled={aConsultar}>
          {aConsultar ? 'A consultar…' : 'Consultar'}
        </button>
      </form>

      {pedido && (
        <div className="mt-5" aria-live="polite">
          <div className="card p-4">
            <div className="flex flex-wrap items-center gap-3">
              <p className="text-lg font-bold text-slate-900">{pedido.codigo}</p>
              <span className={`badge ${classeEstado(pedido.estado)}`}>{rotuloEstado(pedido.estado)}</span>
            </div>
            <p className="text-sm text-slate-500">Feita em {formatarData(pedido.criadoEm)}</p>
            {pedido.prazoEntregaDias && pedido.estado !== 'CANCELADO' && pedido.estado !== 'ENTREGUE' && (
              <p className="mt-2 rounded-lg bg-brand-50 px-3 py-2 text-sm text-brand-700">
                Prazo de entrega: <b>{pedido.prazoEntregaDias} {pedido.prazoEntregaDias === 1 ? 'dia' : 'dias'}</b>
              </p>
            )}
            <Cronologia estado={pedido.estado} historico={pedido.historico} />
          </div>

          <div className="card mt-4 space-y-1 p-4">
            {pedido.itens.map((i, k) => (
              <div key={k} className="flex justify-between gap-4 text-sm"><span>{i.quantidade} × {i.nomeProduto}</span><span>{formatMZN(i.totalLinha)}</span></div>
            ))}
            <dl className="space-y-1 pt-2">
              <Linha k="Taxa de entrega" v={formatMZN(pedido.taxaEntrega)} />
              <Linha k="Total" v={formatMZN(pedido.total)} forte />
            </dl>
            <p className="pt-2 text-sm text-slate-600">Entrega: {pedido.bairro}, {pedido.cidade}</p>
          </div>
        </div>
      )}
      <p className="mt-6 text-center text-sm"><Link to="/" className="link">Voltar ao início</Link></p>
    </div>
  )
}
