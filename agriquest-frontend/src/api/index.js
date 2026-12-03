import axios from 'axios';

const BASE_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080/api';

const api = axios.create({
  baseURL: BASE_URL,
  headers: { 'Content-Type': 'application/json' },
  withCredentials: true,
  withXSRFToken: true,
  xsrfCookieName: 'XSRF-TOKEN',
  xsrfHeaderName: 'X-XSRF-TOKEN',
});

// ─── Auth ──────────────────────────────────────────────────
export const authAPI = {
  csrf:     ()     => api.get('/auth/csrf'),
  register: (data) => api.post('/auth/register', data),
  login:    (data) => api.post('/auth/login', data),
  me:       ()     => api.get('/auth/me'),
  logout:   ()     => api.post('/auth/logout'),
};

// ─── Simulation ─────────────────────────────────────────────
export const simulationAPI = {
  start:       (crop) => api.post('/simulation/start', { crop }),
  decide:      (id, choiceKey, choiceValue) => api.post(`/simulation/${id}/decide`, { choiceKey, choiceValue }),
  get:         (id)     => api.get(`/simulation/${id}`),
  getHistory:  (id)     => api.get(`/simulation/${id}/history`),
  getUserSims: ()       => api.get('/simulation/mine'),
  stageOptions:()       => api.get('/simulation/stage-options'),
};

// ─── Virtual Farm Workspace ────────────────────────────────
export const farmAPI = {
  getWorkspace:  () => api.get('/farm/workspace'),
  saveWorkspace: (workspace) => api.put('/farm/workspace', workspace),
};

// ─── Learning ────────────────────────────────────────────────
export const learningAPI = {
  getTopics:    (category) => api.get('/learning/topics', { params: category ? { category } : {} }),
  getTopic:     (id)       => api.get(`/learning/topics/${id}`),
  getQuizzes:   (topicId)  => api.get(`/learning/topics/${topicId}/quizzes`),
  getQuestions: (quizId)   => api.get(`/learning/quizzes/${quizId}/questions`),
  submitQuiz:   (quizId, answers) => api.post(`/learning/quizzes/${quizId}/submit`, { answers }),
  getAttempts:  ()         => api.get('/learning/attempts/mine'),
};

// ─── Gamification ────────────────────────────────────────────
export const gamificationAPI = {
  getLeaderboard:  ()       => api.get('/gamification/leaderboard'),
  getFarmerBoard:  ()       => api.get('/gamification/leaderboard/farmers'),
  getBadges:       ()       => api.get('/gamification/badges/me'),
  getStats:        ()       => api.get('/gamification/stats/me'),
  checkBadges:     ()       => api.post('/gamification/check-badges'),
};

// ─── Community ───────────────────────────────────────────────
export const communityAPI = {
  getPosts:   (category) => api.get('/community/posts', { params: category ? { category } : {} }),
  getPost:    (id)       => api.get(`/community/posts/${id}`),
  createPost: (data)     => api.post('/community/posts', data),
  getAnswers: (postId)   => api.get(`/community/posts/${postId}/answers`),
  addAnswer:  (postId, data) => api.post(`/community/posts/${postId}/answers`, data),
  upvote:     (answerId) => api.post(`/community/answers/${answerId}/upvote`),
};

// ─── Diary ───────────────────────────────────────────────────
export const diaryAPI = {
  getAll:      ()         => api.get('/diary/entries'),
  getEntry:    (id)       => api.get(`/diary/entries/${id}`),
  getFarmer:   (farmerId) => api.get(`/diary/farmer/${farmerId}`),
  create:      (data)     => api.post('/diary/entries', data),
};

// ─── AI Chat ─────────────────────────────────────────────────
export const aiAPI = {
  rate: (id,helpful) => api.put(`/ai/chat/${id}/feedback`,{helpful}),
  analyse: (query,context,image,captureId) => api.post('/ai/analyse-screen',{query,context,image,captureId},{timeout:35000}),
  chat:       (query, context) => api.post('/ai/chat', { query, context }, { timeout: 35000 }),
  getHistory: ()      => api.get('/ai/history'),
};

export const healthAPI = {
  check: () => api.get('/health'),
};

export default api;
