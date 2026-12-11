
import { LOJA } from '../lib/loja'

export default function Footer() {
  const ano = new Date().getFullYear()

  return (
    <footer className="mt-12 bg-slate-900">
      <div className="border-t border-slate-800">
        <div className="mx-auto flex max-w-6xl flex-col gap-2 px-4 py-4 text-xs text-slate-400 sm:flex-row sm:items-center sm:justify-between">

          <p>
            © {ano} {LOJA.nome}. Todos os direitos reservados.
          </p>

          <p>
            Os dados e a foto do BI são usados apenas para validar a encomenda.
          </p>

          <p>
            Desenvolvido por{' '}
            <span className="font-medium text-slate-200">
              {LOJA.desenvolvedor}
            </span>
          </p>

        </div>
      </div>
    </footer>
  )
}
