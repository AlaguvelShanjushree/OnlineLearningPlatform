import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, Award, BookOpen, CheckCircle2, ShieldCheck, Wallet } from 'lucide-react';
import { catalogApi } from '../../services/platformService';
import CourseCard from '../../components/CourseCard';
import LoadingSpinner from '../../components/LoadingSpinner';

export default function HomePage() {
  const [courses, setCourses] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    Promise.all([
      catalogApi.listCourses({ status: 'ACTIVE', size: 6, sort: 'id,asc' }),
      catalogApi.listPublicCategories()
    ])
      .then(([courseRes, catRes]) => {
        setCourses(courseRes.content || []);
        setCategories(catRes || []);
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, []);

  return (
    <div>
      {/* Hero */}
      <section className="gradient-bg" style={{ color: '#fff', padding: '72px 0' }}>
        <div className="container" style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(300px, 1fr))', gap: 36, alignItems: 'center' }}>
          <div>
            <span className="badge" style={{ background: 'rgba(255,255,255,0.16)', color: '#fff', marginBottom: 14 }}>
              Enterprise EdTech &amp; Instructor Payout Platform
            </span>
            <h1 style={{ fontSize: 'clamp(2rem, 4vw, 3.1rem)', lineHeight: 1.15, margin: '0 0 16px', fontWeight: 800 }}>
              Master In-Demand Tech Skills. Empower Every Instructor.
            </h1>
            <p style={{ fontSize: '1.05rem', color: '#e2e8f0', margin: '0 0 26px', maxWidth: 560 }}>
              Explore industry-ready courses, track lesson-by-lesson completion, earn Oracle-verified certificates, and automate transparent instructor revenue payouts.
            </p>
            <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap' }}>
              <Link to="/courses" className="btn" style={{ background: '#fff', color: 'var(--navy)' }}>
                Explore Courses <ArrowRight size={17} />
              </Link>
              <Link to="/register" className="btn" style={{ background: 'rgba(255,255,255,0.14)', color: '#fff', borderColor: 'rgba(255,255,255,0.35)' }}>
                Join as Learner
              </Link>
            </div>
          </div>

          <div className="card" style={{ background: 'rgba(255,255,255,0.1)', borderColor: 'rgba(255,255,255,0.2)', color: '#fff', backdropFilter: 'blur(12px)' }}>
            <h3 style={{ margin: '0 0 14px' }}>Built for Scale &amp; Integrity</h3>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 12, fontSize: '0.94rem' }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <CheckCircle2 size={18} /> Oracle PL/SQL coupon validation &amp; certificate triggers
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <BookOpen size={18} /> Real-time lesson completion &amp; interactive assessments
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <Wallet size={18} /> Automated monthly instructor revenue share payouts
              </div>
              <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <ShieldCheck size={18} /> JWT &amp; role-based access for Admin, Instructor &amp; Learner
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Categories */}
      <section className="container" style={{ marginTop: 48 }}>
        <div className="page-header">
          <div>
            <h2 className="page-title">Browse by Category</h2>
            <p className="page-subtitle">Pick a domain directly from our active Oracle course categories.</p>
          </div>
          <Link to="/courses" className="btn btn-outline btn-sm">View All Courses</Link>
        </div>
        <div style={{ display: 'flex', flexWrap: 'wrap', gap: 12 }}>
          {categories.map((cat) => (
            <Link
              key={cat.id}
              to={`/courses?categoryId=${cat.id}`}
              className="card"
              style={{ padding: '14px 20px', display: 'inline-flex', alignItems: 'center', gap: 10, fontWeight: 600 }}
            >
              <span style={{ width: 10, height: 10, borderRadius: '50%', background: 'var(--primary)' }} />
              <span>{cat.name}</span>
            </Link>
          ))}
        </div>
      </section>

      {/* Featured Courses */}
      <section className="container" style={{ marginTop: 48 }}>
        <div className="page-header">
          <div>
            <h2 className="page-title">Featured Courses</h2>
            <p className="page-subtitle">Live courses loaded from the Oracle database.</p>
          </div>
        </div>
        {loading ? (
          <LoadingSpinner label="Loading featured courses..." />
        ) : (
          <div className="grid-3">
            {courses.map((course) => (
              <CourseCard key={course.id} course={course} />
            ))}
          </div>
        )}
      </section>

      {/* Why EduVerse */}
      <section className="container" style={{ marginTop: 56 }}>
        <div className="grid-3">
          <div className="card">
            <BookOpen size={26} color="var(--primary)" />
            <h3 style={{ color: 'var(--navy)' }}>Structured Learning</h3>
            <p style={{ color: 'var(--muted)', margin: 0 }}>
              Sequential lessons, progress tracking via Oracle functions, and quizzes to test mastery.
            </p>
          </div>
          <div className="card">
            <Award size={26} color="var(--secondary)" />
            <h3 style={{ color: 'var(--navy)' }}>Instant Certificates</h3>
            <p style={{ color: 'var(--muted)', margin: 0 }}>
              Certificates are automatically issued by Oracle triggers as soon as all course lessons reach 100%.
            </p>
          </div>
          <div className="card">
            <Wallet size={26} color="var(--success)" />
            <h3 style={{ color: 'var(--navy)' }}>Transparent Payouts</h3>
            <p style={{ color: 'var(--muted)', margin: 0 }}>
              Instructors track enrolled learners, net revenue, refunds, and monthly payout history in real time.
            </p>
          </div>
        </div>
      </section>
    </div>
  );
}
