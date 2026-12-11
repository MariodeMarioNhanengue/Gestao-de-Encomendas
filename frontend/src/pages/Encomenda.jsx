import { useEffect, useRef, useState } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { catalogo, encomenda, formatMZN } from '../services/api'
import { useAsync, useTitulo } from '../hooks/useAsync'
import { calcularSubtotal, validarQuantidade } from '../lib/catalogo'
import { validarFormulario } from '../lib/encomenda'
import ImagemProduto from '../components/ImagemProduto.jsx'
import QuantitySelector from '../components/QuantitySelector.jsx'
import { Erro, Vazio } from '../components/Estados.jsx'

function Campo({ id, label, erro, ajuda, children }) {
  return (
    <div>
      <label htmlFor={id} className="label">{label}</label>
      {children}
      {ajuda && !erro && <p id={`${id}-ajuda`} className="mt-1 text-xs text-slate-500">{ajuda}</p>}
      {erro && <p id={`${id}-erro`} role="alert" className="mt-1 text-sm font-medium text-red-600">{erro}</p>}
    </div>
  )
}

const aria = (id, erro, ajuda) => ({
  id, 'aria-invalid': !!erro,
  'aria-describedby': erro ? `${id}-erro` : ajuda ? `${id}-ajuda` : undefined,
})

function Linha({ rotulo, valor, forte }) {
  return (
    <div className={`flex items-baseline justify-between gap-4 ${forte ? 'border-t border-slate-200 pt-3' : 'text-sm text-slate-600'}`}>
      <dt className={forte ? 'font-semibold text-slate-900' : ''}>{rotulo}</dt>
      <dd className={forte ? 'price text-2xl' : ''}>{valor}</dd>
    </div>
  )
}

