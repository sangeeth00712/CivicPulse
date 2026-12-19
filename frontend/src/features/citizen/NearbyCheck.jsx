import { useEffect, useState } from 'react';
import { issueApi } from '../../services/api';

export default function NearbyCheck({ categoryId, latitude, longitude, submitting }) {
  const [result, setResult] = useState(null);
  const [confirmed, setConfirmed] = useState(false);
  const [attempt, setAttempt] = useState(0);
  const valid = Number(categoryId) > 0 && latitude !== '' && longitude !== '' &&
    Math.abs(Number(latitude)) <= 90 && Math.abs(Number(longitude)) <= 180;

  useEffect(() => {
    if (!valid) return;
    const controller = new AbortController();
    const timer = setTimeout(async () => {
      const timeout = setTimeout(() => controller.abort(), 10000);
      try {
        const data = await issueApi.nearby({
          categoryId: Number(categoryId), latitude: Number(latitude), longitude: Number(longitude)
        }, controller.signal);
        if (!controller.signal.aborted) setResult(data);
      } catch {
        if (!controller.signal.aborted) setResult({ failed: true });
      } finally {
        clearTimeout(timeout);
      }
    }, 400);
    controller.signal.onabort = () => setResult({ failed: true });
    return () => {
      controller.signal.onabort = null;
      clearTimeout(timer);
      controller.abort();
    };
  }, [categoryId, latitude, longitude, valid, attempt]);

  const warning = result?.nearby || result?.failed;
  return <>
    <div aria-live="polite" className="text-sm">
      {!valid ? 'Select a category and enter valid coordinates.' :
        !result ? 'Checking for nearby reports…' :
        warning ? <div className="rounded-lg border border-amber-300 bg-amber-50 p-4 text-amber-950">
          {result.failed ? <>
            <p>Could not check nearby reports. You can still submit.</p>
            <button type="button" className="underline" onClick={() => {
              setResult(null); setConfirmed(false); setAttempt(n => n + 1);
            }}>Retry check</button>
          </> : <>
            <p className="font-semibold">Possible duplicate</p>
            <p>An active report in this category is within 100 metres of your pin.</p>
            {result.ownTrackingId && <p>Your report {result.ownTrackingId} is in My Complaint History.</p>}
            <p>Check the map pin. If this is the same problem, close the form.</p>
          </>}
          <label className="mt-3 flex items-center gap-2 font-medium">
            <input required type="checkbox" checked={confirmed} onChange={e => setConfirmed(e.target.checked)} />
            {result.failed ? 'Submit without checking' : 'This is a separate issue'}
          </label>
        </div> : <p className="text-teal-700">No active citizen reports in this category within 100 metres.</p>}
    </div>
    <button type="submit" disabled={!valid || !result || (warning && !confirmed) || submitting}
      className="px-5 py-2.5 rounded-lg bg-teal hover:bg-teal-hover text-white text-sm font-medium disabled:opacity-60">
      {submitting ? 'Submitting...' : 'Submit Complaint'}
    </button>
  </>;
}
