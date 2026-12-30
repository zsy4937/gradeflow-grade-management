#!/usr/bin/env python3
"""GradeFlow 端到端接口验收（标准库，无额外依赖）。

默认针对新启动的 dev(H2) 实例，执行注册、审核、基础数据 CRUD、成绩录入/发布、
解锁更正、角色权限与查询闭环。会修改内存数据库；请勿针对生产库运行。
用法：python scripts/smoke_test.py [http://127.0.0.1:8080]
"""
from __future__ import annotations

import json
import sys
import time
import urllib.error
import urllib.request

BASE = (sys.argv[1] if len(sys.argv) > 1 else "http://127.0.0.1:8080").rstrip("/")
passed = 0
failed: list[str] = []


def check(condition, label, detail=""):
    global passed
    if condition:
        passed += 1
        print(f"  PASS  {label}")
    else:
        failed.append(label)
        print(f"  FAIL  {label} {detail}")


def call(method, path, body=None, token=None, timeout=20):
    data = None if body is None else json.dumps(body, ensure_ascii=False).encode("utf-8")
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = "Bearer " + token
    request = urllib.request.Request(BASE + path, data=data, method=method, headers=headers)
    try:
        with urllib.request.urlopen(request, timeout=timeout) as response:
            return response.status, json.loads(response.read())
    except urllib.error.HTTPError as error:
        raw = error.read()
        try:
            return error.code, json.loads(raw)
        except Exception:
            return error.code, {"message": raw.decode("utf-8", "replace")}


def ok(method, path, body=None, token=None, label=None):
    status, payload = call(method, path, body, token)
    check(status == 200 and payload.get("code") == 0, label or f"{method} {path}", f"HTTP {status} {payload}")
    return payload.get("data") if isinstance(payload, dict) else None


def rejected(method, path, body=None, token=None, label=None, status=None):
    code, payload = call(method, path, body, token)
    expected = [status] if status else list(range(400, 500))
    check(code in expected and code != 200 and payload.get("code") != 0, label or f"拒绝 {method} {path}",
          f"HTTP {code} {payload}")
    return payload


def login(username, password, label=None, expected=200):
    status, payload = call("POST", "/api/auth/login", {"username": username, "password": password})
    if expected == 200:
        check(status == 200 and payload.get("code") == 0 and payload.get("data", {}).get("token"),
              label or f"登录 {username}", f"HTTP {status} {payload}")
        return payload.get("data", {}).get("token")
    check(status == expected and payload.get("code") != 0, label or f"拒绝登录 {username}", f"HTTP {status} {payload}")
    return None


print("GradeFlow API smoke test →", BASE)
for attempt in range(20):
    try:
        status, public = call("GET", "/api/public/registration-options", timeout=2)
        if status == 200:
            break
    except Exception:
        time.sleep(1)
else:
    raise SystemExit("后端未启动或 /api/public/registration-options 不可达")

print("\n[1] 身份认证与角色边界")
check(public["code"] == 0 and len(public["data"]["majors"]) == 6 and len(public["data"]["classes"]) == 24,
      "公开注册选项：6 专业 / 24 班级")
rejected("GET", "/api/admin/dashboard", label="未登录访问受保护资源 → 401", status=401)
login("admin", "wrong-password", "错误密码被拒绝", expected=401)
admin = login("admin", "Admin@123456")
teacher = login("T1001", "Teacher@123456")
other_teacher = login("T1002", "Teacher@123456")
empty_teacher = login("T1010", "Teacher@123456")
rejected("GET", "/api/admin/dashboard", token=teacher, label="教师访问管理员接口 → 403", status=403)
rejected("GET", "/api/student/dashboard", token=admin, label="管理员访问学生接口 → 403", status=403)
rejected("POST", "/api/teacher/offerings/41/publish", token=admin, label="管理员不能直接发布成绩 → 403", status=403)
rejected("GET", "/api/not-a-real-endpoint", token=admin, label="不存在的接口返回结构化 404 而非 500", status=404)

