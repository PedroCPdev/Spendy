import { SavingsPanel } from '../savings/SavingsPanel'
import { CategoryManager } from './CategoryManager'
import { SalaryForm } from './SalaryForm'
import { TransactionForm } from './TransactionForm'

export type PanelTab = 'EXPENSE' | 'INCOME' | 'SALARY' | 'SAVINGS' | 'CATEGORY'

const TABS: { id: PanelTab; label: string }[] = [
  { id: 'EXPENSE', label: 'Gasto' },
  { id: 'INCOME', label: 'Entrada' },
  { id: 'SALARY', label: 'Salário' },
  { id: 'SAVINGS', label: 'Guardado' },
  { id: 'CATEGORY', label: 'Categoria' },
]

export function SidePanel({ tab, onTab }: { tab: PanelTab; onTab: (tab: PanelTab) => void }) {
  return (
    <section aria-label="Adicionar" className="space-y-5">
      <div
        role="tablist"
        aria-label="Tipo"
        className="grid grid-cols-5 rounded-lg bg-slate-100 p-1"
      >
        {TABS.map((t) => (
          <button
            key={t.id}
            role="tab"
            type="button"
            aria-selected={tab === t.id}
            onClick={() => onTab(t.id)}
            className={`min-w-0 rounded-md py-1.5 text-[11px] font-medium tracking-tight ${
              tab === t.id
                ? 'bg-card text-slate-900 shadow-sm'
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
        ) : tab === 'SAVINGS' ? (
          <SavingsPanel />
        ) : tab === 'CATEGORY' ? (
          <CategoryManager />
        ) : (
          <TransactionForm key={tab} type={tab} />
        )}
      </div>
    </section>
  )
}
