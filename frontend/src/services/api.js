import axios from 'axios';

let cachedCsrfToken = '';

function readCookie(name) {
  if (typeof document === 'undefined') return '';
  const prefix = `${name}=`;
  const parts = document.cookie ? document.cookie.split('; ') : [];
  for (const part of parts) {
    if (part.startsWith(prefix)) {
      return decodeURIComponent(part.slice(prefix.length));
    }
  }
  return '';
}

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '',
  withCredentials: true,
  xsrfCookieName: 'XSRF-TOKEN',
  xsrfHeaderName: 'X-XSRF-TOKEN',
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use((config) => {
  const method = (config.method || 'get').toLowerCase();
  if (config.data instanceof FormData && config.headers) {
    delete config.headers['Content-Type'];
  }
  if (['post', 'put', 'patch', 'delete'].includes(method)) {
    const token = readCookie('XSRF-TOKEN') || cachedCsrfToken;
    if (token) {
      config.headers = config.headers || {};
      config.headers['X-XSRF-TOKEN'] = token;
    }
  }
  return config;
});

export function getApiErrorMessage(error, fallback = 'Something went wrong. Please try again.') {
  const data = error?.response?.data;
  if (data?.fieldErrors && Object.keys(data.fieldErrors).length > 0) {
    return Object.values(data.fieldErrors).join('. ');
  }
  return data?.message || error?.message || fallback;
}

export async function ensureCsrfToken() {
  const res = await api.get('/api/auth/csrf');
  if (res?.data?.token) {
    cachedCsrfToken = res.data.token;
  }
}

export async function checkBackendHealth() {
  const response = await api.get('/actuator/health');
  return response.data;
}

export const authApi = {
  register: async (payload) => {
    await ensureCsrfToken();
    const res = await api.post('/api/auth/register', payload);
    return res.data;
  },
  login: async (payload) => {
    await ensureCsrfToken();
    const res = await api.post('/api/auth/login', payload);
    return res.data;
  },
  logout: async () => {
    await ensureCsrfToken();
    await api.post('/api/auth/logout');
  },
};

export const userApi = {
  getProfile: async () => {
    const res = await api.get('/api/users/profile');
    return res.data;
  },
  updateProfile: async (payload) => {
    await ensureCsrfToken();
    const res = await api.patch('/api/users/profile', payload);
    return res.data;
  },
  changePassword: async (payload) => {
    await ensureCsrfToken();
    await api.post('/api/users/change-password', payload);
  },
};

export const departmentApi = {
  list: async () => {
    const res = await api.get('/api/departments');
    return res.data;
  },
};

export const categoryApi = {
  list: async () => {
    const res = await api.get('/api/categories');
    return res.data;
  },
};

export const areaApi = {
  list: async () => {
    const res = await api.get('/api/areas');
    return res.data;
  },
};

export const issueApi = {
  nearby: async (pin, signal) => {
    await ensureCsrfToken();
    return (await api.post("/api/issues/nearby", pin, { signal, timeout: 8000 })).data;
  },
  create: async (payload) => {
    await ensureCsrfToken();
    const res = await api.post('/api/issues', payload);
    return res.data;
  },
  listMy: async (params = {}) => {
    const res = await api.get('/api/issues/my', { params });
    return res.data;
  },
  listAll: async (params = {}) => {
    const res = await api.get('/api/issues', { params });
    return res.data;
  },
  getById: async (id) => {
    const res = await api.get(`/api/issues/${id}`);
    return res.data;
  },
  getHistory: async (id) => {
    const res = await api.get(`/api/issues/${id}/history`);
    return res.data;
  },
  getMapMarkers: async (params = {}) => {
    const res = await api.get('/api/issues/map', { params });
    return res.data;
  },
  listImages: async (id) => {
    const res = await api.get(`/api/issues/${id}/images`);
    return res.data;
  },
  uploadImage: async (id, file, stage = 'REPORT') => {
    await ensureCsrfToken();
    const formData = new FormData();
    formData.append('file', file);
    formData.append('stage', stage);
    const res = await api.post(`/api/issues/${id}/images`, formData);
    return res.data;
  },
};

export const adminImportApi = {
  listDataSources: async () => {
    const res = await api.get('/api/admin/data-sources');
    return res.data;
  },
  listImports: async () => {
    const res = await api.get('/api/admin/imports');
    return res.data;
  },
  previewCsv: async (file, dataSourceCode) => {
    await ensureCsrfToken();
    const formData = new FormData();
    formData.append('file', file);
    formData.append('dataSourceCode', dataSourceCode);
    const res = await api.post('/api/admin/import/csv/preview', formData);
    return res.data;
  },
  importCsv: async (file, dataSourceCode) => {
    await ensureCsrfToken();
    const formData = new FormData();
    formData.append('file', file);
    formData.append('dataSourceCode', dataSourceCode);
    const res = await api.post('/api/admin/import/csv', formData);
    return res.data;
  },
};

export const adminWorkerApi = {
  list: async (params = {}) => {
    const res = await api.get('/api/admin/workers', { params });
    return res.data;
  },
  create: async (payload) => {
    await ensureCsrfToken();
    const res = await api.post('/api/admin/workers', payload);
    return res.data;
  },
  updateStatus: async (workerId, active) => {
    await ensureCsrfToken();
    const res = await api.patch(`/api/admin/workers/${workerId}/status`, { active });
    return res.data;
  },
};

export default api;

export const workflowApi = {
  tasks: async () => (await api.get('/api/worker/tasks')).data,
  change: async (issue, action, note, workerId, file) => {
    await ensureCsrfToken();
    const body = new FormData();
    body.append('action', action);
    body.append('version', issue.version);
    body.append('note', note);
    if (action === 'ASSIGN') body.append('workerId', workerId);
    if (action === 'RESOLVE' && file) body.append('file', file);
    return (await api.post('/api/issues/' + issue.id + '/workflow', body)).data;
  },
};

export const notificationApi = {
  inbox: async () => (await api.get('/api/notifications')).data,
  read: async id => {
    await ensureCsrfToken();
    await api.post('/api/notifications/' + id + '/read');
  },
};
