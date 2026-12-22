import { Save } from 'lucide-react';
import { Badge, statuses, formatDate } from '../constants/solicitacoesData';

export default function DetalhesSolicitacaoPage({ item, operator, save, busy }) {
  function submit(event) {
    event.preventDefault();
    const data = Object.fromEntries(new FormData(event.currentTarget));
    if (window.confirm('Atualizar solicitação para “' + statuses[data.novoStatus] + '”?')) save('patch', item, data);
  }

  return <div className="split">
    <aside className="poster request-summary">
      <Badge status={item.status} />
      <h1>Solicitação #{item.id}</h1>
      <p>{item.solicitanteNome} · {item.categoria}<br />{formatDate(item.dataCriacao)}</p>
    </aside>
    <section className="sheet stack">
      <h2>{item.titulo}</h2>
      <p className="prose">{item.descricao}</p>
      {item.respostaOperador && <div className="reply"><h3>Resposta do operador</h3>
        <p className="prose">{item.respostaOperador}</p></div>}
      {operator && item.status !== 'CONCLUIDO' && <form className="stack" onSubmit={submit}>
        <h2>Atendimento</h2>
        <label>Status<select name="novoStatus" defaultValue={item.status}>
          {Object.entries(statuses).map(([key, text]) => <option key={key} value={key}>{text}</option>)}
        </select></label>
        <label>Resposta<textarea name="resposta" rows={4} defaultValue={item.respostaOperador}
          placeholder="Descreva a solução ou os próximos passos." /></label>
        <button disabled={busy} className="primary"><Save /> Atualizar solicitação</button>
      </form>}
    </section>
  </div>;
}
