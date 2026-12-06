import { useCallback, useEffect, useRef, useState } from 'react'
import {
  loginWithEmail,
  loginWithGoogle,
  signupWithEmail,
  signupWithGoogle,
} from '../api.js'

let googleScriptPromise

function loadGoogleIdentity() {
  if (window.google?.accounts?.id) return Promise.resolve()
  if (googleScriptPromise) return googleScriptPromise

  const script = document.querySelector('script[data-google-identity]')
  if (!script) return Promise.reject(new Error('Google sign-in script is missing.'))

  googleScriptPromise = new Promise((resolve, reject) => {
    const cleanup = () => {
      window.clearTimeout(timeout)
      script.removeEventListener('load', handleLoad)
      script.removeEventListener('error', handleError)
    }
    const handleLoad = () => {
      cleanup()
      if (window.google?.accounts?.id) resolve()
      else reject(new Error('Google sign-in could not be initialized.'))
    }
    const handleError = () => {
      cleanup()
      reject(new Error('Google sign-in could not be loaded. Check the production CSP for accounts.google.com.'))
    }
    const timeout = window.setTimeout(() => {
      cleanup()
      reject(new Error('Timed out loading Google sign-in. Check the production CSP for accounts.google.com.'))
    }, 10000)

    script.addEventListener('load', handleLoad)
    script.addEventListener('error', handleError)
    if (window.google?.accounts?.id) handleLoad()
  })

  return googleScriptPromise
}

function AuthScreen({ onAuthenticated }) {
  const [mode, setMode] = useState('login')
  const [form, setForm] = useState({
    firstName: '',
    lastName: '',
    email: '',
    password: '',
  })
  const [pending, setPending] = useState(false)
  const [error, setError] = useState('')
  const googleButton = useRef(null)
  const googleClientId = import.meta.env.VITE_GOOGLE_CLIENT_ID?.trim() || ''

  const handleGoogleCredential = useCallback(async (idToken) => {
    setPending(true)
    setError('')
    try {
      let response
      if (mode === 'login') {
        try {
          response = await loginWithGoogle(idToken)
        } catch (loginError) {
          if (loginError.message !== 'Invalid Google sign-in.') throw loginError
          response = await signupWithGoogle(idToken)
        }
      } else {
        response = await signupWithGoogle(idToken)
      }
      onAuthenticated(response)
    } catch (requestError) {
      setError(requestError.message || 'Google sign-in failed. Please try again.')
    } finally {
      setPending(false)
    }
  }, [mode, onAuthenticated])

  useEffect(() => {
    let active = true
    const buttonElement = googleButton.current
    if (!googleClientId || !buttonElement) return undefined

    loadGoogleIdentity()
      .then(() => {
        if (!active) return

        window.google.accounts.id.initialize({
          client_id: googleClientId,
          callback: (response) => {
            if (response.credential) {
              void handleGoogleCredential(response.credential)
            }
          },
        })
        window.google.accounts.id.renderButton(buttonElement, {
          theme: 'outline',
          size: 'large',
          shape: 'rectangular',
          text: mode === 'login' ? 'signin_with' : 'signup_with',
          width: Math.min(360, Math.max(240, buttonElement.clientWidth)),
        })
      })
      .catch((loadError) => {
        if (active) setError(loadError.message)
      })

    return () => {
      active = false
      buttonElement.replaceChildren()
    }
  }, [googleClientId, handleGoogleCredential, mode])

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
        {googleClientId ? (
          <div className="google-button" ref={googleButton} />
        ) : (
          <p className="setup-note">
            Google sign-in needs <code>VITE_GOOGLE_CLIENT_ID</code> in the frontend environment.
          </p>
        )}
        {googleClientId && !isSignup && (
          <p className="setup-note signup-note">
            First-time Google sign-in links your verified Google account to an existing ERP account,
            or creates a student account if none exists.
          </p>
        )}
        {isSignup && (
          <p className="setup-note signup-note">
            New accounts are created with student access. Faculty and admin roles are assigned by
            your institution.
          </p>
        )}
      </section>

      <p className="auth-footer">Academic ERP · Faculty gradebook</p>
    </main>
  )
}

export default AuthScreen
