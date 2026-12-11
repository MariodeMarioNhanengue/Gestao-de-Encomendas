
import { Link } from 'react-router-dom'

const links = [
  { nome: 'Página inicial', caminho: '/' },
  { nome: 'Consultar encomenda', caminho: '/consultar' },
  { nome: 'Sobre nós', caminho: '/sobre' },
  { nome: 'Contactos', caminho: '/contactos' },
  { nome: 'Como encomendar', caminho: '/como-encomendar' },
]

export default function Navegacao() {
  return (
    <main className="page py-10">
      <div className="mx-auto max-w-4xl">

        <Link to="/" className="link text-sm">
          ← Voltar ao início
        </Link>

        <h1 className="mt-6 text-3xl font-bold text-slate-900">
          Navegação
        </h1>

        <p className="mt-3 text-slate-600">
          Encontre facilmente as principais áreas da nossa loja.
        </p>

        <nav className="mt-8 overflow-hidden rounded-xl bg-white shadow-sm">
          {links.map((link) => (
            <Link
              key={link.caminho}
              to={link.caminho}
              className="flex items-center justify-between border-b border-slate-100 px-6 py-4 transition last:border-0 hover:bg-slate-50 hover:text-brand-700"
            >
              <span className="font-medium">{link.nome}</span>
              <span>→</span>
            </Link>
          ))}
        </nav>

      </div>
    </main>
  )
}
