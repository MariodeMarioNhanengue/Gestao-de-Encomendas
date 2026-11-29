import { useEffect, useRef, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { formatMZN, pedidosAdmin } from '../../services/api'
import { useAsync, useTitulo } from '../../hooks/useAsync'
import { classeEstado, formatarData, rotuloAcao, rotuloEstado } from '../../lib/estados'
import { escolherLink } from '../../lib/whatsapp'

function Seccao({ titulo, children }) {
  return (
    <section className="card mt-4 p-4">
      <h2 className="mb-2 font-semibold text-slate-900">{titulo}</h2>
      {children}
    </section>
  )
}
const Linha = ({ k, v }) => (
  <div className="flex justify-between gap-4 py-0.5 text-sm"><dt className="text-slate-500">{k}</dt><dd className="text-right text-slate-900">{v ?? '—'}</dd></div>
)

export default function AdminEncomendaDetalhe() {
  const { id } = useParams()
  const { data: p, loading, erro, recarregar } = useAsync(() => pedidosAdmin.detalhe(id), [id])
  useTitulo(p ? p.codigo : 'Encomenda')

  const [msg, setMsg] = useState(null)       // { tipo: 'ok' | 'erro', texto }
  const [nota, setNota] = useState('')
  const [dias, setDias] = useState('')
  const [aTrabalhar, setATrabalhar] = useState(false)
  const [foto, setFoto] = useState(null)     // blob URL da foto do BI
  const [linkWa, setLinkWa] = useState(null)
  const fotoRef = useRef(null)

  // A foto do BI é libertada da memória ao sair da página
  useEffect(() => { fotoRef.current = foto }, [foto])
  useEffect(() => () => { if (fotoRef.current) URL.revokeObjectURL(fotoRef.current) }, [])
  // RN07: sem prazo definido, sugere o da zona (o admin pode mudar)
  useEffect(() => {
    if (p?.prazoEntregaDias) setDias(String(p.prazoEntregaDias))
    else if (p?.prazoSugeridoDias) setDias((d) => d || String(p.prazoSugeridoDias))
  }, [p?.prazoEntregaDias, p?.prazoSugeridoDias])

  async function executar(acao, sucesso) {
    setATrabalhar(true)
    setMsg(null)
    try {
      await acao()
      if (sucesso) setMsg({ tipo: 'ok', texto: sucesso })
      recarregar()
    } catch (e) {
      setMsg({ tipo: 'erro', texto: e.message })
    } finally {
      setATrabalhar(false)
    }
  }

  const mudarEstado = (novo) => {
    if (novo === 'CANCELADO' && !window.confirm('Cancelar esta encomenda? O stock volta a ficar disponível.')) return
    executar(() => pedidosAdmin.alterarEstado(p.id, novo, nota).then(() => setNota('')), `Estado alterado para ${rotuloEstado(novo)}.${p.cliente.email ? ' O cliente vai receber um email.' : ''}`)
  }

  const guardarPrazo = () => {
    const n = Number(dias)
    if (!Number.isInteger(n) || n < 1 || n > 365) { setMsg({ tipo: 'erro', texto: 'Indique um prazo entre 1 e 365 dias.' }); return }
    executar(() => pedidosAdmin.definirPrazo(p.id, n), 'Prazo guardado.')
  }

  async function enviarWhatsApp() {
    // abre a janela já (clique do utilizador) para o navegador não a bloquear; o link chega a seguir
    const w = window.open('', '_blank')
    setLinkWa(null)
    await executar(async () => {
      try {
        const r = await pedidosAdmin.whatsappCliente(p.id)
        const destino = escolherLink(r, navigator.userAgent)
        if (w) { w.opener = null; w.location.href = destino } else setLinkWa(destino)
      } catch (e) { if (w) w.close(); throw e }
    }, 'Mensagem preparada no WhatsApp.')
  }

  async function verFoto() {
    setMsg(null)
    try { setFoto(await pedidosAdmin.fotoBi(p.id)) } catch (e) { setMsg({ tipo: 'erro', texto: e.message }) }
  }
  const ocultarFoto = () => { if (foto) URL.revokeObjectURL(foto); setFoto(null) }

  if (erro) {
    return (
      <div>
        <Link to="/admin/encomendas" className="link text-sm">← Encomendas</Link>
        <p role="alert" className="alert-error mt-3">{erro.status === 404 ? 'Encomenda não encontrada.' : erro.message}</p>
      </div>
    )
  }
  if (loading && !p) return <div className="space-y-3" aria-hidden="true"><div className="skeleton h-16" /><div className="skeleton h-48" /></div>
  if (!p) return null

  return (
    <div className="mx-auto max-w-3xl">
      <Link to="/admin/encomendas" className="link text-sm">← Encomendas</Link>
      <div className="mt-2 flex flex-wrap items-center gap-3">
        <h1 className="page-title">{p.codigo}</h1>
        <span className={`badge ${classeEstado(p.estado)}`}>{rotuloEstado(p.estado)}</span>
        <span className="text-sm text-slate-500">{formatarData(p.criadoEm)}</span>
      </div>
      {msg && <p role={msg.tipo === 'erro' ? 'alert' : 'status'} className={`mt-3 ${msg.tipo === 'erro' ? 'alert-error' : 'alert-ok'}`}>{msg.texto}</p>}

      <Seccao titulo="Cliente">
        <dl>
          <Linha k="Nome" v={p.cliente.nome} />
          <Linha k="Telefone (WhatsApp)" v={p.cliente.telefone} />
          <Linha k="Email" v={p.cliente.email} />
          <Linha k="Número do BI" v={p.cliente.numeroBi} />
        </dl>
        <div className="mt-3">
          {foto ? (
            <div>
              <img src={foto} alt="Foto do BI do cliente" className="max-h-96 rounded-lg border border-slate-200" />
              <button type="button" className="btn-outline mt-2" onClick={ocultarFoto}>Ocultar foto</button>
            </div>
          ) : (
            <button type="button" className="btn-outline" disabled={!p.temFotoBi} onClick={verFoto}>
              {p.temFotoBi ? 'Ver foto do BI' : 'Sem foto do BI'}
            </button>
          )}
        </div>
      </Seccao>

      <Seccao titulo="Produto e valores">
        {p.itens.map((i, k) => (
          <div key={k} className="flex justify-between gap-4 text-sm">
            <span>{i.quantidade} × {i.nomeProduto} <span className="text-slate-500">({formatMZN(i.precoUnitario)})</span></span>
            <span>{formatMZN(i.totalLinha)}</span>
          </div>
        ))}
        <dl className="mt-2 border-t border-slate-200 pt-2">
          <Linha k="Subtotal" v={formatMZN(p.subtotal)} />
          <Linha k="Taxa de entrega" v={formatMZN(p.taxaEntrega)} />
          <div className="flex justify-between pt-1 font-semibold"><dt>Total</dt><dd className="price text-lg">{formatMZN(p.total)}</dd></div>
        </dl>
      </Seccao>

      <Seccao titulo="Entrega">
        <p className="text-sm">{p.bairro}, {p.cidade} ({p.provincia})</p>
        {p.enderecoDetalhe && <p className="text-sm text-slate-500">{p.enderecoDetalhe}</p>}
        <div className="mt-3 flex flex-wrap items-end gap-3">
          <div>
            <label htmlFor="dias" className="label">Prazo de entrega (dias)</label>
            <input id="dias" type="number" min="1" max="365" inputMode="numeric" className="input !w-32"
              value={dias} onChange={(e) => setDias(e.target.value)} disabled={['ENTREGUE', 'CANCELADO'].includes(p.estado)} />
          </div>
          <button type="button" className="btn-primary" disabled={aTrabalhar || ['ENTREGUE', 'CANCELADO'].includes(p.estado)} onClick={guardarPrazo}>Guardar prazo</button>
          <button type="button" className="btn-accent" disabled={aTrabalhar || !p.prazoEntregaDias} onClick={enviarWhatsApp}
            title={p.prazoEntregaDias ? '' : 'Defina primeiro o prazo'}>Enviar WhatsApp ao cliente</button>
        </div>
        {!p.prazoEntregaDias && (
          <p className="mt-2 text-xs text-slate-500">
            {p.prazoSugeridoDias ? `Prazo sugerido para esta zona: ${p.prazoSugeridoDias} dias. ` : ''}O WhatsApp só fica disponível depois de guardar o prazo.
          </p>
        )}
        {linkWa && <p className="mt-2 text-sm">O navegador bloqueou a janela. <a className="link" href={linkWa} target="_blank" rel="noopener noreferrer">Abrir WhatsApp</a></p>}
      </Seccao>

      <Seccao titulo="Estado da encomenda">
        {p.transicoesPermitidas.length === 0 ? (
          <p className="text-sm text-slate-500">Encomenda finalizada: já não é possível alterar o estado.</p>
        ) : (
          <>
            <p className="mb-3 text-sm text-slate-600">
              {p.cliente.email
                ? `O cliente (${p.cliente.email}) recebe um email a cada mudança de estado.`
                : 'O cliente não indicou email, por isso não recebe avisos por email.'}
            </p>
            <label htmlFor="nota" className="label">Nota (opcional)</label>
            <input id="nota" className="input" maxLength={255} value={nota} onChange={(e) => setNota(e.target.value)} />
            <div className="mt-3 flex flex-wrap gap-2">
              {p.transicoesPermitidas.map((e) => (
                <button key={e} type="button" disabled={aTrabalhar} onClick={() => mudarEstado(e)}
                  className={e === 'CANCELADO' ? 'btn-outline !border-red-300 !text-red-700 hover:!bg-red-50' : 'btn-primary'}>
                  {rotuloAcao(e)}
                </button>
              ))}
            </div>
          </>
        )}
      </Seccao>

      <Seccao titulo="Histórico">
        <ul className="space-y-1 text-sm">
          {p.historico.map((h, k) => (
            <li key={k}>
              <span className="text-slate-500">{formatarData(h.alteradoEm)}</span> · {h.estadoAnterior ? `${rotuloEstado(h.estadoAnterior)} → ` : ''}<b>{rotuloEstado(h.estadoNovo)}</b>
              <span className="text-slate-500"> · {h.alteradoPor}{h.nota ? ` · ${h.nota}` : ''}</span>
            </li>
          ))}
        </ul>
      </Seccao>

      <Seccao titulo="Notificações">
        {p.notificacoes.length === 0 ? <p className="text-sm text-slate-500">Ainda não há notificações registadas (os avisos chegam alguns segundos depois da encomenda).</p> : (
          <ul className="space-y-1 text-sm">
            {p.notificacoes.map((n, k) => (
              <li key={k}>
                <b>{n.canal === 'EMAIL' ? 'Email' : 'WhatsApp'}</b> · {n.destinatario ?? '—'} ·{' '}
                <span className={n.estado === 'FALHADA' ? 'font-semibold text-red-600' : 'text-green-700'}>{n.estado === 'FALHADA' ? 'Falhou' : 'Enviada'}</span>
                {n.erro && <span className="text-slate-500"> · {n.erro}</span>}
              </li>
            ))}
          </ul>
        )}
      </Seccao>
    </div>
  )
}
