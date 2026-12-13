import type {
  AdminUserListParams,
  ApiErrorBody,
  CatalogItem,
  LoginResponse,
  PageResponse,
  RequestListParams,
  RequestPriority,
  RequestStatus,
  Role,
  ServiceRequestItem,
  StaffDashboardStats,
  StatusHistoryItem,
  UserProfile,
} from '../types/api';

const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL ?? '').replace(/\/$/, '');

export class ApiError extends Error {
  readonly status: number;
  readonly fieldErrors: Record<string, string>;

  constructor(status: number, message: string, fieldErrors: Record<string, string> = {}) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

let unauthorizedHandler: (() => void) | null = null;

export function setUnauthorizedHandler(handler: (() => void) | null) {
  unauthorizedHandler = handler;
}

async function parseError(response: Response): Promise<ApiError> {
  try {
    const body = (await response.json()) as Partial<ApiErrorBody>;
    return new ApiError(
      body.status ?? response.status,
      body.message ?? `Ошибка запроса (${response.status})`,
      body.fieldErrors ?? {},
    );
  } catch {
    return new ApiError(response.status, `Ошибка запроса (${response.status})`);
  }
}

function buildFilterQuery(params: RequestListParams, includePagination: boolean): string {
  const query = new URLSearchParams();
  if (includePagination) {
    query.set('page', String(params.page ?? 0));
    query.set('size', String(params.size ?? 10));
  }
  if (params.sort) {
    query.set('sort', params.sort);
  }
  if (params.status) {
    query.set('status', params.status);
  }
  if (params.priority) {
    query.set('priority', params.priority);
  }
  if (params.districtId) {
    query.set('districtId', String(params.districtId));
  }
  if (params.categoryId) {
    query.set('categoryId', String(params.categoryId));
  }
  if (params.search && params.search.trim()) {
    query.set('search', params.search.trim());
  }
  return query.toString();
}

async function apiFetch<T>(
  path: string,
  options: RequestInit = {},
  token?: string | null,
): Promise<T> {
  const headers = new Headers(options.headers);
  if (token) {
    headers.set('Authorization', `Bearer ${token}`);
  }
  if (!(options.body instanceof FormData) && options.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...options,
    headers,
  });

  if (response.status === 401 && token && unauthorizedHandler) {
    unauthorizedHandler();
  }

