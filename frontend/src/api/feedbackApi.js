import api from './client';

export async function fetchPublicTestimonials(params = {}) {
  const res = await api.get('/feedback/public', { params });
  return res.data;
}

export async function fetchMyFeedback() {
  try {
    const res = await api.get('/feedback/me');
    return res.data;
  } catch (err) {
    if (err?.response?.status === 404) return null;
    throw err;
  }
}

export async function submitFeedback(payload) {
  const res = await api.post('/feedback', payload);
  return res.data;
}

export async function updateFeedback(payload) {
  const res = await api.put('/feedback/me', payload);
  return res.data;
}

export async function deleteFeedback() {
  await api.delete('/feedback/me');
}