print("\n[2] 多角色看板与种子数据")
dashboard = ok("GET", "/api/admin/dashboard", token=admin, label="管理员看板")
for key in ["studentCount", "teacherCount", "majorCount", "classCount", "courseCount", "offeringCount",
            "gradedCount", "averageScore", "passRate", "distribution", "majorStats", "recentOfferings",
            "pendingStudents"]:
    check(key in dashboard and dashboard[key] is not None, f"管理员看板含 {key}")
check(dashboard["studentCount"] == 190 and dashboard["teacherCount"] == 12 and dashboard["majorCount"] == 6
      and dashboard["classCount"] == 24 and dashboard["courseCount"] == 23 and dashboard["offeringCount"] == 52,
      "看板核心计数为 190 在读学生/12 在职教师/6 专业/24 班级/23 课程/52 教学班")
check(dashboard["pendingStudentCount"] == 3 and len(dashboard["distribution"]) == 5,
      "看板待审核 3 人，成绩分布含 5 个固定区间")
stats = {}
for path, total in [("/api/admin/students?page=1&size=10", 195), ("/api/admin/teachers?page=1&size=10", 13),
                    ("/api/admin/offerings?page=1&size=10", 52), ("/api/admin/courses?page=1&size=10", 23),
                    ("/api/admin/audit-logs?page=1&size=10", 42)]:
    page = ok("GET", path, token=admin, label="分页查询 " + path.split("?")[0])
    check(page["total"] == total and len(page["items"]) <= 10, f"分页 total={total}", str(page.get("total")))
    stats[path] = page
for path, total in [("/api/admin/students?status=PENDING&page=1&size=10", 3),
                    ("/api/admin/students?keyword=2023010101&page=1&size=10", 1),
                    ("/api/admin/audit-logs?action=UPDATE&page=1&size=100", 1),
                    ("/api/admin/audit-logs?action=PUBLISH&page=1&size=100", 40)]:
    page = ok("GET", path, token=admin)
    check(page["total"] == total, f"筛选 {path.split('?')[1]} → {total}", str(page.get("total")))
options = ok("GET", "/api/meta/options", token=admin, label="元数据下拉选项")
check(len(options["semesters"]) == 5 and len(options["teachers"]) == 12 and len(options["categories"]) == 5,
      "下拉选项覆盖 5 学期/12 在职教师/5 课程类别")

print("\n[3] 注册—审核—建档—学生端空态")
new_no, new_password = "2026999999", "Verify@123456"
reg_body = {"studentNo": new_no, "name": "验收测试生", "gender": "男", "majorId": 1, "classId": 4,
            "phone": "13800001234", "email": "qa.student@example.com", "password": new_password}
ok("POST", "/api/auth/register", reg_body, label="学生提交注册申请")
rejected("POST", "/api/auth/register", reg_body, label="重复学号注册 → 409", status=409)
bad_reg = dict(reg_body, studentNo="2026999998", majorId=2)
rejected("POST", "/api/auth/register", bad_reg, label="专业与班级不匹配 → 拒绝")
login(new_no, new_password, "待审核账号不可登录", expected=403)
page = ok("GET", "/api/admin/students?keyword=" + new_no, token=admin, label="按学号搜索待审核学生")
check(page["total"] == 1 and page["items"][0]["status"] == "PENDING", "新申请状态 PENDING")
new_student = page["items"][0]
sid = new_student["id"]
updated = ok("PATCH", f"/api/admin/students/{sid}/status", {"status": "ACTIVE"}, token=admin, label="管理员审核通过")
check(updated["status"] == "ACTIVE", "审核通过后学生档案 ACTIVE")
update_body = {"studentNo": new_no, "name": "验收测试生", "gender": "女", "classId": 4,
               "phone": "13800004321", "email": "qa.updated@example.com", "password": None}
updated = ok("PUT", f"/api/admin/students/{sid}", update_body, token=admin, label="修改学生档案（不改学号密码）")
check(updated["gender"] == "女" and updated["phone"] == "13800004321", "学生档案更新生效")
student = login(new_no, new_password, "审核通过后新学生登录成功")
empty_dash = ok("GET", "/api/student/dashboard", token=student, label="新生看板")
check(empty_dash["publishedCourseCount"] == 0 and empty_dash["gpa"] is None and len(empty_dash["recentGrades"]) == 0,
      "尚无已发布成绩的新生返回明确空态而非 0 分课程")
