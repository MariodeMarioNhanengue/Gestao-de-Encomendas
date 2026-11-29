import { test } from 'node:test'
import assert from 'node:assert/strict'
import { LOJA, telefoneBonito, linkTel, linkWhatsApp, linkEmail } from './loja.js'
import { normalizarTelefone } from './encomenda.js'

test('o telefone da loja é um número moçambicano válido', () => {
  assert.equal(normalizarTelefone(LOJA.telefone), LOJA.telefone)
})

test('telefone para mostrar e links', () => {
  assert.equal(telefoneBonito('+258845529830'), '+258 84 552 9830')
  assert.equal(telefoneBonito('abc'), 'abc')
  assert.equal(linkTel('+258845529830'), 'tel:+258845529830')
  assert.equal(linkWhatsApp('+258845529830'), 'https://wa.me/258845529830')
  assert.equal(linkWhatsApp('+258845529830', 'Olá!'), 'https://wa.me/258845529830?text=Ol%C3%A1!')
  assert.equal(linkEmail('a@b.com'), 'mailto:a@b.com')
})

test('o email da loja tem um formato válido', () => {
  assert.match(LOJA.email, /^[^\s@]+@[^\s@]+\.[^\s@]+$/)
})
