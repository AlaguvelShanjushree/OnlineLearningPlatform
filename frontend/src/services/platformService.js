import api from './api';

export const catalogApi = {
  listPublicCategories: () => api.get('/categories').then((r) => r.data),
  listCourses: (params) => api.get('/courses', { params }).then((r) => r.data),
  getCourse: (id) => api.get(`/courses/${id}`).then((r) => r.data),
  createCourse: (data) => api.post('/courses', data).then((r) => r.data),
  updateCourse: (id, data) => api.put(`/courses/${id}`, data).then((r) => r.data),
  deactivateCourse: (id) => api.delete(`/courses/${id}`),
  listLessons: (courseId) => api.get(`/courses/${courseId}/lessons`).then((r) => r.data),
  createLesson: (data) => api.post('/lessons', data).then((r) => r.data),
  updateLesson: (id, data) => api.put(`/lessons/${id}`, data).then((r) => r.data),
  deleteLesson: (id) => api.delete(`/lessons/${id}`),
  validateCoupon: (code, courseId) => api.get('/coupons/validate', { params: { code, courseId } }).then((r) => r.data)
};

export const adminApi = {
  listLearners: (params) => api.get('/admin/learners', { params }).then((r) => r.data),
  createLearner: (data) => api.post('/admin/learners', data).then((r) => r.data),
  updateLearner: (id, data) => api.put(`/admin/learners/${id}`, data).then((r) => r.data),
  deactivateLearner: (id) => api.delete(`/admin/learners/${id}`),

  listInstructors: (params) => api.get('/admin/instructors', { params }).then((r) => r.data),
  createInstructor: (data) => api.post('/admin/instructors', data).then((r) => r.data),
  updateInstructor: (id, data) => api.put(`/admin/instructors/${id}`, data).then((r) => r.data),
  deactivateInstructor: (id) => api.delete(`/admin/instructors/${id}`),

  listCategories: (params) => api.get('/admin/categories', { params }).then((r) => r.data),
  createCategory: (data) => api.post('/admin/categories', data).then((r) => r.data),
  updateCategory: (id, data) => api.put(`/admin/categories/${id}`, data).then((r) => r.data),
  deactivateCategory: (id) => api.delete(`/admin/categories/${id}`),

  listCoupons: (params) => api.get('/admin/coupons', { params }).then((r) => r.data),
  createCoupon: (data) => api.post('/admin/coupons', data).then((r) => r.data),
  updateCoupon: (id, data) => api.put(`/admin/coupons/${id}`, data).then((r) => r.data),

  listEnrolments: (params) => api.get('/enrolments', { params }).then((r) => r.data),
  listPayments: (params) => api.get('/payments', { params }).then((r) => r.data),
  refundPayment: (id, refundAmount) => api.put(`/payments/${id}/refund`, { refundAmount }).then((r) => r.data),

  listPayouts: (params) => api.get('/payouts', { params }).then((r) => r.data),
  previewPayouts: (month) => api.get('/payouts/preview', { params: { month } }).then((r) => r.data),
  generatePayouts: (payoutMonth) => api.post('/payouts/generate', { payoutMonth }).then((r) => r.data),
  markPayoutPaid: (id) => api.put(`/payouts/${id}/mark-paid`).then((r) => r.data),

  getDashboard: () => api.get('/dashboard/admin').then((r) => r.data),
  getReport: (type) => api.get(`/reports/${type}`).then((r) => r.data)
};

export const instructorApi = {
  getDashboard: (instructorId) => api.get(`/dashboard/instructor/${instructorId}`).then((r) => r.data),
  getProfile: (instructorId) => api.get(`/instructors/${instructorId}`).then((r) => r.data),
  getEnrolledLearners: (instructorId) => api.get(`/instructors/${instructorId}/learners`).then((r) => r.data),
  getPayouts: (instructorId, params) => api.get(`/payouts/instructor/${instructorId}`, { params }).then((r) => r.data),
getPayoutAdjustments: (instructorId) =>
  api.get(`/payouts/instructor/${instructorId}/adjustments`).then((r) => r.data),
    createQuiz: (data) => api.post('/quizzes', data).then((r) => r.data),
  addQuizQuestion: (quizId, data) =>
    api.post(`/quizzes/${quizId}/questions`, data).then((r) => r.data),

  updateQuizQuestion: (quizId, questionId, data) =>
    api.put(`/quizzes/${quizId}/questions/${questionId}`, data).then((r) => r.data),

  deleteQuizQuestion: (quizId, questionId) =>
    api.delete(`/quizzes/${quizId}/questions/${questionId}`)
};

export const learnerApi = {
  getDashboard: (learnerId) => api.get(`/dashboard/learner/${learnerId}`).then((r) => r.data),
  getProfile: (learnerId) => api.get(`/learners/${learnerId}`).then((r) => r.data),
  updateProfile: (learnerId, data) => api.put(`/learners/${learnerId}`, data).then((r) => r.data),
  enrol: (data) => api.post('/enrolments', data).then((r) => r.data),
  myEnrolments: (learnerId, params) => api.get(`/enrolments/learner/${learnerId}`, { params }).then((r) => r.data),
  getProgress: (learnerId) => api.get(`/progress/learner/${learnerId}`).then((r) => r.data),
  getCourseCompletion: (learnerId, courseId) => api.get(`/progress/learner/${learnerId}/course/${courseId}`).then((r) => r.data),
  updateProgress: (data) => api.post('/progress', data).then((r) => r.data),
  listCourseQuizzes: (courseId) => api.get(`/courses/${courseId}/quizzes`).then((r) => r.data),
  listQuizQuestions: (quizId) => api.get(`/quizzes/${quizId}/questions`).then((r) => r.data),
  submitQuizAttempt: (quizId, data) => api.post(`/quizzes/${quizId}/attempts`, data).then((r) => r.data),
  listQuizAttempts: (quizId, learnerId) => api.get(`/quizzes/${quizId}/attempts/learner/${learnerId}`).then((r) => r.data),
  listCertificates: (learnerId) => api.get(`/certificates/learner/${learnerId}`).then((r) => r.data),
  verifyCertificate: (certNumber) => api.get(`/certificates/verify/${certNumber}`).then((r) => r.data)
};
