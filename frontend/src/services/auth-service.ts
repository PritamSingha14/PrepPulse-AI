import { apiClient } from './api-client';
import { AuthResponseDto, LoginRequestDto, RegisterRequestDto, UserDto } from '../types';

class AuthService {
  private currentUser: UserDto | null = null;

  constructor() {
    this.loadFromStorage();
  }

  private loadFromStorage() {
    const saved = localStorage.getItem('preppulse_user');
    if (saved) {
      try {
        this.currentUser = JSON.parse(saved);
      } catch {
        this.currentUser = null;
      }
    }
  }

  public getCurrentUser(): UserDto | null {
    if (!this.currentUser) {
      this.loadFromStorage();
    }
    return this.currentUser;
  }

  public async login(req: LoginRequestDto): Promise<AuthResponseDto> {
    if (apiClient.useMock) {
      await new Promise(r => setTimeout(r, 400));
      const authRes: AuthResponseDto = {
        token: 'mock-jwt-token-' + Math.random().toString(36).substring(2),
        userId: 'u812d334-1184-482f-8703-e692135e802a',
        fullName: req.username && req.username.trim() ? req.username.trim() : 'Candidate',
        email: req.email,
        isGuest: false,
      };
      this.saveSession(authRes);
      return authRes;
    }

    const res = await apiClient.request<AuthResponseDto>('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify(req),
    });
    this.saveSession(res);
    return res;
  }

  public async register(req: RegisterRequestDto): Promise<AuthResponseDto> {
    if (apiClient.useMock) {
      await new Promise(r => setTimeout(r, 400));
      const authRes: AuthResponseDto = {
        token: 'mock-jwt-token-' + Math.random().toString(36).substring(2),
        userId: 'u812d334-1184-482f-8703-e692135e802a',
        fullName: req.fullName && req.fullName.trim() ? req.fullName.trim() : 'Candidate',
        email: req.email,
        isGuest: false,
      };
      this.saveSession(authRes);
      return authRes;
    }

    const res = await apiClient.request<AuthResponseDto>('/api/auth/register', {
      method: 'POST',
      body: JSON.stringify(req),
    });
    this.saveSession(res);
    return res;
  }

  public async continueAsGuest(preferredName?: string): Promise<AuthResponseDto> {
    const chosenName = preferredName && preferredName.trim() ? preferredName.trim() : 'Candidate';
    const guestRes: AuthResponseDto = {
      token: 'guest-temp-token-' + Math.random().toString(36).substring(2),
      userId: 'guest-' + Math.random().toString(36).substring(2, 9),
      fullName: chosenName,
      email: 'guest@preppulse.local',
      isGuest: true,
    };
    this.saveSession(guestRes);
    return guestRes;
  }

  public updateDisplayName(newName: string): UserDto | null {
    const trimmed = newName.trim();
    if (!trimmed) return this.currentUser;

    if (!this.currentUser) {
      this.currentUser = {
        id: 'user-' + Math.random().toString(36).substring(2, 8),
        fullName: trimmed,
        email: 'candidate@preppulse.local',
        isGuest: false,
      };
    } else {
      this.currentUser = {
        ...this.currentUser,
        fullName: trimmed,
      };
    }

    localStorage.setItem('preppulse_user', JSON.stringify(this.currentUser));
    window.dispatchEvent(new Event('preppulse_user_updated'));

    // Asynchronously sync with backend if authenticated
    if (this.currentUser.id && !this.currentUser.isGuest && !apiClient.useMock) {
      apiClient.request<AuthResponseDto>('/api/auth/profile', {
        method: 'PUT',
        body: JSON.stringify({ userId: this.currentUser.id, fullName: trimmed }),
      }).catch(() => {
        // Silently succeed locally even if network is offline
      });
    }

    return this.currentUser;
  }

  public logout(): void {
    this.currentUser = null;
    localStorage.removeItem('preppulse_user');
    apiClient.setToken(null);
    window.dispatchEvent(new Event('preppulse_user_updated'));
  }

  private saveSession(authRes: AuthResponseDto) {
    this.currentUser = {
      id: authRes.userId,
      fullName: authRes.fullName,
      email: authRes.email,
      isGuest: authRes.isGuest,
    };
    localStorage.setItem('preppulse_user', JSON.stringify(this.currentUser));
    apiClient.setToken(authRes.token);
    window.dispatchEvent(new Event('preppulse_user_updated'));
  }
}

export const authService = new AuthService();
