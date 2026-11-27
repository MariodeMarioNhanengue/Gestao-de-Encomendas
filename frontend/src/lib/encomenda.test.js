import { test } from 'node:test'
import assert from 'node:assert/strict'
import { normalizarTelefone, normalizarBi, validarFotoBi, validarFormulario } from './encomenda.js'

test('telefone: aceita vários formatos e normaliza para +258', () => {
  for (const t of ['841234567', '84 123 4567', '+258841234567', '+258 84 123 4567', '258841234567', '00258841234567', '(84) 123-4567']) {
    assert.equal(normalizarTelefone(t), '+258841234567', t)
  }
})

test('telefone: recusa números inválidos (prefixo, tamanho, país)', () => {
  for (const t of ['', 'abc', '81123456', '8412345678', '881234567', '801234567', '+27841234567', '841234567x']) {
    assert.equal(normalizarTelefone(t), null, t)
  }
  assert.equal(normalizarTelefone(null), null)
})

test('BI: 12 dígitos e 1 letra, normalizado', () => {
  assert.equal(normalizarBi('110100123456A'), '110100123456A')
  assert.equal(normalizarBi(' 1101 0012 3456 a '), '110100123456A')
  for (const t of ['', '123', '110100123456', '11010012345A', '1101001234567A', '110100123456AB']) {
    assert.equal(normalizarBi(t), null, t)
  }
})

test('foto do BI: só JPG/PNG até 5 MB', () => {
  assert.equal(validarFotoBi(null), 'Envie a foto do BI.')
  assert.match(validarFotoBi({ type: 'image/webp', size: 100 }), /JPG ou PNG/)
  assert.match(validarFotoBi({ type: 'application/pdf', size: 100 }), /JPG ou PNG/)
  assert.match(validarFotoBi({ type: 'image/jpeg', size: 5 * 1024 * 1024 + 1 }), /5 MB/)
  assert.equal(validarFotoBi({ type: 'image/jpeg', size: 5 * 1024 * 1024 }), null)
  assert.equal(validarFotoBi({ type: 'image/png', size: 1000 }), null)
})

const valido = {
  nomeCompleto: 'Maria da Silva', numeroBi: '110100123456A', telefone: '84 123 4567', temWhatsapp: true,
  email: '', zonaId: '1', bairro: 'Polana', enderecoDetalhe: '', consentimento: true,
  foto: { type: 'image/jpeg', size: 1000 },
}

test('formulário válido não tem erros (email e referência são opcionais)', () => {
  assert.deepEqual(validarFormulario(valido), {})
})

test('formulário vazio devolve erro em cada campo obrigatório', () => {
  const e = validarFormulario({ ...valido, nomeCompleto: '', numeroBi: '', telefone: '', temWhatsapp: false, zonaId: '', bairro: '', foto: null, consentimento: false })
  assert.deepEqual(Object.keys(e).sort(), ['bairro', 'consentimento', 'fotoBi', 'nomeCompleto', 'numeroBi', 'telefone', 'temWhatsapp', 'zonaId'])
})

test('email só é validado quando preenchido', () => {
  assert.equal(validarFormulario({ ...valido, email: 'x@y.com' }).email, undefined)
  assert.ok(validarFormulario({ ...valido, email: 'isto-nao-e-email' }).email)
})
