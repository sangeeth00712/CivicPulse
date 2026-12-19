import { Link } from 'react-router-dom';
import PublicLayout from '../layouts/PublicLayout';

export default function HowItWorksPage() {
  const steps = [
    {
      step: '1. Report',
      detail: 'Citizens submit infrastructure issues with category, area, map coordinates, and photo evidence, checking for nearby duplicates.',
    },
    {
      step: '2. Prioritize',
      detail: 'Categories auto-route to the responsible department while administrators review severity, urgency, and public impact.',
    },
    {
      step: '3. Resolve',
      detail: 'Assigned maintenance workers track deadlines, execute repairs, and upload completion photographs before marking RESOLVED.',
    },
    {
      step: '4. Verify',
      detail: 'Citizens confirm repairs and submit feedback to move the issue to CLOSED, or reopen it with a mandatory explanation.',
    },
  ];

  return (
    <PublicLayout>
      <section className="max-w-5xl mx-auto px-4 sm:px-6 py-12">
        <h1 className="text-3xl font-bold text-navy">How CivicPulse Works</h1>
        <p className="mt-3 text-base text-muted">
          Every complaint follows an audited, state-machine-enforced workflow from submission to verified closure.
        </p>

        <div className="mt-8 grid grid-cols-1 sm:grid-cols-2 gap-5">
          {steps.map((s) => (
            <div key={s.step} className="bg-surface border border-slate-200 rounded-xl p-5 shadow-sm">
              <h2 className="text-lg font-semibold text-teal">{s.step}</h2>
              <p className="mt-2 text-sm text-muted leading-relaxed">{s.detail}</p>
            </div>
          ))}
        </div>

        <div className="mt-8 flex gap-3">
          <Link
            to="/register"
            className="px-4 py-2.5 rounded-lg bg-teal hover:bg-teal-hover text-white text-sm font-medium"
          >
            Create Citizen Account
          </Link>
          <Link
            to="/login"
            className="px-4 py-2.5 rounded-lg border border-slate-300 bg-surface text-navy text-sm font-medium hover:bg-slate-50"
          >
            Sign In
          </Link>
        </div>
      </section>
    </PublicLayout>
  );
}
