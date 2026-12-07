import React from 'react';
import { Link } from 'react-router-dom';
import { Database, Layers, Shield, Users } from 'lucide-react';

export default function AboutPage() {
  return (
    <div className="container" style={{ paddingTop: 42 }}>
      <div className="card gradient-bg" style={{ color: '#fff', padding: 36, marginBottom: 28 }}>
        <h1 style={{ margin: '0 0 10px', fontSize: '2rem' }}>About EduVerse Pro</h1>
        <p style={{ margin: 0, maxWidth: 740, color: '#e2e8f0' }}>
          EduVerse Pro is an enterprise-grade Online Learning Platform, Course Enrolment, and Instructor Payout System engineered with React, Spring Boot 3.4 (Java 23), and Oracle AI Database 26ai Free.
        </p>
      </div>

      <div className="grid-2" style={{ marginBottom: 28 }}>
        <div className="card">
          <div style={{ display: 'flex', gap: 10, alignItems: 'center', marginBottom: 10 }}>
            <Database size={22} color="var(--primary)" />
            <h3 style={{ margin: 0, color: 'var(--navy)' }}>Oracle-Powered Core Logic</h3>
          </div>
          <p style={{ color: 'var(--muted)', margin: 0 }}>
            Built directly over the existing <code>ONLINE_LEARNING</code> schema using PL/SQL functions (<code>COURSE_COMPLETION</code>), triggers (<code>TRG_VALIDATE_COUPON</code>, <code>TRG_ISSUE_CERTIFICATE</code>), reporting views, and guarded monthly payout generation.
          </p>
        </div>
        <div className="card">
          <div style={{ display: 'flex', gap: 10, alignItems: 'center', marginBottom: 10 }}>
            <Shield size={22} color="var(--secondary)" />
            <h3 style={{ margin: 0, color: 'var(--navy)' }}>Role-Based Access Control</h3>
          </div>
          <p style={{ color: 'var(--muted)', margin: 0 }}>
            Dedicated portals for <strong>Learners</strong>, <strong>Instructors</strong>, and <strong>Administrators</strong> protected by stateless JWT authentication and Spring Security ownership validation.
          </p>
        </div>
        <div className="card">
          <div style={{ display: 'flex', gap: 10, alignItems: 'center', marginBottom: 10 }}>
            <Layers size={22} color="var(--primary)" />
            <h3 style={{ margin: 0, color: 'var(--navy)' }}>Enterprise Scalability</h3>
          </div>
          <p style={{ color: 'var(--muted)', margin: 0 }}>
            Server-side pagination, search filtering, and database-level aggregations designed to scale cleanly across 600+ courses, 200+ instructors, and 80,000+ learners.
          </p>
        </div>
        <div className="card">
          <div style={{ display: 'flex', gap: 10, alignItems: 'center', marginBottom: 10 }}>
            <Users size={22} color="var(--success)" />
            <h3 style={{ margin: 0, color: 'var(--navy)' }}>Three Integrated Portals</h3>
          </div>
          <p style={{ color: 'var(--muted)', margin: 0 }}>
            Learners browse, enrol, study, and earn certificates; Instructors manage courses, lessons, quizzes, and earnings; Admins oversee users, payments, payouts, and 7 analytics reports.
          </p>
        </div>
      </div>

      <div style={{ textAlign: 'center' }}>
        <Link to="/courses" className="btn btn-primary">Browse Course Catalogue</Link>
      </div>
    </div>
  );
}
