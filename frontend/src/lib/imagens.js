/**
 * Otimização de imagens (RNF03). As fotos de produtos em produção estão no Cloudinary, que as pode entregar
 * já redimensionadas e no melhor formato (WebP/AVIF): f_auto,q_auto,w_<largura>. Outros endereços ficam como estão.
 */
const CLOUDINARY = /^(https:\/\/res\.cloudinary\.com\/[^/]+\/image\/upload\/)(v\d+\/.+)$/

/** Endereço da imagem na largura pedida (px). Só mexe em imagens do Cloudinary que ainda não têm transformações. */
export function otimizarImagem(url, largura) {
  if (typeof url !== 'string') return url
  const m = CLOUDINARY.exec(url)
  return m ? `${m[1]}f_auto,q_auto,c_limit,w_${largura}/${m[2]}` : url
}

/** srcset com a largura pedida e o dobro (ecrãs de alta densidade). undefined se a imagem não for do Cloudinary. */
export function srcSetImagem(url, largura) {
  if (typeof url !== 'string' || !CLOUDINARY.test(url)) return undefined
  return `${otimizarImagem(url, largura)} ${largura}w, ${otimizarImagem(url, largura * 2)} ${largura * 2}w`
}
