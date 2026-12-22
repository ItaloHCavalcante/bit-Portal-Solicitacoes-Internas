import { useState } from 'react';
import { Copy, RefreshCw, UserPlus, CheckCircle2 } from 'lucide-react';
import { formatCpf } from './cpf';
import { apiAuth } from '../../services/api';

function generatePassword() {
  const alphabet = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_';
  return Array.from(crypto.getRandomValues(new Uint8Array(20)), n => alphabet[n % 64]).join('');
}

export default function Admin() {
  const [cpf, setCpf] = useState('');
  const [password, setPassword] = useState('');
  const [created, setCreated] = useState(null);
  const [error, setError] = useState('');
  const [copied, setCopied] = useState(false);
  const [saving, setSaving] = useState(false);

  async function submit(event) {
    event.preventDefault();
    if (saving || created || !password) return;
    const data = Object.fromEntries(new FormData(event.currentTarget));
    setError('');
    setSaving(true);
    try {
      const response = await apiAuth.post('/api/admin/usuarios', {
        nome: data.nome.trim(), email: data.email.trim(), cpf: cpf.replace(/\D/g, ''),
        senha: password, role: data.role
      });
      setCreated({ email: data.email.trim(), status: response.data.emailStatus });
      if (response.data.emailStatus === 'ENVIADO') setPassword('');
      setCopied(false);
    } catch (err) {
      setError(err.response?.data?.erro || 'Não foi possível criar a conta. Confira a conexão e tente novamente.');
    } finally {
      setSaving(false);
    }
  }

  async function copy() {
    try {
      await navigator.clipboard.writeText(password);
      setCopied(true);
    } catch {
      setError('Selecione a senha e copie manualmente.');
    }
  }

  const sent = created?.status === 'ENVIADO';
  return <div className="split">
    <aside className="poster">
      <h1>{created ? 'Conta criada' : 'Novo usuário'}</h1>
      <p>{sent ? 'As instruções de acesso foram enviadas por e-mail.' :
        created ? 'Compartilhe a senha com o titular por um canal seguro.' :
        'Crie o acesso de um solicitante ou operador ao portal.'}</p>
      <img src="/aviao.svg" alt="" />
    </aside>
    <form className="sheet stack" onSubmit={submit}>
      {created ? <div role="status"><h2><CheckCircle2 /> Acesso liberado</h2>
        <p>{created.email} já pode entrar no portal.</p>
        {!sent && <p role="alert">{created.status === 'DESATIVADO'
          ? 'Envio de e-mail desativado.'
          : 'Não foi possível confirmar o envio do e-mail.'} Copie a senha antes de sair desta tela.</p>}
      </div> :
        <>
          <h2>Dados do usuário</h2>
          <label>Nome<input name="nome" placeholder="Nome completo" maxLength={255} pattern=".*\S.*" required /></label>
          <div className="pair">
            <label>E-mail<input name="email" type="email" placeholder="nome@empresa.com" maxLength={255} required /></label>
            <label>CPF<input inputMode="numeric" placeholder="000.000.000-00" minLength={14} required
              value={cpf} onChange={e => setCpf(formatCpf(e.target.value))} /></label>
          </div>
          <label>Perfil de acesso<select name="role" required defaultValue="">
            <option value="" disabled>Selecione um perfil</option>
            <option value="ROLE_SOLICITANTE">Solicitante</option>
            <option value="ROLE_OPERADOR">Operador</option>
          </select></label>
        </>}
      {!sent && <div>
        <label htmlFor="generated">Senha de acesso</label>
        <div className="row password">
          <input id="generated" value={password} readOnly placeholder="Gere uma senha" />
          {!created && <button type="button" disabled={saving} onClick={() => {
            setPassword(generatePassword()); setCopied(false);
          }}><RefreshCw /> {password ? 'Gerar outra' : 'Gerar senha'}</button>}
          {password && <button type="button" onClick={copy}><Copy /> {copied ? 'Copiada' : 'Copiar'}</button>}
        </div>
      </div>}
      {error && <p role="alert">{error}</p>}
      {created ? <button type="button" className="primary" onClick={() => {
        setCreated(null); setPassword(''); setCpf(''); setError(''); setCopied(false);
      }}>Criar outro usuário</button> :
        <button className="primary" disabled={saving || !password}><UserPlus /> {saving ? 'Criando…' : 'Criar usuário'}</button>}
    </form>
  </div>;
}