  if (!response.ok) {
    throw await parseError(response);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return (await response.json()) as T;
}

export const apiClient = {
  register(payload: { name: string; email: string; password: string }) {
    return apiFetch<UserProfile>('/api/auth/register', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  login(payload: { email: string; password: string }) {
    return apiFetch<LoginResponse>('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify(payload),
    });
  },

  getMe(token: string) {
    return apiFetch<UserProfile>('/api/me', { method: 'GET' }, token);
  },

  getCategories(token: string) {
    return apiFetch<CatalogItem[]>('/api/categories', { method: 'GET' }, token);
  },

  getDistricts(token: string) {
    return apiFetch<CatalogItem[]>('/api/districts', { method: 'GET' }, token);
  },

  listRequests(token: string, params: RequestListParams) {
    const query = buildFilterQuery(params, true);
    return apiFetch<PageResponse<ServiceRequestItem>>(
      `/api/requests?${query}`,
      { method: 'GET' },
      token,
    );
  },

  getStaffStats(token: string) {
    return apiFetch<StaffDashboardStats>('/api/requests/stats', { method: 'GET' }, token);
  },

  getRequest(token: string, id: number) {
    return apiFetch<ServiceRequestItem>(`/api/requests/${id}`, { method: 'GET' }, token);
  },

  getRequestHistory(token: string, id: number) {
    return apiFetch<StatusHistoryItem[]>(`/api/requests/${id}/history`, { method: 'GET' }, token);
  },

  createRequest(
    token: string,
    payload: {
      title: string;
      description: string;
      address: string;
      categoryId: number;
      districtId: number;
    },
  ) {
    return apiFetch<ServiceRequestItem>(
      '/api/requests',
      {
        method: 'POST',
        body: JSON.stringify(payload),
      },
      token,
    );
  },

  updateRequest(
    token: string,
    id: number,
    payload: {
      title: string;
      description: string;
      address: string;
      categoryId: number;
      districtId: number;
    },
  ) {
    return apiFetch<ServiceRequestItem>(
      `/api/requests/${id}`,
      {
        method: 'PUT',
        body: JSON.stringify(payload),
      },
      token,
    );
  },

  deleteRequest(token: string, id: number) {
    return apiFetch<void>(`/api/requests/${id}`, { method: 'DELETE' }, token);
  },

  assignRequest(token: string, id: number) {
    return apiFetch<ServiceRequestItem>(
      `/api/requests/${id}/assign`,
      { method: 'POST' },
      token,
    );
  },

  updateRequestStatus(
    token: string,
    id: number,
    payload: { status: RequestStatus; resolutionNote?: string },
  ) {
    return apiFetch<ServiceRequestItem>(
      `/api/requests/${id}/status`,
      {
        method: 'PATCH',
        body: JSON.stringify(payload),
      },
      token,
    );
  },

  updateRequestPriority(token: string, id: number, priority: RequestPriority) {
    return apiFetch<ServiceRequestItem>(
      `/api/requests/${id}/priority`,
      {
        method: 'PATCH',
        body: JSON.stringify({ priority }),
      },
      token,
    );
  },

  uploadAttachment(token: string, id: number, file: File) {
    const formData = new FormData();
    formData.append('file', file);
    return apiFetch<{ id: number; requestId: number; originalName: string; mimeType: string; sizeBytes: number }>(
      `/api/requests/${id}/attachment`,
      {
        method: 'POST',
        body: formData,
      },
      token,
    );
  },

  async fetchAttachmentBlob(token: string, id: number): Promise<Blob> {
    const response = await fetch(`${API_BASE_URL}/api/requests/${id}/attachment`, {
      method: 'GET',
      headers: {
        Authorization: `Bearer ${token}`,
      },
    });
    if (response.status === 401 && unauthorizedHandler) {
      unauthorizedHandler();
    }
    if (!response.ok) {
      throw await parseError(response);
    }
    return response.blob();
  },

  async exportRequestsCsv(token: string, params: RequestListParams): Promise<Blob> {
    const query = buildFilterQuery(params, false);
    const url = query ? `${API_BASE_URL}/api/requests/export?${query}` : `${API_BASE_URL}/api/requests/export`;
    const response = await fetch(url, {
      method: 'GET',
      headers: {
        Authorization: `Bearer ${token}`,
      },
    });
    if (response.status === 401 && unauthorizedHandler) {
      unauthorizedHandler();
    }
    if (!response.ok) {
      throw await parseError(response);
    }
    return response.blob();
  },

  listAdminUsers(token: string, params: AdminUserListParams) {
    const query = new URLSearchParams();
    query.set('page', String(params.page ?? 0));
    query.set('size', String(params.size ?? 20));
    if (params.role) {
      query.set('role', params.role);
    }
    if (params.search && params.search.trim()) {
      query.set('search', params.search.trim());
    }
    return apiFetch<PageResponse<UserProfile>>(
      `/api/admin/users?${query.toString()}`,
      { method: 'GET' },
      token,
    );
  },

  createAdminUser(
    token: string,
    payload: { name: string; email: string; password: string; role: Exclude<Role, 'ADMIN'> },
  ) {
    return apiFetch<UserProfile>(
      '/api/admin/users',
      {
        method: 'POST',
        body: JSON.stringify(payload),
      },
      token,
    );
  },

  updateAdminUser(
    token: string,
    id: number,
    payload: { name: string; email: string; role: Exclude<Role, 'ADMIN'> },
  ) {
    return apiFetch<UserProfile>(
      `/api/admin/users/${id}`,
      {
        method: 'PUT',
        body: JSON.stringify(payload),
      },
      token,
    );
  },

  resetAdminUserPassword(token: string, id: number, newPassword: string) {
    return apiFetch<void>(
      `/api/admin/users/${id}/password`,
      {
        method: 'PATCH',
        body: JSON.stringify({ newPassword }),
      },
      token,
    );
  },

  deleteAdminUser(token: string, id: number) {
    return apiFetch<void>(`/api/admin/users/${id}`, { method: 'DELETE' }, token);
  },
};
