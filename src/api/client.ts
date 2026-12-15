/**
 * ApnaArea Frontend API Client
 * Centralized HTTP client for all backend API calls
 * Base URL: http://localhost:8080 (default, configurable via VITE_API_BASE_URL)
 */

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

// Singleton for managing auth state
let currentAccessToken: string | null = null;

export function setAccessToken(token: string | null) {
  currentAccessToken = token;
  if (token) {
    localStorage.setItem('apnaarea_access_token', token);
  } else {
    localStorage.removeItem('apnaarea_access_token');
  }
}

export function getAccessToken(): string | null {
  if (!currentAccessToken) {
    currentAccessToken = localStorage.getItem('apnaarea_access_token');
  }
  return currentAccessToken;
}

export function clearAccessToken() {
  setAccessToken(null);
}

// Generic error response from backend
export interface ApiErrorResponse {
  error?: string;
  message?: string;
  statusCode?: number;
}

// Throw standardized error
export function throwApiError(response: Response, data: any): never {
  const error: ApiErrorResponse = data || {};
  error.statusCode = response.status;
  throw new Error(error.message || error.error || `API Error: ${response.status}`);
}

// Generic request handler
async function apiRequest<T>(
  method: string,
  endpoint: string,
  body?: any,
  requiresAuth: boolean = true
): Promise<T> {
  const url = `${API_BASE_URL}${endpoint}`;
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
  };

  if (requiresAuth) {
    const token = getAccessToken();
    if (!token) {
      throw new Error('No access token available. Please log in.');
    }
    headers['Authorization'] = `Bearer ${token}`;
  }

  const options: RequestInit = {
    method,
    headers,
    credentials: 'include', // Include httpOnly cookies
  };

  if (body) {
    options.body = JSON.stringify(body);
  }

  const response = await fetch(url, options);
  const data = await response.json();

  if (!response.ok) {
    throwApiError(response, data);
  }

  return data as T;
}

// ============== AUTH ENDPOINTS ==============

export interface RegisterRequest {
  name: string;
  email: string;
  password: string;
}

export interface VerifyOtpRequest {
  email: string;
  otp: string;
  purpose: string;
}

