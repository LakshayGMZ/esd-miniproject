import { useCallback, useEffect, useState } from 'react'
import AuthScreen from './components/AuthScreen.jsx'
import CourseWorkspace from './components/CourseWorkspace.jsx'
import {
  AUTHORIZATION_FAILURE_EVENT,
  exchangeGoogleRedirectCode,
} from './api.js'
import './App.css'

function readSession() {
  try {
    const stored = sessionStorage.getItem('academic-erp-session')
    if (!stored) return null

    const session = JSON.parse(stored)
    if (!session || typeof session !== 'object' || !session.accessToken) {
      sessionStorage.removeItem('academic-erp-session')
      return null
    }

    if (Object.hasOwn(session, 'role')) {
      delete session.role
      sessionStorage.setItem('academic-erp-session', JSON.stringify(session))
    }
    return session
  } catch {
    return null
  }
}

function App() {
  const [session, setSession] = useState(readSession)
  const [googleRedirectPending, setGoogleRedirectPending] = useState(() => {
    const params = new URLSearchParams(window.location.search)
    return params.has('google_code') || params.has('google_error')
  })
  const [googleRedirectError, setGoogleRedirectError] = useState('')

  const handleAuthenticated = useCallback((response) => {
    const nextSession = {
      email: response.email,
      accessToken: response.accessToken,
    }
    sessionStorage.setItem('academic-erp-session', JSON.stringify(nextSession))
    setSession(nextSession)
  }, [])

  const handleSignOut = useCallback(() => {
    sessionStorage.removeItem('academic-erp-session')
    setSession(null)
  }, [])

  useEffect(() => {
    window.addEventListener(AUTHORIZATION_FAILURE_EVENT, handleSignOut)
    return () => window.removeEventListener(AUTHORIZATION_FAILURE_EVENT, handleSignOut)
  }, [handleSignOut])

  useEffect(() => {
    const params = new URLSearchParams(window.location.search)
    const code = params.get('google_code')
    const failed = params.has('google_error')
    if (!code && !failed) return

    window.history.replaceState(
      window.history.state,
      '',
      `${window.location.pathname}${window.location.hash}`,
    )

    if (failed) {
      Promise.resolve().then(() => {
        handleSignOut()
        setGoogleRedirectError('Google sign-in failed. Please try again.')
        setGoogleRedirectPending(false)
      })
      return
    }

    exchangeGoogleRedirectCode(code)
      .then(handleAuthenticated)
      .catch((error) => {
        handleSignOut()
        setGoogleRedirectError(error.message || 'Google sign-in could not be completed.')
      })
      .finally(() => setGoogleRedirectPending(false))
  }, [handleAuthenticated, handleSignOut])

  if (googleRedirectPending) {
    return (
      <main className="auth-page">
        <div className="brand">
          <span className="brand-mark">A</span>
          <span>Academic ERP</span>
        </div>
        <p className="auth-footer">Completing Google sign-in…</p>
      </main>
    )
  }

  if (!session) {
    return <AuthScreen onAuthenticated={handleAuthenticated} initialError={googleRedirectError} />
  }

  return <CourseWorkspace session={session} onSignOut={handleSignOut} />
}

export default App
