import { Suspense, lazy, useEffect } from 'react'
import { Routes, Route, Outlet, useLocation } from 'react-router-dom'
import Header from './components/Header.jsx'
import Footer from './components/Footer.jsx'
import Home from './pages/Home.jsx'
import Categoria from './pages/Categoria.jsx'
import Produto from './pages/Produto.jsx'
import ConsultaEncomenda from './pages/ConsultaEncomenda.jsx'
import Encomenda from './pages/Encomenda.jsx'
import EncomendaConcluida from './pages/EncomendaConcluida.jsx'
// O painel do admin só é descarregado quando alguém o abre: o site dos clientes fica mais leve (RNF03).
const AdminLogin = lazy(() => import('./pages/admin/AdminLogin.jsx'))
const AdminLayout = lazy(() => import('./pages/admin/AdminLayout.jsx'))
const AdminProdutos = lazy(() => import('./pages/admin/AdminProdutos.jsx'))
const AdminProdutoForm = lazy(() => import('./pages/admin/AdminProdutoForm.jsx'))
const AdminCategorias = lazy(() => import('./pages/admin/AdminCategorias.jsx'))
const AdminDashboard = lazy(() => import('./pages/admin/AdminDashboard.jsx'))
const AdminEncomendas = lazy(() => import('./pages/admin/AdminEncomendas.jsx'))
const AdminEncomendaDetalhe = lazy(() => import('./pages/admin/AdminEncomendaDetalhe.jsx'))
import Sobre from './pages/Sobre.jsx'
import Contactos from './pages/Contactos.jsx'
import Navegacao from './pages/Navegacao.jsx'
import ComoEncomendar from './pages/ComoEncomendar.jsx'
function PublicLayout() {
  const { pathname } = useLocation()
  useEffect(() => { window.scrollTo(0, 0) }, [pathname]) // nova página começa no topo
  return (
    <div className="flex min-h-screen flex-col bg-slate-50">
      <Header />
      <div className="flex-1"><Outlet /></div>
      <Footer />
    </div>
  )
}

export default function App() {
  return (
    <Suspense fallback={<div className="p-6" aria-busy="true"><div className="skeleton h-40" /></div>}>
    <Routes>
      <Route path="/admin/login" element={<AdminLogin />} />
      <Route path="/admin" element={<AdminLayout />}>
        <Route index element={<AdminProdutos />} />
        <Route path="dashboard" element={<AdminDashboard />} />
        <Route path="encomendas" element={<AdminEncomendas />} />
        <Route path="encomendas/:id" element={<AdminEncomendaDetalhe />} />
        <Route path="produtos/novo" element={<AdminProdutoForm />} />
        <Route path="produtos/:id" element={<AdminProdutoForm />} />
        <Route path="categorias" element={<AdminCategorias />} />
      </Route>
      <Route element={<PublicLayout />}>
        <Route path="/" element={<Home />} />
        <Route path="/categoria/:slug" element={<Categoria />} />
        <Route path="/produto/:id" element={<Produto />} />
        <Route path="/encomendar/:id" element={<Encomenda />} />
        <Route path="/encomenda/:codigo" element={<EncomendaConcluida />} />
        <Route path="/consultar" element={<ConsultaEncomenda />} />
        <Route path="*" element={<Home />} />
        <Route path="/sobre" element={<Sobre />} />
        <Route path="/contactos" element={<Contactos />} />
        <Route path="/navegacao" element={<Navegacao />} />
        <Route path="/como-encomendar" element={<ComoEncomendar />} />
      </Route>
    </Routes>
    </Suspense>
  )
}
