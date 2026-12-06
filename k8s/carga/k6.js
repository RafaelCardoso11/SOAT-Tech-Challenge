import http from 'k6/http';
import { check } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://oficina';

export const options = {
  stages: [
    { duration: '1m', target: 30 },
    { duration: '3m', target: 60 },
    { duration: '1m', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.05'],
  },
};

export function setup() {
  const resposta = http.post(
    `${BASE_URL}/api/auth/login`,
    JSON.stringify({ nomeUsuario: 'admin', senha: 'admin@123' }),
    { headers: { 'Content-Type': 'application/json' } },
  );
  return { token: resposta.json('token') };
}

export default function ({ token }) {
  const headers = { 'Content-Type': 'application/json', Authorization: `Bearer ${token}` };

  const criada = http.post(
    `${BASE_URL}/api/admin/ordens`,
    JSON.stringify({
      documento: '123.456.789-09',
      placa: 'ABC1D23',
      marca: 'Fiat',
      modelo: 'Uno',
      ano: 2020,
      relato: 'Teste de carga',
    }),
    { headers },
  );
  check(criada, { 'OS aberta': (r) => r.status === 201 });

  const lista = http.get(`${BASE_URL}/api/admin/ordens?size=50`, { headers });
  check(lista, { 'listagem ok': (r) => r.status === 200 });

  const id = criada.json('id');
  if (id) {
    const status = http.get(`${BASE_URL}/api/public/ordens/${id}`);
    check(status, { 'status ok': (r) => r.status === 200 });
  }
}
