import { test } from 'node:test';
import assert from 'node:assert/strict';
import { agrupar } from '../src/pages/Operador/periodos.js';

process.env.TZ = 'America/Fortaleza';
const hoje = new Date(2027, 0, 4, 12);
const items = [
  { dataCriacao: '2026-12-31T23:30:00', dataConclusao: '2027-01-04T04:00:00' },
  { dataCriacao: '2027-01-04T02:59:59', dataConclusao: null },
  { dataCriacao: '2027-01-04T03:00:00' },
  { dataCriacao: '2026-07-30T04:00:00' },
];

test('agrupa em dias locais e separa a segunda-feira da semana anterior', () => {
  const totais = periodo => agrupar(items, 'dataCriacao', periodo, 0, hoje).barras.map(b => b.total);
  assert.deepEqual(totais('dia'), [0, 0, 1, 0, 0, 1, 1]);
  assert.deepEqual(totais('semana'), [0, 0, 0, 0, 2, 1]);
  assert.deepEqual(totais('mes'), [0, 0, 0, 0, 1, 2]);
});

test('página anterior na virada do ano não duplica registros', () => {
  const anterior = agrupar(items, 'dataCriacao', 'mes', 1, hoje);
  assert.equal(anterior.anteriores, false);
  assert.deepEqual(anterior.barras.map(b => b.total), [0, 0, 0, 0, 0, 1]);
});

test('não usa a data de abertura como substituta de uma conclusão ausente', () => {
  const resultado = agrupar(items.slice(0, 2), 'dataConclusao', 'dia', 0, hoje);
  assert.equal(resultado.semData, 1);
  assert.equal(resultado.barras.at(-1).total, 1);
});
