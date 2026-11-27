import { test } from 'node:test'
import assert from 'node:assert/strict'
import { ESTADOS, rotuloEstado, classeEstado, rotuloAcao, formatarData } from './estados.js'

test('todos os estados têm rótulo, cor e (exceto PENDENTE) texto de ação', () => {
  for (const e of ESTADOS) {
    assert.notEqual(rotuloEstado(e), e, e)
    assert.match(classeEstado(e), /bg-/, e)
    if (e !== 'PENDENTE') assert.notEqual(rotuloAcao(e), e, e)
  }
})

test('estado desconhecido não rebenta', () => {
  assert.equal(rotuloEstado('XPTO'), 'XPTO')
  assert.match(classeEstado('XPTO'), /bg-slate/)
})

test('formatarData não desloca a hora', () => {
  assert.equal(formatarData('2026-11-26T12:05:33'), '26/11/2026 12:05')
  assert.equal(formatarData('2026-11-26T00:00:00.123456'), '26/11/2026 00:00')
  assert.equal(formatarData(null), '')
})
