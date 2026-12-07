import React, { useCallback, useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { CheckCircle2, HelpCircle } from 'lucide-react';
import { learnerApi } from '../../services/platformService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusBadge from '../../components/StatusBadge';
import EmptyState from '../../components/EmptyState';
import { extractApiError, formatDateTime } from '../../utils/formatters';

export default function LearnerQuizPage() {
  const { courseId: routeCourseId } = useParams();
  const { user } = useAuth();
  const { success, error } = useToast();

  const [enrolments, setEnrolments] = useState([]);
  const [selectedCourseId, setSelectedCourseId] = useState(routeCourseId || '');
  const [quizzes, setQuizzes] = useState([]);
  const [selectedQuiz, setSelectedQuiz] = useState(null);
  const [questions, setQuestions] = useState([]);
  const [attempts, setAttempts] = useState([]);
  const [answers, setAnswers] = useState({});
  const [marksInput, setMarksInput] = useState('');
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!user?.learnerId) { setLoading(false); return; }
    learnerApi.myEnrolments(user.learnerId, { size: 50 })
      .then((res) => {
        const list = res.content || [];
        setEnrolments(list);
        if (!selectedCourseId && list.length > 0) {
          setSelectedCourseId(String(list[0].courseId));
        }
      })
      .catch((err) => error(extractApiError(err, 'Failed to load enrolled courses')))
      .finally(() => setLoading(false));
  }, [user, selectedCourseId, error]);

  const loadQuizzes = useCallback(() => {
    if (!selectedCourseId) return;
    learnerApi.listCourseQuizzes(selectedCourseId)
      .then((qs) => {
        const list = qs || [];
        setQuizzes(list);
        if (list.length > 0) {
          setSelectedQuiz(list[0]);
        } else {
          setSelectedQuiz(null);
        }
      })
      .catch((err) => error(extractApiError(err, 'Failed to load quizzes')));
  }, [selectedCourseId, error]);

  useEffect(() => { loadQuizzes(); }, [loadQuizzes]);

  const loadQuizDetails = useCallback(() => {
    if (!selectedQuiz || !user?.learnerId) return;
    Promise.all([
      learnerApi.listQuizQuestions(selectedQuiz.id),
      learnerApi.listQuizAttempts(selectedQuiz.id, user.learnerId)
    ])
      .then(([qs, atts]) => {
        setQuestions(qs || []);
        setAttempts(atts || []);
        setAnswers({});
        setMarksInput('');
      })
      .catch((err) => error(extractApiError(err, 'Failed to load quiz details')));
  }, [selectedQuiz, user, error]);

  useEffect(() => { loadQuizDetails(); }, [loadQuizDetails]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!selectedQuiz) return;
    setSubmitting(true);
    try {
      const payload = questions.length > 0
        ? { learnerId: user.learnerId, answers }
        : { learnerId: user.learnerId, marksObtained: Number(marksInput) };
      const res = await learnerApi.submitQuizAttempt(selectedQuiz.id, payload);
      success(`Quiz submitted! Score: ${res.marksObtained}/${res.totalMarks} (${res.passed ? 'PASSED' : 'TRY AGAIN'})`);
      loadQuizDetails();
    } catch (err) {
      error(extractApiError(err, 'Failed to submit quiz attempt'));
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) return <LoadingSpinner />;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Quizzes &amp; Assessments</h1>
          <p className="page-subtitle">Attend quizzes for your enrolled courses and review your attempt scores.</p>
        </div>
      </div>

      {enrolments.length === 0 ? (
        <EmptyState title="No enrolled courses" message="Enrol in a course first to access its quizzes." />
      ) : (
        <>
          <div className="card filter-bar">
            <label className="form-label" style={{ margin: 0 }}>Enrolled Course:</label>
            <select className="form-control" style={{ maxWidth: 380 }} value={selectedCourseId} onChange={(e) => setSelectedCourseId(e.target.value)}>
              {enrolments.map((e) => <option key={e.courseId} value={e.courseId}>{e.courseTitle}</option>)}
            </select>
            {quizzes.length > 1 && (
              <select
                className="form-control"
                style={{ maxWidth: 300 }}
                value={selectedQuiz?.id || ''}
                onChange={(e) => setSelectedQuiz(quizzes.find((q) => Number(q.id) === Number(e.target.value)) || null)}
              >
                {quizzes.map((q) => <option key={q.id} value={q.id}>{q.title}</option>)}
              </select>
            )}
          </div>

          {!selectedQuiz ? (
            <EmptyState title="No quizzes for this course" message="The instructor has not added any quizzes to this course yet." />
          ) : (
            <div className="grid-2">
              <div className="card">
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
                  <h3 style={{ margin: 0, color: 'var(--navy)', display: 'flex', alignItems: 'center', gap: 8 }}>
                    <HelpCircle size={18} color="var(--secondary)" /> {selectedQuiz.title}
                  </h3>
                  <StatusBadge status={selectedQuiz.status} />
                </div>
                <p style={{ color: 'var(--muted)', fontSize: '0.88rem', marginBottom: 18 }}>
                  Total Marks: <strong>{selectedQuiz.totalMarks}</strong> • Passing: <strong>{selectedQuiz.passingMarks}</strong> • Attempts Used: <strong>{attempts.length} / {selectedQuiz.maxAttempts}</strong>
                </p>

                {attempts.length >= selectedQuiz.maxAttempts ? (
                  <div style={{ background: 'var(--warning-bg)', color: 'var(--warning)', padding: 14, borderRadius: 10, fontWeight: 600 }}>
                    You have reached the maximum allowed attempts ({selectedQuiz.maxAttempts}) for this quiz.
                  </div>
                ) : (
                  <form onSubmit={handleSubmit}>
                    {questions.length > 0 ? (
                      <div style={{ display: 'flex', flexDirection: 'column', gap: 14, marginBottom: 16 }}>
                        {questions.map((q, idx) => (
                          <div key={q.id} style={{ padding: 14, border: '1px solid var(--border)', borderRadius: 10 }}>
                            <div style={{ fontWeight: 700, marginBottom: 8 }}>{idx + 1}. {q.questionText} ({q.marks} pts)</div>
                            {['A', 'B', 'C', 'D'].filter((opt) => q[`option${opt}`]).map((opt) => (
                              <label key={opt} style={{ display: 'flex', alignItems: 'center', gap: 8, padding: '4px 0', cursor: 'pointer' }}>
                                <input
                                  type="radio"
                                  name={`q-${q.id}`}
                                  value={opt}
                                  checked={answers[q.id] === opt}
                                  onChange={() => setAnswers((prev) => ({ ...prev, [q.id]: opt }))}
                                  required
                                />
                                <span><strong>{opt}.</strong> {q[`option${opt}`]}</span>
                              </label>
                            ))}
                          </div>
                        ))}
                      </div>
                    ) : (
                      <div className="form-group">
                        <label className="form-label">Assessment Score Obtained (0 – {Math.min(100, Number(selectedQuiz.totalMarks))})</label>
                        <input
                          type="number"
                          step="0.01"
                          min="0"
                          max={Math.min(100, Number(selectedQuiz.totalMarks))}
                          className="form-control"
                          placeholder="Enter quiz marks obtained"
                          value={marksInput}
                          onChange={(e) => setMarksInput(e.target.value)}
                          required
                        />
                        <span style={{ fontSize: '0.8rem', color: 'var(--muted)' }}>
                          Recorded directly in Oracle <code>QUIZ_ATTEMPTS</code> (MCQ questions appear automatically when <code>QUIZ_QUESTIONS</code> has rows).
                        </span>
                      </div>
                    )}

                    <button type="submit" className="btn btn-primary" disabled={submitting}>
                      <CheckCircle2 size={16} /> {submitting ? 'Submitting...' : 'Submit Quiz Attempt'}
                    </button>
                  </form>
                )}
              </div>

              <div className="card">
                <h3 style={{ marginTop: 0, color: 'var(--navy)' }}>Attempt History</h3>
                {attempts.length === 0 ? (
                  <p style={{ color: 'var(--muted)' }}>No attempts submitted yet.</p>
                ) : (
                  <div className="table-wrap">
                    <table className="table">
                      <thead>
                        <tr><th>Attempt</th><th>Score</th><th>Result</th><th>Date</th></tr>
                      </thead>
                      <tbody>
                        {attempts.map((a, idx) => (
                          <tr key={a.id}>
                            <td>#{attempts.length - idx}</td>
                            <td style={{ fontWeight: 700 }}>{a.marksObtained} / {a.totalMarks}</td>
                            <td><StatusBadge status={a.passed ? 'PASSED' : 'FAILED'} /></td>
                            <td>{formatDateTime(a.attemptDate)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
            </div>
          )}
        </>
      )}
    </div>
  );
}