rejected("PUT", "/api/auth/password", {"oldPassword": "wrong-old", "newPassword": "Verify@654321"},
         token=student, label="原密码错误不能改密")

print("\n[4] 教师账号管理")
teacher_body = {"teacherNo": "T9001", "name": "验收教师", "title": "助教", "department": "软件学院",
                "phone": "13900009001", "email": "qa.teacher@example.com", "password": "Verify@123456"}
new_teacher = ok("POST", "/api/admin/teachers", teacher_body, token=admin, label="新增教师并创建账号")
new_teacher_id = new_teacher["id"]
qa_teacher = login("T9001", "Verify@123456", "新教师使用初始密码登录")
rejected("POST", "/api/admin/teachers", teacher_body, token=admin, label="重复工号教师 → 409", status=409)
teacher_body2 = {"teacherNo": "T9001", "name": "验收教师（改）", "title": "讲师", "department": "计算机学院",
                 "phone": "13900009002", "email": "qa2.teacher@example.com", "password": None}
row = ok("PUT", f"/api/admin/teachers/{new_teacher_id}", teacher_body2, token=admin, label="修改教师资料")
check(row["name"] == "验收教师（改）" and row["title"] == "讲师" and row["department"] == "计算机学院", "教师资料更新生效")
ok("PATCH", f"/api/admin/teachers/{new_teacher_id}/status", {"status": "INACTIVE"}, token=admin, label="停用教师")
login("T9001", "Verify@123456", "停用教师登录被拒", expected=403)
ok("PATCH", f"/api/admin/teachers/{new_teacher_id}/status", {"status": "ACTIVE"}, token=admin, label="重新启用教师")
login("T9001", "Verify@123456", "启用后教师恢复登录")
rejected("GET", "/api/admin/students", token=qa_teacher, label="新教师不能越权访问管理员列表", status=403)

print("\n[5] 专业 / 班级 / 课程 / 学期基础数据 CRUD")
major = ok("POST", "/api/admin/majors", {"code": "qa", "name": "质量工程实验专业", "durationYears": 4}, token=admin,
           label="新增专业（代码自动转大写）")
check(major["code"] == "QA", "专业代码入库规范为大写")
rejected("POST", "/api/admin/majors", {"code": "QA", "name": "重复代码专业", "durationYears": 4}, token=admin,
         label="重复专业代码 → 拒绝")
rejected("DELETE", "/api/admin/majors/1", token=admin, label="有班级和学生的专业禁止删除")
major = ok("PUT", f"/api/admin/majors/{major['id']}", {"code": "QA", "name": "质量工程实验专业（改）", "durationYears": 4},
           token=admin, label="修改专业")
group = ok("POST", "/api/admin/classes", {"majorId": major["id"], "name": "质量2601班", "gradeYear": 2026},
           token=admin, label="新增班级")
rejected("DELETE", "/api/admin/classes/1", token=admin, label="有学生的班级禁止删除")
group = ok("PUT", f"/api/admin/classes/{group['id']}", {"majorId": major["id"], "name": "质量2602班", "gradeYear": 2026},
           token=admin, label="修改班级")
course_body = {"code": "qa-101", "name": "质量工程导论", "credit": 2.5, "hours": 40, "category": "专业选修",
               "department": "软件学院", "description": "自动化验收临时课程"}
course = ok("POST", "/api/admin/courses", course_body, token=admin, label="新增课程（代码自动转大写）")
check(course["code"] == "QA-101" and float(course["credit"]) == 2.5, "课程代码规范与学分保存正确")
rejected("DELETE", "/api/admin/courses/1", token=admin, label="被教学班引用的课程禁止删除")
course = ok("PUT", f"/api/admin/courses/{course['id']}", dict(course_body, name="质量工程导论（改）", credit=3.0),
            token=admin, label="修改课程")
sem_body = {"name": "2027-2028-1", "startDate": "2027-09-01", "endDate": "2028-01-14", "current": False}
semester = ok("POST", "/api/admin/semesters", sem_body, token=admin, label="新增学期")
rejected("POST", "/api/admin/semesters", sem_body, token=admin, label="重复学期名称 → 拒绝")
rejected("PUT", f"/api/admin/semesters/{semester['id']}",
         dict(sem_body, name="2027-2028-2", endDate="2027-08-01"), token=admin, label="结束日期早于开始日期 → 校验拒绝")
