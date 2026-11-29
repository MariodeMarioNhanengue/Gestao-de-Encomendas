import { test } from 'node:test'
import assert from 'node:assert/strict'
import { normalizarCodigo, validarConsulta } from './consulta.js'

test('código: maiúsculas e sem espaços', () => {
  assert.equal(normalizarCodigo(' enc-2026-000007 '), 'ENC-2026-000007')
  assert.equal(normalizarCodigo(null), '')
})

test('consulta válida', () => {
  assert.deepEqual(validarConsulta({ codigo: 'enc-2026-000007', telefone: '84 123 4567' }), {})
})

test('consulta vazia pede os dois campos', () => {
  assert.deepEqual(Object.keys(validarConsulta({ codigo: '', telefone: '' })).sort(), ['codigo', 'telefone'])
})

test('código e telefone inválidos', () => {
  const e = validarConsulta({ codigo: 'ENC-26-7', telefone: '123' })
  assert.match(e.codigo, /ENC-2026-000123/)
  assert.match(e.telefone, /inválido/)
})
