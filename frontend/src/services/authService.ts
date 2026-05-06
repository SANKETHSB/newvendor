import api from './axiosInstance';
import type { ApiResponse, LoginRequest, LoginResponse, PasswordResetConfirm, PasswordResetRequest, VendorRegistrationRequest } from '../types';

export const authService = {
  login: (req: LoginRequest) =>
    api.post<ApiResponse<LoginResponse>>('/auth/login', req).then((r) => r.data),
  register: (req: VendorRegistrationRequest) =>
    api.post<ApiResponse<{ vendorId: number; message: string }>>('/vendors/register', req).then((r) => r.data),
  refresh: (refreshToken: string) =>
    api.post<ApiResponse<LoginResponse>>('/auth/refresh-token', { refreshToken }).then((r) => r.data.data),
  resetPassword: (req: PasswordResetRequest) =>
    api.post<ApiResponse<void>>('/auth/reset-password', req).then((r) => r.data),
  resetPasswordConfirm: (req: PasswordResetConfirm) =>
    api.post<ApiResponse<void>>('/auth/reset-password/confirm', req).then((r) => r.data),
  logout: () => api.post<ApiResponse<void>>('/auth/logout').then((r) => r.data),
  me: () => api.get<ApiResponse<LoginResponse>>('/auth/me').then((r) => r.data.data),
};
