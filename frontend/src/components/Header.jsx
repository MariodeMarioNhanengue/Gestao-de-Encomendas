
import { useState } from 'react'
import { Link, NavLink } from 'react-router-dom'
import { catalogo } from '../services/api'
import { useAsync } from '../hooks/useAsync'

const pill = ({ isActive }) =>
  `whitespace-nowrap rounded-full px-3 py-1.5 text-sm font-medium transition ${
    isActive
      ? 'bg-accent-500 text-slate-900'
      : 'text-slate-600 hover:bg-slate-100 hover:text-slate-900'
  }`

const paginas = [
  { nome: 'Sobre', caminho: '/sobre' },
  { nome: 'Contactos', caminho: '/contactos' },
  { nome: 'Navegação', caminho: '/navegacao' },
  { nome: 'Como encomendar', caminho: '/como-encomendar' },
]

export default function Header() {
  const { data: categorias, loading } = useAsync(
    () => catalogo.categorias(),
    []
  )

  const [menuAberto, setMenuAberto] = useState(false)

  return (
    <header className="sticky top-0 z-50 border-b border-slate-200 bg-white/95 shadow-sm backdrop-blur">

      <div className="mx-auto max-w-6xl px-4">

        {/* PRIMEIRA LINHA: LOGÓTIPO E MENU */}
        <div className="flex items-center justify-between py-3">

          {/* Logótipo no canto superior esquerdo */}
          <Link
            to="/"
            aria-label="Mix Center - Início"
            className="shrink-0"
          >
            <img
              src="/logo.png"
              alt="Mix Center"
              width="120"
              height="40"
              style={{
                height: 40,
                width: 'auto',
                maxWidth: 'none'
              }}
            />
          </Link>

          {/* Menu no canto superior direito */}
          <div className="relative shrink-0">

            <button
              type="button"
              onClick={() => setMenuAberto((aberto) => !aberto)}
              aria-label={menuAberto ? 'Fechar menu' : 'Abrir menu'}
              aria-expanded={menuAberto}
              aria-controls="menu-principal"
              className="flex h-11 w-11 flex-col items-center justify-center gap-1.5 rounded-lg border border-slate-300 bg-white transition hover:bg-slate-100"
            >
              <span
                className={`h-0.5 w-6 bg-slate-800 transition-all ${
                  menuAberto ? 'translate-y-2 rotate-45' : ''
                }`}
              />

              <span
                className={`h-0.5 w-6 bg-slate-800 transition-all ${
                  menuAberto ? 'opacity-0' : ''
                }`}
              />

              <span
                className={`h-0.5 w-6 bg-slate-800 transition-all ${
                  menuAberto ? '-translate-y-2 -rotate-45' : ''
                }`}
              />
            </button>

            {/* Opções do menu */}
            {menuAberto && (
              <nav
                id="menu-principal"
                aria-label="Menu principal"
                className="absolute right-0 top-full mt-3 w-60 overflow-hidden rounded-xl border border-slate-200 bg-white py-2 shadow-xl"
              >
                {paginas.map((pagina) => (
                  <NavLink
                    key={pagina.caminho}
                    to={pagina.caminho}
                    onClick={() => setMenuAberto(false)}
                    className={({ isActive }) =>
                      `block px-5 py-3 text-sm font-medium transition ${
                        isActive
                          ? 'bg-slate-100 text-brand-700'
                          : 'text-slate-700 hover:bg-slate-50 hover:text-brand-700'
                      }`
                    }
                  >
                    {pagina.nome}
                  </NavLink>
                ))}
              </nav>
            )}

          </div>
        </div>

        {/* SEGUNDA LINHA: CATEGORIAS */}
        <nav
          aria-label="Categorias"
          className="no-scrollbar -mx-4 flex gap-1 overflow-x-auto border-t border-slate-100 px-4 py-2"
          style={{
            scrollbarWidth: 'thin',
            scrollbarColor: '#d1d5db transparent'
          }}
        >
          {loading &&
            [1, 2, 3].map((i) => (
              <span
                key={i}
                className="skeleton h-8 w-24 shrink-0 rounded-full"
                aria-hidden="true"
              />
            ))
          }

          {categorias?.map((c) => (
            <NavLink
              key={c.id}
              to={`/categoria/${c.slug}`}
              className={pill}
            >
              {c.nome}
            </NavLink>
          ))}
        </nav>

      </div>
    </header>
  )
}
