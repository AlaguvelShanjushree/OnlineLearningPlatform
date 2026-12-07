import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { BookOpen, Clock, HelpCircle, Tag, User, CheckCircle2 } from 'lucide-react';
import { catalogApi, learnerApi } from '../../services/platformService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import LoadingSpinner from '../../components/LoadingSpinner';
import StatusBadge from '../../components/StatusBadge';
import { extractApiError, formatCurrency } from '../../utils/formatters';

export default function CourseDetailsPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { isAuthenticated, user } = useAuth();
  const { success, error } = useToast();

  const [course, setCourse] = useState(null);
  const [lessons, setLessons] = useState([]);
  const [quizzes, setQuizzes] = useState([]);
  const [loading, setLoading] = useState(true);
  const [alreadyEnrolled, setAlreadyEnrolled] = useState(false);

  const [couponCode, setCouponCode] = useState('');
  const [couponPreview, setCouponPreview] = useState(null);
  const [checkingCoupon, setCheckingCoupon] = useState(false);
  const [paymentMethod, setPaymentMethod] = useState('UPI');
  const [enrolling, setEnrolling] = useState(false);

  useEffect(() => {
    setLoading(true);
    Promise.all([
      catalogApi.getCourse(id),
      catalogApi.listLessons(id),
      isAuthenticated ? learnerApi.listCourseQuizzes(id).catch(() => []) : Promise.resolve([])
    ])
      .then(async ([courseData, lessonsData, quizzesData]) => {
        setCourse(courseData);
        setLessons(lessonsData || []);
        setQuizzes(quizzesData || []);
        if (isAuthenticated && user?.role === 'LEARNER' && user?.learnerId) {
          try {
            const myRes = await learnerApi.myEnrolments(user.learnerId, { size: 100 });
            const list = myRes.content || [];
            setAlreadyEnrolled(list.some((e) => Number(e.courseId) === Number(id)));
          } catch {
            // ignore
          }
        }
      })
      .catch((err) => error(extractApiError(err, 'Failed to load course details')))
      .finally(() => setLoading(false));
  }, [id, isAuthenticated, user, error]);

  const handleApplyCoupon = async () => {
    if (!couponCode.trim()) {
      setCouponPreview(null);
      return;
    }
    setCheckingCoupon(true);
    try {
      const res = await catalogApi.validateCoupon(couponCode.trim(), id);
      setCouponPreview(res);
      if (res.valid) {
        success(`Coupon ${res.code} applied (${res.discountPct}% off)`);
      } else {
        error(res.message || 'Coupon is not valid');
      }
    } catch (err) {
      setCouponPreview(null);
      error(extractApiError(err, 'Coupon validation failed'));
    } finally {
      setCheckingCoupon(false);
    }
  };

  const handleEnrol = async () => {
    if (!isAuthenticated) {
      navigate('/login');
      return;
    }
    if (user?.role !== 'LEARNER' || !user?.learnerId) {
      error('Please sign in with a Learner account to enrol in courses.');
      return;
    }
    setEnrolling(true);
    try {
      await learnerApi.enrol({
        learnerId: user.learnerId,
        courseId: Number(id),
        couponCode: couponPreview?.valid ? couponPreview.code : (couponCode.trim() || null),
        paymentMethod
      });
      success('Enrolment and payment successful! Redirecting to your course...');
      navigate(`/learner/courses/${id}`);
    } catch (err) {
      error(extractApiError(err, 'Could not complete enrolment'));
    } finally {
      setEnrolling(false);
    }
  };

  if (loading) return <div className="container"><LoadingSpinner label="Loading course details..." /></div>;
  if (!course) return <div className="container" style={{ paddingTop: 40 }}><p>Course not found.</p></div>;

  const totalDuration = lessons.reduce((sum, l) => sum + (l.durationMinutes || 0), 0);
  const payableAmount = couponPreview?.valid ? couponPreview.finalAmount : course.price;

  return (
    <div>
      <section className="gradient-bg" style={{ color: '#fff', padding: '48px 0' }}>
        <div className="container" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(300px, 1fr))', gap: 28, alignItems: 'center' }}>
          <div>
            <div style={{ display: 'flex', gap: 10, alignItems: 'center', marginBottom: 12 }}>
              <span className="badge" style={{ background: 'rgba(255,255,255,0.2)', color: '#fff' }}>{course.categoryName}</span>
              <StatusBadge status={course.status} />
            </div>
            <h1 style={{ margin: '0 0 12px', fontSize: '2.1rem' }}>{course.title}</h1>
            <p style={{ margin: '0 0 18px', color: '#e2e8f0', fontSize: '1.02rem' }}>{course.description}</p>
            <div style={{ display: 'flex', gap: 20, flexWrap: 'wrap', fontSize: '0.92rem', color: '#e2e8f0' }}>
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}><User size={16} /> {course.instructorName}</span>
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}><BookOpen size={16} /> {lessons.length} Lessons</span>
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}><Clock size={16} /> {totalDuration} mins</span>
            </div>
          </div>

          <div className="card" style={{ color: 'var(--ink)' }}>
            <div style={{ fontSize: '0.85rem', color: 'var(--muted)', fontWeight: 600 }}>Course Fee</div>
            <div style={{ display: 'flex', alignItems: 'baseline', gap: 10, margin: '4px 0 16px' }}>
              <span style={{ fontSize: '2rem', fontWeight: 800, color: 'var(--navy)' }}>{formatCurrency(payableAmount)}</span>
              {couponPreview?.valid && (
                <span style={{ textDecoration: 'line-through', color: 'var(--muted)' }}>{formatCurrency(course.price)}</span>
              )}
            </div>

            {alreadyEnrolled ? (
              <Link to={`/learner/courses/${id}`} className="btn btn-success" style={{ width: '100%' }}>
                <CheckCircle2 size={18} /> Go to Course Learning Page
              </Link>
            ) : (
              <>
                <div className="form-group">
                  <label className="form-label">Have a Coupon Code?</label>
                  <div style={{ display: 'flex', gap: 8 }}>
                    <input
                      type="text"
                      className="form-control"
                      placeholder="e.g. STUDENT15"
                      value={couponCode}
                      onChange={(e) => setCouponCode(e.target.value.toUpperCase())}
                    />
                    <button type="button" className="btn btn-outline" onClick={handleApplyCoupon} disabled={checkingCoupon}>
                      <Tag size={15} /> {checkingCoupon ? '...' : 'Apply'}
                    </button>
                  </div>
                  {couponPreview && (
                    <span style={{ fontSize: '0.82rem', color: couponPreview.valid ? 'var(--success)' : 'var(--danger)' }}>
                      {couponPreview.message} {couponPreview.valid ? `(-${formatCurrency(couponPreview.discountAmount)})` : ''}
                    </span>
                  )}
                </div>

                <div className="form-group">
                  <label className="form-label">Payment Method</label>
                  <select className="form-control" value={paymentMethod} onChange={(e) => setPaymentMethod(e.target.value)}>
                    <option value="UPI">UPI</option>
                    <option value="CARD">Card</option>
                    <option value="NET_BANKING">Net Banking</option>
                  </select>
                </div>

                {lessons.length === 0 && (
                  <div style={{ fontSize: '0.84rem', color: 'var(--warning)', fontWeight: 600, marginBottom: 10 }}>
                    This course has no published lessons yet and is not open for enrolment.
                  </div>
                )}

                <button
                  type="button"
                  className="btn btn-primary"
                  style={{ width: '100%' }}
                  onClick={handleEnrol}
                  disabled={enrolling || course.status !== 'ACTIVE' || lessons.length === 0}
                >
                  {enrolling ? 'Processing Enrolment...' : lessons.length === 0 ? 'No Lessons Available' : isAuthenticated ? 'Enrol & Pay Now' : 'Sign In to Enrol'}
                </button>
              </>
            )}
          </div>
        </div>
      </section>

      <section className="container" style={{ marginTop: 34 }}>
        <div className="grid-2">
          <div className="card">
            <h2 style={{ margin: '0 0 14px', fontSize: '1.25rem', color: 'var(--navy)' }}>Course Curriculum ({lessons.length} Lessons)</h2>
            {lessons.length === 0 ? (
              <p style={{ color: 'var(--muted)' }}>No lessons added to this course yet.</p>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                {lessons.map((lesson) => (
                  <div key={lesson.id} style={{ padding: '12px 14px', border: '1px solid var(--border)', borderRadius: 10, display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10 }}>
                    <div>
                      <div style={{ fontWeight: 700, color: 'var(--navy)' }}>
                        {lesson.lessonOrder}. {lesson.title}
                      </div>
                      {lesson.description && (
                        <div style={{ fontSize: '0.85rem', color: 'var(--muted)' }}>{lesson.description}</div>
                      )}
                    </div>
                    <span className="badge badge-info">{lesson.durationMinutes} min</span>
                  </div>
                ))}
              </div>
            )}
          </div>

          <div className="card">
            <h2 style={{ margin: '0 0 14px', fontSize: '1.25rem', color: 'var(--navy)' }}>Assessments &amp; Certification</h2>
            <p style={{ color: 'var(--muted)', fontSize: '0.92rem' }}>
              Complete 100% of lessons in this course to automatically unlock your verified certificate issued by the Oracle database trigger.
            </p>
            {quizzes.length > 0 && (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 10, marginTop: 14 }}>
                {quizzes.map((q) => (
                  <div key={q.id} style={{ padding: '12px 14px', border: '1px solid var(--border)', borderRadius: 10, display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 8, fontWeight: 600 }}>
                      <HelpCircle size={16} color="var(--secondary)" /> {q.title}
                    </span>
                    <span className="badge badge-purple">{q.totalMarks} Marks • {q.maxAttempts} Attempts</span>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      </section>
    </div>
  );
}
