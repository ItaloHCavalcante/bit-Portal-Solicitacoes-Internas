export const periodos = { dia: 'Diário', semana: 'Semanal', mes: 'Mensal' };

const dataCurta = new Intl.DateTimeFormat('pt-BR', { day: '2-digit', month: '2-digit' });
const mesCurto = new Intl.DateTimeFormat('pt-BR', { month: 'short' });
const dataCompleta = new Intl.DateTimeFormat('pt-BR');

function deslocar(inicio, periodo, quantidade) {
  const data = new Date(inicio);
  if (periodo === 'mes') data.setMonth(data.getMonth() + quantidade);
  else data.setDate(data.getDate() + quantidade * (periodo === 'semana' ? 7 : 1));
  return data;
}

// As datas da API vêm em UTC. Os limites de cada período seguem o calendário local.
export function agrupar(items, campo, periodo, pagina, hoje = new Date()) {
  const atual = new Date(hoje.getFullYear(), hoje.getMonth(), hoje.getDate());
  if (periodo === 'mes') atual.setDate(1);
  if (periodo === 'semana') atual.setDate(atual.getDate() - (atual.getDay() + 6) % 7);

  const tamanho = periodo === 'dia' ? 7 : 6;
  const inicio = deslocar(atual, periodo, 1 - (pagina + 1) * tamanho);
  const fim = deslocar(inicio, periodo, tamanho);
  const barras = Array.from({ length: tamanho }, (_, i) => {
    const data = deslocar(inicio, periodo, i);
    const rotulo = periodo === 'mes' ? mesCurto.format(data).replace('.', '') : dataCurta.format(data);
    return { data, rotulo, total: 0 };
  });

  let semData = 0;
  let anteriores = false;
  for (const item of items) {
    const valor = item[campo];
    const data = new Date(valor ? valor + 'Z' : NaN);
    if (Number.isNaN(data.getTime())) semData++;
    else if (data < inicio) anteriores = true;
    else if (data < fim) barras.findLast(barra => barra.data <= data).total++;
  }
  const ultimoDia = pagina ? deslocar(fim, 'dia', -1) : hoje;
  const intervalo = dataCompleta.format(inicio) + ' – ' + dataCompleta.format(ultimoDia);
  return { barras, semData, anteriores, intervalo };
}
