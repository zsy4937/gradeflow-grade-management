#!/usr/bin/env python3
"""生成可重复的 GradeFlow 演示数据，输出 backend/src/main/resources/db/data.sql。

数据为教学演示而合成，不包含任何真实个人或成绩信息。
依赖：仅 Python 标准库。
"""
from __future__ import annotations

import base64
import hashlib
import random
from datetime import date, datetime, time, timedelta
from decimal import Decimal, ROUND_HALF_UP
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "backend" / "src" / "main" / "resources" / "db" / "data.sql"
DT = "%Y-%m-%d %H:%M:%S"
lines: list[str] = []


def lit(value):
    if value is None:
        return "NULL"
    if isinstance(value, bool):
        return "TRUE" if value else "FALSE"
    if isinstance(value, (int, Decimal)):
        return str(value)
    if isinstance(value, (datetime, date)):
        return "'" + value.strftime(DT if isinstance(value, datetime) else "%Y-%m-%d") + "'"
    return "'" + str(value).replace("'", "''") + "'"


def insert(table: str, columns: list[str], rows: list[tuple], chunk: int = 80):
    for start in range(0, len(rows), chunk):
        part = rows[start:start + chunk]
        lines.append(f"INSERT INTO {table} ({', '.join(columns)}) VALUES")
        lines.append(",\n".join("(" + ", ".join(lit(v) for v in row) + ")" for row in part) + ";")
    lines.append("")


def hash_password(raw: str, tag: str) -> str:
    salt = hashlib.sha256(f"gradeflow-demo-salt-{tag}".encode()).digest()[:16]
    iterations = 120_000
    digest = hashlib.pbkdf2_hmac("sha256", raw.encode(), salt, iterations, dklen=32)
    return (f"pbkdf2${iterations}$"
            f"{base64.b64encode(salt).decode()}${base64.b64encode(digest).decode()}")


def at(d: date, hour: int, minute: int = 0) -> datetime:
    return datetime.combine(d, time(hour, minute))


def clamp(value: int, low: int = 0, high: int = 100) -> int:
    return max(low, min(high, value))


def grade_point(total: Decimal) -> Decimal:
    if total >= 90:
        return Decimal("4.00")
    if total >= 85:
        return Decimal("3.70")
    if total >= 82:
        return Decimal("3.30")
    if total >= 78:
        return Decimal("3.00")
    if total >= 75:
        return Decimal("2.70")
    if total >= 72:
        return Decimal("2.30")
    if total >= 68:
        return Decimal("2.00")
    if total >= 64:
        return Decimal("1.50")
    if total >= 60:
        return Decimal("1.00")
    return Decimal("0.00")


lines.append("-- GradeFlow 智绩 · 大学生成绩管理系统")
lines.append("-- 自动生成：scripts/generate_seed.py；所有姓名、学号、成绩均为合成演示数据。")
lines.append("-- 默认账号：admin / Admin@123456；教师 T1001 / Teacher@123456；学生学号 / Student@123456。")
lines.append("")

# ---------------------------------------------------------------------------
# 用户、教师、专业、班级、学生
# ---------------------------------------------------------------------------
admin_hash = hash_password("Admin@123456", "admin")
teacher_hash = hash_password("Teacher@123456", "teacher")
student_hash = hash_password("Student@123456", "student")

