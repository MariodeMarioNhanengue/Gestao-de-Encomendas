import { test } from 'node:test'
import assert from 'node:assert/strict'
import { otimizarImagem, srcSetImagem } from './imagens.js'

const cloud = 'https://res.cloudinary.com/mixcenter/image/upload/v1700000000/produtos/abc.jpg'

test('imagens do Cloudinary pedem WebP/AVIF automático na largura certa', () => {
  assert.equal(otimizarImagem(cloud, 480),
    'https://res.cloudinary.com/mixcenter/image/upload/f_auto,q_auto,c_limit,w_480/v1700000000/produtos/abc.jpg')
})

test('outros endereços ficam como estão', () => {
  for (const u of ['http://localhost:1111/uploads/a.jpg', 'https://exemplo.com/a.jpg', '/logo.png', '', null, undefined]) {
    assert.equal(otimizarImagem(u, 480), u)
    assert.equal(srcSetImagem(u, 480), undefined)
  }
})

test('não repete transformações que já existem no endereço', () => {
  const ja = 'https://res.cloudinary.com/mixcenter/image/upload/w_100/v1/abc.jpg'
  assert.equal(otimizarImagem(ja, 480), ja)
})

test('srcset tem a largura pedida e o dobro', () => {
  const s = srcSetImagem(cloud, 320)
  assert.match(s, /w_320\/v1700000000\/produtos\/abc\.jpg 320w/)
  assert.match(s, /w_640\/v1700000000\/produtos\/abc\.jpg 640w/)
})
