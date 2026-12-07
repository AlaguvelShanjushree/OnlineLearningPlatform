import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Search, ShoppingBag, Tag } from 'lucide-react';
import { catalogApi, learnerApi } from '../../services/platformService';
import { useAuth } from '../../hooks/useAuth';
import { useToast } from '../../hooks/useToast';
import CourseCard from '../../components/CourseCard';
import LoadingSpinner from '../../components/LoadingSpinner';
import Pagination from '../../components/Pagination';
import { extractApiError, formatCurrency } from '../../utils/formatters';

export default function LearnerBrowsePage() {
  const { user } = useAuth();
  const { success, error } = useToast();
  const navigate = useNavigate();

  const [courses, setCourses] = useState([]);
  const [categories, setCategories] = useState([]);
  const [enrolledIds, setEnrolledIds] = useState(new Set());
  const [pageInfo, setPageInfo] = useState(null);
  const [page, setPage] = useState(0);
  const [search, setSearch] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [loading, setLoading] = useState(true);

  const [enrolTarget, setEnrolTarget] = useState(null);
  const [couponCode, setCouponCode] = useState('');
  const [couponPreview, setCouponPreview] = useState(null);
  const [paymentMethod, setPaymentMethod] = useState('UPI');
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    catalogApi.listPublicCategories().then(setCategories).catch(() => {});
    if (user?.learnerId) {
      learnerApi.myEnrolments(user.learnerId, { size: 200 })
        .then((res) => setEnrolledIds(new Set((res.content || []).map((e) => e.courseId))))
        .catch(() => {});
    }
  }, [user]);

  useEffect(() => {
    setLoading(true);
    catalogApi.listCourses({
      status: 'ACTIVE', page, size: 9,
      search: search.trim() || undefined,
      categoryId: categoryId || undefined
    })
      .then((res) => {
        setCourses(res.content || []);
        setPageInfo(res.page || res);
      })
      .catch((err) => error(extractApiError(err, 'Failed to load courses')))
      .finally(() => setLoading(false));
  }, [page, search, categoryId, error]);

  const checkCoupon = async () => {
    if (!couponCode.trim() || !enrolTarget) return;
    try {
      const res = await catalogApi.validateCoupon(couponCode.trim(), enrolTarget.id);
      setCouponPreview(res);
      if (res.valid) success(`Coupon ${res.code} valid!`);
      else error(res.message);
    } catch (err) {
      setCouponPreview(null);
      error(extractApiError(err, 'Invalid coupon'));
    }
  };

  const confirmEnrol = async (e) => {
    e.preventDefault();
    if (!enrolTarget) return;
    setSubmitting(true);
    try {
      await learnerApi.enrol({
        learnerId: user.learnerId,
        courseId: enrolTarget.id,
        couponCode: couponCode.trim() || null,
        paymentMethod
      });
      success(`Enrolled in ${enrolTarget.title}!`);
      setEnrolTarget(null);
      navigate(`/learner/courses/${enrolTarget.id}`);
    } catch (err) {
      error(extractApiError(err, 'Enrolment failed'));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Browse Courses</h1>
          <p className="page-subtitle">Discover courses, apply promo coupons, and enrol instantaneously.</p>
        </div>
      </div>

      <div className="card filter-bar">
        <div style={{ position: 'relative', flex: '1 1 240px' }}>
          <Search size={16} style={{ position: 'absolute', left: 12, top: 13, color: 'var(--muted)' }} />
          <input
            type="text"
            className="form-control"
            style={{ paddingLeft: 36 }}
            placeholder="Search courses..."
            value={search}
            onChange={(e) => { setSearch(e.target.value); setPage(0); }}
          />
        </div>
        <select className="form-control" style={{ width: 200 }} value={categoryId} onChange={(e) => { setCategoryId(e.target.value); setPage(0); }}>
          <option value="">All Categories</option>
          {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
        </select>
      </div>

      {loading ? <LoadingSpinner /> : (
        <>
          <div className="grid-3">
            {courses.map((course) => {
              const isEnrolled = enrolledIds.has(course.id);
              return (
                <CourseCard
                  key={course.id}
                  course={course}
                  action={isEnrolled ? (
                    <button type="button" className="btn btn-success btn-sm" style={{ flex: 1 }} onClick={() => navigate(`/learner/courses/${course.id}`)}>
                      Continue
                    </button>
                  ) : (course.lessonCount ?? 0) < 1 ? (
                    <button
                      type="button"
                      className="btn btn-outline btn-sm"
                      style={{ flex: 1 }}
                      disabled
                    >
                      No Lessons Yet
                    </button>
                  ) : (
                    <button
                      type="button"
                      className="btn btn-primary btn-sm"
                      style={{ flex: 1 }}
                      onClick={() => { setEnrolTarget(course); setCouponCode(''); setCouponPreview(null); }}
                    >
                      <ShoppingBag size={14} /> Enrol
                    </button>
                  )}
                />
              );
            })}
          </div>
          <Pagination pageInfo={pageInfo} page={page} onPageChange={setPage} />
        </>
      )}

      {enrolTarget && (
        <div className="modal-backdrop" onClick={() => setEnrolTarget(null)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <h3 style={{ marginTop: 0, color: 'var(--navy)' }}>Enrol in {enrolTarget.title}</h3>
            <p style={{ color: 'var(--muted)' }}>
              Original Price: <strong>{formatCurrency(enrolTarget.price)}</strong>
              {couponPreview?.valid && (
                <> → Final: <strong style={{ color: 'var(--success)' }}>{formatCurrency(couponPreview.finalAmount)}</strong></>
              )}
            </p>
            <form onSubmit={confirmEnrol}>
              <div className="form-group">
                <label className="form-label">Coupon Code (Optional)</label>
                <div style={{ display: 'flex', gap: 8 }}>
                  <input className="form-control" value={couponCode} onChange={(e) => setCouponCode(e.target.value.toUpperCase())} placeholder="e.g. STUDENT15" />
                  <button type="button" className="btn btn-outline" onClick={checkCoupon}><Tag size={14} /> Check</button>
                </div>
              </div>
              <div className="form-group">
                <label className="form-label">Payment Method</label>
                <select className="form-control" value={paymentMethod} onChange={(e) => setPaymentMethod(e.target.value)}>
                  <option value="UPI">UPI</option>
                  <option value="CARD">CARD</option>
                  <option value="NET_BANKING">NET_BANKING</option>
                </select>
              </div>
              <div style={{ display: 'flex', justifyContent: 'flex-end', gap: 10 }}>
                <button type="button" className="btn btn-outline" onClick={() => setEnrolTarget(null)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={submitting}>
                  {submitting ? 'Processing...' : 'Confirm & Pay'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}
