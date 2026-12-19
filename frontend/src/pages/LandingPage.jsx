import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  MapPin,
  ShieldCheck,
  Activity,
  GitBranch,
  CheckCircle2,
  AlertCircle,
  Clock,
} from 'lucide-react';
import PublicLayout from '../layouts/PublicLayout';
import { checkBackendHealth } from '../services/api';
import { getHomePathForRole, useAuth } from '../context/AuthContext';

export default function LandingPage() {
  const { user, isAuthenticated } = useAuth();
  const [healthState, setHealthState] = useState({ loading: true, status: null });

  useEffect(() => {
    let active = true;
    checkBackendHealth()
      .then((data) => {
        if (active) {
          setHealthState({ loading: false, status: data?.status || 'UP' });
        }
      })
      .catch(() => {
        if (active) {
          setHealthState({ loading: false, status: 'OFFLINE' });
        }
      });
    return () => {
      active = false;
    };
  }, []);

  const pillars = [
    {
      icon: MapPin,
      title: 'Geo-Spatial Reporting',
      desc: 'Pin exact incident coordinates with OpenStreetMap, upload photo evidence, and check nearby reports within 50 metres.',
    },
    {
      icon: Activity,
      title: 'Rule-Based Priority Scoring',
      desc: 'Transparent priority heuristics combining reviewed severity, urgency, and public impact with audit-logged overrides.',
    },
    {
      icon: GitBranch,
      title: 'Automated Routing & SLAs',
      desc: 'Database-driven department routing, worker task tracking, and scheduled overdue escalation alerts.',
    },
    {
      icon: ShieldCheck,
      title: 'Citizen-Verified Closure',
      desc: 'Workers submit completion evidence before resolution; final closure requires citizen or authorized reviewer confirmation.',
    },
  ];

  return (
    <PublicLayout>
      <section className="bg-navy text-white py-14 sm:py-20">
        <div className="max-w-6xl mx-auto px-4 sm:px-6">
          <div className="max-w-3xl">
            <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-slate-800 text-teal-light text-xs font-medium mb-5">
              <span>Academic Functional Prototype</span>
              <span>•</span>
              <span>Geo-Spatial Infrastructure Accountability</span>
            </div>
            <h1 className="text-3xl sm:text-5xl font-bold tracking-tight leading-tight">
              Geo-Spatial Public Infrastructure Intelligence &amp; Accountability
            </h1>
            <p className="mt-4 text-base sm:text-lg text-slate-300 leading-relaxed">
              CivicPulse unifies citizen incident submissions, field surveys, and authorized civic
              datasets into one accountable workflow — connecting duplicate detection, priority
              scoring, department routing, SLA escalation, and citizen-verified resolution.
            </p>
            <div className="mt-8 flex flex-wrap items-center gap-3">
              {isAuthenticated ? (
                <Link
                  to={getHomePathForRole(user.role)}
                  className="px-5 py-2.5 rounded-lg bg-teal hover:bg-teal-hover text-white font-medium transition-colors"
                >
                  Open {user.role} Dashboard
                </Link>
              ) : (
                <>
                  <Link
                    to="/register"
                    className="px-5 py-2.5 rounded-lg bg-teal hover:bg-teal-hover text-white font-medium transition-colors"
                  >
                    Register as Citizen
                  </Link>
                  <Link
                    to="/login"
                    className="px-5 py-2.5 rounded-lg border border-slate-600 text-slate-100 hover:bg-slate-800 font-medium transition-colors"
                  >
                    Portal Login
                  </Link>
                </>
              )}
              <div
                className="inline-flex items-center gap-2 px-3.5 py-2 rounded-lg bg-slate-800/80 text-xs text-slate-200"
                aria-live="polite"
              >
                {healthState.loading ? (
                  <>
                    <Clock className="w-4 h-4 text-warning" />
                    <span>Checking backend API...</span>
                  </>
                ) : healthState.status === 'UP' ? (
                  <>
                    <CheckCircle2 className="w-4 h-4 text-success" />
                    <span>Backend API: UP</span>
                  </>
                ) : (
                  <>
                    <AlertCircle className="w-4 h-4 text-warning" />
                    <span>Backend API: Offline</span>
                  </>
                )}
              </div>
            </div>
          </div>
        </div>
      </section>

      <section className="max-w-6xl mx-auto px-4 sm:px-6 py-12 sm:py-16">
        <h2 className="text-2xl font-bold text-navy">Core Platform Capabilities</h2>
        <p className="mt-2 text-muted text-sm sm:text-base">
          Every complaint is tracked end-to-end with real database persistence, full status
          history, and transparent accountability metrics.
        </p>
        <div className="mt-8 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
          {pillars.map((item) => {
            const Icon = item.icon;
            return (
              <article
                key={item.title}
                className="bg-surface rounded-xl border border-slate-200 p-5 shadow-sm"
              >
                <div className="h-10 w-10 rounded-lg bg-teal-light text-teal flex items-center justify-center mb-4">
                  <Icon className="w-5 h-5" />
                </div>
                <h3 className="font-semibold text-navy">{item.title}</h3>
                <p className="mt-2 text-sm text-muted leading-relaxed">{item.desc}</p>
              </article>
            );
          })}
        </div>
      </section>
    </PublicLayout>
  );
}
