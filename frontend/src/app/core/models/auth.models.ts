export type Role = 'DRIVER' | 'OWNER' | 'ADMIN';

export interface User {
  id: number;
  fullName: string;
  email: string;
  phone?: string;
  role: Role;
  enabled: boolean;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  user: User;
}

export interface SecurityQuestionInput {
  questionText: string;
  answer: string;
}

export interface SecurityQuestionPrompt {
  id: number;
  questionText: string;
}

export interface SecurityAnswerItem {
  questionId: number;
  answer: string;
}

export interface ResetTokenResponse {
  resetToken: string;
}

export interface RegisterRequest {
  fullName: string;
  email: string;
  phone?: string;
  password: string;
  role: 'DRIVER' | 'OWNER';
  securityQuestions?: SecurityQuestionInput[];
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface FieldErrorItem {
  field: string;
  message: string;
}

export interface ApiError {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
  fieldErrors?: FieldErrorItem[];
}

export interface Page<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