function Formulario({ produto, zonas }) {
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const inicial = /^\d+$/.test(params.get('qtd') ?? '') ? params.get('qtd') : '1'

  const [qtd, setQtd] = useState(inicial)
  const [v, setV] = useState({
    nomeCompleto: '', numeroBi: '', telefone: '', temWhatsapp: false, email: '',
    zonaId: zonas.length === 1 ? String(zonas[0].id) : '', bairro: '', enderecoDetalhe: '', consentimento: false,
  })
  const [foto, setFoto] = useState(null)
  const [preview, setPreview] = useState(null)
  const [erros, setErros] = useState({})
  const [erroGeral, setErroGeral] = useState('')
  const [passo, setPasso] = useState('dados') // 'dados' | 'resumo'
  const [resumo, setResumo] = useState(null)
  const [aEnviar, setAEnviar] = useState(false)
  const topo = useRef(null)

  const limite = produto.limiteQuantidade
  const q = validarQuantidade(qtd, limite)

  // Pré-visualização da foto do BI (só no navegador; é libertada ao trocar ou sair)
  useEffect(() => {
    if (!foto) { setPreview(null); return }
    const url = URL.createObjectURL(foto)
    setPreview(url)
    return () => URL.revokeObjectURL(url)
  }, [foto])

  const set = (campo) => (e) => {
    const valor = e.target.type === 'checkbox' ? e.target.checked : e.target.value
    setV((x) => ({ ...x, [campo]: valor }))
    if (erros[campo]) setErros((x) => ({ ...x, [campo]: undefined }))
  }
  const zona = zonas.find((z) => String(z.id) === String(v.zonaId))
  const subtotal = q.ok ? calcularSubtotal(produto.preco, q.quantidade) : null

  function mostrarErroServidor(err) {
    setErroGeral(err.message)
    if (err.campos) { setErros(err.campos); setPasso('dados') }
    topo.current?.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }

  async function continuar(e) {
    e.preventDefault()
    setErroGeral('')
    const e1 = validarFormulario({ ...v, foto })
    if (!q.ok) e1.quantidade = q.erro
    setErros(e1)
    const primeiro = Object.keys(e1)[0]
    if (primeiro) {
      document.getElementById(primeiro === 'fotoBi' ? 'fotoBi' : primeiro === 'quantidade' ? 'qtd-ajuda' : primeiro)?.focus()
      return
    }
    setAEnviar(true)
    try {
      setResumo(await encomenda.orcamento(produto.id, q.quantidade, v.zonaId)) // RN14: números do servidor
      setPasso('resumo')
      window.scrollTo(0, 0)
    } catch (err) {
      mostrarErroServidor(err)
    } finally {
      setAEnviar(false)
    }
  }

  async function confirmar() {
    if (aEnviar) return // evita encomendas duplicadas por duplo clique
    setAEnviar(true)
    setErroGeral('')
    const fd = new FormData() // nunca se envia preço nem total
    fd.append('produtoId', produto.id)
    fd.append('quantidade', q.quantidade)
    fd.append('nomeCompleto', v.nomeCompleto.trim())
    fd.append('numeroBi', v.numeroBi)
    fd.append('telefone', v.telefone)
    fd.append('temWhatsapp', String(v.temWhatsapp))
    if (v.email.trim()) fd.append('email', v.email.trim())
    fd.append('zonaId', v.zonaId)
    fd.append('bairro', v.bairro.trim())
    if (v.enderecoDetalhe.trim()) fd.append('enderecoDetalhe', v.enderecoDetalhe.trim())
    fd.append('consentimento', String(v.consentimento))
    fd.append('fotoBi', foto)
    try {
      const pedido = await encomenda.criar(fd)
      navigate(`/encomenda/${pedido.codigo}`, { replace: true, state: { pedido } })
    } catch (err) {
      mostrarErroServidor(err)
      setAEnviar(false)
    }
  }

  const foto1 = produto.imagens?.[0]
  const Produto = (
    <div className="flex gap-3">
      <div className="h-16 w-16 shrink-0 overflow-hidden rounded-lg bg-slate-100">
        <ImagemProduto src={foto1?.url} alt="" largura={128} sizes="64px" className="h-full w-full object-cover" />
      </div>
      <div className="min-w-0">
        <p className="line-clamp-2 font-semibold text-slate-900">{produto.nome}</p>
        <p className="text-sm text-slate-500">{formatMZN(produto.preco)} por unidade</p>
      </div>
    </div>
  )

  if (passo === 'resumo' && resumo) {
    return (
      <div className="mx-auto max-w-xl" ref={topo}>
        <h1 className="page-title">Confirme a sua encomenda</h1>
        <p className="mt-1 text-sm text-slate-600">Reveja os dados. Só fica registada depois de confirmar.</p>
        {erroGeral && <p role="alert" className="alert-error mt-4">{erroGeral}</p>}

        <div className="card mt-4 space-y-4 p-4">
          {Produto}
          <dl className="space-y-2 border-t border-slate-200 pt-4">
            <Linha rotulo="Preço unitário" valor={formatMZN(resumo.precoUnitario)} />
            <Linha rotulo="Quantidade" valor={resumo.quantidade} />
            <Linha rotulo="Subtotal" valor={formatMZN(resumo.subtotal)} />
            <Linha rotulo={`Taxa de entrega (${resumo.zona.cidade})`} valor={formatMZN(resumo.taxaEntrega)} />
            <Linha rotulo="Total a pagar" valor={formatMZN(resumo.total)} forte />
          </dl>
        </div>

        <div className="card mt-4 space-y-1 p-4 text-sm">
          <p className="font-semibold text-slate-900">Entrega</p>
          <p>{resumo.zona.cidade}, {resumo.zona.provincia}</p>
          <p>{v.bairro}{v.enderecoDetalhe ? ` · ${v.enderecoDetalhe}` : ''}</p>
          <p className="pt-2 font-semibold text-slate-900">Contacto</p>
          <p>{v.nomeCompleto} · {v.telefone}</p>
        </div>

        <div className="mt-5 flex flex-col-reverse gap-3 sm:flex-row sm:justify-between">
          <button type="button" className="btn-outline" disabled={aEnviar} onClick={() => { setPasso('dados'); window.scrollTo(0, 0) }}>
            Voltar e editar
          </button>
          <button type="button" className="btn-accent !py-3 !text-base" disabled={aEnviar} onClick={confirmar}>
            {aEnviar ? 'A enviar…' : 'Confirmar encomenda'}
          </button>
        </div>
      </div>
    )
  }

  return (
    <form onSubmit={continuar} noValidate className="mx-auto max-w-xl" ref={topo}>
      <h1 className="page-title">Encomendar</h1>
      <div className="card mt-4 p-4">{Produto}</div>
      {erroGeral && <p role="alert" className="alert-error mt-4">{erroGeral}</p>}

      <section className="card mt-4 space-y-3 p-4">
        <h2 className="font-semibold">Quantidade</h2>
        <QuantitySelector valor={qtd} onChange={(t) => { setQtd(t); setErros((x) => ({ ...x, quantidade: undefined })) }}
          limite={limite} quantidade={q.quantidade} invalido={!q.ok} />
        <p id="qtd-ajuda" tabIndex={-1} role={q.erro ? 'alert' : undefined}
          className={`text-sm ${q.erro ? 'font-medium text-red-600' : 'text-slate-500'}`}>
          {q.erro ?? `Máximo de ${limite} ${limite === 1 ? 'unidade' : 'unidades'} por encomenda.`}
        </p>
        <p className="text-sm text-slate-600" aria-live="polite">
          Subtotal: <span className="price text-lg">{q.ok ? formatMZN(subtotal) : '—'}</span>
          {zona && q.ok && <span className="block text-xs text-slate-500">+ taxa de entrega {formatMZN(zona.taxaEntrega)} · o total final é confirmado no passo seguinte</span>}
        </p>
      </section>

      <section className="card mt-4 space-y-4 p-4">
        <h2 className="font-semibold">Os seus dados</h2>
        <Campo id="nomeCompleto" label="Nome completo" erro={erros.nomeCompleto}>
          <input {...aria('nomeCompleto', erros.nomeCompleto)} className="input" autoComplete="name" value={v.nomeCompleto} onChange={set('nomeCompleto')} maxLength={150} />
        </Campo>
        <Campo id="numeroBi" label="Número do BI" erro={erros.numeroBi} ajuda="12 dígitos e 1 letra, ex.: 110100123456A">
          <input {...aria('numeroBi', erros.numeroBi, true)} className="input uppercase" autoComplete="off" value={v.numeroBi} onChange={set('numeroBi')} maxLength={20} />
        </Campo>
        <Campo id="telefone" label="Telefone (WhatsApp)" erro={erros.telefone} ajuda="Ex.: 84 123 4567">
          <input {...aria('telefone', erros.telefone, true)} className="input" type="tel" inputMode="tel" autoComplete="tel" value={v.telefone} onChange={set('telefone')} maxLength={20} />
        </Campo>
        <div>
          <label className="flex items-start gap-2 text-sm text-slate-700">
            <input id="temWhatsapp" type="checkbox" className="mt-0.5 h-4 w-4" checked={v.temWhatsapp} onChange={set('temWhatsapp')}
              aria-invalid={!!erros.temWhatsapp} aria-describedby={erros.temWhatsapp ? 'temWhatsapp-erro' : undefined} />
            Este número tem WhatsApp
          </label>
          {erros.temWhatsapp && <p id="temWhatsapp-erro" role="alert" className="mt-1 text-sm font-medium text-red-600">{erros.temWhatsapp}</p>}
        </div>
        <Campo id="email" label="Email (opcional)" erro={erros.email} ajuda="Se indicar, enviamos-lhe por email as atualizações da encomenda.">
          <input {...aria('email', erros.email, true)} className="input" type="email" autoComplete="email" value={v.email} onChange={set('email')} maxLength={150} />
        </Campo>
      </section>

      <section className="card mt-4 space-y-4 p-4">
        <h2 className="font-semibold">Local de entrega</h2>
        <Campo id="zonaId" label="Zona" erro={erros.zonaId} ajuda="De momento entregamos em Maputo Cidade e Matola.">
          <select {...aria('zonaId', erros.zonaId, true)} className="input" value={v.zonaId} onChange={set('zonaId')}>
            <option value="">Escolha a zona…</option>
            {zonas.map((z) => (
              <option key={z.id} value={z.id}>{z.cidade} ({z.provincia}) · taxa {formatMZN(z.taxaEntrega)}</option>
            ))}
          </select>
        </Campo>
        <Campo id="bairro" label="Bairro" erro={erros.bairro}>
          <input {...aria('bairro', erros.bairro)} className="input" autoComplete="address-level3" value={v.bairro} onChange={set('bairro')} maxLength={120} />
        </Campo>
        <Campo id="enderecoDetalhe" label="Ponto de referência (opcional)" erro={erros.enderecoDetalhe}>
          <input {...aria('enderecoDetalhe', erros.enderecoDetalhe)} className="input" value={v.enderecoDetalhe} onChange={set('enderecoDetalhe')} maxLength={255} />
        </Campo>
      </section>

      <section className="card mt-4 space-y-4 p-4">
        <h2 className="font-semibold">Foto do BI</h2>
        <Campo id="fotoBi" label="Foto do BI (JPG ou PNG, até 5 MB)" erro={erros.fotoBi}
          ajuda="Serve só para validar a encomenda. Fica guardada de forma privada e só a equipa autorizada a vê.">
          <input {...aria('fotoBi', erros.fotoBi, true)} type="file" accept="image/jpeg,image/png"
            className="mt-1 block w-full text-sm file:mr-3 file:rounded-lg file:border-0 file:bg-brand-50 file:px-3 file:py-2 file:font-semibold file:text-brand-700"
            onChange={(e) => { setFoto(e.target.files?.[0] ?? null); setErros((x) => ({ ...x, fotoBi: undefined })) }} />
        </Campo>
        {preview && !erros.fotoBi && <img src={preview} alt="Pré-visualização da foto do BI" className="max-h-40 rounded-lg border border-slate-200" />}
        <div>
          <label className="flex items-start gap-2 text-sm text-slate-700">
            <input id="consentimento" type="checkbox" className="mt-0.5 h-4 w-4" checked={v.consentimento} onChange={set('consentimento')}
              aria-invalid={!!erros.consentimento} aria-describedby={erros.consentimento ? 'consentimento-erro' : undefined} />
            Autorizo o tratamento do meu BI e da foto do BI para validar esta encomenda e a entrega. Os dados são guardados em segurança e eliminados depois do prazo de conservação.
          </label>
          {erros.consentimento && <p id="consentimento-erro" role="alert" className="mt-1 text-sm font-medium text-red-600">{erros.consentimento}</p>}
        </div>
      </section>

      <button type="submit" className="btn-accent mt-5 w-full !py-3 !text-base" disabled={aEnviar}>
        {aEnviar ? 'A calcular…' : 'Continuar'}
      </button>
    </form>
  )
}

