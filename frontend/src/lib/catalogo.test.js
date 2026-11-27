import { test } from 'node:test'
import assert from 'node:assert/strict'
import { calcularSubtotal, validarQuantidade } from './catalogo.js'

test('subtotal: 650 x 3 = 1950 (exemplo do documento)', () => {
  assert.equal(calcularSubtotal(650, 3), 1950)
})

test('subtotal sem erros de vírgula flutuante', () => {
  assert.equal(calcularSubtotal(0.1, 3), 0.3)
  assert.equal(calcularSubtotal('6.66', 3), 19.98)
})

test('quantidade: inteiro >= 1 e <= limite', () => {
  assert.equal(validarQuantidade('3', 10).ok, true)
  assert.equal(validarQuantidade('10', 10).ok, true)
  assert.equal(validarQuantidade('11', 10).ok, false)
  assert.equal(validarQuantidade('0', 10).ok, false)
  assert.equal(validarQuantidade('', 10).ok, false)
  assert.equal(validarQuantidade('2.5', 10).ok, false)
})
