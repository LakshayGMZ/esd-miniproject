const configuredApiBase = (
  import.meta.env.VITE_API_BASE_URL || (import.meta.env.PROD ? '/backend' : '')
).replace(/\/$/, '')
const API_BASE = import.meta.env.DEV ? '' : configuredApiBase
export const AUTHORIZATION_FAILURE_EVENT = 'academic-erp:authorization-failure'

async function request(path, options = {}) {
  const { token, ...fetchOptions } = options
  const headers = new Headers(fetchOptions.headers)

  if (fetchOptions.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json')
  }
  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }

  const response = await fetch(`${API_BASE}${path}`, {
    ...fetchOptions,
    headers,
  })

  if (!response.ok) {
    const payload = await response.json().catch(() => null)
    if (token && (response.status === 401 || response.status === 403)) {
      window.dispatchEvent(new Event(AUTHORIZATION_FAILURE_EVENT))
    }
    const message =
      response.status === 403
        ? 'Your account is not authorized to access this resource.'
        : payload?.message ||
          payload?.detail ||
          payload?.error ||
          `Request failed (${response.status})`
    throw new Error(message)
  }

  if (response.status === 204) return null
  return response.json()
}

export function loginWithEmail(credentials) {
  return request('/auth/login/email', {
    method: 'POST',
    body: JSON.stringify(credentials),
  })
}

export function signupWithEmail(details) {
  return request('/auth/signup/email', {
    method: 'POST',
    body: JSON.stringify(details),
  })
}

export function loginWithGoogle(idToken) {
  return request('/auth/login/google', {
    method: 'POST',
    body: JSON.stringify({ idToken }),
  })
}

export function signupWithGoogle(idToken) {
  return request('/auth/signup/google', {
    method: 'POST',
    body: JSON.stringify({ idToken }),
  })
}

export function exchangeGoogleRedirectCode(code) {
  return request('/auth/google/exchange', {
    method: 'POST',
    body: JSON.stringify({ code }),
  })
}

export function getCourses(token) {
  return request('/courses', { token })
}

export function getCourseGrades(courseId, token) {
  return request(`/courses/${encodeURIComponent(courseId)}/grades`, { token })
}

export function updateBulkGrades(courseId, grades, token) {
  return request(`/courses/${encodeURIComponent(courseId)}/grades`, {
    method: 'PATCH',
    token,
    body: JSON.stringify({ grades }),
  })
}

export function updateStudentGrade(courseId, userId, grade, token) {
  return request(
    `/courses/${encodeURIComponent(courseId)}/user/${encodeURIComponent(userId)}/grade`,
    {
      method: 'PATCH',
      token,
      body: JSON.stringify({ grade }),
    },
  )
}
