import { useEffect } from 'react'
import { Routes, Route, Outlet, useLocation } from 'react-router-dom'
import Header from './components/Header.jsx'
import Footer from './components/Footer.jsx'
import Home from './pages/Home.jsx'
import Categoria from './pages/Categoria.jsx'
import Produto from './pages/Produto.jsx'
import ConsultaEncomenda from './pages/ConsultaEncomenda.jsx'
import Encomenda from './pages/Encomenda.jsx'
import EncomendaConcluida from './pages/EncomendaConcluida.jsx'
import AdminLogin from './pages/admin/AdminLogin.jsx'
import AdminLayout from './pages/admin/AdminLayout.jsx'
import AdminProdutos from './pages/admin/AdminProdutos.jsx'
import AdminProdutoForm from './pages/admin/AdminProdutoForm.jsx'
import AdminCategorias from './pages/admin/AdminCategorias.jsx'
import AdminDashboard from './pages/admin/AdminDashboard.jsx'
import AdminEncomendas from './pages/admin/AdminEncomendas.jsx'
import AdminEncomendaDetalhe from './pages/admin/AdminEncomendaDetalhe.jsx'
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
  )
}
