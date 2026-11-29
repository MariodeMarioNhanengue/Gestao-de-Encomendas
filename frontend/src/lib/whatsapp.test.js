import { test } from 'node:test'
import assert from 'node:assert/strict'
import { escolherLink } from './whatsapp.js'

const r = { link: 'https://wa.me/258841234567?text=x', linkWeb: 'https://web.whatsapp.com/send?phone=258841234567&text=x' }

test('no computador vai direto ao WhatsApp Web', () => {
  assert.equal(escolherLink(r, 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) Chrome/120'), r.linkWeb)
  assert.equal(escolherLink(r, ''), r.linkWeb)
})

test('no telemóvel usa o link wa.me', () => {
  assert.equal(escolherLink(r, 'Mozilla/5.0 (Linux; Android 13) Chrome/120 Mobile'), r.link)
  assert.equal(escolherLink(r, 'Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X)'), r.link)
})

test('sem linkWeb cai para o wa.me', () => {
  assert.equal(escolherLink({ link: r.link }, 'Windows'), r.link)
})
