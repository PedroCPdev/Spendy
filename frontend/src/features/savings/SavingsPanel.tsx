import { MovementForm } from './MovementForm'
import { MovementList } from './MovementList'
import { SavingsForm } from './SavingsForm'
import { useSavings } from './api'

/** Aba "Guardado": aporte ou resgate em cima, movimentos no meio e a configuração embaixo. */
export function SavingsPanel() {
  const savings = useSavings()
  return (
    <div className="space-y-6">
      <MovementForm />
      <section aria-labelledby="movements-title" className="space-y-2">
        <h3 id="movements-title" className="text-sm font-semibold text-slate-900">
          Movimentos
        </h3>
        {savings.isPending ? (
          <p className="text-sm text-slate-500">Carregando...</p>
        ) : savings.isError ? (
          <p role="alert" className="text-sm text-rose-600 dark:text-rose-400">
            Não foi possível carregar o guardado.
          </p>
        ) : (
          <MovementList items={savings.data.movements} />
        )}
      </section>
      <div className="border-t border-slate-200 pt-5">
        <SavingsForm />
      </div>
    </div>
  )
}