user_rows = [
    (1, "admin", admin_hash, "林致远", "ADMIN", True, False, datetime(2026, 12, 28, 8, 30), datetime(2022, 8, 15, 9, 0), datetime(2022, 8, 15, 9, 0))
]
teacher_data = [
    (1, "T1001", "陈思远", "教授", "计算机学院"),
    (2, "T1002", "林若溪", "副教授", "计算机学院"),
    (3, "T1003", "周明哲", "副教授", "软件学院"),
    (4, "T1004", "苏婉清", "讲师", "软件学院"),
    (5, "T1005", "顾承宇", "教授", "大数据学院"),
    (6, "T1006", "沈知夏", "副教授", "人工智能学院"),
    (7, "T1007", "韩景行", "副教授", "网络空间安全学院"),
    (8, "T1008", "程雨桐", "讲师", "人工智能学院"),
    (9, "T1009", "唐砚舟", "副教授", "数学与统计学院"),
    (10, "T1010", "许清和", "讲师", "外国语学院"),
    (11, "T1011", "陆知行", "副教授", "电子信息学院"),
    (12, "T1012", "宋嘉禾", "讲师", "通识教育学院"),
    (13, "T1099", "陆文博", "副教授", "软件学院"),
]
for tid, no, name, title, dept in teacher_data:
    active = tid != 13
    created = datetime(2022, 8, 20, 9, 0) if tid != 12 else datetime(2023, 8, 20, 9, 0)
    user_rows.append((10 + tid, no, teacher_hash, name, "TEACHER", active, False,
                      datetime(2026, 12, 28, 8, 45) if active else None, created, created))

majors = [
    ("CS", "计算机科学与技术", 4),
    ("SE", "软件工程", 4),
    ("DS", "数据科学与大数据技术", 4),
    ("AI", "人工智能", 4),
    ("NS", "网络空间安全", 4),
    ("EI", "电子信息工程", 4),
]
major_short = ["计科", "软工", "数据", "智能", "网安", "电信"]

surnames = ["陈", "林", "周", "苏", "顾", "沈", "韩", "程", "唐", "许", "陆", "宋", "王", "李", "张", "刘",
            "赵", "黄", "吴", "徐", "孙", "马", "朱", "胡", "郭", "何", "高", "罗", "郑", "梁", "谢", "曹",
            "徐", "邱", "叶", "白", "江", "温", "夏", "乔"]
givens = ["子涵", "雨桐", "浩然", "思齐", "嘉宁", "明轩", "若曦", "景行", "知夏", "书瑶", "承泽", "清妍",
          "亦凡", "可馨", "修远", "语桐", "云帆", "芷晴", "星野", "诗涵", "煜城", "舒窈", "锦程", "安然",
          "致远", "新月", "博文", "映雪", "俊熙", "佳怡", "瑞泽", "静怡", "宏毅", "梦琪", "天佑", "婉婷",
          "思源", "语晨", "启航", "欣怡", "铭泽", "瑾瑜", "浩宇", "雨欣", "一诺", "晨曦", "乐瑶", "念慈"]

classes = []
for mi in range(6):
    for cohort in range(1, 5):
        cid = mi * 4 + cohort
        grade = 2022 + cohort
        classes.append((cid, mi + 1, f"{major_short[mi]}{str(grade)[2:]}01班", grade, datetime(grade, 8, 25, 9, cid % 60)))

