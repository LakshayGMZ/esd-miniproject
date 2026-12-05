import { useEffect, useLayoutEffect, useRef, useState } from 'react'
import { getCourses, getCourseGrades, updateBulkGrades, updateStudentGrade } from '../api.js'

function CourseWorkspace({ session, onSignOut }) {
  const [courses, setCourses] = useState([])
  const [activeCourse, setActiveCourse] = useState(null)
  const [courseSwitch, setCourseSwitch] = useState(0)
  const courseScrollPosition = useRef(null)
  const rosterRequestId = useRef(0)
  const [students, setStudents] = useState([])
  const [drafts, setDrafts] = useState({})
  const [selectedStudentIds, setSelectedStudentIds] = useState(() => new Set())
  const [bulkGrade, setBulkGrade] = useState('')
  const [bulkSaving, setBulkSaving] = useState(false)
  const [bulkMessage, setBulkMessage] = useState(null)
  const [rowStates, setRowStates] = useState({})
  const [loadingCourses, setLoadingCourses] = useState(true)
  const [loadingRoster, setLoadingRoster] = useState(false)
  const [saving, setSaving] = useState({})
  const [courseListError, setCourseListError] = useState('')
  const [rosterError, setRosterError] = useState('')

  useLayoutEffect(() => {
    if (courseScrollPosition.current === null) return
    window.scrollTo(0, courseScrollPosition.current)
    courseScrollPosition.current = null
  }, [courseSwitch])

  useEffect(() => {
    let mounted = true
    getCourses(session.accessToken)
      .then((courseList) => {
        if (mounted) setCourses(courseList)
      })
      .catch((requestError) => {
        if (mounted) setCourseListError(requestError.message || 'Could not load courses.')
      })
      .finally(() => {
        if (mounted) setLoadingCourses(false)
      })

    return () => {
      mounted = false
    }
  }, [session.accessToken])

  async function openCourse(course) {
    const requestId = ++rosterRequestId.current
    courseScrollPosition.current = window.scrollY
    setCourseSwitch((current) => current + 1)
    setActiveCourse(course)
    setLoadingRoster(true)
    setRosterError('')
    setStudents([])
    setDrafts({})
    setSelectedStudentIds(new Set())
    setBulkGrade('')
    setBulkMessage(null)
    setRowStates({})
    try {
      const roster = await getCourseGrades(course.courseId, session.accessToken)
      if (requestId !== rosterRequestId.current) return
      setStudents(roster)
      setDrafts(Object.fromEntries(roster.map((student) => [
        student.userId,
        student.grade == null ? '' : String(student.grade),
      ])))
    } catch (requestError) {
      if (requestId === rosterRequestId.current) {
        setRosterError(requestError.message || 'Could not load this course.')
      }
    } finally {
      if (requestId === rosterRequestId.current) setLoadingRoster(false)
    }
  }

  function backToCourses() {
    rosterRequestId.current += 1
    setActiveCourse(null)
    setLoadingRoster(false)
    setRosterError('')
    setStudents([])
    setDrafts({})
    setSelectedStudentIds(new Set())
    setBulkGrade('')
    setBulkMessage(null)
    setRowStates({})
  }

  function updateDraft(userId, value) {
    setDrafts((current) => ({ ...current, [userId]: value }))
    setRowStates((current) => ({ ...current, [userId]: null }))
  }

  function toggleStudentSelection(userId) {
    setSelectedStudentIds((current) => {
      const next = new Set(current)
      if (next.has(userId)) next.delete(userId)
      else next.add(userId)
      return next
    })
    setBulkMessage(null)
  }

  function toggleAllStudents() {
    const allSelected = students.length > 0 && students.every((student) =>
      selectedStudentIds.has(student.userId),
    )
    setSelectedStudentIds(
      allSelected ? new Set() : new Set(students.map((student) => student.userId)),
    )
    setBulkMessage(null)
  }

  async function saveBulkGrade() {
    const grade = Number(bulkGrade)
    if (selectedStudentIds.size === 0) {
      setBulkMessage({ type: 'error', text: 'Select at least one student.' })
      return
    }
    if (bulkGrade === '' || !Number.isFinite(grade) || grade < 0 || grade > 100) {
      setBulkMessage({ type: 'error', text: 'Enter a mark from 0 to 100.' })
      return
    }

    setBulkSaving(true)
    setBulkMessage(null)
    try {
      const updates = [...selectedStudentIds].map((userId) => ({ userId, grade }))
      const updatedRows = await updateBulkGrades(
        activeCourse.courseId,
        updates,
        session.accessToken,
      )
      const updatedById = new Map(updatedRows.map((row) => [row.userId, row]))
      setStudents((current) => current.map((student) =>
        updatedById.get(student.userId) ?? student,
      ))
      setDrafts((current) => ({
        ...current,
        ...Object.fromEntries(updatedRows.map((row) => [
          row.userId,
          String(row.grade ?? grade),
        ])),
      }))
      setRowStates((current) => ({
        ...current,
        ...Object.fromEntries(updatedRows.map((row) => [
          row.userId,
          { type: 'success', message: 'Saved' },
        ])),
      }))
      setSelectedStudentIds(new Set())
      setBulkMessage({
        type: 'success',
        text: `Grade applied to ${updatedRows.length} ${updatedRows.length === 1 ? 'student' : 'students'}.`,
      })
    } catch (requestError) {
      setBulkMessage({
        type: 'error',
        text: requestError.message || 'Could not apply the grade to selected students.',
      })
    } finally {
      setBulkSaving(false)
    }
  }

  function gradeIsUnchanged(student) {
    const draft = drafts[student.userId]
    return student.grade != null
      && draft !== undefined
      && draft !== ''
      && Number(draft) === Number(student.grade)
  }

  async function saveGrade(student) {
    const rawGrade = drafts[student.userId]
    const grade = Number(rawGrade)
    if (rawGrade === '' || !Number.isFinite(grade) || grade < 0 || grade > 100) {
      setRowStates((current) => ({
        ...current,
        [student.userId]: { type: 'error', message: 'Enter a mark from 0 to 100.' },
      }))
      return
    }
    if (gradeIsUnchanged(student)) return

    setSaving((current) => ({ ...current, [student.userId]: true }))
    setRowStates((current) => ({ ...current, [student.userId]: null }))
    try {
      const updated = await updateStudentGrade(
        activeCourse.courseId,
        student.userId,
        grade,
        session.accessToken,
      )
      setStudents((current) => current.map((row) =>
        row.userId === student.userId ? updated : row,
      ))
      setDrafts((current) => ({ ...current, [student.userId]: String(updated.grade ?? grade) }))
      setRowStates((current) => ({
        ...current,
        [student.userId]: { type: 'success', message: 'Saved' },
      }))
    } catch (requestError) {
      setRowStates((current) => ({
        ...current,
        [student.userId]: {
          type: 'error',
          message: requestError.message || 'Could not save this grade.',
        },
      }))
    } finally {
      setSaving((current) => ({ ...current, [student.userId]: false }))
    }
  }

  return (
    <div className="workspace">
      <header className="topbar">
        <a className="brand" href="/" aria-label="Academic ERP home">
          <span className="brand-mark">A</span>
          <span>Academic ERP</span>
        </a>
        <div className="account-area">
          <div className="account-copy">
            <span className="account-email">{session.email}</span>
          </div>
          <button className="button button-quiet" onClick={onSignOut} type="button">
            Sign out
          </button>
        </div>
      </header>

      <main className="workspace-main">
        <div className="page-heading">
          <p className="eyebrow">COURSE MANAGEMENT</p>
          <h1>Gradebook</h1>
          <p>Choose a course to view enrolled students and record individual marks.</p>
        </div>

        {!activeCourse && (
          <section className="course-list-section" aria-labelledby="course-list-title">
            <div className="course-list-heading">
              <div>
                <h2 id="course-list-title">Courses</h2>
                <p>Select a course to view its enrolled students.</p>
              </div>
              {!loadingCourses && !courseListError && (
                <span className="student-count">
                  {courses.length} {courses.length === 1 ? 'course' : 'courses'}
                </span>
              )}
            </div>

            {loadingCourses ? (
              <div className="loading-state">Loading courses…</div>
            ) : courseListError ? (
              <p className="workspace-error" role="alert">{courseListError}</p>
            ) : courses.length === 0 ? (
              <div className="empty-state">
                <h3>No courses available</h3>
                <p>Ensure the backend course seed data has been initialized.</p>
              </div>
            ) : (
              <div className="course-grid">
                {courses.map((course) => (
                  <button
                    className="course-card"
                    key={course.courseId}
                    onClick={() => void openCourse(course)}
                    type="button"
                  >
                    <span className="course-card-code">{course.courseCode}</span>
                    <span className="course-card-title">{course.name}</span>
                    <span className="course-card-footer">
                      Course ID {course.courseId} · View students
                    </span>
                  </button>
                ))}
              </div>
            )}
          </section>
        )}

        {activeCourse && (
          <section className="roster-section" aria-labelledby="roster-title">
            <div className="roster-toolbar">
              <button
                className="button button-quiet roster-back"
                disabled={bulkSaving || Object.values(saving).some(Boolean)}
                onClick={backToCourses}
                type="button"
              >
                ← Back to courses
              </button>
            </div>
            <div className="roster-heading">
              <div>
                <p className="eyebrow">{activeCourse.courseCode} · COURSE {activeCourse.courseId}</p>
                <h2 id="roster-title">Enrolled students</h2>
              </div>
              {!loadingRoster && !rosterError && (
                <span className="student-count">
                  {students.length} {students.length === 1 ? 'student' : 'students'}
                </span>
              )}
            </div>

            {loadingRoster ? (
              <div className="loading-state">Loading enrolled students…</div>
            ) : rosterError ? (
              <p className="workspace-error" role="alert">{rosterError}</p>
            ) : students.length === 0 ? (
              <div className="empty-state">
                <h3>No enrolled students</h3>
                <p>This course currently has no students in its roster.</p>
              </div>
            ) : (
              <>
                <div className="bulk-grade-panel">
                  <div className="bulk-grade-copy">
                    <strong>Apply one mark to selected students</strong>
                    <span>{selectedStudentIds.size} selected</span>
                  </div>
                  <div className="bulk-grade-controls">
                    <label className="field bulk-grade-field">
                      <span>Grade / 100</span>
                      <input
                        max="100"
                        min="0"
                        onChange={(event) => {
                          setBulkGrade(event.target.value)
                          setBulkMessage(null)
                        }}
                        step="1"
                        type="number"
                        value={bulkGrade}
                      />
                    </label>
                    <button
                      className="button button-primary"
                      disabled={bulkSaving || selectedStudentIds.size === 0 || Object.values(saving).some(Boolean)}
                      onClick={() => void saveBulkGrade()}
                      type="button"
                    >
                      {bulkSaving ? 'Updating…' : 'Apply grade'}
                    </button>
                  </div>
                  {bulkMessage && (
                    <p
                      className={`bulk-message ${bulkMessage.type}`}
                      role={bulkMessage.type === 'error' ? 'alert' : 'status'}
                    >
                      {bulkMessage.text}
                    </p>
                  )}
                </div>

                <div className="table-scroll">
                  <table className="roster-table">
                    <thead>
                      <tr>
                        <th className="select-column" scope="col">
                          <input
                            aria-label="Select all students"
                            checked={students.length > 0 && students.every((student) =>
                              selectedStudentIds.has(student.userId),
                            )}
                            className="selection-checkbox"
                            disabled={bulkSaving}
                            onChange={toggleAllStudents}
                            type="checkbox"
                          />
                        </th>
                        <th scope="col">Student</th>
                        <th scope="col">Email</th>
                        <th scope="col">User ID</th>
                        <th className="grade-column" scope="col">Grade / 100</th>
                      </tr>
                    </thead>
                    <tbody>
                      {students.map((student) => {
                        const rowState = rowStates[student.userId]
                        return (
                          <tr key={student.userId}>
                            <td className="select-cell">
                              <input
                                aria-label={`Select ${student.firstName} ${student.lastName} for bulk grading`}
                                checked={selectedStudentIds.has(student.userId)}
                                className="selection-checkbox"
                                disabled={bulkSaving}
                                onChange={() => toggleStudentSelection(student.userId)}
                                type="checkbox"
                              />
                            </td>
                            <td className="student-name">
                              {student.firstName} {student.lastName}
                            </td>
                            <td className="student-email">{student.email}</td>
                            <td className="student-id">{student.userId}</td>
                            <td className="grade-cell">
                              <div className="grade-editor">
                                <input
                                  aria-label={`Grade for ${student.firstName} ${student.lastName}`}
                                  disabled={bulkSaving}
                                  max="100"
                                  min="0"
                                  onChange={(event) => updateDraft(student.userId, event.target.value)}
                                  step="1"
                                  type="number"
                                  value={drafts[student.userId] ?? ''}
                                />
                                <button
                                  className="button button-small"
                                  disabled={Boolean(saving[student.userId]) || bulkSaving || gradeIsUnchanged(student)}
                                  onClick={() => void saveGrade(student)}
                                  type="button"
                                >
                                  {saving[student.userId] ? 'Saving…' : 'Save'}
                                </button>
                              </div>
                              {rowState && (
                                <span className={`row-message ${rowState.type}`} role="status">
                                  {rowState.message}
                                </span>
                              )}
                            </td>
                          </tr>
                        )
                      })}
                    </tbody>
                  </table>
                </div>
              </>
            )}
          </section>
        )}
      </main>
      <footer className="workspace-footer">
        Save marks individually or apply one mark to selected students.
      </footer>
    </div>
  )
}

export default CourseWorkspace
