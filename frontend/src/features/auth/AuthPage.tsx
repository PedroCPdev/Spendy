import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link, useNavigate } from 'react-router'
import { z } from 'zod'
import { Button, Field, inputClass } from '../../components'
import { ApiError } from '../../lib/http'
import { login, register } from './api'
import { useAuth } from './useAuth'
import { ThemeToggle } from '../theme/ThemeToggle'

const loginSchema = z.object({
  name: z.string(),
  email: z.email('E-mail inválido'),
  password: z.string().min(1, 'Informe a senha'),
})

const registerSchema = loginSchema.extend({
  name: z.string().trim().min(1, 'Informe seu nome'),
  password: z.string().min(8, 'A senha precisa ter pelo menos 8 caracteres'),
})

type FormValues = z.infer<typeof loginSchema>

export function AuthPage({ mode }: { mode: 'login' | 'register' }) {
  const isRegister = mode === 'register'
  const { signIn } = useAuth()
  const navigate = useNavigate()
  const [formError, setFormError] = useState<string | null>(null)
  const {
    register: field,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(isRegister ? registerSchema : loginSchema),
    defaultValues: { name: '', email: '', password: '' },
  })

  const onSubmit = handleSubmit(async (values) => {
    setFormError(null)
    try {
      const response = isRegister
        ? await register(values)
        : await login({ email: values.email, password: values.password })
      signIn(response.token)
      navigate('/', { replace: true })
    } catch (error) {
      if (!(error instanceof ApiError)) throw error
      Object.entries(error.fieldErrors).forEach(([name, message]) =>
        setError(name as keyof FormValues, { message }),
      )
      setFormError(error.message)
    }
  })

  return (
    <main className="relative flex min-h-screen items-center justify-center p-4">
      <ThemeToggle className="absolute top-4 right-4" />
      <div className="w-full max-w-sm rounded-2xl border border-slate-200 bg-card p-6 shadow-sm sm:p-8">
        <h1 className="text-2xl font-semibold text-slate-900">Spendy</h1>
        <p className="mt-1 text-sm text-slate-500">
          {isRegister ? 'Crie sua conta para começar.' : 'Entre para ver o seu mês.'}
        </p>
        <form onSubmit={onSubmit} className="mt-6 space-y-4" noValidate>
          {isRegister && (
            <Field label="Nome" htmlFor="name" error={errors.name?.message}>
              <input
                id="name"
                className={inputClass}
                aria-invalid={!!errors.name}
                {...field('name')}
              />
            </Field>
          )}
          <Field label="E-mail" htmlFor="email" error={errors.email?.message}>
            <input
              id="email"
              type="email"
              autoComplete="email"
              className={inputClass}
              aria-invalid={!!errors.email}
              {...field('email')}
            />
          </Field>
          <Field label="Senha" htmlFor="password" error={errors.password?.message}>
            <input
              id="password"
              type="password"
              autoComplete={isRegister ? 'new-password' : 'current-password'}
              className={inputClass}
              aria-invalid={!!errors.password}
              {...field('password')}
            />
          </Field>
          {formError && (
            <p
              role="alert"
              className="rounded-lg bg-rose-50 px-3 py-2 text-sm text-rose-700 dark:text-rose-400"
            >
              {formError}
            </p>
          )}
          <Button type="submit" className="w-full" disabled={isSubmitting}>
            {isSubmitting ? 'Aguarde...' : isRegister ? 'Criar conta' : 'Entrar'}
          </Button>
        </form>
        <p className="mt-6 text-center text-sm text-slate-500">
          {isRegister ? 'Já tem conta? ' : 'Ainda não tem conta? '}
          <Link
            to={isRegister ? '/login' : '/cadastro'}
            className="font-medium text-indigo-600 dark:text-indigo-400 hover:underline"
          >
            {isRegister ? 'Entrar' : 'Criar conta'}
          </Link>
        </p>
      </div>
    </main>
  )
}
