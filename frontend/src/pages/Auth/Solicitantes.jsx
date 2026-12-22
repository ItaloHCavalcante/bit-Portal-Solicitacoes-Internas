import { useEffect, useState } from 'react';
import { Pencil, Trash2, Save, Users } from 'lucide-react';
import { apiAuth } from '../../services/api';
import { formatCpf } from './cpf';

const endpoint = '/api/admin/solicitantes';

function failure(err) {
  if (err.response?.status === 409) return 'E-mail ou CPF já cadastrado.';
  if (err.response?.status === 404) return 'Solicitante não encontrado. Atualize a lista.';
  return err.response?.data?.erro || 'Não foi possível concluir a operação. Tente novamente.';
}

export default function Solicitantes() {
  const [users, setUsers] = useState([]);
  const [query, setQuery] = useState('');
  const [editing, setEditing] = useState(null);
  const [busy, setBusy] = useState(true);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [refresh, setRefresh] = useState(0);

  useEffect(() => {
    const controller = new AbortController();
    setBusy(true);
    setError('');
    apiAuth.get(endpoint, { signal: controller.signal })
      .then(({ data }) => setUsers(data))
      .catch(err => { if (!controller.signal.aborted) setError(failure(err)); })
      .finally(() => { if (!controller.signal.aborted) setBusy(false); });
    return () => controller.abort();
  }, [refresh]);

  async function run(action) {
    setBusy(true);
    setError('');
    setMessage('');
    try {
      await action();
    } catch (err) {
      setError(failure(err));
    } finally {
      setBusy(false);
    }
  }

  function edit(id) {
    run(async () => {
      const { data } = await apiAuth.get(endpoint + '/' + id);
      setEditing({ ...data, id, required: !!data.cpf, cpf: formatCpf(data.cpf || '') });
    });
  }

  function save(event) {
    event.preventDefault();
    const { id, nome, email, cpf } = editing;
    run(async () => {
      await apiAuth.put(endpoint + '/' + id, {
        nome: nome.trim(), email: email.trim(), cpf: cpf.replace(/\D/g, '') || null
      });
      setEditing(null);
      setQuery('');
      setMessage('Dados atualizados.');
      setRefresh(n => n + 1);
    });
  }

  function remove(user) {
    if (!window.confirm('Excluir a conta de ' + user.nome + ' (' + user.email +
        ')? O acesso será encerrado. As solicitações serão preservadas. Esta ação é permanente.')) return;
    run(async () => {
      await apiAuth.delete(endpoint + '/' + user.id);
      setUsers(prev => prev.filter(item => item.id !== user.id));
      setMessage('Conta excluída. As solicitações foram preservadas.');
    });
  }

  const matches = users.filter(user => (user.nome + ' ' + user.email).toLowerCase().includes(query.trim().toLowerCase()));
  if (editing) return <div className="split">
    <aside className="poster">
      <h1>Editar solicitante</h1>
      <p>Alterar o nome ou o e-mail exige um novo login. Os pedidos anteriores mantêm o nome registrado na abertura.</p>
      <img src="/aviao.svg" alt="" />
    </aside>
    <form className="sheet stack" onSubmit={save}>
      <h2>Dados da conta</h2>
      <label>Nome<input required maxLength={255} pattern=".*\S.*" value={editing.nome}
        onChange={e => setEditing({ ...editing, nome: e.target.value })} /></label>
      <label>E-mail<input required maxLength={255} type="email" value={editing.email}
        onChange={e => setEditing({ ...editing, email: e.target.value })} /></label>
      <label>CPF<input required={editing.required} minLength={14} inputMode="numeric" placeholder="000.000.000-00"
        value={editing.cpf} onChange={e => setEditing({ ...editing, cpf: formatCpf(e.target.value) })} /></label>
      {error && <p role="alert">{error}</p>}
      <div className="row actions">
        <button type="button" disabled={busy} onClick={() => { setEditing(null); setError(''); }}>Cancelar</button>
        <button className="primary" disabled={busy}><Save /> Salvar alterações</button>
      </div>
    </form>
  </div>;

  return <>
    <div className="row heading">
      <h1>Solicitantes</h1>
      <button disabled={busy} onClick={() => setRefresh(n => n + 1)}>Atualizar lista</button>
    </div>
    {message && <p role="status" className="notice">{message}</p>}
    {error && <p role="alert">{error}</p>}
    <section className="sheet list">
      <div className="filters">
        <label>Buscar solicitante<input type="search" value={query} placeholder="Nome ou e-mail"
          onChange={e => setQuery(e.target.value)} /></label>
      </div>
      {!matches.length && !error && <div className="empty"><Users />{busy ? 'Carregando…' : 'Nenhum solicitante encontrado.'}</div>}
      {matches.map(user => <article className="ticket person" key={user.id}>
        <div><h3>{user.nome}</h3><p>{user.email}</p></div>
        <div><small>CPF</small><p>{user.finalCpf ? '***.***.***-' + user.finalCpf : 'Não informado'}</p></div>
        <div className="row actions">
          <button disabled={busy} onClick={() => edit(user.id)}><Pencil /> Editar</button>
          <button className="danger" disabled={busy} onClick={() => remove(user)}><Trash2 /> Excluir</button>
        </div>
      </article>)}
    </section>
  </>;
}
