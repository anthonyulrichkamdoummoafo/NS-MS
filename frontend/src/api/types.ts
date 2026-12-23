export type AcademicYear = {
  id: number
  code: string
  startYear: number
  endYear: number
  label: string
  startDate?: string
  endDate?: string
  active: boolean
}

export type GradeLevel = {
  id: number
  code: string
  name: string
  sortOrder: number
}

export type SchoolClass = {
  id: number
  name: string
  academicYearId: number
  academicYearCode: string
  gradeLevelId: number
  gradeLevelName: string
  capacity?: number
  studentCount?: number
  classTeacherId?: number | null
  classTeacherName?: string | null
  classTeacherNumber?: string | null
}

export type ClassStudentSummary = {
  id: number
  studentNumber: string
  firstName: string
  lastName: string
  gender?: string
}

export type ClassDetail = {
  schoolClass: SchoolClass
  students: ClassStudentSummary[]
  subjects: ClassSubject[]
}

export type SubjectClassAssignment = {
  schoolClassId: number
  schoolClassName: string
  coefficient: number
}

export type Subject = {
  id: number
  code: string
  name: string
  description?: string | null
  active: boolean
  assignments?: SubjectClassAssignment[]
}

export type ClassSubject = {
  id: number
  schoolClassId: number
  subjectId: number
  subjectCode: string
  subjectName: string
  coefficient: number
  active: boolean
}

export type Enrollment = {
  id: number
  schoolClassId: number
  schoolClassName: string
  academicYearId: number
  academicYearCode: string
  status: string
  enrolledAt: string
}

export type Student = {
  id: number
  studentNumber: string
  firstName: string
  lastName: string
  dateOfBirth?: string
  gender?: string
  createdAt: string
  enrollments: Enrollment[]
  parents?: {
    id: number
    parentNumber: string
    firstName: string
    lastName: string
    email?: string
    phone?: string
    relationship?: string
  }[]
}

export type Teacher = {
  id: number
  teacherNumber: string
  firstName: string
  lastName: string
  email?: string
  phone?: string
  active: boolean
  classNames?: string[]
}
