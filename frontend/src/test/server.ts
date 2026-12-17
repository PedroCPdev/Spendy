import { HttpResponse, http } from 'msw'
import { setupServer } from 'msw/node'

export const API = 'http://api.test'

export const user = { id: 'u1', name: 'Pedro', email: 'pedro@mail.com', salary: 3000 }

export const summary = {
  month: '2026-12',
  salary: 3000,
  extraIncome: 500,
  totalIncome: 3500,
  totalExpenses: 400,
  balance: 3100,
  byCategory: [
    { category: 'COMIDA', label: 'Comida', total: 300, percent: 75 },
    { category: 'TRANSPORTE', label: 'Transporte', total: 100, percent: 25 },
  ],
}

export const transactions = [
  {
    id: 't2',
    type: 'EXPENSE',
    category: 'COMIDA',
    categoryLabel: 'Comida',
    description: 'Mercado',
    amount: 300,
    date: '2026-12-20',
  },
  {
    id: 't1',
    type: 'INCOME',
    category: 'FREELANCE',
    categoryLabel: 'Freelance',
    description: 'Site',
    amount: 500,
    date: '2026-12-03',
  },
]

export const defaultHandlers = [
  http.get(`${API}/api/me`, () => HttpResponse.json(user)),
  http.get(`${API}/api/summary`, () => HttpResponse.json(summary)),
  http.get(`${API}/api/transactions`, () => HttpResponse.json(transactions)),
]

export const server = setupServer(...defaultHandlers)

export function problem(status: number, detail: string, errors?: Record<string, string>) {
  return HttpResponse.json({ status, detail, ...(errors ? { errors } : {}) }, { status })
}