semester = ok("PUT", f"/api/admin/semesters/{semester['id']}", dict(sem_body, name="2027-2028-1（改）"), token=admin,
              label="修改学期")

print("\n[6] 教学班编排、自动选课与引用保护")
offering_body = {"courseId": course["id"], "teacherId": 1, "semesterId": semester["id"], "classIds": [4]}
new_offering = ok("POST", "/api/admin/offerings", offering_body, token=admin, label="创建教学班")
new_oid = new_offering["id"]
check(new_offering["status"] == "DRAFT" and new_offering["code"].startswith("OFF-"),
      "新教学班为 DRAFT 且自动生成编码")
sheet = ok("GET", f"/api/teacher/offerings/{new_oid}/grades", token=teacher, label="授课教师查看自动同步的名单")
check(sheet["offering"]["id"] == new_oid and len(sheet["rows"]) == 9 and sheet["stats"]["graded"] == 0,
      "新教学班自动收录班级 9 名在籍学生，成绩为空", str([len(sheet["rows"]), sheet["stats"]]))
rejected("GET", f"/api/teacher/offerings/{new_oid}/grades", token=other_teacher, label="非授课教师不可查看其他教师教学班", status=403)
rejected("DELETE", f"/api/admin/courses/{course['id']}", token=admin, label="有教学班的课程禁止删除")
rejected("DELETE", f"/api/admin/majors/{major['id']}", token=admin, label="有班级的专业禁止删除")
offering2 = ok("PUT", f"/api/admin/offerings/{new_oid}", dict(offering_body, classIds=[4, 3]), token=admin, label="更新教学班授课班级")
dash = ok("GET", "/api/teacher/dashboard", token=teacher, label="教师看板读取本学期教学任务")
check(any(o["id"] == new_oid for o in dash["currentOfferings"]) is False,
      "新教学班属于未来学期，不计入当前学期任务")
ok("DELETE", f"/api/admin/offerings/{new_oid}", token=admin, label="删除尚无成绩的草稿教学班")
ok("DELETE", f"/api/admin/courses/{course['id']}", token=admin, label="删除无引用的课程")
ok("DELETE", f"/api/admin/semesters/{semester['id']}", token=admin, label="删除无教学班的学期")
ok("DELETE", f"/api/admin/classes/{group['id']}", token=admin, label="删除无学生的班级")
ok("DELETE", f"/api/admin/majors/{major['id']}", token=admin, label="删除无引用的专业")
rejected("DELETE", "/api/admin/offerings/46", token=admin, label="已有成绩的教学班不可删除")
rejected("DELETE", "/api/admin/offerings/49", token=admin, label="已发布教学班不可删除")
rejected("POST", "/api/admin/offerings/45/unlock", {"reason": "该教学班尚未发布，不应允许解锁"}, token=admin,
         label="未发布教学班不能解锁")

print("\n[7] 成绩录入、发布校验、已发布锁定")
sheet = ok("GET", "/api/teacher/offerings/41/grades", token=teacher, label="教师查看部分已录入的成绩单")
rows = sheet["rows"]
check(len(rows) == 48 and sheet["stats"]["graded"] == 33 and sheet["stats"]["pending"] == 15,
      "部分录入教学班：48 人，已录 33 人、待录 15 人")
first = rows[0]
enrollment_id = first["enrollmentId"]
target_no = first["studentNo"]
target = login(target_no, "Student@123456", f"目标成绩学生 {target_no} 登录")
status, before_grades = call("GET", "/api/student/grades", token=target)
check(status == 200 and not any(g.get("courseCode") == "CS102" and g.get("semesterId") == 5
                                for g in before_grades["data"]["items"]),
      "发布前学生成绩查询不泄露草稿成绩")
publish = call("POST", "/api/teacher/offerings/41/publish", token=teacher)
check(publish[0] < 500 and publish[1].get("code") != 0 and "未录入" in publish[1].get("message", ""),
      "存在未录入学生时禁止发布并提示人数", str(publish))
