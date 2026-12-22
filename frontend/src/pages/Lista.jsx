import { useState } from 'react';
import { ArrowRight, Inbox, Pencil, Plus, Trash2, X } from 'lucide-react';
import { Badge, formatDate, INITIAL_CATEGORIES, statuses, getCategoryIcon } from '../constants/solicitacoesData';

const empty = { text: '', category: '', status: '', from: '', to: '' };

export default function Lista({ items, tab, operator, open, busy, save }) {
  const [filters, setFilters] = useState(empty);
  const mine = tab === 'historico';
  const done = tab === 'concluidas';
  function bind(field) {
    return { value: filters[field], onChange: event => setFilters({ ...filters, [field]: event.target.value }) };
  }
  const rows = items.filter(item => {
    const date = new Date(item.dataCriacao + 'Z').toLocaleDateString('sv-SE');
    return (!operator || (item.status === 'CONCLUIDO') === done)
      && (!filters.category || item.categoria === filters.category)
      && (!filters.status || item.status === filters.status)
      && (!filters.from || date >= filters.from) && (!filters.to || date <= filters.to)
      && [item.titulo, '#' + item.id, item.solicitanteNome].join(' ').toLowerCase().includes(filters.text.trim().toLowerCase());
  });

  return <>
    <div className="row heading">
      <h1>{tab === 'todas' ? 'Todas as solicitações' : mine ? 'Minhas solicitações' : done ? 'Solicitações concluídas' : 'Fila de atendimento'}</h1>
      {mine && <button className="primary" disabled={busy} onClick={() => open({ edit: true })}><Plus /> Nova solicitação</button>}
    </div>
    <div className="sheet list">
      <div className="filters">
        <label>Buscar<input type="search" placeholder={!mine ? 'ID, título ou solicitante' : 'ID ou título'} {...bind('text')} /></label>
        <label>Categoria<select {...bind('category')}><option value="">Todas</option>
          {INITIAL_CATEGORIES.map(c => <option key={c}>{c}</option>)}</select></label>
        {!done && <label>Status<select {...bind('status')}><option value="">Todos</option>
          {Object.entries(statuses).filter(([s]) => !operator || s !== 'CONCLUIDO')
            .map(([s, label]) => <option key={s} value={s}>{label}</option>)}</select></label>}
        <label>De<input type="date" max={filters.to} {...bind('from')} /></label>
        <label>Até<input type="date" min={filters.from} {...bind('to')} /></label>
        <button title="Limpar filtros" aria-label="Limpar filtros" onClick={() => setFilters(empty)}><X /><span className="sm:hidden">Limpar filtros</span></button>
      </div>
      {!rows.length && <div className="empty"><Inbox />{busy ? 'Carregando…' : 'Nenhuma solicitação encontrada.'}</div>}
      {rows.map(item => <article className="ticket" key={item.id}>
        <div><small>#{item.id} · {formatDate(item.dataCriacao)}</small>
          <h3>{item.titulo}</h3>{!mine && <p>{item.solicitanteNome}</p>}</div>
        <span className="category">{getCategoryIcon(item.categoria)} {item.categoria}</span>
        <Badge status={item.status} />
        <div className="row actions">
          {mine && item.status === 'ABERTO' && <>
            <button aria-label="Editar" title="Editar" disabled={busy} onClick={() => open({ edit: true, item })}><Pencil /></button>
            <button aria-label="Excluir" title="Excluir" disabled={busy} onClick={() => {
              if (window.confirm('Excluir solicitação #' + item.id + '?')) save('delete', item);
            }}><Trash2 /></button>
          </>}
          <button disabled={busy} onClick={() => open({ item })}>{operator && !done ? 'Atender' : 'Detalhes'} <ArrowRight /></button>
        </div>
      </article>)}
    </div>
  </>;
}
