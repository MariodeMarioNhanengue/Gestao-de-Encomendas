
import { Link } from 'react-router-dom'
import { LOJA } from '../lib/loja'

export default function Sobre() {
  return (
    <main className="page py-10">
      <div className="mx-auto max-w-4xl">

        <Link to="/" className="link text-sm">
          ← Voltar ao início
        </Link>

        <h1 className="mt-6 text-3xl font-bold text-slate-900">
          Sobre nós
        </h1>

        <div className="mt-6 rounded-xl bg-white p-6 shadow-sm">
          <h2 className="text-xl font-semibold">
            {LOJA.nome}
          </h2>

          <p className="mt-4 leading-7 text-slate-600">
            {LOJA.descricao}
          </p>

          <p className="mt-4 leading-7 text-slate-600">
            Trabalhamos para proporcionar uma experiência simples e
            prática na compra de telefones, acessórios e pastas.
          </p>

          <p className="mt-4 leading-7 text-slate-600">
            Realizamos entregas em {LOJA.zonasEntrega}.
          </p>

          <Link to="/categoria" className="btn-accent mt-6 inline-block">
            Explorar produtos
          </Link>
        </div>

      </div>
    </main>
  )
}
