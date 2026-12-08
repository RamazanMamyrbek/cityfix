export type Role = 'CITIZEN' | 'EMPLOYEE';

export type RequestStatus = 'NEW' | 'ACCEPTED' | 'IN_PROGRESS' | 'RESOLVED' | 'REJECTED';

export interface UserProfile {
  id: number;
  name: string;
  email: string;
  role: Role;
  createdAt: string;
}

export interface UserSummary {
  id: number;
  name: string;
  email: string;
}

export interface LoginResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserProfile;
}

export interface CatalogItem {
  id: number;
  name: string;
}

export interface ServiceRequestItem {
  id: number;
  title: string;
  description: string;
  address: string;
  categoryId: number;
  categoryName: string;
  districtId: number;
  districtName: string;
  status: RequestStatus;
  citizen: UserSummary;
  employee: UserSummary | null;
  hasAttachment: boolean;
  resolutionNote: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface ApiErrorBody {
  status: number;
  message: string;
  fieldErrors?: Record<string, string>;
}

export interface RequestListParams {
  page?: number;
  size?: number;
  sort?: string;
  status?: RequestStatus | '';
  districtId?: number | '';
  categoryId?: number | '';
  search?: string;
}
