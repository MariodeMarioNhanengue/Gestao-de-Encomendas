
import { Link } from 'react-router-dom'

const passos = [
  {
    numero: '01',
    titulo: 'Escolha o produto',
    descricao: 'Explore o catálogo, seleccione o produto pretendido e indique a quantidade.'
  },
  {
    numero: '02',
    titulo: 'Preencha os seus dados',
    descricao: 'Informe os seus dados pessoais e envie a foto do BI para validação da encomenda.'
  },
  {
    numero: '03',
    titulo: 'Receba o código',
    descricao: 'Depois de submeter a encomenda, receberá um código para acompanhar o processo.'
  },
  {
    numero: '04',
    titulo: 'Acompanhe a encomenda',
    descricao: 'Utilize o código recebido para consultar o estado da sua encomenda.'
  }
]

export default function ComoEncomendar() {
  return (
    <main className="page py-10">
      <div className="mx-auto max-w-4xl">

        <Link to="/" className="link text-sm">
          ← Voltar ao início
        </Link>

        <h1 className="mt-6 text-3xl font-bold text-slate-900">
          Como encomendar
        </h1>

        <p className="mt-3 text-slate-600">
          Fazer uma encomenda na nossa loja é simples. Siga os passos abaixo.
        </p>

        <div className="mt-8 space-y-4">
          {passos.map((passo) => (
            <div
              key={passo.numero}
              className="flex gap-5 rounded-xl bg-white p-6 shadow-sm"
            >
              <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full bg-brand-700 font-bold text-white">
                {passo.numero}
              </div>

              <div>
                <h2 className="font-semibold text-slate-900">
                  {passo.titulo}
                </h2>

                <p className="mt-2 leading-6 text-slate-600">
                  {passo.descricao}
                </p>
              </div>
            </div>
          ))}
        </div>

        <div className="mt-8 flex flex-wrap gap-3">
          <Link to="/" className="btn-accent">
            Ver produtos
          </Link>

          <Link to="/consultar" className="btn-accent">
            Consultar encomenda
          </Link>
        </div>

      </div>
    </main>
  )
}
