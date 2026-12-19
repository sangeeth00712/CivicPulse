import { useState } from 'react';
import DashboardLayout from '../../layouts/DashboardLayout';
import { useAuth } from '../../context/AuthContext';
import { useToast } from '../../context/ToastContext';
import { getApiErrorMessage, userApi } from '../../services/api';

export default function ProfilePage() {
  const { user, setUser } = useAuth();
  const { showToast } = useToast();

  const [fullName, setFullName] = useState(user?.fullName || '');
  const [phone, setPhone] = useState(user?.phone || '');
  const [savingProfile, setSavingProfile] = useState(false);

  const [passwords, setPasswords] = useState({ currentPassword: '', newPassword: '' });
  const [savingPassword, setSavingPassword] = useState(false);

  const handleProfileSave = async (e) => {
    e.preventDefault();
    setSavingProfile(true);
    try {
      const updated = await userApi.updateProfile({
        fullName: fullName.trim(),
        phone: phone.trim() || null,
      });
      setUser(updated);
      showToast('Profile updated.', 'success');
    } catch (err) {
      showToast(getApiErrorMessage(err, 'Unable to update profile.'), 'error');
    } finally {
      setSavingProfile(false);
    }
  };

  const handlePasswordChange = async (e) => {
    e.preventDefault();
    setSavingPassword(true);
    try {
      await userApi.changePassword(passwords);
      setPasswords({ currentPassword: '', newPassword: '' });
      showToast('Password updated and session refreshed.', 'success');
    } catch (err) {
      showToast(getApiErrorMessage(err, 'Unable to change password.'), 'error');
    } finally {
      setSavingPassword(false);
    }
  };

  return (
    <DashboardLayout title="My Profile">
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <section className="bg-surface border border-slate-200 rounded-xl p-6 shadow-sm">
          <h2 className="text-lg font-semibold text-navy">Account Details</h2>
          <p className="text-xs text-muted mt-1">
            Role: <span className="font-medium text-navy">{user?.role}</span>
            {user?.departmentName && <> • Department: {user.departmentName}</>}
          </p>

          <form onSubmit={handleProfileSave} className="mt-5 space-y-4">
            <div>
              <label htmlFor="profile-email" className="block text-sm font-medium text-navy mb-1">
                Email
              </label>
              <input
                id="profile-email"
                type="email"
                value={user?.email || ''}
                disabled
                className="w-full rounded-lg border border-slate-200 bg-slate-50 px-3 py-2 text-sm text-muted"
              />
            </div>

            <div>
              <label htmlFor="profile-name" className="block text-sm font-medium text-navy mb-1">
                Full Name
              </label>
              <input
                id="profile-name"
                type="text"
                required
                value={fullName}
                onChange={(e) => setFullName(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-teal focus:outline-none"
              />
            </div>

            <div>
              <label htmlFor="profile-phone" className="block text-sm font-medium text-navy mb-1">
                Phone
              </label>
              <input
                id="profile-phone"
                type="tel"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-teal focus:outline-none"
              />
            </div>

            <button
              type="submit"
              disabled={savingProfile}
              className="px-4 py-2 rounded-lg bg-teal hover:bg-teal-hover disabled:opacity-60 text-white text-sm font-medium"
            >
              {savingProfile ? 'Saving...' : 'Save Changes'}
            </button>
          </form>
        </section>

        <section className="bg-surface border border-slate-200 rounded-xl p-6 shadow-sm">
          <h2 className="text-lg font-semibold text-navy">Change Password</h2>
          <p className="text-xs text-muted mt-1">
            Updating your password rotates your active session token version.
          </p>

          <form onSubmit={handlePasswordChange} className="mt-5 space-y-4">
            <div>
              <label htmlFor="cur-pw" className="block text-sm font-medium text-navy mb-1">
                Current Password
              </label>
              <input
                id="cur-pw"
                type="password"
                required
                value={passwords.currentPassword}
                onChange={(e) => setPasswords((p) => ({ ...p, currentPassword: e.target.value }))}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-teal focus:outline-none"
              />
            </div>

            <div>
              <label htmlFor="new-pw" className="block text-sm font-medium text-navy mb-1">
                New Password
              </label>
              <input
                id="new-pw"
                type="password"
                required
                minLength={8}
                value={passwords.newPassword}
                onChange={(e) => setPasswords((p) => ({ ...p, newPassword: e.target.value }))}
                className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm focus:border-teal focus:outline-none"
              />
            </div>

            <button
              type="submit"
              disabled={savingPassword}
              className="px-4 py-2 rounded-lg bg-navy hover:bg-navy-light disabled:opacity-60 text-white text-sm font-medium"
            >
              {savingPassword ? 'Updating...' : 'Update Password'}
            </button>
          </form>
        </section>
      </div>
    </DashboardLayout>
  );
}
