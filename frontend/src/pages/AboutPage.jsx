import PublicLayout from '../layouts/PublicLayout';
import { Shield, Compass, Database, CheckSquare } from 'lucide-react';

export default function AboutPage() {
  const highlights = [
    {
      icon: Compass,
      title: 'Geographic Intelligence',
      text: 'Uses real coordinate storage, OpenStreetMap markers, and Haversine duplicate detection within 50 metres without relying on paid geocoding APIs.',
    },
    {
      icon: Database,
      title: 'Multi-Source Ingestion',
      text: 'Combines citizen reports, field surveys, authorized CSV records, and explicitly tagged synthetic datasets kept separate in analytics.',
    },
    {
      icon: Shield,
      title: 'Transparent Heuristics',
      text: 'Rule-based priority scoring (0.50 Severity + 0.30 Urgency + 0.20 Impact) with administrator override audit trails — never a black-box claim.',
    },
    {
      icon: CheckSquare,
      title: 'Accountability Lifecycle',
      text: 'Separates worker resolution from final citizen or reviewer closure confirmation and tracks overdue SLA escalations.',
    },
  ];

  return (
    <PublicLayout>
      <section className="max-w-5xl mx-auto px-4 sm:px-6 py-12">
        <h1 className="text-3xl font-bold text-navy">About CivicPulse</h1>
        <p className="mt-3 text-base text-muted leading-relaxed">
          CivicPulse is an academic functional prototype of a Geo-Spatial Public Infrastructure
          Intelligence and Accountability System. It demonstrates how municipal maintenance teams,
          administrators, and citizens can collaborate on infrastructure issues with transparent
          decision-support tools.
        </p>

        <div className="mt-8 grid grid-cols-1 md:grid-cols-2 gap-5">
          {highlights.map((item) => {
            const Icon = item.icon;
            return (
              <div key={item.title} className="bg-surface border border-slate-200 rounded-xl p-5 shadow-sm">
                <div className="h-9 w-9 rounded-lg bg-teal-light text-teal flex items-center justify-center mb-3">
                  <Icon className="w-5 h-5" />
                </div>
                <h2 className="font-semibold text-navy">{item.title}</h2>
                <p className="mt-1.5 text-sm text-muted leading-relaxed">{item.text}</p>
              </div>
            );
          })}
        </div>
      </section>
    </PublicLayout>
  );
}
