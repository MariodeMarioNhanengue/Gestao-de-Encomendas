
import { Link } from 'react-router-dom'
import {
  LOJA,
  linkEmail,
  linkTel,
  linkWhatsApp,
  telefoneBonito
} from '../lib/loja'

export default function Contactos() {
  return (
    <main className="page py-10">
      <div className="mx-auto max-w-4xl">

        <Link to="/" className="link text-sm">
          ← Voltar ao início
        </Link>

        <h1 className="mt-6 text-3xl font-bold text-slate-900">
          Contactos
        </h1>

        <p className="mt-3 text-slate-600">
          Entre em contacto connosco para esclarecer dúvidas ou obter
          informações sobre os nossos produtos e encomendas.
        </p>

        <div className="mt-8 grid gap-4 sm:grid-cols-2">

          <div className="rounded-xl bg-white p-6 shadow-sm">
            <h2 className="font-semibold text-slate-900">Telefone</h2>
            <a
              href={linkTel(LOJA.telefone)}
              className="mt-3 block text-brand-700 hover:underline"
            >
              {telefoneBonito(LOJA.telefone)}
            </a>
          </div>

          <div className="rounded-xl bg-white p-6 shadow-sm">
            <h2 className="font-semibold text-slate-900">WhatsApp</h2>
            <a
              href={linkWhatsApp(LOJA.telefone, 'Olá! Gostava de mais informações.')}
              target="_blank"
              rel="noopener noreferrer"
              className="mt-3 inline-block text-brand-700 hover:underline"
            >
              Falar connosco
            </a>
          </div>

          <div className="rounded-xl bg-white p-6 shadow-sm sm:col-span-2">
            <h2 className="font-semibold text-slate-900">Email</h2>
            <a
              href={linkEmail(LOJA.email)}
              className="mt-3 block break-all text-brand-700 hover:underline"
            >
              {LOJA.email}
            </a>
          </div>

        </div>

      </div>
    </main>
  )
}
