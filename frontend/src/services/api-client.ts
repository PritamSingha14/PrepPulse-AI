import { ApiErrorResponse } from '../types';

const rawApiBaseUrl = typeof import.meta !== 'undefined' ? import.meta.env?.VITE_API_BASE_URL : undefined;
const isProdBuild = typeof import.meta !== 'undefined' && Boolean(import.meta.env?.PROD);

export const API_BASE_URL = rawApiBaseUrl
  ? rawApiBaseUrl.replace(/\/+$/, '')
  : isProdBuild
    ? ''
    : 'http://localhost:8080';

class ApiClient {
  private token: string | null = null;
  public useMock: boolean = false; // Default to real backend API with seamless fallback

  constructor() {
    if (typeof localStorage !== 'undefined') {
      this.token = localStorage.getItem('preppulse_token');
    }
    const mockEnv = typeof import.meta !== 'undefined' ? import.meta.env?.VITE_USE_MOCK : undefined;
    if (mockEnv !== undefined) {
      this.useMock = mockEnv === 'true';
    }
  }

  public setToken(token: string | null) {
    this.token = token;
    if (typeof localStorage !== 'undefined') {
      if (token) {
        localStorage.setItem('preppulse_token', token);
      } else {
        localStorage.removeItem('preppulse_token');
      }
    }
  }

  public getToken(): string | null {
    return this.token;
  }

  public setUseMock(val: boolean) {
    this.useMock = val;
  }

  public async request<T>(endpoint: string, options: RequestInit = {}): Promise<T> {
    const url = `${API_BASE_URL}${endpoint}`;
    const headers: Record<string, string> = {
      'Content-Type': 'application/json',
      Accept: 'application/json',
      ...(options.headers as Record<string, string> || {}),
    };

    if (this.token) {
      headers['Authorization'] = `Bearer ${this.token}`;
    }

    try {
      const response = await fetch(url, {
        ...options,
        headers,
      });

      if (!response.ok) {
        let errorData: ApiErrorResponse;
        try {
          errorData = await response.json();
        } catch {
          errorData = {
            timestamp: new Date().toISOString(),
            status: response.status,
            code: 'HTTP_ERROR',
            message: response.statusText || 'An unexpected error occurred.',
            path: endpoint,
          };
        }
        throw errorData;
      }

      if (response.status === 204) {
        return null as T;
      }

      const text = await response.text();
      if (!text || text.trim() === '') {
        return null as T;
      }

      try {
        return JSON.parse(text) as T;
      } catch {
        return text as unknown as T;
      }
    } catch (err) {
      // If server is not running or network fails, we fall back or rethrow
      throw err;
    }
  }
}

export const apiClient = new ApiClient();
