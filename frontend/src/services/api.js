export const API_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:1111'
const TOKEN_KEY = 'admin_token'

export const getToken = () => localStorage.getItem(TOKEN_KEY)
export const setToken = (t) => localStorage.setItem(TOKEN_KEY, t)
export const clearToken = () => localStorage.removeItem(TOKEN_KEY)

async function request(path, options = {}, auth = false) {
  const headers = { ...(options.headers || {}) }
  if (auth && getToken()) headers.Authorization = `Bearer ${getToken()}`
  let res
  try {
    res = await fetch(`${API_URL}${path}`, { ...options, headers })
  } catch {
    const e = new Error('Não foi possível ligar ao servidor. Verifique a ligação e tente novamente.')
    e.status = 0
    throw e
  }
  if (res.status === 401 && auth) {
    clearToken()
    window.location.href = '/admin/login'
    throw new Error('Sessão expirada')
  }
  const body = res.status === 204 ? null : await res.json().catch(() => null)
  if (!res.ok) {
    const campos = body?.campos ? ' ' + Object.values(body.campos).join('; ') : ''
    const e = new Error((body?.erro ?? `Erro ${res.status}`) + campos)
    e.status = res.status
    e.campos = body?.campos ?? null // erros por campo (validação do servidor)
    throw e
  }
  return body
}

export const api = (path, options) => request(path, options, false)
export const adminApi = (path, options) => request(path, options, true)
export const ping = () => api('/api/ping')

// ---------- Catálogo público (Sprint 2) ----------
let categoriasCache = null
export const catalogo = {
  // As categorias são pedidas por vários componentes (header, páginas); guardamos a promessa.
  categorias: () => {
    if (!categoriasCache) {
      categoriasCache = api('/api/categories').catch((e) => { categoriasCache = null; throw e })
    }
    return categoriasCache
  },
  produtos: (slug) => api('/api/products' + (slug ? `?category=${encodeURIComponent(slug)}` : '')),
  produto: (id) => api(`/api/products/${encodeURIComponent(id)}`),
}

// ---------- Encomenda (Sprint 3) ----------
const q = encodeURIComponent
export const encomenda = {
  zonas: () => api('/api/delivery-zones'),
  // Resumo calculado pelo servidor (RN14): preço x quantidade + taxa da zona. Não grava nada.
  orcamento: (productId, quantity, zoneId) =>
    api(`/api/orders/quote?productId=${q(productId)}&quantity=${q(quantity)}&zoneId=${q(zoneId)}`),
  // formData: multipart com os dados e a foto do BI. Nunca se envia preço nem total.
  criar: (formData) => api('/api/orders', { method: 'POST', body: formData }),
  // RF09: o telefone vai no corpo (POST), nunca no endereço
  consultar: (codigo, telefone) => api('/api/orders/lookup', json('POST', { codigo, telefone })),
}

const json = (method, data) => ({
  method,
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify(data),
})

export const adminLogin = (email, password) => api('/api/admin/login', json('POST', { email, password }))

export const categoriasAdmin = {
  listar: () => adminApi('/api/admin/categories'),
  criar: (d) => adminApi('/api/admin/categories', json('POST', d)),
  atualizar: (id, d) => adminApi(`/api/admin/categories/${id}`, json('PUT', d)),
  ativar: (id, value) => adminApi(`/api/admin/categories/${id}/active?value=${value}`, { method: 'PATCH' }),
}

export const produtosAdmin = {
  listar: (categoryId) => adminApi('/api/admin/products' + (categoryId ? `?categoryId=${categoryId}` : '')),
  obter: (id) => adminApi(`/api/admin/products/${id}`),
  criar: (formData) => adminApi('/api/admin/products', { method: 'POST', body: formData }),
  atualizar: (id, formData) => adminApi(`/api/admin/products/${id}`, { method: 'PUT', body: formData }),
  ativar: (id, value) => adminApi(`/api/admin/products/${id}/active?value=${value}`, { method: 'PATCH' }),
  removerFoto: (id, imageId) => adminApi(`/api/admin/products/${id}/images/${imageId}`, { method: 'DELETE' }),
  fotoPrincipal: (id, imageId) => adminApi(`/api/admin/products/${id}/images/${imageId}/main`, { method: 'PATCH' }),
}

export const formatMZN = (v) =>
  new Intl.NumberFormat('pt-MZ', { style: 'currency', currency: 'MZN', useGrouping: 'always' }).format(v ?? 0)

// ---------- Encomendas no painel do admin (Sprint 4) ----------
const qs = (o) => {
  const p = new URLSearchParams()
  Object.entries(o).forEach(([k, v]) => { if (v !== '' && v != null) p.set(k, v) })
  const s = p.toString()
  return s ? `?${s}` : ''
}
export const pedidosAdmin = {
  listar: (filtros) => adminApi('/api/admin/orders' + qs(filtros)),
  contagens: () => adminApi('/api/admin/orders/counts'),
  dashboard: (days) => adminApi(`/api/admin/dashboard?days=${q(days)}`),
  detalhe: (id) => adminApi(`/api/admin/orders/${q(id)}`),
  alterarEstado: (id, estado, nota) =>
    adminApi(`/api/admin/orders/${q(id)}/status`, json('PATCH', { estado, nota: nota || null })),
  definirPrazo: (id, dias) => adminApi(`/api/admin/orders/${q(id)}/delivery-days`, json('PATCH', { dias })),
  whatsappCliente: (id) => adminApi(`/api/admin/orders/${q(id)}/notify-whatsapp`, { method: 'POST' }),
  // A foto do BI exige o token, por isso não pode ir num <img src>: pede-se com fetch e mostra-se como blob.
  fotoBi: async (id) => {
    let res
    try {
      res = await fetch(`${API_URL}/api/admin/orders/${q(id)}/id-photo`, { headers: { Authorization: `Bearer ${getToken()}` } })
    } catch {
      throw new Error('Não foi possível ligar ao servidor.')
    }
    if (res.status === 401) { clearToken(); window.location.href = '/admin/login'; throw new Error('Sessão expirada') }
    if (!res.ok) throw new Error(res.status === 404 ? 'Este pedido não tem foto do BI.' : `Erro ${res.status}`)
    return URL.createObjectURL(await res.blob())
  },
}
