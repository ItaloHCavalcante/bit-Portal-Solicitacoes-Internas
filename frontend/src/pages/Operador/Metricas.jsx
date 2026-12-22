import { useState } from 'react';
import { Check, ChevronLeft, ChevronRight } from 'lucide-react';
import { INITIAL_CATEGORIES, statuses, getCategoryIcon } from '../../constants/solicitacoesData';
import { agrupar, periodos } from './periodos';

function Grafico({ items, concluidos }) {
  const [periodo, setPeriodo] = useState('mes');
  const [pagina, setPagina] = useState(0);
  const [campo, setCampo] = useState('dataCriacao');
  const { barras, semData, anteriores, intervalo } = agrupar(items, concluidos ? campo : 'dataCriacao', periodo, pagina);
  const maximo = Math.max(1, ...barras.map(b => b.total));
  const soma = barras.reduce((total, barra) => total + barra.total, 0);

  return <section className="sheet timeline" aria-labelledby="chart-title">
    <div className="row chart-heading">
      <h2 id="chart-title">{concluidos ? 'Atendimentos concluídos' : 'Atendimentos por período'}</h2>
      <div className="periods" role="group" aria-label="Agrupar atendimentos">
        {Object.entries(periodos).map(([key, nome]) =>
          <button key={key} aria-pressed={periodo === key} onClick={() => {
            setPeriodo(key);
            setPagina(0);
          }}>{nome}</button>)}
      </div>
    </div>
    <div className="row chart-heading">
      {concluidos ? <select aria-label="Data de referência" value={campo} onChange={event => {
        setCampo(event.target.value);
        setPagina(0);
      }}>
        <option value="dataCriacao">Por data de abertura</option>
        <option value="dataConclusao">Por data de conclusão</option>
      </select> : <span>Por data de abertura</span>}
      <div className="row range">
        <button aria-label="Período anterior" disabled={!anteriores} onClick={() => setPagina(p => p + 1)}><ChevronLeft /></button>
        <span aria-live="polite">{intervalo}</span>
        <button aria-label="Próximo período" disabled={!pagina} onClick={() => setPagina(p => p - 1)}><ChevronRight /></button>
      </div>
    </div>
    <ol className="bars" aria-label="Quantidade de atendimentos">
      {barras.map(({ data, total, rotulo }) => <li key={data.getTime()}>
        <div className="bar-space">
          <strong>{total}</strong>
          <div className="bar" style={{ height: (100 * total / maximo) + '%' }} />
        </div>
        <span>{rotulo}</span>
      </li>)}
    </ol>
    <div className="chart-note" role="status">
      {soma === 0 ? 'Nenhum atendimento no período.' : soma + (soma === 1 ? ' atendimento' : ' atendimentos') + ' no período.'}
      {periodo === 'semana' && ' Semanas iniciadas na segunda-feira.'}
      {semData > 0 && ' Sem data de conclusão registrada: ' + semData + '.'}
    </div>
  </section>;
}

export default function Metricas({ items }) {
  const [concluidos, setConcluidos] = useState(false);
  const finalizados = items.filter(item => item.status === 'CONCLUIDO');
  const lista = concluidos ? finalizados : items;
  const percentual = (n, total) => total ? Math.round(100 * n / total) : 0;

  return <section className="dashboard">
    <div className="row heading">
      <h1>Indicadores de atendimento</h1>
      <label className="completed-only">
        <input type="checkbox" checked={concluidos} onChange={e => setConcluidos(e.target.checked)} />
        Apenas concluídos
      </label>
    </div>
    <div className={'numbers' + (concluidos ? ' filtered' : '')}>
      {!concluidos && <div className="sheet">Total<strong>{items.length}</strong></div>}
      {Object.entries(statuses).filter(([key]) => !concluidos || key === 'CONCLUIDO').map(([key, label]) =>
        <div key={key} className="sheet">{label}<strong>{lista.filter(item => item.status === key).length}</strong></div>)}
      <div className="sheet resolution">
        <div>Taxa de resolução{concluidos && ' geral'}<strong>{percentual(finalizados.length, items.length)}%</strong></div>
        <Check aria-hidden="true" size={32} strokeWidth={2.5} />
      </div>
    </div>
    <div className="chart-grid">
      <Grafico items={lista} concluidos={concluidos} />
      <section className="sheet stack">
        <h2>{concluidos ? 'Concluídos por categoria' : 'Solicitações por categoria'}</h2>
        {INITIAL_CATEGORIES.map(category => {
          const n = lista.filter(item => item.categoria === category).length;
          return <div key={category}>
            <div className="row category">{getCategoryIcon(category)} {category}
              <strong>{n} ({percentual(n, lista.length)}%)</strong></div>
            <progress value={n} max={lista.length || 1} aria-label={category} />
          </div>;
        })}
      </section>
    </div>
  </section>;
}
