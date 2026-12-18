import { CategoryForm } from './CategoryForm'
import { SalaryForm } from './SalaryForm'
import { TransactionForm } from './TransactionForm'

export type PanelTab = 'EXPENSE' | 'INCOME' | 'SALARY' | 'CATEGORY'

const TABS: { id: PanelTab; label: string }[] = [
  { id: 'EXPENSE', label: 'Gasto' },
  { id: 'INCOME', label: 'Entrada' },
  { id: 'SALARY', label: 'Salário' },
  { id: 'CATEGORY', label: 'Categoria' },
]

export function SidePanel({ tab, onTab }: { tab: PanelTab; onTab: (tab: PanelTab) => void }) {
  return (
    <section aria-label="Adicionar" className="space-y-5">
      <div
        role="tablist"
        aria-label="Tipo"
        className="grid grid-cols-4 rounded-lg bg-slate-100 p-1"
      >
        {TABS.map((t) => (
          <button
            key={t.id}
            role="tab"
            type="button"
            aria-selected={tab === t.id}
            onClick={() => onTab(t.id)}
            className={`rounded-md py-1.5 text-xs font-medium ${
              tab === t.id
                ? 'bg-white text-slate-900 shadow-sm'
                : 'text-slate-500 hover:text-slate-700'
            }`}
          >
            {t.label}
          </button>
        ))}
      </div>
      <div role="tabpanel">
        {tab === 'SALARY' ? (
          <SalaryForm />
        ) : tab === 'CATEGORY' ? (
          <CategoryForm />
        ) : (
          <TransactionForm key={tab} type={tab} onNewCategory={() => onTab('CATEGORY')} />
        )}
      </div>
    </section>
  )
}
