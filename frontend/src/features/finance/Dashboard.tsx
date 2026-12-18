import { useState } from 'react'
import { currentMonth, monthLabel, shiftMonth } from '../../lib/money'
import { useAuth } from '../auth/useAuth'
import { Modal } from '../../components'
import { useMe, useSummary, useTransactions } from './api'
import { CategoryForm } from './CategoryForm'
import { CategoryBreakdown } from './CategoryBreakdown'
import { NewMenu } from './NewMenu'
import { SidePanel } from './SidePanel'
import type { PanelTab } from './SidePanel'
import { SummaryCards } from './SummaryCards'
import { TransactionList } from './TransactionList'

export function Dashboard() {
  const { signOut } = useAuth()
  const [month, setMonth] = useState(currentMonth)
  const [tab, setTab] = useState<PanelTab>('EXPENSE')
  const [panelOpen, setPanelOpen] = useState(false)
  const me = useMe()
  const summary = useSummary(month)
  const transactions = useTransactions(month)

  const [creatingCategory, setCreatingCategory] = useState(false)
  const [notice, setNotice] = useState<string | null>(null)

  // "Categoria" abre uma caixa: trocar a aba apagaria o lançamento sendo digitado.
  const onNew = (next: PanelTab) => {
    setNotice(null)
    if (next === 'CATEGORY') return setCreatingCategory(true)
    setTab(next)
    setPanelOpen(true)
  }

  const failed = summary.isError || transactions.isError
  const loading = summary.isPending || transactions.isPending

  return (
    <div className="min-h-screen lg:flex">
      <aside
        className={`${panelOpen ? 'block' : 'hidden'} border-b border-slate-200 bg-white p-5 lg:block lg:min-h-screen lg:w-80 lg:shrink-0 lg:border-r lg:border-b-0`}
      >
        <div className="mb-6 flex items-center justify-between">
          <span className="text-lg font-semibold text-slate-900">Gastos</span>
          <button
            type="button"
            onClick={() => setPanelOpen(false)}
            className="text-sm text-slate-500 lg:hidden"
          >
            Fechar
          </button>
        </div>
        <SidePanel tab={tab} onTab={setTab} />
      </aside>

      <main className="flex-1 space-y-6 p-4 sm:p-6 lg:p-8">
        <header className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p className="text-sm text-slate-500">Olá{me.data ? `, ${me.data.name}` : ''}</p>
            <div className="mt-1 flex items-center gap-2">
              <button
                type="button"
                aria-label="Mês anterior"
                onClick={() => setMonth((m) => shiftMonth(m, -1))}
                className="rounded-md px-2 py-1 text-slate-500 hover:bg-slate-200"
              >
                ‹
              </button>
              <h1 className="min-w-44 text-center text-2xl font-semibold text-slate-900">
                {monthLabel(month)}
              </h1>
              <button
                type="button"
                aria-label="Próximo mês"
                onClick={() => setMonth((m) => shiftMonth(m, 1))}
                className="rounded-md px-2 py-1 text-slate-500 hover:bg-slate-200"
              >
                ›
              </button>
            </div>
          </div>
          <div className="flex items-center gap-2">
            <NewMenu onSelect={onNew} />
            <button
              type="button"
              onClick={signOut}
              className="rounded-lg px-3 py-2 text-sm text-slate-500 hover:bg-slate-200"
            >
              Sair
            </button>
          </div>
        </header>

        {notice && (
          <p role="status" className="rounded-lg bg-emerald-50 px-3 py-2 text-sm text-emerald-700">
            {notice}
          </p>
        )}
        {creatingCategory && (
          <Modal title="Nova categoria" onClose={() => setCreatingCategory(false)}>
            <CategoryForm
              onDone={(created) => {
                setCreatingCategory(false)
                setNotice(`Categoria "${created.name}" criada.`)
              }}
              onCancel={() => setCreatingCategory(false)}
            />
          </Modal>
        )}

        {failed ? (
          <div
            role="alert"
            className="rounded-xl border border-rose-200 bg-rose-50 p-5 text-sm text-rose-700"
          >
            <p>Não foi possível carregar os dados do mês.</p>
            <button
              type="button"
              onClick={() => {
                void summary.refetch()
                void transactions.refetch()
              }}
              className="mt-3 rounded-lg bg-white px-3 py-1.5 font-medium text-rose-700 ring-1 ring-rose-200 hover:bg-rose-100"
            >
              Tentar de novo
            </button>
          </div>
        ) : loading ? (
          <p className="text-sm text-slate-500">Carregando...</p>
        ) : (
          <>
            <SummaryCards summary={summary.data} />
            <div className="grid gap-6 xl:grid-cols-[2fr_3fr]">
              <CategoryBreakdown items={summary.data.byCategory} />
              <TransactionList items={transactions.data} />
            </div>
          </>
        )}
      </main>
    </div>
  )
}
