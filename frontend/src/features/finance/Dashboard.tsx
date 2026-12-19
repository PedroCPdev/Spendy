import { useState } from 'react'
import { currentMonth, monthLabel, shiftMonth } from '../../lib/money'
import { useAuth } from '../auth/useAuth'
import { Modal } from '../../components'
import { useMe, useSummary, useTransactions } from './api'
import { CategoryForm } from './CategoryForm'
import { ActivityCalendar } from './ActivityCalendar'
import { CategoryBreakdown } from './CategoryBreakdown'
import { NewMenu } from './NewMenu'
import { SidePanel } from './SidePanel'
import type { PanelTab } from './SidePanel'
import { SummaryCards } from './SummaryCards'
import { TransactionList } from './TransactionList'
import { ThemeToggle } from '../theme/ThemeToggle'
import { useSavings, useSavingsOptions } from '../savings/api'
import { balanceAt } from '../savings/projection'
import { SavingsSection } from '../savings/SavingsSection'

export function Dashboard() {
  const { signOut } = useAuth()
  const [month, setMonth] = useState(currentMonth)
  const [tab, setTab] = useState<PanelTab>('EXPENSE')
  const [panelOpen, setPanelOpen] = useState(false)
  const me = useMe()
  const summary = useSummary(month)
  const transactions = useTransactions(month)
  // Falha no guardado não esconde o mês: o cartão e a seção só somem.
  const savings = useSavings()
  const savingsOptions = useSavingsOptions()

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
      {/* Abaixo de lg o painel vira uma folha que sobe do rodapé; no desktop é a coluna lateral. */}
      {panelOpen && (
        <div
          aria-hidden="true"
          data-testid="sheet-backdrop"
          onClick={() => setPanelOpen(false)}
          className="fixed inset-0 z-30 animate-fade-in bg-black/50 lg:hidden"
        />
      )}
      <aside
        aria-label="Painel de lançamentos"
        onKeyDown={(event) => {
          if (event.key === 'Escape' && panelOpen) setPanelOpen(false)
        }}
        className={`${panelOpen ? 'fixed' : 'hidden'} inset-x-0 bottom-0 z-30 max-h-[90dvh] overflow-y-auto overscroll-contain rounded-t-2xl bg-card p-5 pb-[max(1.25rem,env(safe-area-inset-bottom))] shadow-xl animate-sheet-up lg:animate-none lg:static lg:z-auto lg:block lg:max-h-none lg:min-h-screen lg:w-80 lg:shrink-0 lg:overflow-visible lg:rounded-none lg:border-r lg:border-slate-200 lg:pb-5 lg:shadow-none`}
      >
        <div className="mb-6 flex items-center justify-between">
          <span className="text-lg font-semibold text-slate-900">Spendy</span>
          <button
            type="button"
            onClick={() => setPanelOpen(false)}
            className="-mr-2 rounded-md px-2 py-1 text-sm text-slate-500 hover:bg-slate-100 lg:hidden"
          >
            Fechar
          </button>
        </div>
        <SidePanel tab={tab} onTab={setTab} />
      </aside>

      <main className="min-w-0 flex-1 space-y-6 p-4 sm:p-6 lg:p-8">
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
            <ThemeToggle />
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
          <p
            role="status"
            className="rounded-lg bg-emerald-50 px-3 py-2 text-sm text-emerald-700 dark:text-emerald-400"
          >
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
            className="rounded-xl border border-rose-200 bg-rose-50 p-5 text-sm text-rose-700 dark:text-rose-400"
          >
            <p>Não foi possível carregar os dados do mês.</p>
            <button
              type="button"
              onClick={() => {
                void summary.refetch()
                void transactions.refetch()
              }}
              className="mt-3 rounded-lg bg-card px-3 py-1.5 font-medium text-rose-700 dark:text-rose-400 ring-1 ring-rose-200 hover:bg-rose-100"
            >
              Tentar de novo
            </button>
          </div>
        ) : loading ? (
          <p className="text-sm text-slate-500">Carregando...</p>
        ) : (
          <>
            <SummaryCards
              summary={summary.data}
              saved={savings.data && balanceAt(savings.data, month)}
            />
            {savings.data && (
              <SavingsSection savings={savings.data} options={savingsOptions.data} month={month} />
            )}
            <div className="grid grid-cols-1 gap-6 xl:grid-cols-[2fr_3fr]">
              <CategoryBreakdown items={summary.data.byCategory} />
              <div className="min-w-0 space-y-6">
                <ActivityCalendar month={month} items={transactions.data} />
                <TransactionList items={transactions.data} />
              </div>
            </div>
          </>
        )}
      </main>
    </div>
  )
}
