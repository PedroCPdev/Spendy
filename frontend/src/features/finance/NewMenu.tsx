import { useEffect, useRef, useState } from 'react'
import type { PanelTab } from './SidePanel'

const OPTIONS: { id: PanelTab; label: string; hint: string }[] = [
  { id: 'EXPENSE', label: 'Gasto', hint: 'Comida, transporte, lazer...' },
  { id: 'INCOME', label: 'Entrada', hint: 'Freelance, reembolso...' },
  { id: 'SALARY', label: 'Salário', hint: 'Valor fixo do mês' },
  { id: 'SAVINGS', label: 'Guardado', hint: 'Caixinha, Tesouro, CDB...' },
  { id: 'CATEGORY', label: 'Categoria', hint: 'Nome e cor à sua escolha' },
]

/** Botão dropdown "Novo": escolhe qual formulário abrir no menu lateral. */
export function NewMenu({ onSelect }: { onSelect: (tab: PanelTab) => void }) {
  const [open, setOpen] = useState(false)
  const ref = useRef<HTMLDivElement>(null)

  useEffect(() => {
    if (!open) return
    const close = (event: MouseEvent | KeyboardEvent) => {
      if (
        event instanceof KeyboardEvent
          ? event.key === 'Escape'
          : !ref.current?.contains(event.target as Node)
      )
        setOpen(false)
    }
    document.addEventListener('mousedown', close)
    document.addEventListener('keydown', close)
    return () => {
      document.removeEventListener('mousedown', close)
      document.removeEventListener('keydown', close)
    }
  }, [open])

  return (
    <div ref={ref} className="relative">
      <button
        type="button"
        aria-haspopup="menu"
        aria-expanded={open}
        onClick={() => setOpen((v) => !v)}
        className="flex items-center gap-1 rounded-lg bg-indigo-600 px-4 py-2 text-sm font-medium text-white hover:bg-indigo-700 shadow-sm shadow-indigo-600/30 hover:shadow-md hover:shadow-indigo-600/30 active:shadow-none"
      >
        Novo <span aria-hidden="true">▾</span>
      </button>
      {open && (
        <div
          role="menu"
          className="absolute left-0 z-20 mt-2 origin-top animate-pop-in w-56 sm:right-0 sm:left-auto overflow-hidden rounded-xl border border-slate-200 bg-card shadow-lg"
        >
          {OPTIONS.map((o) => (
            <button
              key={o.id}
              role="menuitem"
              type="button"
              onClick={() => {
                onSelect(o.id)
                setOpen(false)
              }}
              className="block w-full px-4 py-2.5 text-left hover:bg-slate-50"
            >
              <span className="block text-sm font-medium text-slate-800">{o.label}</span>
              <span className="block text-xs text-slate-500">{o.hint}</span>
            </button>
          ))}
        </div>
      )}
    </div>
  )
}