rejected("PUT", f"/api/teacher/enrollments/{enrollment_id}/grade", {"usualScore": -1, "examScore": 100},
         token=teacher, label="负分被参数校验拒绝")
rejected("PUT", f"/api/teacher/enrollments/{enrollment_id}/grade", {"usualScore": 90.123, "examScore": 100},
         token=teacher, label="超过两位小数的成绩被拒绝")
rejected("PUT", f"/api/teacher/enrollments/{enrollment_id}/grade", {"usualScore": 90, "examScore": 70}, token=other_teacher,
         label="非授课教师不可录入他人教学班成绩", status=403)
changed = ok("PUT", f"/api/teacher/enrollments/{enrollment_id}/grade", {"usualScore": 90, "examScore": 90}, token=teacher,
             label="修改已有成绩并重算")
check(float(changed["totalScore"]) == 90.0 and float(changed["gradePoint"]) == 4.0, "总评 90.0 / 绩点 4.0 计算正确")
sheet2 = ok("GET", "/api/teacher/offerings/41/grades", token=teacher)
updates = [log for log in sheet2["logs"] if log["action"] == "UPDATE"]
check(any(log["gradeId"] == changed["gradeId"] and log["newScore"] == 90.0 for log in updates),
      "修改已有成绩自动写入 UPDATE 审计（记录新旧总评）")
save_count = 0
for row in rows:
    if row.get("gradeId") is None:
        saved = ok("PUT", f"/api/teacher/enrollments/{row['enrollmentId']}/grade",
                   {"usualScore": 88, "examScore": 92}, token=teacher)
        if float(saved["totalScore"]) == 90.4:
            save_count += 1
check(save_count == 48 - len([r for r in rows if r.get("gradeId") is not None]), "补齐所有缺失成绩并校验 88×40%+92×60%=90.4",
      str(save_count))
sheet3 = ok("GET", "/api/teacher/offerings/41/grades", token=teacher)
check(sheet3["stats"]["pending"] == 0 and sheet3["stats"]["graded"] == 48, "成绩单统计显示 48/48 已录入")
check(sum(x["value"] for x in sheet3["stats"]["distribution"]) == 48, "成绩等级分布合计 48 人")
draft_front = None
ok("POST", "/api/teacher/offerings/41/publish", token=teacher, label="全部录入后发布成绩单")
sheet4 = ok("GET", "/api/teacher/offerings/41/grades", token=teacher)
check(sheet4["offering"]["status"] == "PUBLISHED", "发布后教学班状态 PUBLISHED")
rejected("PUT", f"/api/teacher/enrollments/{enrollment_id}/grade", {"usualScore": 80, "examScore": 80}, token=teacher,
         label="已发布成绩锁定，教师直接改分被拒绝")
rejected("POST", "/api/teacher/offerings/41/publish", token=teacher, label="重复发布被拒绝")
student_grades = ok("GET", "/api/student/grades", token=target, label="成绩发布后目标学生查询成绩")
match = next((g for g in student_grades["items"] if g.get("courseCode") == "CS102" and g.get("semesterId") == 5), None)
check(match is not None and float(match["totalScore"]) == 90.0, "发布后学生立即看到本人该课程总评 90.0",
      str(match))
dash_student = ok("GET", "/api/student/dashboard", token=target, label="学生看板汇总")
check(dash_student["publishedCourseCount"] >= 1 and dash_student["gpa"] is not None, "学生 GPA/已发布课程统计随发布更新")

print("\n[8] 教务解锁—教师更正—重新发布—审计闭环")
rejected("POST", "/api/admin/offerings/41/unlock", {"reason": "教师不应有解锁权限"}, token=teacher,
         label="教师不能自行解锁成绩", status=403)
rejected("POST", "/api/admin/offerings/41/unlock", {"reason": " "}, token=admin, label="解锁原因必填")
ok("POST", "/api/admin/offerings/41/unlock", {"reason": "验收测试：学生申请复核，原总评需更正为 93.4 分。"}, token=admin,
   label="教务管理员填写原因后解锁")
sheet5 = ok("GET", "/api/teacher/offerings/41/grades", token=teacher)
check(sheet5["offering"]["status"] == "DRAFT", "解锁后回到 DRAFT，允许教师更正")
student_hidden = ok("GET", "/api/student/grades", token=target)
check(not any(g.get("courseCode") == "CS102" and g.get("semesterId") == 5 for g in student_hidden["items"]),
      "解锁期间成绩撤回，学生不可见")
