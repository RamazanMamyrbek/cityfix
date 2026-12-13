export type Role = 'CITIZEN' | 'EMPLOYEE' | 'ADMIN';

export type RequestStatus = 'NEW' | 'ACCEPTED' | 'IN_PROGRESS' | 'RESOLVED' | 'REJECTED';

export type RequestPriority = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';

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
  priority: RequestPriority;
  citizen: UserSummary;
  employee: UserSummary | null;
  hasAttachment: boolean;
  resolutionNote: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface StatusHistoryItem {
  id: number;
  requestId: number;
  oldStatus: RequestStatus | null;
  newStatus: RequestStatus;
  changedBy: UserSummary;
  changedByRole: Role;
  comment: string | null;
  createdAt: string;
}

export interface CategoryStat {
  categoryId: number;
  categoryName: string;
  count: number;
}

export interface StaffDashboardStats {
  totalRequests: number;
  newCount: number;
  inProcessingCount: number;
  acceptedCount: number;
  inProgressCount: number;
  resolvedCount: number;
  rejectedCount: number;
  byCategory: CategoryStat[];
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
  priority?: RequestPriority | '';
  districtId?: number | '';
  categoryId?: number | '';
  search?: string;
}

export interface AdminUserListParams {
  page?: number;
  size?: number;
  role?: Role | '';
  search?: string;
}
