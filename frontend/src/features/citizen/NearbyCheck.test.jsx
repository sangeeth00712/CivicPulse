import { render, screen, fireEvent, cleanup } from '@testing-library/react';
import { it, expect, vi, afterEach } from 'vitest';
import { issueApi } from '../../services/api';
import NearbyCheck from './NearbyCheck';

afterEach(() => { cleanup(); vi.restoreAllMocks(); });
const pin = {categoryId:'1', latitude:'18', longitude:'79.55'};
const button = () => screen.getByRole('button', {name:'Submit Complaint'});

it('requires confirmation and resets it when the pin moves', async () => {
  vi.spyOn(issueApi, 'nearby').mockResolvedValue({nearby:true, ownTrackingId:'CP-001'});
  const view = render(<NearbyCheck key="1" {...pin} />);
  expect(button()).toBeDisabled();
  await screen.findByText(/CP-001/);
  expect(button()).toBeDisabled();
  fireEvent.click(screen.getByRole('checkbox'));
  expect(button()).toBeEnabled();
  view.rerender(<NearbyCheck key="2" {...pin} latitude="17" />);
  expect(button()).toBeDisabled();
});

it('allows a clear pin to proceed', async () => {
  vi.spyOn(issueApi, 'nearby').mockResolvedValue({nearby:false});
  render(<NearbyCheck {...pin} />);
  await screen.findByText(/No active citizen reports/);
  expect(button()).toBeEnabled();
});

it('offers an explicit fallback when the check fails', async () => {
  vi.spyOn(issueApi, 'nearby').mockRejectedValue(new Error('Offline'));
  render(<NearbyCheck {...pin} />);
  await screen.findByText(/Could not check/);
  expect(button()).toBeDisabled();
  fireEvent.click(screen.getByRole('checkbox'));
  expect(button()).toBeEnabled();
});
