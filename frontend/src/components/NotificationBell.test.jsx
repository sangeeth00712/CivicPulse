import { render, screen, fireEvent, cleanup, waitFor } from '@testing-library/react';
import { it, expect, vi, afterEach } from 'vitest';
import NotificationBell from './NotificationBell';
import { notificationApi } from '../services/api';

afterEach(() => { cleanup(); vi.restoreAllMocks(); });

it('shows an empty inbox and closes on Escape', async () => {
  vi.spyOn(notificationApi,'inbox').mockResolvedValue({ unread:0, items:[] });
  render(<NotificationBell />);
  const toggle = screen.getByRole('button', {name:/Notifications/});
  fireEvent.click(toggle);
  expect(await screen.findByText('No notifications yet.')).toBeInTheDocument();
  fireEvent.keyDown(toggle, {key:'Escape'});
  expect(toggle).toHaveAttribute('aria-expanded','false');
});

it('marks one alert read and refreshes the badge', async () => {
  const item = {id:7, title:'Repair assigned', message:'Bench', createdAt:'2026-12-18T10:00:00Z'};
  const fetchInbox = vi.spyOn(notificationApi,'inbox').mockResolvedValue({unread:1,items:[item]});
  const mark = vi.spyOn(notificationApi,'read').mockResolvedValue(undefined);
  render(<NotificationBell />);
  fireEvent.click(await screen.findByRole('button',{name:'Notifications, 1 unread'}));
  const button = await screen.findByText('Mark as read');
  fetchInbox.mockResolvedValue({unread:0,items:[{...item,read:true}]});
  fireEvent.click(button);
  await waitFor(() => expect(screen.queryByText('Mark as read')).toBeNull());
  expect(mark).toHaveBeenCalledWith(7);
  expect(screen.getByRole('button',{name:'Notifications, 0 unread'})).toBeInTheDocument();
});
