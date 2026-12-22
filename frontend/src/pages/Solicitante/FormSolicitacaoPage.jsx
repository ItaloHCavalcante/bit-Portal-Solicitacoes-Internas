import { Save } from 'lucide-react';
import { INITIAL_CATEGORIES } from '../../constants/solicitacoesData';

export default function FormSolicitacaoPage({ item, busy, save, cancel }) {
  function submit(event) {
    event.preventDefault();
    const data = Object.fromEntries(new FormData(event.currentTarget));
    if (item && !window.confirm('Salvar alterações na solicitação #' + item.id + '?')) return;
    save(item ? 'put' : 'post', item, data);
  }

  return <div className="split">
    <aside className="poster request-summary">
      <h1>{item ? 'Editar solicitação #' + item.id : 'Nova solicitação'}</h1>
      <p>Escolha a área responsável e descreva o que precisa.</p>
    </aside>
    <form className="sheet stack" onSubmit={submit}>
      <label>Título<input name="titulo" required maxLength={255} pattern=".*\S.*"
        defaultValue={item?.titulo} placeholder="Ex.: Troca de monitor" /></label>
      <label>Categoria<select name="categoria" defaultValue={item?.categoria || 'TI'}>
        {INITIAL_CATEGORIES.map(c => <option key={c}>{c}</option>)}</select></label>
      <label>Descrição<textarea name="descricao" required rows={6} defaultValue={item?.descricao}
        onChange={e => e.target.setCustomValidity(e.target.value.trim() ? '' : 'Descreva sua necessidade.')}
        placeholder="Inclua os detalhes necessários para o atendimento." /></label>
      <div className="row actions">
        <button type="button" disabled={busy} onClick={cancel}>Cancelar</button>
        <button className="primary" disabled={busy}><Save /> {item ? 'Salvar alterações' : 'Enviar solicitação'}</button>
      </div>
    </form>
  </div>;
}