export interface ResendOtpRequest {
  email: string;
  purpose: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface ForgotPasswordRequest {
  email: string;
}

export interface ResetPasswordRequest {
  email: string;
  otp: string;
  newPassword: string;
}

export interface UserResponse {
  id: string;
  name: string;
  email: string;
  avatarUrl?: string;
  bio?: string;
  role: 'USER' | 'ADMIN';
  emailVerified?: boolean;
}

export interface AuthResponse {
  accessToken: string;
  user: UserResponse;
}

export interface GenericResponse {
  message: string;
}

export const authApi = {
  register: (data: RegisterRequest) =>
    apiRequest<GenericResponse>('POST', '/api/v1/auth/register', data, false),

  verifyOtp: (data: VerifyOtpRequest) =>
    apiRequest<AuthResponse>('POST', '/api/v1/auth/verify-otp', data, false),

  resendOtp: (data: ResendOtpRequest) =>
    apiRequest<GenericResponse>('POST', '/api/v1/auth/resend-otp', data, false),

  login: (data: LoginRequest) =>
    apiRequest<AuthResponse>('POST', '/api/v1/auth/login', data, false),

  forgotPassword: (data: ForgotPasswordRequest) =>
    apiRequest<GenericResponse>('POST', '/api/v1/auth/forgot-password', data, false),

  resetPassword: (data: ResetPasswordRequest) =>
    apiRequest<GenericResponse>('POST', '/api/v1/auth/reset-password', data, false),

  refresh: () =>
    apiRequest<AuthResponse>('POST', '/api/v1/auth/refresh'),

  logout: () =>
    apiRequest<GenericResponse>('POST', '/api/v1/auth/logout'),

  getMe: () =>
    apiRequest<UserResponse>('GET', '/api/v1/auth/me'),
};

// ============== PINCODE ENDPOINTS ==============

export interface PincodeResponse {
  pincode: string;
  area: string;
  district: string;
  state: string;
  lat?: number;
  lon?: number;
  cached?: boolean;
}

export const pincodeApi = {
  lookup: (pincode: string) =>
    apiRequest<PincodeResponse>('GET', `/api/v1/pincodes/${pincode}`, undefined, true),
};

// ============== NEIGHBORHOOD ENDPOINTS ==============

export interface CreateNeighborhoodRequest {
  name: string;
  description?: string;
  pincode: string;
}

export interface NeighborhoodResponse {
  id: string;
  name: string;
  description: string;
  pincode: string;
  createdBy: string;
  createdAt: string;
  memberCount: number;
}

export interface MembershipResponse {
  id: string;
  userId: string;
  neighborhoodId: string;
  neighborhoodName: string;
  role: 'RESIDENT' | 'MODERATOR';
  createdAt: string;
}

export interface MemberResponse {
  membershipId: string;
  userId: string;
  userName: string;
  userAvatarUrl?: string;
  role: 'RESIDENT' | 'MODERATOR';
  joinedAt: string;
}

export const neighborhoodApi = {
  create: (data: CreateNeighborhoodRequest) =>
    apiRequest<NeighborhoodResponse>('POST', '/api/v1/neighborhoods', data, true),

  list: (pincode?: string, q?: string) => {
    const params = new URLSearchParams();
    if (pincode) params.append('pincode', pincode);
    if (q) params.append('q', q);
    const query = params.toString();
    return apiRequest<NeighborhoodResponse[]>(
      'GET',
      `/api/v1/neighborhoods${query ? '?' + query : ''}`,
      undefined,
      false
    );
  },

  get: (id: string) =>
    apiRequest<NeighborhoodResponse>('GET', `/api/v1/neighborhoods/${id}`, undefined, false),

  join: (id: string) =>
    apiRequest<MembershipResponse>('POST', `/api/v1/neighborhoods/${id}/join`, undefined, true),

  leave: (id: string) =>
    apiRequest<void>('DELETE', `/api/v1/neighborhoods/${id}/leave`, undefined, true),

  listMembers: (id: string) =>
    apiRequest<MemberResponse[]>('GET', `/api/v1/neighborhoods/${id}/members`, undefined, false),
};

// ============== POST ENDPOINTS ==============

export interface CreatePostRequest {
  text: string;
  imageUrl?: string;
  neighborhoodId: string;
}

export interface UpdatePostRequest {
  text: string;
  imageUrl?: string;
}

export interface ReportPostRequest {
  reason: string;
}

export interface PostResponse {
  id: string;
  neighborhoodId: string;
  userId: string;
  authorName: string;
  authorAvatarUrl?: string;
  text: string;
  imageUrl?: string;
  isHidden: boolean;
  reportsCount: number;
  createdAt: string;
}

export const postApi = {
  create: (data: CreatePostRequest) =>
    apiRequest<PostResponse>('POST', '/api/v1/posts', data, true),

  list: (neighborhoodId: string, q?: string) => {
    const params = new URLSearchParams();
    params.append('neighborhoodId', neighborhoodId);
    if (q) params.append('q', q);
    return apiRequest<PostResponse[]>(
      'GET',
      `/api/v1/posts?${params.toString()}`,
      undefined,
      false
    );
  },

  get: (id: string) =>
    apiRequest<PostResponse>('GET', `/api/v1/posts/${id}`, undefined, false),

  update: (id: string, data: UpdatePostRequest) =>
    apiRequest<PostResponse>('PUT', `/api/v1/posts/${id}`, data, true),

  delete: (id: string) =>
    apiRequest<void>('DELETE', `/api/v1/posts/${id}`, undefined, true),

  report: (id: string, data: ReportPostRequest) =>
    apiRequest<GenericResponse>('POST', `/api/v1/posts/${id}/report`, data, true),
};

// ============== UTILITY ==============

export function isAuthError(error: unknown): boolean {
  if (error instanceof Error) {
    return error.message.includes('401') || error.message.includes('No access token');
  }
  return false;
}