export default function Encomenda() {
  const { id } = useParams()
  const { data, loading, erro, recarregar } = useAsync(
    () => Promise.all([catalogo.produto(id), encomenda.zonas()]), [id])
  useTitulo('Encomendar')

  if (erro?.status === 404) {
    return (
      <div className="page">
        <Vazio titulo="Produto não encontrado" texto="Este produto não existe ou já não está disponível.">
          <Link to="/" className="btn-primary mt-4">Voltar ao início</Link>
        </Vazio>
      </div>
    )
  }
  if (erro) return <div className="page"><Erro mensagem={erro.message} onRetry={recarregar} /></div>
  if (loading || !data) {
    return <div className="page mx-auto max-w-xl space-y-4" aria-hidden="true"><div className="skeleton h-24" /><div className="skeleton h-64" /></div>
  }

  const [produto, zonas] = data
  if (!produto.disponivel) {
    return (
      <div className="page">
        <Vazio titulo="Produto esgotado" texto="De momento não há stock deste produto.">
          <Link to={`/produto/${produto.id}`} className="btn-primary mt-4">Voltar ao produto</Link>
        </Vazio>
      </div>
    )
  }
  if (zonas.length === 0) {
    return <div className="page"><Vazio titulo="Entregas indisponíveis" texto="Não há zonas de entrega ativas. Tente mais tarde." /></div>
  }
  return <div className="page"><Formulario key={produto.id} produto={produto} zonas={zonas} /></div>
}
