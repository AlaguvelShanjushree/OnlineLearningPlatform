import React from 'react';
import { NavLink, Link } from 'react-router-dom';
import {
  GraduationCap, LayoutDashboard, Users, UserCheck, FolderTree, BookOpen,
  ClipboardList, CreditCard, Wallet, BarChart3, Settings, PlusCircle,
  FileText, Award, TrendingUp, HelpCircle, User, Compass, X
} from 'lucide-react';

const MENU_BY_ROLE = {
  ADMIN: [
    { to: '/admin', label: 'Dashboard', icon: LayoutDashboard, end: true },
    { to: '/admin/learners', label: 'Learners', icon: Users },
    { to: '/admin/instructors', label: 'Instructors', icon: UserCheck },
    { to: '/admin/categories', label: 'Categories', icon: FolderTree },
    { to: '/admin/courses', label: 'Courses', icon: BookOpen },
    { to: '/admin/enrolments', label: 'Enrolments', icon: ClipboardList },
    { to: '/admin/payments', label: 'Payments', icon: CreditCard },
    { to: '/admin/payouts', label: 'Instructor Payouts', icon: Wallet },
    { to: '/admin/reports', label: 'Reports & Analytics', icon: BarChart3 },
    { to: '/admin/settings', label: 'Settings & Coupons', icon: Settings }
  ],
  INSTRUCTOR: [
    { to: '/instructor', label: 'Dashboard', icon: LayoutDashboard, end: true },
    { to: '/instructor/courses', label: 'My Courses', icon: BookOpen },
    { to: '/instructor/courses/new', label: 'Add Course', icon: PlusCircle },
    { to: '/instructor/lessons', label: 'Lessons & Quizzes', icon: FileText },
    { to: '/instructor/learners', label: 'Enrolled Learners', icon: Users },
    { to: '/instructor/earnings', label: 'Earnings', icon: TrendingUp },
    { to: '/instructor/payouts', label: 'Payout History', icon: Wallet },
    { to: '/instructor/profile', label: 'Profile', icon: User }
  ],
  LEARNER: [
    { to: '/learner', label: 'Dashboard', icon: LayoutDashboard, end: true },
    { to: '/learner/browse', label: 'Browse Courses', icon: Compass },
    { to: '/learner/courses', label: 'My Courses', icon: BookOpen },
    { to: '/learner/progress', label: 'Learning Progress', icon: TrendingUp },
    { to: '/learner/quizzes', label: 'Quizzes', icon: HelpCircle },
    { to: '/learner/certificates', label: 'Certificates', icon: Award },
    { to: '/learner/profile', label: 'Profile', icon: User }
  ]
};

export default function Sidebar({ role, open, onClose }) {
  const items = MENU_BY_ROLE[role] || [];
  return (
    <aside className={`sidebar ${open ? 'open' : ''}`}>
      <div className="sidebar-header">
        <Link to="/" className="brand" style={{ color: '#fff' }}>
          <span className="brand-icon"><GraduationCap size={20} /></span>
          <span>EduVerse Pro</span>
        </Link>
        <button
          type="button"
          className="mobile-menu-btn"
          style={{ color: '#fff', borderColor: 'rgba(255,255,255,0.2)' }}
          onClick={onClose}
          aria-label="Close sidebar"
        >
          <X size={18} />
        </button>
      </div>
      <div style={{ padding: '12px 16px 4px', fontSize: '0.74rem', textTransform: 'uppercase', letterSpacing: '0.08em', color: '#94a3b8' }}>
        {role} Portal
      </div>
      <nav className="sidebar-nav">
        {items.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.to}
              to={item.to}
              end={item.end}
              className={({ isActive }) => `sidebar-link ${isActive ? 'active' : ''}`}
              onClick={onClose}
            >
              <Icon size={18} />
              <span>{item.label}</span>
            </NavLink>
          );
        })}
      </nav>
    </aside>
  );
}
