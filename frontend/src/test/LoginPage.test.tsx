import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import { vi, describe, it, expect, beforeEach } from 'vitest';
import LoginPage from '../pages/LoginPage';

vi.mock('../api/client', () => ({
  authApi: {
    login: vi.fn().mockResolvedValue({ data: { data: { accessToken:'tok', refreshToken:'ref', expiresIn:86400, user:{id:1,username:'testuser',email:'t@t.com',role:'USER',createdAt:''} } } }),
  },
}));

vi.mock('../store/authStore', () => ({
  useAuthStore: () => ({ setAuth: vi.fn() }),
}));

const mockNavigate = vi.fn();
vi.mock('react-router-dom', async (importOriginal) => {
  const actual = await importOriginal() as any;
  return { ...actual, useNavigate: () => mockNavigate };
});

describe('LoginPage', () => {
  it('renders login form', () => {
    render(<MemoryRouter><LoginPage /></MemoryRouter>);
    expect(screen.getByPlaceholderText(/john or john@example.com/i)).toBeTruthy();
    expect(screen.getByText('Sign In')).toBeTruthy();
  });

  it('shows register link', () => {
    render(<MemoryRouter><LoginPage /></MemoryRouter>);
    expect(screen.getByText('Create one')).toBeTruthy();
  });
});
