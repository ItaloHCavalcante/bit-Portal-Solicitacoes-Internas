import { useEffect, useState } from 'react';
import { Files, FileText, Users, UserPlus, Layers, LogOut, BarChart2, Clock, CheckCircle2, RefreshCw } from 'lucide-react';
import { apiSolicitacoes, session } from './services/api';
import LoginPage from './pages/Auth/LoginPage';
import Solicitantes from './pages/Auth/Solicitantes';
import Admin from './pages/Auth/Admin';
import Lista from './pages/Lista';
import FormSolicitacaoPage from './pages/Solicitante/FormSolicitacaoPage';
import DetalhesSolicitacaoPage from './pages/DetalhesSolicitacaoPage';
import Metricas from './pages/Operador/Metricas';
import './portal.css';

const emailMessages = {
  ENVIADO: 'Aviso enviado por e-mail.',
  DESATIVADO: 'Envio de e-mail desativado.',
  FALHA: 'Não foi possível confirmar o envio do e-mail.',
  SEM_DESTINATARIO: 'Conta do solicitante indisponível para receber o aviso.',
};

const roles = { ROLE_ADMIN: 'Administrador', ROLE_OPERADOR: 'Operador', ROLE_SOLICITANTE: 'Solicitante' };
const tabs = [['andamento', 'Em andamento', Clock], ['concluidas', 'Concluídas', CheckCircle2], ['metricas', 'Métricas', BarChart2]];

const adminTabs = [
  ['todas', 'Todas as solicitações', Files],
  ['historico', 'Minhas solicitações', FileText],
  ['metricas', 'Dashboard', BarChart2],
  ['solicitantes', 'Solicitantes', Users],
  ['novo', 'Novo usuário', UserPlus],
];

export default function App() {
  const [user, setUser] = useState(session);
  const [expired, setExpired] = useState(false);
  useEffect(() => {
    function expire() { setExpired(true); setUser(null); }
    window.addEventListener('psi-expired', expire);
    return () => window.removeEventListener('psi-expired', expire);
  }, []);

  if (!user) return <LoginPage expired={expired} onLogin={data => {
    sessionStorage.setItem('psi_session', JSON.stringify(data));
    setUser(data);
    setExpired(false);
  }} />;

  return <div className="portal">
    <header><div className="wrap row">
      <strong><Layers /> PSI</strong>
      <span className="brand-name">Portal de Solicitações Internas</span>
      <div className="account">{user.nome}{user.nome !== roles[user.role] && <small>{roles[user.role]}</small>}</div>
      <button onClick={() => { sessionStorage.removeItem('psi_session'); setUser(null); }}><LogOut /> Sair</button>
    </div></header>
    <main className="wrap">
      <Requests admin={user.role === 'ROLE_ADMIN'} operator={user.role === 'ROLE_OPERADOR'} />
    </main>
  </div>;
}

function Requests({ admin, operator }) {
  const [tab, setTab] = useState(admin ? 'todas' : operator ? 'andamento' : 'historico');
  const [items, setItems] = useState([]);
  const [view, setView] = useState(null);
  const [busy, setBusy] = useState(true);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [refresh, setRefresh] = useState(0);
  const accounts = admin && (tab === 'novo' || tab === 'solicitantes');
  const scope = tab === 'historico' ? '/minhas' : '';
  const endpoint = '/api/solicitacoes';

  useEffect(() => {
    if (accounts) return;
    const controller = new AbortController();
    setBusy(true);
    setError('');
    apiSolicitacoes.get(endpoint + scope, { signal: controller.signal })
      .then(({ data }) => setItems(data.sort((a, b) => b.id - a.id)))
      .catch(() => { if (!controller.signal.aborted) setError('Não foi possível carregar as solicitações.'); })
      .finally(() => { if (!controller.signal.aborted) setBusy(false); });
    return () => controller.abort();
  }, [accounts, scope, refresh]);

  useEffect(() => {
    if (!message) return;
    const timer = setTimeout(() => setMessage(''), 3500);
    return () => clearTimeout(timer);
  }, [message]);

  function open(next) {
    setView(next);
    setError('');
    window.scrollTo(0, 0);
  }

  async function save(method, item, data) {
    setBusy(true);
    setError('');
    const path = item ? endpoint + '/' + item.id : endpoint;
    try {
      const response = method === 'patch'
        ? await apiSolicitacoes.patch(path + '/status', null, { params: data })
        : await apiSolicitacoes.request({ method, url: path, data });
      const saved = response.data;
      setItems(prev => method === 'post' ? [saved, ...prev] : method === 'delete'
        ? prev.filter(x => x.id !== item.id) : prev.map(x => x.id === item.id ? saved : x));
      const email = emailMessages[response.headers['x-email-status']];
      setMessage(method === 'delete' ? 'Solicitação excluída.' :
        'Solicitação #' + saved.id + ' salva.' + (email ? ' ' + email : ''));
      if (method === 'patch' && saved.status === 'CONCLUIDO') setTab('concluidas');
      open(null);
    } catch {
      setError('Não foi possível salvar. Confira os dados e atualize a lista.');
    } finally {
      setBusy(false);
    }
  }

  return <>
    {message && <div role="status" className="toast">{message}</div>}
    {error && <p role="alert">{error}</p>}
    {view ? <>
      <button className="back" disabled={busy} onClick={() => open(null)}>← Voltar à lista</button>
      {view.edit ? <FormSolicitacaoPage item={view.item} save={save} busy={busy} cancel={() => open(null)} /> :
        <DetalhesSolicitacaoPage item={view.item} {...{ operator, save, busy }} />}
    </> : <>
      <nav className="row" aria-label="Seções do portal">
        {admin && adminTabs.map(([key, label, Icon]) => <button key={key} aria-pressed={tab === key}
          onClick={() => {
            if (tab === key) return;
            setError('');
            setMessage('');
            setItems([]);
            setBusy(true);
            setTab(key);
            setRefresh(n => n + 1);
          }}><Icon /> {label}</button>)}
        {operator && tabs.map(([key, label, Icon]) => <button key={key} aria-pressed={tab === key}
          onClick={() => setTab(key)}><Icon /> {label}</button>)}
        {!accounts && <button className="refresh" disabled={busy} onClick={() => setRefresh(n => n + 1)}>
          <RefreshCw className={busy ? 'animate-spin' : ''} /> Atualizar</button>}
      </nav>
      {admin && tab === 'novo' ? <Admin /> :
        admin && tab === 'solicitantes' ? <Solicitantes /> :
        tab === 'metricas' ? (busy ? <p role="status">Carregando indicadores…</p> : !error && <Metricas items={items} />) :
        <Lista key={tab} {...{ items, tab, operator, open, busy, save }} />}
    </>}
  </>;
}
