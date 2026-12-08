import { useCallback, useEffect, useState } from 'react'
import AuthScreen from './components/AuthScreen.jsx'
import CourseWorkspace from './components/CourseWorkspace.jsx'
import StudentAccessPage from './components/StudentAccessPage.jsx'
import { AUTHORIZATION_FAILURE_EVENT } from './api.js'
import './App.css'

const STUDENT_ACCESS_KEY = 'academic-erp-student-access'

function readStudentAccess() {
  try {
    const stored = sessionStorage.getItem(STUDENT_ACCESS_KEY)
    return stored ? JSON.parse(stored) : null
  } catch {
    return null
  }
}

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
  const [studentAccess, setStudentAccess] = useState(readStudentAccess)
  const [googleRedirectPending, setGoogleRedirectPending] = useState(() => {
    const params = new URLSearchParams(window.location.hash.slice(1))
    return params.has('access_token') || params.get('role') === 'STUDENT' || params.has('google_error')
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
    sessionStorage.removeItem(STUDENT_ACCESS_KEY)
    setSession(null)
    setStudentAccess(null)
  }, [])

  useEffect(() => {
    window.addEventListener(AUTHORIZATION_FAILURE_EVENT, handleSignOut)
    return () => window.removeEventListener(AUTHORIZATION_FAILURE_EVENT, handleSignOut)
  }, [handleSignOut])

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

    if (role === 'STUDENT') {
      const student = { name: name || email || 'Student', email: email || '' }
      Promise.resolve().then(() => {
        sessionStorage.removeItem('academic-erp-session')
        sessionStorage.setItem(STUDENT_ACCESS_KEY, JSON.stringify(student))
        setSession(null)
        setStudentAccess(student)
        setGoogleRedirectPending(false)
      })
      return
    }

    Promise.resolve().then(() => {
      handleAuthenticated({ accessToken, email })
      setGoogleRedirectPending(false)
    })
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

  if (studentAccess) {
    return (
      <StudentAccessPage
        name={studentAccess.name}
        email={studentAccess.email}
        onBackToSignIn={handleSignOut}
      />
    )
  }

  if (!session) {
    return <AuthScreen onAuthenticated={handleAuthenticated} initialError={googleRedirectError} />
  }

  return <CourseWorkspace session={session} onSignOut={handleSignOut} />
}

export default App
