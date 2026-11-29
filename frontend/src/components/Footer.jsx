import { Link } from 'react-router-dom'
import { catalogo } from '../services/api'
import { useAsync } from '../hooks/useAsync'
import { LOJA, linkEmail, linkTel, linkWhatsApp, telefoneBonito } from '../lib/loja'

const ligacao = 'text-slate-300 transition hover:text-white hover:underline'

export default function Footer() {
  const { data: categorias } = useAsync(() => catalogo.categorias(), [])
  const ano = new Date().getFullYear()

  return (
    <footer className="mt-12 bg-slate-900 text-sm text-slate-300">
      <div className="mx-auto grid max-w-6xl gap-8 px-4 py-10 sm:grid-cols-2 lg:grid-cols-4">
        <section aria-labelledby="rodape-loja">
          <h2 id="rodape-loja" className="text-lg font-bold text-white">{LOJA.nome}</h2>
          <p className="mt-2">{LOJA.descricao}</p>
          <p className="mt-2">Entregas em {LOJA.zonasEntrega}.</p>
        </section>

        <nav aria-labelledby="rodape-nav">
          <h2 id="rodape-nav" className="font-semibold text-white">Navegação</h2>
          <ul className="mt-2 space-y-1.5">
            <li><Link to="/" className={ligacao}>Início</Link></li>
            {categorias?.slice(0, 5).map((c) => (
              <li key={c.id}><Link to={`/categoria/${c.slug}`} className={ligacao}>{c.nome}</Link></li>
            ))}
            <li><Link to="/consultar" className={ligacao}>Consultar encomenda</Link></li>
          </ul>
        </nav>

        <section aria-labelledby="rodape-como">
          <h2 id="rodape-como" className="font-semibold text-white">Como encomendar</h2>
          <ol className="mt-2 list-inside list-decimal space-y-1.5">
            <li>Escolha o produto e a quantidade.</li>
            <li>Preencha os seus dados e envie a foto do BI.</li>
            <li>Receba o código e acompanhe o estado.</li>
          </ol>
        </section>

        <address className="not-italic" aria-labelledby="rodape-contactos">
          <h2 id="rodape-contactos" className="font-semibold text-white">Contactos</h2>
          <ul className="mt-2 space-y-1.5">
            <li>Telefone: <a href={linkTel(LOJA.telefone)} className={ligacao}>{telefoneBonito(LOJA.telefone)}</a></li>
            <li>WhatsApp: <a href={linkWhatsApp(LOJA.telefone, 'Olá! Gostava de mais informações.')} target="_blank" rel="noopener noreferrer" className={ligacao}>Falar connosco</a></li>
            <li>Email: <a href={linkEmail(LOJA.email)} className={`${ligacao} break-all`}>{LOJA.email}</a></li>
          </ul>
        </address>
      </div>

      <div className="border-t border-slate-800">
        <div className="mx-auto flex max-w-6xl flex-col gap-1 px-4 py-4 text-xs text-slate-400 sm:flex-row sm:items-center sm:justify-between">
          <p>© {ano} {LOJA.nome}. Todos os direitos reservados.</p>
          <p>Os dados e a foto do BI são usados apenas para validar a encomenda.</p>
          <p>Desenvolvido por <span className="font-medium text-slate-200">{LOJA.desenvolvedor}</span></p>
        </div>
      </div>
    </footer>
  )
}
