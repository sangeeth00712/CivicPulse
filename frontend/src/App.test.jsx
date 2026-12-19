import { render, screen, fireEvent } from '@testing-library/react';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import App from './App';
import * as api from './services/api';

describe('CivicPulse App Auth & Routing', () => {
  beforeEach(() => {
    vi.restoreAllMocks();
    window.history.pushState({}, '', '/');
    vi.spyOn(api, 'ensureCsrfToken').mockResolvedValue(undefined);
    vi.spyOn(api, 'checkBackendHealth').mockResolvedValue({ status: 'UP' });
  });

  it('renders CivicPulse landing page branding and backend status', async () => {
    vi.spyOn(api.userApi, 'getProfile').mockRejectedValue(new Error('401'));
    render(<App />);
    expect(screen.getByText('CivicPulse')).toBeInTheDocument();
    expect(await screen.findByText('Backend API: UP')).toBeInTheDocument();
  });

  it('redirects unauthenticated users from /citizen to /login and validates login form', async () => {
    vi.spyOn(api.userApi, 'getProfile').mockRejectedValue(new Error('401'));
    window.history.pushState({}, '', '/citizen');
    render(<App />);

    expect(await screen.findByRole('heading', { name: /Portal Sign In/i })).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: /Sign In/i }));
    expect(await screen.findByText(/Email and password are required/i)).toBeInTheDocument();
  });

  it('prevents CITIZEN role from accessing /admin route', async () => {
    // The redirect mounts both the citizen dashboard and the notification bell.
    vi.spyOn(api.categoryApi, 'list').mockResolvedValue([]);
    vi.spyOn(api.areaApi, 'list').mockResolvedValue([]);
    vi.spyOn(api.issueApi, 'listMy').mockResolvedValue({ content: [] });
    vi.spyOn(api.notificationApi, 'inbox').mockResolvedValue({ unread: 0, items: [] });
    vi.spyOn(api.userApi, 'getProfile').mockResolvedValue({
      id: 1,
      fullName: 'Asha Citizen',
      email: 'asha@example.com',
      role: 'CITIZEN',
      active: true,
    });
    window.history.pushState({}, '', '/admin');
    render(<App />);

    expect(await screen.findByText(/Welcome, Asha Citizen/i)).toBeInTheDocument();
  });
});
