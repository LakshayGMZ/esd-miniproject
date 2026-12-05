import { useCallback, useEffect, useState } from 'react'
import AuthScreen from './components/AuthScreen.jsx'
import CourseWorkspace from './components/CourseWorkspace.jsx'
import { AUTHORIZATION_FAILURE_EVENT } from './api.js'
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

  if (!session) {
    return <AuthScreen onAuthenticated={handleAuthenticated} />
  }

  return <CourseWorkspace session={session} onSignOut={handleSignOut} />
}

export default App