corrected = ok("PUT", f"/api/teacher/enrollments/{enrollment_id}/grade", {"usualScore": 91, "examScore": 95}, token=teacher,
               label="教师更正成绩并重算")
check(float(corrected["totalScore"]) == 93.4 and float(corrected["gradePoint"]) == 4.0, "更正后总评 93.4 / 绩点 4.0")
sheet6 = ok("GET", "/api/teacher/offerings/41/grades", token=teacher)
actions = [x["action"] for x in sheet6["logs"]]
check("UNLOCK" in actions and "UPDATE" in actions and "PUBLISH" in actions, "教师端可追溯发布/解锁/更正操作")
ok("POST", "/api/teacher/offerings/41/publish", token=teacher, label="更正后重新发布")
student_grades2 = ok("GET", "/api/student/grades", token=target)
match2 = next((g for g in student_grades2["items"] if g.get("courseCode") == "CS102" and g.get("semesterId") == 5), None)
check(match2 is not None and float(match2["totalScore"]) == 93.4, "学生重新查询到更正后的 93.4 分")
audit_page = ok("GET", "/api/admin/audit-logs?action=UNLOCK&page=1&size=100", token=admin, label="管理员查询解锁审计")
admin_name = ok("GET", "/api/auth/me", token=admin)["realName"]
check(any(x["offeringId"] == 41 and x["operatorName"] == admin_name and "复核" in x["reason"] for x in audit_page["items"]),
      "审计记录含操作人、教学班、原因")
audit_page = ok("GET", "/api/admin/audit-logs?action=UPDATE&page=1&size=100", token=admin)
check(any(x["offeringId"] == 41 and x["gradeId"] == corrected["gradeId"] and x["oldScore"] == 90.0
          and x["newScore"] == 93.4 for x in audit_page["items"]), "更正审计记录新旧总评 90.0 → 93.4")
filtered = ok("GET", "/api/student/grades?semesterId=5", token=target, label="按学期筛选已发布成绩")
check(len(filtered["items"]) > 0 and all(g["semesterId"] == 5 for g in filtered["items"]),
      "学期筛选只返回指定学期的成绩")

print("\n[9] 空成绩单发布保护与个人中心")
sheet_empty = ok("GET", "/api/teacher/offerings/39/grades", token=empty_teacher, label="教师查看尚未录入的大学英语I")
check(sheet_empty["stats"]["total"] == 47 and sheet_empty["stats"]["graded"] == 0, "待录教学班 47 人成绩全部为空")
res = call("POST", "/api/teacher/offerings/39/publish", token=empty_teacher)
check(res[0] < 500 and res[1].get("code") != 0 and "未录入" in res[1].get("message", ""),
      "成绩全部未录入的教学班不可发布并提示待录人数", str(res))
profile = ok("PUT", "/api/auth/profile", {"realName": "验收同学", "phone": "13800009999", "email": "qa.profile@example.com"},
             token=student)
check(profile["realName"] == "验收同学" and profile["phone"] == "13800009999", "个人资料更新回显一致")
me = ok("GET", "/api/auth/me", token=student)
check(me["email"] == "qa.profile@example.com", "GET /me 反映最新个人资料")
ok("PUT", "/api/auth/password", {"oldPassword": new_password, "newPassword": "Verify@654321"}, token=student, label="学生修改密码")
login(new_no, new_password, "旧密码失效", expected=401)
student_new = login(new_no, "Verify@654321", "新密码登录成功")
check(student_new is not None, "改密闭环成功")
ok("POST", "/api/auth/logout", token=student_new, label="退出登录接口可用")
for path in ["/api/admin/dashboard", "/api/admin/students?page=1&size=5"]:
    status, payload = call("GET", path, token=admin)
    check(status == 200 and payload["code"] == 0, "临时数据清理后管理员查询正常 " + path)

print(f"\n===== 验收结果：PASS {passed} / FAIL {len(failed)} =====")
if failed:
    print("失败列表：")
    for item in failed:
        print(" -", item)
    sys.exit(1)
