import request from './request'

/* ===== 认证 ===== */
export const login = (data) => request.post('/auth/login', data)
export const register = (data) => request.post('/auth/register', data)
export const getMe = () => request.get('/auth/me')
export const updateProfile = (data) => request.put('/auth/profile', data)
export const updatePassword = (data) => request.put('/auth/password', data)

/* ===== 公告 ===== */
export const getNotices = () => request.get('/notices')
export const createNotice = (data) => request.post('/notices', data)
export const deleteNotice = (id) => request.delete(`/notices/${id}`)

/* ===== 课程 ===== */
export const getMyCourses = () => request.get('/courses/mine')
export const getAllCourses = () => request.get('/courses')
export const createCourse = (data) => request.post('/courses', data)
export const updateCourse = (id, data) => request.put(`/courses/${id}`, data)
export const deleteCourse = (id) => request.delete(`/courses/${id}`)

/* ===== 食堂 / 菜品 ===== */
export const getCanteens = () => request.get('/canteens')
export const getCanteenDishes = (id) => request.get(`/canteens/${id}/dishes`)
export const getCrowdingToday = () => request.get('/canteens/crowding/today')
export const likeDish = (id) => request.post(`/dishes/${id}/like`)
export const getRecommendDishes = () => request.get('/dishes/recommend')
export const createCanteen = (data) => request.post('/canteens', data)
export const updateCanteen = (id, data) => request.put(`/canteens/${id}`, data)
export const deleteCanteen = (id) => request.delete(`/canteens/${id}`)
export const createWindow = (data) => request.post('/windows', data)
export const updateWindow = (id, data) => request.put(`/windows/${id}`, data)
export const deleteWindow = (id) => request.delete(`/windows/${id}`)
export const createDish = (data) => request.post('/dishes', data)
export const updateDish = (id, data) => request.put(`/dishes/${id}`, data)
export const deleteDish = (id) => request.delete(`/dishes/${id}`)

/* ===== 校园活动 ===== */
export const getActivities = (params) => request.get('/activities', { params })
export const getActivityDetail = (id) => request.get(`/activities/${id}`)
export const signupActivity = (id) => request.post(`/activities/${id}/signup`)
export const cancelActivitySignup = (id) => request.post(`/activities/${id}/cancel`)
export const getMyActivities = () => request.get('/activities/mine')
export const checkinActivity = (id, code) =>
  request.post(`/activities/${id}/checkin`, { code })
export const createActivity = (data) => request.post('/activities', data)
export const getActivitySignups = (id) => request.get(`/activities/${id}/signups`)
export const updateActivity = (id, data) => request.put(`/activities/${id}`, data)
export const deleteActivity = (id) => request.delete(`/activities/${id}`)

/* ===== 自习管理 ===== */
export const getBuildings = () => request.get('/study/buildings')
export const getStudyClassrooms = (params) =>
  request.get('/study/classrooms', { params })
export const getClassroomSeats = (id, params) =>
  request.get(`/study/classrooms/${id}/seats`, { params })
export const createBooking = (data) => request.post('/study/bookings', data)
export const getMyBookings = () => request.get('/study/bookings/mine')
export const cancelBooking = (id) => request.post(`/study/bookings/${id}/cancel`)
export const checkinBooking = (id) => request.post(`/study/bookings/${id}/checkin`)
export const getSeatPrediction = () => request.get('/study/prediction')

/* ===== 校园互助 ===== */
export const getHelpPosts = (params) => request.get('/help/posts', { params })
export const getHelpPostDetail = (id) => request.get(`/help/posts/${id}`)
export const createHelpPost = (data) => request.post('/help/posts', data)
export const favoriteHelpPost = (id) => request.post(`/help/posts/${id}/favorite`)
export const getMyHelpPosts = () => request.get('/help/posts/mine')
export const updateHelpPostStatus = (id, status) =>
  request.put(`/help/posts/${id}/status`, { status })
export const deleteHelpPost = (id) => request.delete(`/help/posts/${id}`)

/* ===== 学生事务：报修 ===== */
export const createRepair = (data) => request.post('/repairs', data)
export const getMyRepairs = () => request.get('/repairs/mine')
export const getAllRepairs = () => request.get('/repairs')
export const updateRepairStatus = (id, data) =>
  request.put(`/repairs/${id}/status`, data)

/* ===== 学生事务：反馈 ===== */
export const createFeedback = (content) => request.post('/feedbacks', { content })
export const getMyFeedbacks = () => request.get('/feedbacks/mine')
export const getAllFeedbacks = () => request.get('/feedbacks')
export const replyFeedback = (id, reply) =>
  request.put(`/feedbacks/${id}/reply`, { reply })

/* ===== AI 校园助手 ===== */
export const chatAssistant = (question) =>
  request.post('/assistant/chat', { question })
export const getAssistantHistory = () => request.get('/assistant/history')

/* ===== 管理驾驶舱 ===== */
export const getDashboardSummary = () => request.get('/dashboard/summary')
export const getCrowdingTrend = () => request.get('/dashboard/crowding-trend')
export const getActivityStats = () => request.get('/dashboard/activity-stats')
export const getRepairStats = () => request.get('/dashboard/repair-stats')
export const getSeatUsage = () => request.get('/dashboard/seat-usage')
export const getDishTop = () => request.get('/dashboard/dish-top')
export const getDashboardRecent = () => request.get('/dashboard/recent')

/* ===== 管理：用户 ===== */
export const getAdminUsers = (params) => request.get('/admin/users', { params })
export const updateUserStatus = (id, status) =>
  request.put(`/admin/users/${id}/status`, { status })

/* ===== 管理：教室 (基础数据) =====
 * 契约「管理: classrooms CRUD (admin)」未给出明确路径，
 * 前端按 REST 惯例使用 /classrooms (GET 列表 / POST / PUT / DELETE)。
 */
export const getAdminClassrooms = () => request.get('/classrooms')
export const createClassroom = (data) => request.post('/classrooms', data)
export const updateClassroom = (id, data) => request.put(`/classrooms/${id}`, data)
export const deleteClassroom = (id) => request.delete(`/classrooms/${id}`)
