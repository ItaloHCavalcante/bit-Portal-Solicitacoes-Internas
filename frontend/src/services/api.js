import axios from 'axios';

export const apiAuth = axios.create({ baseURL: import.meta.env.VITE_AUTH_API_URL });
export const apiSolicitacoes = axios.create({ baseURL: import.meta.env.VITE_SOLICITACAO_API_URL });

export function session() {
  try {
    const user = JSON.parse(sessionStorage.getItem('psi_session'));
    if (user?.token && ['ROLE_ADMIN', 'ROLE_OPERADOR', 'ROLE_SOLICITANTE'].includes(user.role)) return user;
  } catch {
    sessionStorage.removeItem('psi_session');
  }
  return null;
}

for (const api of [apiAuth, apiSolicitacoes]) {
  api.interceptors.request.use(config => {
    const user = session();
    if (user && config.url !== '/api/auth/login') config.headers.Authorization = 'Bearer ' + user.token;
    return config;
  });
  api.interceptors.response.use(response => response, error => {
    if (error.response?.status === 401 && session()?.token &&
        error.config.headers.Authorization === 'Bearer ' + session().token) {
      sessionStorage.removeItem('psi_session');
      window.dispatchEvent(new Event('psi-expired'));
    }
    return Promise.reject(error);
  });
}
