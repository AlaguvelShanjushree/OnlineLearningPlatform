import React from 'react';
import { Link } from 'react-router-dom';
import { BookOpen, User } from 'lucide-react';
import { formatCurrency } from '../utils/formatters';
import StatusBadge from './StatusBadge';

export default function CourseCard({ course, action }) {
  return (
    <div className="course-card">
      <div className="course-banner">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
          <span className="badge" style={{ background: 'rgba(255,255,255,0.2)', color: '#fff' }}>
            {course.categoryName || 'Course'}
          </span>
          <StatusBadge status={course.status} />
        </div>
        <div style={{ fontSize: '1.3rem', fontWeight: 800 }}>
          {formatCurrency(course.price)}
        </div>
      </div>
      <div className="course-body">
        <h3 className="course-title">{course.title}</h3>
        <p className="course-desc">
          {course.description || 'Structured curriculum with hands-on lessons and assessments.'}
        </p>
        <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: '0.82rem', color: 'var(--muted)', paddingTop: 6, borderTop: '1px solid var(--border)' }}>
          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}>
            <User size={14} /> {course.instructorName}
          </span>
          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5 }}>
            <BookOpen size={14} /> {course.lessonCount ?? 0} lessons
          </span>
        </div>
        <div style={{ display: 'flex', gap: 8, marginTop: 6 }}>
          <Link to={`/courses/${course.id}`} className="btn btn-outline btn-sm" style={{ flex: 1 }}>
            View Details
          </Link>
          {action}
        </div>
      </div>
    </div>
  );
}
