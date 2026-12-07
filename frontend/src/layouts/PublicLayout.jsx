import React from 'react';
import { Link, Outlet } from 'react-router-dom';
import Navbar from '../components/Navbar';

export default function PublicLayout() {
  return (
    <div style={{ minHeight: '100vh', display: 'flex', flexDirection: 'column' }}>
      <Navbar />
      <main style={{ flex: 1 }}>
        <Outlet />
      </main>
      <footer style={{ background: '#1e1b4b', color: '#cbd5e1', padding: '36px 0', marginTop: 60 }}>
        <div className="container" style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 20 }}>
          <div>
            <div style={{ fontWeight: 800, fontSize: '1.1rem', color: '#fff', marginBottom: 6 }}>EduVerse Pro</div>
            <div style={{ fontSize: '0.88rem', maxWidth: 420 }}>
              Enterprise Online Learning Platform, Course Enrolment &amp; Instructor Payout System powered by Spring Boot and Oracle AI Database.
            </div>
          </div>
          <div style={{ display: 'flex', gap: 22, alignItems: 'center', fontSize: '0.9rem' }}>
            <Link to="/">Home</Link>
            <Link to="/courses">Course Catalogue</Link>
            <Link to="/about">About</Link>
            <Link to="/login">Login</Link>
          </div>
        </div>
      </footer>
    </div>
  );
}
