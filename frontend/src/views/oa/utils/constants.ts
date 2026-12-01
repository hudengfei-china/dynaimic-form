/** OA 考勤类型：对齐后端 OaAttendanceTypeEnum */
export const OA_ATTENDANCE_TYPE = {
  CLOCK_IN: 1,
  CLOCK_OUT: 2,
  LEAVE: 3,
  TRAVEL: 4
} as const

/** OA 考勤状态：对齐后端 OaAttendanceStatusEnum */
export const OA_ATTENDANCE_STATUS = {
  NORMAL: 1,
  LATE: 2,
  EARLY: 3,
  LEAVE: 4,
  TRAVEL: 5
} as const
