import { useState } from 'react'
import { loginWithEmail, signupWithEmail } from '../api.js'

function AuthScreen({ onAuthenticated, initialError = '' }) {
  const [mode, setMode] = useState('login')
  const [form, setForm] = useState({
    firstName: '',
    lastName: '',
    email: '',
    password: '',
  })
  const [pending, setPending] = useState(false)
  const [error, setError] = useState(initialError)
  const googleOAuthEnabled = import.meta.env.VITE_GOOGLE_OAUTH_ENABLED === 'true'
  const googleAuthPath = import.meta.env.DEV
    ? '/oauth2/authorization/google'
    : `${(import.meta.env.VITE_API_BASE_URL || '/backend').replace(/\/$/, '')}/oauth2/authorization/google`

  function updateField(event) {
    setForm((current) => ({ ...current, [event.target.name]: event.target.value }))
    setError('')
  }

  async function handleSubmit(event) {
    event.preventDefault()
    setError('')

    if (mode === 'signup' && new TextEncoder().encode(form.password).length > 72) {
      setError('Password must be no more than 72 bytes.')
      return
    }

    setPending(true)
    try {
      const response =
        mode === 'login'
          ? await loginWithEmail({ email: form.email, password: form.password })
          : await signupWithEmail(form)
      onAuthenticated(response)
    } catch (requestError) {
      setError(requestError.message || 'Unable to continue. Please try again.')
    } finally {
      setPending(false)
    }
  }

  function changeMode(nextMode) {
    setMode(nextMode)
    setError('')
  }

  const isSignup = mode === 'signup'

  return (
    <main className="auth-page">
      <a className="brand" href="/" aria-label="Academic ERP home">
        <span className="brand-mark">A</span>
        <span>Academic ERP</span>
      </a>

      <section className="auth-card" aria-labelledby="auth-title">
        <div className="auth-heading">
          <p className="eyebrow">ACADEMIC WORKSPACE</p>
          <h1 id="auth-title">{isSignup ? 'Create your account' : 'Welcome back'}</h1>
          <p className="auth-subtitle">
            {isSignup
              ? 'Sign up to get started with Academic ERP.'
              : 'Sign in to manage your courses and student grades.'}
          </p>
        </div>

        <div className="auth-tabs" role="tablist" aria-label="Account access">
          <button
            type="button"
            className={mode === 'login' ? 'auth-tab active' : 'auth-tab'}
            role="tab"
            aria-selected={mode === 'login'}
            onClick={() => changeMode('login')}
          >
            Sign in
          </button>
          <button
            type="button"
            className={mode === 'signup' ? 'auth-tab active' : 'auth-tab'}
            role="tab"
            aria-selected={mode === 'signup'}
            onClick={() => changeMode('signup')}
          >
            Create account
          </button>
        </div>

        <form className="auth-form" onSubmit={handleSubmit}>
          {isSignup && (
            <div className="name-fields">
              <label className="field">
                <span>First name</span>
                <input
                  autoComplete="given-name"
                  name="firstName"
                  onChange={updateField}
                  required
                  value={form.firstName}
                />
              </label>
              <label className="field">
                <span>Last name</span>
                <input
                  autoComplete="family-name"
                  name="lastName"
                  onChange={updateField}
                  required
                  value={form.lastName}
                />
              </label>
            </div>
          )}

          <label className="field">
            <span>Email address</span>
            <input
              autoComplete="email"
              name="email"
              onChange={updateField}
              placeholder="name@university.edu"
              required
              type="email"
              value={form.email}
            />
          </label>
          <label className="field">
            <span>Password</span>
            <input
              autoComplete={isSignup ? 'new-password' : 'current-password'}
              maxLength={isSignup ? undefined : 255}
              minLength={isSignup ? 8 : undefined}
              name="password"
              onChange={updateField}
              required
              type="password"
              value={form.password}
            />
          </label>

          {error && <p className="form-error" role="alert">{error}</p>}

          <button className="button button-primary auth-submit" disabled={pending} type="submit">
            {pending ? 'Please wait…' : isSignup ? 'Create account' : 'Sign in'}
          </button>
        </form>

        <div className="auth-divider"><span>or continue with</span></div>
        {googleOAuthEnabled ? (
          <a className="button button-quiet google-button" href={googleAuthPath}>
            Continue with Google
          </a>
        ) : (
          <p className="setup-note">
            Google sign-in is disabled. Set <code>VITE_GOOGLE_OAUTH_ENABLED=true</code> in the frontend environment.
          </p>
        )}
      </section>

      <p className="auth-footer">Academic ERP · Faculty gradebook</p>
    </main>
  )
}

export default AuthScreen
