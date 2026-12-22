import React, { useEffect, useState } from 'react';
import './login.css';
import { ArrowRight, Eye, EyeOff, Layers, Loader2, Lock, Mail } from 'lucide-react';
import { apiAuth } from '../../services/api';

export default function LoginPage({ onLogin, expired }) {
  const [isLoading, setIsLoading] = useState(false);
  const [loginEmail, setLoginEmail] = useState('');
  const [loginPassword, setLoginPassword] = useState('');
  const [visible, setVisible] = useState(false);
  const [errorText, setErrorText] = useState('');
  const [challenge, setChallenge] = useState(null);
  const [code, setCode] = useState('');
  const [remember, setRemember] = useState(false);
  const [seconds, setSeconds] = useState(0);
  const [notice, setNotice] = useState('');

  useEffect(() => {
    if (!seconds) return;
    const timer = setTimeout(() => setSeconds(s => s - 1), 1000);
    return () => clearTimeout(timer);
  }, [seconds]);

  function back() {
    setChallenge(null);
    setRemember(false);
    setVisible(false);
    setCode('');
    setSeconds(0);
    setNotice('');
    setErrorText('');
  }

  async function request(action, payload) {
    setIsLoading(true);
    setErrorText('');
    setNotice('');
    try {
      const { data } = await apiAuth.post('/api/auth/' + action, payload, { withCredentials: true });
      if (data.token) {
        onLogin(data);
        return;
      }
      setLoginPassword('');
      setChallenge(data);
      setCode('');
      setSeconds(data.aguardar);
      if (action === 'reenviar') setNotice('Novo código enviado. Use o e-mail mais recente.');
    } catch (error) {
      setErrorText(error.response?.data?.erro || 'Não foi possível conectar ao servidor. Tente novamente.');
    } finally {
      setIsLoading(false);
    }
  }

  function handleLogin(event) {
    event.preventDefault();
    if (isLoading) return;
    if (challenge) {
      request('confirmar', { desafio: challenge.desafio, codigo: code, lembrar: remember });
    } else {
      request('login', { email: loginEmail.trim(), senha: loginPassword });
    }
  }

  return (
    <main className="auth-page">
      <header className="auth-poster">
        <div className="auth-brand"><Layers size={34} /> PSI</div>
        <h1>Portal de<br /> Solicitações<br /> Internas</h1>
      </header>

      <section className="auth-panel" aria-labelledby="auth-title">
        <div className="auth-content">
          <h2 id="auth-title">{challenge ? 'Verificação em duas etapas' : 'Boas-vindas!'}</h2>
          {challenge ? <p>Enviamos um código para <strong>{challenge.destino}</strong>. Ele vale por 10 minutos.</p> :
            <p>Entre com seu e-mail e senha.</p>}

          <form onSubmit={handleLogin}>
            {challenge ? <>
              <label>Código de verificação
                <span><Mail />
                  <input key={challenge.desafio} className="auth-code" autoFocus required inputMode="numeric"
                    autoComplete="one-time-code" pattern="[0-9]{6}" placeholder="000000"
                    value={code} onChange={e => setCode(e.target.value.replace(/[^0-9]/g, '').slice(0, 6))} />
                </span>
              </label>
              <label className="auth-remember">
                <input type="checkbox" checked={remember} onChange={e => setRemember(e.target.checked)} />
                Confiar neste dispositivo por 15 dias
              </label>
              {notice && <p role="status">{notice}</p>}
            </> : <>
              <label>E-mail corporativo
                <span><Mail />
                  <input type="email" required autoComplete="username"
                    placeholder="nome@empresa.com" value={loginEmail}
                    onChange={e => setLoginEmail(e.target.value)} />
                </span>
              </label>
              <div>
                <label htmlFor="auth-password">Senha</label>
                <span><Lock />
                  <input id="auth-password" type={visible ? 'text' : 'password'} required
                    autoComplete="current-password"
                    placeholder="Digite sua senha"
                    value={loginPassword}
                    onChange={e => setLoginPassword(e.target.value)} />
                  <button type="button" aria-label={visible ? 'Ocultar senha' : 'Mostrar senha'}
                    onClick={() => setVisible(!visible)}>
                    {visible ? <EyeOff /> : <Eye />}
                  </button>
                </span>
              </div>
            </>}
            {errorText && <p role="alert">{errorText}</p>}
            {expired && !challenge && !errorText && <p role="status">Sessão expirada. Entre novamente.</p>}
            <button className="auth-submit" disabled={isLoading}>
              {isLoading ? <><Loader2 className="animate-spin" /> Aguarde…</> :
                <>{challenge ? 'Confirmar código' : 'Entrar no portal'} <ArrowRight size={20} /></>}
            </button>
          </form>
          {challenge ? <div className="auth-options">
            <button type="button" disabled={isLoading} onClick={back}>Voltar ao login</button>
            <button type="button" disabled={isLoading || seconds > 0}
              onClick={() => request('reenviar', { desafio: challenge.desafio })}>
              {seconds ? 'Reenviar em ' + seconds + ' s' : 'Reenviar código'}
            </button>
          </div> : <p className="auth-switch">Precisa de acesso? Fale com o administrador.</p>}
        </div>
      </section>
    </main>
  );
}
