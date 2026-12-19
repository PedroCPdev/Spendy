import { HttpResponse, http } from 'msw'
import { setupServer } from 'msw/node'

export const API = 'http://api.test'

export const user = { id: 'u1', name: 'Pedro', email: 'pedro@mail.com', salary: 3000 }

const cat = (
  id: string,
  type: 'EXPENSE' | 'INCOME',
  name: string,
  color: string,
  custom = false,
) => ({
  id,
  type,
  name,
  color,
  custom,
})

export const categories = [
  cat('c-comida', 'EXPENSE', 'Comida', '#f97316'),
  cat('c-transporte', 'EXPENSE', 'Transporte', '#0ea5e9'),
  cat('c-educacao', 'EXPENSE', 'Educação', '#6366f1'),
  cat('c-freelance', 'INCOME', 'Freelance', '#10b981'),
  cat('c-pet', 'EXPENSE', 'Pet', '#ff8800', true),
]

export const summary = {
  month: '2026-12',
  salary: 3000,
  extraIncome: 500,
  totalIncome: 3500,
  totalExpenses: 400,
  balance: 3100,
  byCategory: [
    { categoryId: 'c-comida', name: 'Comida', color: '#f97316', total: 300, percent: 75 },
    { categoryId: 'c-pet', name: 'Pet', color: '#ff8800', total: 100, percent: 25 },
  ],
}

export const transactions = [
  {
    id: 't2',
    type: 'EXPENSE',
    categoryId: 'c-comida',
    categoryName: 'Comida',
    categoryColor: '#f97316',
    description: 'Mercado',
    amount: 300,
    date: '2026-12-20',
  },
  {
    id: 't1',
    type: 'INCOME',
    categoryId: 'c-freelance',
    categoryName: 'Freelance',
    categoryColor: '#10b981',
    description: 'Site',
    amount: 500,
    date: '2026-12-03',
  },
]

export const savingsOptions = [
  { id: 'NUBANK_CAIXINHA', label: 'Caixinha Nubank', description: '100% do CDI', annualRate: 13.3 },
  {
    id: 'NUBANK_TURBO',
    label: 'Caixinha Turbo Nubank',
    description: '115% do CDI, até R$ 5 mil',
    annualRate: 15.3,
  },
  {
    id: 'TESOURO_SELIC',
    label: 'Tesouro Selic',
    description: 'Selic + 0,10% ao ano',
    annualRate: 13.5,
  },
  { id: 'CUSTOM', label: 'Outro', description: 'Taxa digitada por você', annualRate: null },
]

/** Padrão: nenhuma caixinha, como a API responde para quem nunca criou uma. */
export const boxes: object[] = []

/** Caixinha de exemplo para os testes montarem a lista. */
export function box(fields: object = {}) {
  return {
    id: 'b1',
    name: null,
    amount: 0,
    option: 'NUBANK_CAIXINHA',
    customRate: null,
    annualRate: 13.3,
    startMonth: '2026-12',
    movements: [],
    ...fields,
  }
}

export const defaultHandlers = [
  http.get(`${API}/api/me`, () => HttpResponse.json(user)),
  http.get(`${API}/api/categories`, () => HttpResponse.json(categories)),
  http.get(`${API}/api/summary`, () => HttpResponse.json(summary)),
  http.get(`${API}/api/transactions`, () => HttpResponse.json(transactions)),
  http.get(`${API}/api/savings/boxes`, () => HttpResponse.json(boxes)),
  http.get(`${API}/api/savings/options`, () => HttpResponse.json(savingsOptions)),
  http.post(`${API}/api/me/logout`, () => new HttpResponse(null, { status: 204 })),
]

export const server = setupServer(...defaultHandlers)

export function problem(status: number, detail: string, errors?: Record<string, string>) {
  return HttpResponse.json({ status, detail, ...(errors ? { errors } : {}) }, { status })
}
