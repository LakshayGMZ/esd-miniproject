function StudentAccessPage({ name, email, onBackToSignIn }) {
  return (
    <main className="auth-page">
      <div className="brand">
        <span className="brand-mark">A</span>
        <span>Academic ERP</span>
      </div>

      <section className="auth-card" aria-labelledby="student-access-title">
        <div className="auth-heading">
          <p className="eyebrow">STUDENT ACCOUNT</p>
          <h1 id="student-access-title">Faculty dashboard unavailable</h1>
          <p className="auth-subtitle">
            You are signed in as a student and don’t have access to the faculty dashboard.
          </p>
        </div>

        <dl className="student-identity">
          <div>
            <dt>Name</dt>
            <dd>{name}</dd>
          </div>
          <div>
            <dt>Email</dt>
            <dd>{email}</dd>
          </div>
        </dl>

        <button className="button button-primary auth-submit" onClick={onBackToSignIn} type="button">
          Back to sign in
        </button>
      </section>

      <p className="auth-footer">Academic ERP · Faculty gradebook</p>
    </main>
  )
}

export default StudentAccessPage
