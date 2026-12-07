import React, { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Award, CheckCircle2, Circle, HelpCircle, PlayCircle } from 'lucide-react';
import { catalogApi, learnerApi } from '../../services/platformService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/LoadingSpinner';
import { extractApiError } from '../../utils/formatters';

export default function LearnerCoursePage() {
  const { courseId } = useParams();
  const { user } = useAuth();
  const { error } = useToast();

  const [course, setCourse] = useState(null);
  const [lessons, setLessons] = useState([]);
  const [quizzes, setQuizzes] = useState([]);
  const [completion, setCompletion] = useState(null);
  const [progressMap, setProgressMap] = useState({});
  const [loading, setLoading] = useState(true);

  const load = useCallback(() => {
    if (!user?.learnerId) { setLoading(false); return; }
    setLoading(true);
    Promise.all([
      catalogApi.getCourse(courseId),
      catalogApi.listLessons(courseId),
      learnerApi.listCourseQuizzes(courseId),
      learnerApi.getCourseCompletion(user.learnerId, courseId),
      learnerApi.getProgress(user.learnerId)
    ])
      .then(([c, ls, qs, comp, progSummary]) => {
        setCourse(c);
        setLessons(ls || []);
        setQuizzes(qs || []);
        setCompletion(comp);
        const map = {};
        (progSummary?.lessonProgress || []).forEach((lp) => {
          map[lp.lessonId] = lp;
        });
        setProgressMap(map);
      })
      .catch((err) => error(extractApiError(err, 'Failed to load course workspace')))
      .finally(() => setLoading(false));
  }, [courseId, user, error]);

  useEffect(() => { load(); }, [load]);

  if (loading) return <LoadingSpinner />;
  if (!course) return null;

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">{course.title}</h1>
          <p className="page-subtitle">Instructor: {course.instructorName} • Category: {course.categoryName}</p>
        </div>
        <Link to={`/learner/courses/${courseId}/quizzes`} className="btn btn-outline">
          <HelpCircle size={16} /> Course Quizzes ({quizzes.length})
        </Link>
      </div>

      {/* Progress & Certificate Banner */}
      <div className="card" style={{ marginBottom: 22 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 12, marginBottom: 10 }}>
          <div>
            <div style={{ fontWeight: 700, color: 'var(--navy)' }}>Course Completion: {completion?.completionPercentage ?? 0}%</div>
            <div style={{ fontSize: '0.86rem', color: 'var(--muted)' }}>
              Calculated directly by Oracle function <code>COURSE_COMPLETION</code>
            </div>
          </div>
          {completion?.certificateIssued && (
            <Link to="/learner/certificates" className="btn btn-success btn-sm">
              <Award size={15} /> Certificate Issued ({completion.certificateNumber})
            </Link>
          )}
        </div>
        <div className="progress-track" style={{ height: 12 }}>
          <div className="progress-fill" style={{ width: `${completion?.completionPercentage ?? 0}%` }} />
        </div>
      </div>

      <div className="card">
        <h3 style={{ marginTop: 0, color: 'var(--navy)' }}>Lessons ({lessons.length})</h3>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          {lessons.map((l) => {
            const lp = progressMap[l.id];
            const done = lp && Number(lp.completionPct) >= 100;
            return (
              <div key={l.id} style={{ padding: '14px 16px', border: '1px solid var(--border)', borderRadius: 12, display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 12, flexWrap: 'wrap' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                  {done ? <CheckCircle2 size={22} color="var(--success)" /> : <Circle size={22} color="var(--muted)" />}
                  <div>
                    <div style={{ fontWeight: 700, color: 'var(--navy)' }}>{l.lessonOrder}. {l.title}</div>
                    <div style={{ fontSize: '0.85rem', color: 'var(--muted)' }}>
                      {l.description || 'Lesson module'} • {l.durationMinutes} min
                    </div>
                  </div>
                </div>
                <Link to={`/learner/courses/${courseId}/lessons/${l.id}`} className="btn btn-primary btn-sm">
                  <PlayCircle size={15} /> {done ? 'Review Lesson' : 'Start Lesson'}
                </Link>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
