import { useEffect, useState } from 'react'
import AuthScreen from './components/AuthScreen.jsx'
import CourseWorkspace from './components/CourseWorkspace.jsx'
import StudentAccessPage from './components/StudentAccessPage.jsx'
import { AUTHORIZATION_FAILURE_EVENT } from './api.js'
import './App.css'

const SESSION_KEY = 'esd-data'

function readSession() {
  try {
    const session = JSON.parse(localStorage.getItem(SESSION_KEY) || 'null')
    return session?.accessToken ? session : null
  } catch {
    return null
  }
}

function App() {
  const [session, setSession] = useState(readSession)
  const [googleRedirectPending, setGoogleRedirectPending] = useState(() => {
    const params = new URLSearchParams(window.location.hash.slice(1))
    return params.has('access_token') || params.get('role') === 'STUDENT' || params.has('google_error')
  })
  const [googleRedirectError, setGoogleRedirectError] = useState('')
  const [authorizationAlert, setAuthorizationAlert] = useState('')

  function handleAuthenticated(response) {
    const name = response.name || [response.firstName, response.lastName].filter(Boolean).join(' ')
    const nextSession = {
      email: response.email,
      accessToken: response.accessToken,
      role: response.role,
      name: name && name !== response.email ? name : 'Student',
    }
    localStorage.setItem(SESSION_KEY, JSON.stringify(nextSession))
    setSession(nextSession)
  }

  function handleSignOut() {
    localStorage.removeItem(SESSION_KEY)
    setSession(null)
  }

  useEffect(() => {
    function handleAuthorizationFailure(event) {
      if (event.detail?.status === 403) {
        setAuthorizationAlert('You are not authorized to do this operation.')
      }
      handleSignOut()
    }

    window.addEventListener(AUTHORIZATION_FAILURE_EVENT, handleAuthorizationFailure)
    return () => window.removeEventListener(AUTHORIZATION_FAILURE_EVENT, handleAuthorizationFailure)
  })

  useEffect(() => {
    const params = new URLSearchParams(window.location.hash.slice(1))
    const accessToken = params.get('access_token')
    const role = params.get('role')
    const email = params.get('email')
    const name = params.get('name')
    const failed = params.has('google_error')
    if (!accessToken && role !== 'STUDENT' && !failed) return

    window.history.replaceState(
      window.history.state,
      '',
      `${window.location.pathname}${window.location.search}`,
    )

    if (failed) {
      Promise.resolve().then(() => {
        handleSignOut()
        setGoogleRedirectError('Google sign-in failed. Please try again.')
        setGoogleRedirectPending(false)
      })
      return
    }

    Promise.resolve().then(() => {
      handleAuthenticated({ accessToken, email, role, name })
      setGoogleRedirectPending(false)
    })
  }, [])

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
    return (
      <>
        {authorizationAlert && (
          <div className="authorization-alert" role="alert">
            {authorizationAlert}
          </div>
        )}
        <AuthScreen onAuthenticated={handleAuthenticated} initialError={googleRedirectError} />
      </>
    )
  }

  return session.role === 'STUDENT'
    ? <StudentAccessPage name={session.name} email={session.email} onBackToSignIn={handleSignOut} />
    : <CourseWorkspace session={session} onSignOut={handleSignOut} />
}

export default App