students = []
student_user_rows = []
active_ids = []
for sid in range(1, 193):
    cid = (sid - 1) // 8 + 1
    seq = (sid - 1) % 8 + 1
    mi = (cid - 1) // 4
    cohort = (cid - 1) % 4 + 1
    grade = 2022 + cohort
    student_no = f"{grade}{mi + 1:02d}{cohort:02d}{seq:02d}"
    idx = (sid * 37) % (len(surnames) * len(givens))
    name = surnames[idx // len(givens)] + givens[idx % len(givens)]
    # 确保极少数取模组合不重名
    used = {row[0] for row in student_user_rows}
    if name in used:
        idx = (idx + 1) % (len(surnames) * len(givens))
        name = surnames[idx // len(givens)] + givens[idx % len(givens)]
    gender = "男" if sid % 2 == 1 else "女"
    inactive = sid in (191, 192)
    status = "INACTIVE" if inactive else "ACTIVE"
    if not inactive:
        active_ids.append(sid)
    created = datetime(grade, 8, 25, 10, sid % 60)
    phone = f"138{sid:08d}"
    email = f"{student_no}@stu.jxust.edu.cn"
    student_user_rows.append((1000 + sid, student_no, student_hash, name, "STUDENT", not inactive, False,
                              datetime(2026, 12, 28, 9, sid % 60) if not inactive else None, created, created))
    students.append((sid, 1000 + sid, student_no, name, gender, cid, grade, phone, email, status,
                     created, created))

# 三位待审核注册申请（尚未激活账号）
pending_people = [
    (193, "2026010499", "叶知秋", "女", 4, "2026010401@stu.jxust.edu.cn"),
    (194, "2026030499", "白书宁", "男", 12, "2026030401@stu.jxust.edu.cn"),
    (195, "2026050499", "江予安", "女", 20, "2026050401@stu.jxust.edu.cn"),
]
pending_time = datetime(2026, 12, 27, 10, 0)
for sid, no, name, gender, cid, email in pending_people:
    student_user_rows.append((1000 + sid, no, student_hash, name, "STUDENT", False, False, None, pending_time, pending_time))
    students.append((sid, 1000 + sid, no, name, gender, cid, 2026, f"138{sid:08d}", email, "PENDING",
                     pending_time, pending_time))
student_user_rows.sort(key=lambda x: x[0])
students.sort(key=lambda x: x[0])
user_rows.extend(sorted(student_user_rows, key=lambda x: x[0]))

insert("sys_user", ["id", "username", "password_hash", "real_name", "role", "enabled", "must_change_password",
                    "last_login_at", "created_at", "updated_at"], user_rows)
insert("major", ["id", "code", "name", "duration_years", "created_at"],
       [(i + 1, code, name, years, datetime(2022, 6, 1, 9, i)) for i, (code, name, years) in enumerate(majors)])
insert("class_group", ["id", "major_id", "name", "grade_year", "created_at"], classes)
insert("teacher", ["id", "user_id", "teacher_no", "name", "title", "department", "phone", "email", "status",
                   "created_at", "updated_at"],
       [(tid, 10 + tid, no, name, title, dept, f"139{tid:08d}", f"{no.lower()}@jxust.edu.cn",
         "INACTIVE" if tid == 13 else "ACTIVE", datetime(2022, 8, 20, 9, 0) if tid != 12 else datetime(2023, 8, 20, 9, 0),
         datetime(2022, 8, 20, 9, 0) if tid != 12 else datetime(2023, 8, 20, 9, 0)) for tid, no, name, title, dept in teacher_data])
insert("student", ["id", "user_id", "student_no", "name", "gender", "class_id", "enrollment_year", "phone", "email",
                   "status", "created_at", "updated_at"], students)

# ---------------------------------------------------------------------------
# 学期、课程、教师
# ---------------------------------------------------------------------------
semesters = [
    (1, "2024-2025-1", date(2024, 9, 1), date(2025, 1, 18), False),
    (2, "2024-2025-2", date(2025, 2, 24), date(2025, 7, 4), False),
    (3, "2025-2026-1", date(2025, 9, 1), date(2026, 1, 16), False),
    (4, "2025-2026-2", date(2026, 2, 23), date(2026, 7, 3), False),
    (5, "2026-2027-1", date(2026, 9, 1), date(2027, 1, 15), True),
]
insert("semester", ["id", "name", "start_date", "end_date", "is_current", "created_at"],
       [(i, name, start, end, current, at(start, 8)) for i, name, start, end, current in semesters])

courses = [
    (1, "CS101", "程序设计基础", "4.0", 64, "专业必修", "计算机学院", "以问题求解为主线，掌握结构化程序设计、函数、数组与基础算法。"),
    (2, "CS102", "数据结构", "4.0", 64, "专业必修", "计算机学院", "线性表、树、图、查找与排序及其复杂度分析。"),
    (3, "CS201", "计算机组成原理", "4.0", 64, "专业必修", "计算机学院", "寄存器传输、运算器、存储层次与指令执行。"),
    (4, "CS202", "操作系统", "4.0", 64, "专业必修", "计算机学院", "进程与线程、调度、同步互斥、内存管理和文件系统。"),
    (5, "CS203", "计算机网络", "3.5", 56, "专业必修", "计算机学院", "分层模型、可靠传输、路由交换与网络安全基础。"),
    (6, "CS204", "数据库原理", "3.5", 56, "专业必修", "计算机学院", "关系模型、SQL、范式、索引、事务与并发控制。"),
    (7, "MA101", "高等数学A", "5.0", 80, "公共必修", "数学与统计学院", "极限、微积分、微分方程与多元函数基础。"),
    (8, "MA102", "线性代数", "3.0", 48, "公共必修", "数学与统计学院", "行列式、矩阵、向量空间与特征值。"),
    (9, "EN101", "大学英语I", "3.0", 48, "公共必修", "外国语学院", "大学英语听说读写综合训练与跨文化交流。"),
    (10, "SE101", "软件工程导论", "3.0", 48, "专业必修", "软件学院", "软件生命周期、需求分析、设计模式、测试与项目管理。"),
    (11, "SE201", "面向对象程序设计", "4.0", 64, "专业必修", "软件学院", "封装、继承、多态、泛型、异常与常用设计原则。"),
    (12, "SE202", "Web前端开发", "3.0", 48, "专业选修", "软件学院", "语义化 HTML、现代 CSS、响应式布局与组件化交互。"),
    (13, "DS101", "大数据导论", "3.0", 48, "专业必修", "大数据学院", "数据生命周期、分布式计算与大数据分析技术全景。"),
    (14, "DS201", "数据挖掘", "3.5", 56, "专业选修", "大数据学院", "数据预处理、关联规则、分类、聚类与模型评估。"),
    (15, "AI101", "人工智能导论", "3.0", 48, "专业必修", "人工智能学院", "搜索、知识表示、机器学习与智能应用伦理。"),
    (16, "AI201", "机器学习", "4.0", 64, "专业必修", "人工智能学院", "监督与无监督学习、模型选择、正则化与集成方法。"),
    (17, "NS101", "网络安全基础", "3.0", 48, "专业必修", "网络空间安全学院", "安全模型、身份认证、访问控制与常见攻防技术。"),
    (18, "NS201", "密码学原理", "3.5", 56, "专业必修", "网络空间安全学院", "古典密码、对称与公钥密码、哈希和数字签名。"),
    (19, "EI101", "电路分析基础", "4.0", 64, "专业必修", "电子信息学院", "电路变量、基尔霍夫定律、动态电路与正弦稳态分析。"),
    (20, "EI201", "信号与系统", "4.0", 64, "专业必修", "电子信息学院", "线性时不变系统、卷积、傅里叶与拉普拉斯变换。"),
    (21, "GN101", "大学生职业生涯规划", "1.0", 16, "公共必修", "通识教育学院", "自我认知、职业探索、生涯决策与行动计划。"),
    (22, "GN102", "人工智能素养", "2.0", 32, "公共选修", "人工智能学院", "面向各专业的人工智能通识、工具应用与科技伦理。"),
    (23, "GN201", "大学生创新创业实践", "2.0", 32, "实践教学", "通识教育学院", "以真实问题为载体的跨专业创新训练与团队实践。"),
]
insert("course", ["id", "code", "name", "credit", "hours", "category", "department", "description",
                  "created_at", "updated_at"],
       [(i, code, name, Decimal(credit), hours, category, dept, desc, datetime(2022, 5, 10 + i % 10, 9),
         datetime(2024, 8, 20, 9)) for i, code, name, credit, hours, category, dept, desc in courses])
course_by_id = {c[0]: c for c in courses}
teacher_by_id = {t[0]: t for t in teacher_data}

# ---------------------------------------------------------------------------
# 教学班计划：班级以 (专业序号, 年级序号) 表示；年级 1=2023 ... 4=2026
# ---------------------------------------------------------------------------
def c(mi, cohort):
    return (mi - 1) * 4 + cohort


def all_cohort(cohort):
    return [c(mi, cohort) for mi in range(1, 7)]


# (semester, course, teacher, classes, status, mode, ratio)
# mode: 0=不录入，1=全部录入，2=部分录入
plans = []


def add(sem, course, teacher, cls, status="PUBLISHED", mode=1, ratio=0):
    plans.append(dict(sem=sem, course=course, teacher=teacher, classes=cls, status=status, mode=mode, ratio=ratio))


# 2024-2025-1
add(1, 1, 1, [c(1, 2), c(2, 2), c(3, 2), c(4, 2)])
for course, teacher in [(7, 9), (9, 10), (21, 12)]:
    add(1, course, teacher, all_cohort(2))
add(1, 2, 1, [c(1, 1), c(2, 1)])
add(1, 4, 2, [c(1, 1), c(5, 1)])
add(1, 12, 4, [c(2, 1), c(3, 1)])
add(1, 17, 7, [c(5, 1)])
add(1, 19, 11, [c(6, 1)])

# 2024-2025-2
for course, teacher in [(11, 4), (8, 9), (22, 8)]:
    add(2, course, teacher, all_cohort(2))
add(2, 2, 1, [c(3, 1), c(4, 1), c(5, 1)])
add(2, 6, 3, [c(2, 1), c(3, 1)])
add(2, 16, 6, [c(4, 1)])

# 2025-2026-1
for course, teacher in [(1, 1), (7, 9), (9, 10), (21, 12)]:
    add(3, course, teacher, all_cohort(3))
add(3, 2, 1, all_cohort(2))
add(3, 6, 3, [c(2, 2), c(3, 2)])
add(3, 10, 3, [c(2, 2)])
add(3, 17, 7, [c(5, 2)])
add(3, 5, 2, [c(1, 1), c(2, 1), c(5, 1)])
add(3, 15, 6, [c(4, 1)])
add(3, 20, 11, [c(6, 1), c(6, 2)])
add(3, 13, 5, [c(3, 1), c(3, 2)])

# 2025-2026-2
for course, teacher in [(11, 4), (8, 9), (22, 8)]:
    add(4, course, teacher, all_cohort(3))
add(4, 4, 2, [c(1, 2), c(2, 2)])
add(4, 14, 5, [c(3, 2), c(4, 2)])
add(4, 18, 7, [c(5, 1), c(5, 2)])
add(4, 16, 6, [c(4, 3)])
add(4, 3, 2, [c(1, 1), c(1, 2)])
add(4, 12, 4, [c(2, 2), c(3, 2)])

# 2026-2027-1 当前学期：已发布、待发布、录入中、未录入四种教学状态
add(5, 1, 1, all_cohort(4), "DRAFT", 1)
add(5, 7, 9, all_cohort(4), "DRAFT", 2, 0.6)
add(5, 9, 10, all_cohort(4), "DRAFT", 0)
add(5, 21, 12, all_cohort(4), "PUBLISHED", 1)
add(5, 2, 1, all_cohort(3), "DRAFT", 2, 0.7)
add(5, 6, 3, [c(1, 3), c(2, 3), c(3, 3)], "DRAFT", 1)
add(5, 17, 7, [c(5, 3), c(6, 3)], "DRAFT", 2, 0.5)
add(5, 19, 11, [c(6, 3)], "DRAFT", 1)
add(5, 4, 2, [c(3, 2), c(4, 2), c(5, 2), c(6, 2)], "DRAFT", 2, 0.5)
add(5, 16, 6, [c(4, 2)], "DRAFT", 1)
add(5, 12, 4, [c(2, 3), c(3, 3)], "DRAFT", 0)
add(5, 23, 12, all_cohort(1), "PUBLISHED", 1)
add(5, 5, 2, [c(3, 1), c(4, 1), c(6, 1)], "PUBLISHED", 1)
add(5, 14, 5, [c(3, 3), c(4, 3)], "DRAFT", 1)
add(5, 19, 11, [c(6, 2)], "DRAFT", 1)
add(5, 13, 5, [c(1, 2), c(2, 2)], "DRAFT", 2, 0.5)

semester_by_id = {s[0]: s for s in semesters}
class_students = {}
for sid in active_ids:
    cid = (sid - 1) // 8 + 1
    class_students.setdefault(cid, []).append(sid)

rng_ability = random.Random(20261229)
abilities = {sid: max(48.0, min(96.0, rng_ability.gauss(77.0, 9.5))) for sid in active_ids}

offering_rows, offering_class_rows, enrollment_rows, grade_rows, audit_rows, attempt_rows = [], [], [], [], [], []
offering_id = 0
enrollment_id = 0
grade_id = 0
audit_id = 0
triple_count = {}

for plan in plans:
    sem, course_id, teacher_id = plan["sem"], plan["course"], plan["teacher"]
    _, sem_name, start, end, _ = semester_by_id[sem]
    course = course_by_id[course_id]
    teacher = teacher_by_id[teacher_id]
    triple = (sem, course_id, teacher_id)
    triple_count[triple] = triple_count.get(triple, 0) + 1
    seq = triple_count[triple]
    offering_id += 1
    code = f"OFF-{sem}-{course_id}-{teacher_id}-{seq}"
    name = f"{course[2]} · {teacher[2]}" + (f"（{seq}班）" if seq > 1 else "")
    created = at(start + timedelta(days=6 + (offering_id % 4)), 9, offering_id % 60)
    is_unlocked = (sem == 5 and course_id == 6)
    if sem == 5:
        created = datetime(2026, 9, 3 + (offering_id % 5), 9, offering_id % 60)
        if course_id == 21 and teacher_id == 12:
            grade_time, publish_time = datetime(2026, 10, 26, 16, 0), datetime(2026, 10, 28, 10, 0)
        elif course_id == 23:
            grade_time, publish_time = datetime(2026, 12, 17, 17, 0), datetime(2026, 12, 19, 10, 0)
        elif course_id == 5 and teacher_id == 2 and sem == 5:
            grade_time, publish_time = datetime(2026, 12, 21, 11, 0), datetime(2026, 12, 22, 9, 30)
        elif is_unlocked:
            grade_time, publish_time = datetime(2026, 12, 8, 17, 0), datetime(2026, 12, 10, 10, 0)
        else:
            grade_time, publish_time = datetime(2026, 12, 26, 15 + offering_id % 4, offering_id % 60), None
        updated = grade_time
    else:
        grade_time = at(end - timedelta(days=3 + (offering_id % 3)), 16, 30)
        publish_time = grade_time + timedelta(days=1, hours=3)
        updated = publish_time if plan["status"] == "PUBLISHED" else grade_time
    offered_students = sorted(sid for cid in plan["classes"] for sid in class_students.get(cid, []))
    if plan["mode"] == 0:
        graded_count = 0
    elif plan["mode"] == 1:
        graded_count = len(offered_students)
    else:
        graded_count = int(len(offered_students) * plan["ratio"])
    if is_unlocked:
        updated = datetime(2026, 12, 16, 14, 20)
    elif plan["status"] == "DRAFT" and plan["mode"] != 0:
        updated = grade_time
    offering_rows.append((offering_id, code, name, course_id, teacher_id, sem, plan["status"], created, updated))
    for cid in plan["classes"]:
        offering_class_rows.append((offering_id, cid))
    offering_enrollments = []
    for idx, sid in enumerate(offered_students):
        enrollment_id += 1
        enrollment_rows.append((enrollment_id, sid, offering_id, at(start + timedelta(days=12), 9, 0)))
        if idx < graded_count:
            offering_enrollments.append((enrollment_id, sid, idx))

    for eid, sid, idx in offering_enrollments:
        r = random.Random(sid * 1000003 ^ course_id * 7919 ^ sem * 104729)
        ability = abilities[sid]
        difficulty = (course_id % 5 - 2) * 1.4
        usual = clamp(round(ability + 7 + r.gauss(0, 4.5)), 40, 100)
        exam = clamp(round(ability + difficulty + r.gauss(0, 9.0)), 25, 100)
        if sem == 5 and plan["status"] == "DRAFT":
            usual = clamp(round(usual + 1 + r.gauss(0, 2)), 40, 100)
            exam = clamp(round(exam + 2 + r.gauss(0, 3)), 25, 100)
        total = (Decimal(usual) * Decimal("0.40") + Decimal(exam) * Decimal("0.60")).quantize(
            Decimal("0.1"), rounding=ROUND_HALF_UP)
        gp = grade_point(total)
        grade_time_this = grade_time
        modified = False
        original_total = total
        if is_unlocked and idx == 0:
            new_exam = exam + 4 if exam <= 95 else exam - 4
            new_exam = clamp(new_exam, 25, 100)
            if new_exam == exam:
                new_exam = exam - 1
            old_total = total
            exam = new_exam
            total = (Decimal(usual) * Decimal("0.40") + Decimal(exam) * Decimal("0.60")).quantize(
                Decimal("0.1"), rounding=ROUND_HALF_UP)
            gp = grade_point(total)
            grade_time_this = datetime(2026, 12, 16, 14, 20)
            modified = True
        grade_id += 1
        entered_at = datetime(2026, 12, 8, 17, 0) if is_unlocked else (grade_time_this if sem == 5 else grade_time_this - timedelta(hours=1))
        grade_rows.append((grade_id, eid, f"{usual}.00", f"{exam}.00", f"{total:.1f}", str(gp), 10 + teacher_id,
                           entered_at, grade_time_this))
        if modified:
            audit_rows.append((0, grade_id, offering_id, "UPDATE", f"{old_total:.1f}", f"{total:.1f}",
                                f"复核后更正考试成绩：原总评 {old_total:.1f}，新总评 {total:.1f}。", 10 + teacher_id,
                                datetime(2026, 12, 16, 14, 20)))

    if plan["status"] == "PUBLISHED" or is_unlocked:
        audit_rows.append((0, None, offering_id, "PUBLISH", None, None,
                           f"教师发布成绩单，共 {len(offered_students)} 名学生。", 10 + teacher_id, publish_time))
    if is_unlocked:
        audit_rows.append((0, None, offering_id, "UNLOCK", None, None,
                           "学生复核反馈实验成绩登记有误，教务管理员审核后临时解锁更正。", 1,
                           datetime(2026, 12, 15, 9, 0)))

# 补考、重修演示数据：只在已发布的初修不及格记录上追加，绝不改动 grades 中的原始分。
# 覆盖待补考、补考通过、补考未通过待重修、重修通过、多次重修仍未通过五种真实状态。
grade_by_enrollment = {row[1]: row for row in grade_rows}
offering_by_enrollment = {row[0]: row[2] for row in enrollment_rows}


def add_remedial(eid: int, kind: str, no: int, usual, exam, usual_weight: str, exam_weight: str,
                 when: datetime, reason: str):
    """按统一规则生成一条历史考核记录，并由该次成绩派生审计。"""
    offering = offering_by_enrollment[eid]
    initial = grade_by_enrollment[eid]
    operator = initial[6]
    prior = [row for row in attempt_rows if row[0] == eid]
    previous = initial[4] if not prior else prior[-1][7]
    u = None if usual is None else Decimal(str(usual))
    e = Decimal(str(exam))
    uw, ew = Decimal(usual_weight), Decimal(exam_weight)
    total = (Decimal("0") if u is None else u * uw / 100) + e * ew / 100
    total = total.quantize(Decimal("0.1"), rounding=ROUND_HALF_UP)
    gp = grade_point(total)
    attempt_rows.append((eid, kind, no, None if u is None else f"{u:.2f}", f"{e:.2f}",
                         f"{uw:.2f}", f"{ew:.2f}", f"{total:.2f}", str(gp), operator, when))
    audit_rows.append((0, initial[0], offering, kind, previous, f"{total:.2f}", reason, operator, when))


def compact(value: str) -> str:
    return format(Decimal(value).normalize(), "f")


# 2024-2025-1 Web前端开发（苏婉清）：初修总评55.6 → 补考72.0通过，按实际成绩记入GPA。
add_remedial(219, "MAKEUP", 1, None, "72.0", "0", "100", datetime(2025, 3, 8, 10, 0),
             "补考不设平时分，考试成绩占100%：初修总评 55.6 分，补考成绩 72.0 分，补考通过。")

# 2024-2025-2 数据结构（陈思远）：李乐瑶初修57.0 → 补考55.0未通过 → 第1次重修47.0仍未通过，需继续重修。
add_remedial(390, "MAKEUP", 1, None, "55.0", "0", "100", datetime(2025, 9, 8, 9, 30),
             "补考不设平时分，考试成绩占100%：初修总评 57.0 分，补考成绩 55.0 分，补考未达到60分，须重修。")
add_remedial(390, "RETAKE", 1, "50.0", "45.0", "40", "60", datetime(2026, 3, 18, 14, 0),
             "第1次重修，按教学班比例平时40% / 期末60%核算：平时 50.0 分、期末 45.0 分，总评 47.0 分，重修未达到60分，仍需继续重修。")

# 2024-2025-2 数据结构（陈思远）：同一原始成绩57.0，未登记补考时为待补考；陈知夏留作待补考样例。
# 2025-2026-1 程序设计基础（陈思远）：三个原始不及格学生覆盖待补考、补考通过、补考失败后重修通过。
add_remedial(470, "MAKEUP", 1, None, "76.5", "0", "100", datetime(2026, 3, 6, 10, 0),
             "补考不设平时分，考试成绩占100%：初修总评 58.0 分，补考成绩 76.5 分，补考通过。")
add_remedial(471, "MAKEUP", 1, None, "46.0", "0", "100", datetime(2026, 3, 6, 10, 10),
             "补考不设平时分，考试成绩占100%：初修总评 49.8 分，补考成绩 46.0 分，补考未达到60分，须重修。")
add_remedial(471, "RETAKE", 1, "80.0", "54.0", "40", "60", datetime(2026, 9, 10, 15, 0),
             "第1次重修，按教学班比例平时40% / 期末60%核算：平时 80.0 分、期末 54.0 分，总评 64.4 分，重修通过。")

# 2025-2026-1 计算机网络（林若溪）：林博文初修59.4 → 补考52.5未通过，当前待重修。
add_remedial(706, "MAKEUP", 1, None, "52.5", "0", "100", datetime(2026, 3, 4, 9, 0),
             "补考不设平时分，考试成绩占100%：初修总评 59.4 分，补考成绩 52.5 分，补考未达到60分，须重修。")

# 审计日志按时间重排并赋予连续 ID，保持文件易读
audit_rows.sort(key=lambda row: (row[-1], row[2], row[3]))
audit_rows = [(i + 1,) + row[1:] for i, row in enumerate(audit_rows)]

insert("offering", ["id", "code", "name", "course_id", "teacher_id", "semester_id", "status", "created_at", "updated_at"],
       offering_rows)
insert("offering_class", ["offering_id", "class_id"], offering_class_rows)
insert("enrollment", ["id", "student_id", "offering_id", "created_at"], enrollment_rows)
insert("grades", ["id", "enrollment_id", "usual_score", "exam_score", "total_score", "grade_point", "entered_by",
                  "entered_at", "updated_at"], grade_rows)
insert("grade_attempt", ["enrollment_id", "attempt_type", "attempt_no", "usual_score", "exam_score",
                         "usual_weight", "exam_weight", "total_score", "grade_point", "entered_by", "created_at"],
       attempt_rows)
insert("grade_audit_log", ["id", "grade_id", "offering_id", "action", "old_score", "new_score", "reason", "operator_id",
                           "created_at"], audit_rows, chunk=40)

OUT.parent.mkdir(parents=True, exist_ok=True)
OUT.write_text("\n".join(lines), encoding="utf-8", newline="\n")

print(f"Generated {OUT}")
print(f"users={len(user_rows)} majors={len(majors)} classes={len(classes)} students={len(students)} "
      f"teachers={len(teacher_data)} semesters={len(semesters)} courses={len(courses)}")
print(f"offerings={len(offering_rows)} offering_classes={len(offering_class_rows)} enrollments={len(enrollment_rows)} "
      f"grades={len(grade_rows)} attempts={len(attempt_rows)} audit_logs={len(audit_rows)}")
