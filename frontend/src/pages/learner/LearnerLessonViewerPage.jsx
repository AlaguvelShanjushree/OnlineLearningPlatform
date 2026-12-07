import React, { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, ArrowRight, Award, CheckCircle2, Clock } from 'lucide-react';
import { catalogApi, learnerApi } from '../../services/platformService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/LoadingSpinner';
import { extractApiError } from '../../utils/formatters';

export default function LearnerLessonViewerPage() {
  const { courseId, lessonId } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const { success, error } = useToast();

  const [lessons, setLessons] = useState([]);
  const [lesson, setLesson] = useState(null);
  const [progress, setProgress] = useState(null);
  const [completion, setCompletion] = useState(null);
  const [loading, setLoading] = useState(true);
  const [updating, setUpdating] = useState(false);

  const load = useCallback(() => {
    if (!user?.learnerId) { setLoading(false); return; }
    setLoading(true);
    Promise.all([
      catalogApi.listLessons(courseId),
      learnerApi.getProgress(user.learnerId),
      learnerApi.getCourseCompletion(user.learnerId, courseId)
    ])
      .then(([ls, progSummary, comp]) => {
        setLessons(ls || []);
        setLesson((ls || []).find((x) => Number(x.id) === Number(lessonId)) || null);
        setProgress((progSummary?.lessonProgress || []).find((p) => Number(p.lessonId) === Number(lessonId)) || null);
        setCompletion(comp);
      })
      .catch((err) => error(extractApiError(err, 'Failed to load lesson')))
      .finally(() => setLoading(false));
  }, [courseId, lessonId, user, error]);

  useEffect(() => { load(); }, [load]);

  const markStatus = async (pct) => {
    setUpdating(true);
    try {
      await learnerApi.updateProgress({
        learnerId: user.learnerId,
        courseId: Number(courseId),
        lessonId: Number(lessonId),
        completionPct: pct
      });
      const updatedComp = await learnerApi.getCourseCompletion(user.learnerId, courseId);
      setCompletion(updatedComp);
      if (pct === 100 && updatedComp?.certificateIssued) {
        success(`Lesson completed! Course 100% finished — Certificate ${updatedComp.certificateNumber} issued!`);
      } else {
        success(pct === 100 ? 'Lesson marked as completed!' : 'Lesson marked as in progress.');
      }
      load();
    } catch (err) {
      error(extractApiError(err, 'Failed to update lesson progress'));
    } finally {
      setUpdating(false);
    }
  };

  if (loading) return <LoadingSpinner />;
  if (!lesson) return <div className="card">Lesson not found.</div>;

  const currentIdx = lessons.findIndex((x) => Number(x.id) === Number(lessonId));
  const prevLesson = currentIdx > 0 ? lessons[currentIdx - 1] : null;
  const nextLesson = currentIdx >= 0 && currentIdx < lessons.length - 1 ? lessons[currentIdx + 1] : null;
  const isCompleted = progress && Number(progress.completionPct) >= 100;

  return (
    <div>
      <div style={{ marginBottom: 16 }}>
        <Link to={`/learner/courses/${courseId}`} className="btn btn-outline btn-sm">
          <ArrowLeft size={14} /> Back to Course Overview
        </Link>
      </div>

      <div className="grid-2" style={{ gridTemplateColumns: 'minmax(0, 2fr) minmax(260px, 1fr)' }}>
        <div className="card">
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
            <span className="badge badge-info">Lesson {lesson.lessonOrder}</span>
            <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5, fontSize: '0.86rem', color: 'var(--muted)' }}>
              <Clock size={14} /> {lesson.durationMinutes} minutes
            </span>
          </div>

          <h1 style={{ margin: '0 0 14px', color: 'var(--navy)', fontSize: '1.65rem' }}>{lesson.title}</h1>

          <div style={{ background: 'var(--bg)', padding: 22, borderRadius: 12, minHeight: 180, marginBottom: 22 }}>
            <p style={{ margin: 0, fontSize: '1rem', lineHeight: 1.7 }}>
              {lesson.description || 'Study the concepts covered in this module and mark the lesson completed once finished.'}
            </p>
          </div>

          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12 }}>
            <div style={{ display: 'flex', gap: 10 }}>
              {prevLesson && (
                <button type="button" className="btn btn-outline" onClick={() => navigate(`/learner/courses/${courseId}/lessons/${prevLesson.id}`)}>
                  <ArrowLeft size={15} /> Previous
                </button>
              )}
              {nextLesson && (
                <button type="button" className="btn btn-outline" onClick={() => navigate(`/learner/courses/${courseId}/lessons/${nextLesson.id}`)}>
                  Next <ArrowRight size={15} />
                </button>
              )}
            </div>

            {isCompleted ? (
              <span className="badge badge-success" style={{ padding: '10px 16px', fontSize: '0.9rem' }}>
                <CheckCircle2 size={16} style={{ marginRight: 6 }} /> Completed (100%)
              </span>
            ) : (
              <div style={{ display: 'flex', gap: 10 }}>
                <button type="button" className="btn btn-outline" disabled={updating} onClick={() => markStatus(50)}>
                  Mark In Progress (50%)
                </button>
                <button type="button" className="btn btn-success" disabled={updating} onClick={() => markStatus(100)}>
                  <CheckCircle2 size={16} /> {updating ? 'Saving...' : 'Mark as Completed'}
                </button>
              </div>
            )}
          </div>
        </div>

        <div className="card">
          <h3 style={{ marginTop: 0, color: 'var(--navy)' }}>Course Progress</h3>
          <div style={{ fontSize: '1.4rem', fontWeight: 800, color: 'var(--primary)', marginBottom: 8 }}>
            {completion?.completionPercentage ?? 0}%
          </div>
          <div className="progress-track" style={{ marginBottom: 16 }}>
            <div className="progress-fill" style={{ width: `${completion?.completionPercentage ?? 0}%` }} />
          </div>

          {completion?.certificateIssued && (
            <Link to="/learner/certificates" className="btn btn-primary btn-sm" style={{ width: '100%', marginBottom: 16 }}>
              <Award size={15} /> View Certificate
            </Link>
          )}

          <div style={{ fontWeight: 700, fontSize: '0.86rem', color: 'var(--muted)', marginBottom: 8 }}>All Lessons</div>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
            {lessons.map((l) => (
              <Link
                key={l.id}
                to={`/learner/courses/${courseId}/lessons/${l.id}`}
                style={{
                  padding: '9px 12px',
                  borderRadius: 8,
                  fontSize: '0.88rem',
                  fontWeight: Number(l.id) === Number(lessonId) ? 700 : 500,
                  background: Number(l.id) === Number(lessonId) ? 'var(--info-bg)' : 'transparent',
                  color: Number(l.id) === Number(lessonId) ? 'var(--primary)' : 'var(--ink)'
                }}
              >
                {l.lessonOrder}. {l.title}
              </Link>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
